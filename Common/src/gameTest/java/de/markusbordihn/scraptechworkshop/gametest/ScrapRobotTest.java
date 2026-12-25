/*
 * Copyright 2025 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.scraptechworkshop.gametest;

import static de.markusbordihn.scraptechworkshop.gametest.GameTestHelpers.CENTER;
import static de.markusbordihn.scraptechworkshop.gametest.GameTestHelpers.FLOOR;

import de.markusbordihn.scraptechworkshop.entity.robot.scraprobot.MixedScrapRobotEntity;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.registry.entity.MixedScrapRobotEntityRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public final class ScrapRobotTest {

  private static final float DAMAGED_HEALTH = 10.0F;
  private static final float HEALING = 2.0F;
  private static final int FAR_FROM_THE_CENTER = 100000;

  private ScrapRobotTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void spawnEggCreatesOneRobot(GameTestHelper helper) {
    helper.setBlock(FLOOR, Blocks.STONE);
    ItemStack spawnEggs = new ItemStack(ModItems.MIXED_SCRAP_ROBOT_SPAWN_EGG.get(), 2);
    GameTestHelpers.useOnBlock(
        helper, GameTestHelpers.createSurvivalPlayer(helper), spawnEggs, FLOOR);
    List<MixedScrapRobotEntity> robots =
        helper
            .getLevel()
            .getEntitiesOfClass(
                MixedScrapRobotEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(1.0D));
    GameTestHelpers.assertEquals(helper, "Robots", 1, robots.size());
    GameTestHelpers.assertEquals(helper, "Remaining spawn eggs", 1, spawnEggs.getCount());
    helper.killAllEntities();
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void feedingScrapHealsTheRobot(GameTestHelper helper) {
    ItemStack scrap = new ItemStack(ModItems.METAL_SCRAP.get(), 3);
    assertFeeding(helper, GameType.SURVIVAL, scrap, 2, DAMAGED_HEALTH + HEALING);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void feedingInCreativeKeepsTheScrap(GameTestHelper helper) {
    ItemStack scrap = new ItemStack(ModItems.METAL_SCRAP.get(), 3);
    assertFeeding(helper, GameType.CREATIVE, scrap, 3, DAMAGED_HEALTH + HEALING);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void refusedItemStaysInTheHand(GameTestHelper helper) {
    ItemStack glassScrap = new ItemStack(ModItems.GLASS_SCRAP.get(), 3);
    assertFeeding(helper, GameType.SURVIVAL, glassScrap, 3, DAMAGED_HEALTH);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void robotsOnlySpawnFarFromTheCenter(GameTestHelper helper) {
    GameTestHelpers.assertTrue(
        helper, "A robot can spawn at the center of the world", !canSpawnAt(helper, 0));
    GameTestHelpers.assertTrue(
        helper,
        "No robot can spawn far from the center of the world",
        canSpawnAt(helper, FAR_FROM_THE_CENTER));
    helper.succeed();
  }

  private static boolean canSpawnAt(GameTestHelper helper, int x) {
    return MixedScrapRobotEntity.checkRobotSpawnRules(
        MixedScrapRobotEntityRegistry.MIXED_SCRAP_ROBOT_ENTITY_TYPE,
        helper.getLevel(),
        MobSpawnType.NATURAL,
        new BlockPos(x, 64, 0),
        helper.getLevel().getRandom());
  }

  private static void assertFeeding(
      GameTestHelper helper,
      GameType gameType,
      ItemStack itemStack,
      int expectedItems,
      float expectedHealth) {
    helper.setBlock(FLOOR, Blocks.STONE);
    MixedScrapRobotEntity robot =
        helper.spawnWithNoFreeWill(
            MixedScrapRobotEntityRegistry.MIXED_SCRAP_ROBOT_ENTITY_TYPE, CENTER);
    robot.setHealth(DAMAGED_HEALTH);
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    player.setGameMode(gameType);
    player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
    player.interactOn(robot, InteractionHand.MAIN_HAND);
    GameTestHelpers.assertEquals(
        helper, "Items left in the hand", expectedItems, player.getMainHandItem().getCount());
    GameTestHelpers.assertEquals(
        helper, "Health of the robot", expectedHealth, robot.getHealth());
    helper.killAllEntities();
    helper.succeed();
  }
}
