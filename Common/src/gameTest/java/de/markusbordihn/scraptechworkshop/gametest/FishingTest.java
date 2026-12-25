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

import de.markusbordihn.scraptechworkshop.fishing.ScrapFishingHandler;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FishingTest {

  private static final int CASTS = 100;
  private static final int RETRIEVED_FROM_GROUND = 2;
  private static final int HIGHEST_LURE_LEVEL = 5;
  private static final int SCRAP_ROLLS = 2000;
  private static final int PERCENTAGE_TOLERANCE = 5;
  private static final double SEARCH_RADIUS = 1.5D;

  private FishingTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hookOnTheGroundCatchesNoScrap(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    Vec3 position = helper.absoluteVec(new Vec3(1.5D, 1.0D, 1.5D));
    player.moveTo(position.x, position.y, position.z);
    ItemStack fishingRod = new ItemStack(Items.FISHING_ROD);
    player.setItemInHand(InteractionHand.MAIN_HAND, fishingRod);
    for (int i = 0; i < CASTS; i++) {
      FishingHook fishingHook = new FishingHook(player, helper.getLevel(), 0, 0);
      fishingHook.setOnGround(true);
      GameTestHelpers.assertEquals(
          helper,
          "Result of reeling in from the ground",
          RETRIEVED_FROM_GROUND,
          fishingHook.retrieve(fishingRod));
    }
    GameTestHelpers.assertEquals(
        helper,
        "Items fished in " + CASTS + " casts on dry land",
        0,
        GameTestHelpers.droppedItems(helper).size());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 1200)
  public static void scrapFishingRodCatchesAndWears(GameTestHelper helper) {
    assertCatchesAndWears(helper, ModItems.SCRAP_FISHING_ROD.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 1200)
  public static void magnetFishingRodCatchesAndWears(GameTestHelper helper) {
    assertCatchesAndWears(helper, ModItems.MAGNET_FISHING_ROD.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void everyRodHasItsShareOfScrap(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    Vec3 position = helper.absoluteVec(new Vec3(1.5D, 1.0D, 1.5D));
    player.moveTo(position.x, position.y, position.z);
    assertScrapPercentage(helper, player, Items.FISHING_ROD, 15);
    assertScrapPercentage(helper, player, ModItems.SCRAP_FISHING_ROD.get(), 35);
    assertScrapPercentage(helper, player, ModItems.MAGNET_FISHING_ROD.get(), 50);
    helper.succeed();
  }

  private static void assertCatchesAndWears(GameTestHelper helper, Item fishingRodItem) {
    for (BlockPos blockPos :
        BlockPos.betweenClosed(FLOOR.offset(-1, 0, -1), CENTER.offset(1, 0, 1))) {
      helper.setBlock(blockPos, Blocks.STONE);
    }
    helper.setBlock(CENTER, Blocks.WATER);
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ItemStack fishingRod = new ItemStack(fishingRodItem);
    fishingRod.enchant(Enchantments.FISHING_SPEED, HIGHEST_LURE_LEVEL);
    player.setItemInHand(InteractionHand.MAIN_HAND, fishingRod);
    fishingRod.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    FishingHook fishingHook = player.fishing;
    GameTestHelpers.assertNotNull(helper, "The rod threw no hook", fishingHook);
    fishingHook.setPos(helper.absoluteVec(new Vec3(1.5D, 1.8D, 1.5D)));
    fishingHook.setDeltaMovement(Vec3.ZERO);
    helper
        .startSequence()
        .thenWaitUntil(
            () -> {
              GameTestHelpers.assertTrue(helper, "No fish on the hook", isBiting(fishingHook));
            })
        .thenExecute(
            () -> {
              fishingRod.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
              GameTestHelpers.assertTrue(
                  helper, "The hook stays in the water", fishingHook.isRemoved());
              GameTestHelpers.assertTrue(
                  helper, "Nothing was caught", !itemsAround(helper).isEmpty());
              GameTestHelpers.assertEquals(
                  helper, "Damage of the rod", 1, fishingRod.getDamageValue());
            })
        .thenSucceed();
  }

  private static boolean isBiting(FishingHook fishingHook) {
    List<SynchedEntityData.DataValue<?>> changedValues =
        fishingHook.getEntityData().getNonDefaultValues();
    return changedValues != null
        && changedValues.stream().anyMatch(changedValue -> Boolean.TRUE.equals(changedValue.value()));
  }

  private static void assertScrapPercentage(
      GameTestHelper helper, ServerPlayer player, Item fishingRod, int expectedPercentage) {
    for (int i = 0; i < SCRAP_ROLLS; i++) {
      ScrapFishingHandler.handleFishing(player, helper.getLevel(), new ItemStack(fishingRod));
    }
    List<ItemEntity> caughtScrap = itemsAround(helper);
    caughtScrap.forEach(ItemEntity::discard);
    int percentage = 100 * caughtScrap.size() / SCRAP_ROLLS;
    GameTestHelpers.assertTrue(
        helper,
        "Scrap in "
            + percentage
            + " % of the catches of "
            + fishingRod
            + ", expected "
            + expectedPercentage
            + " %",
        Math.abs(percentage - expectedPercentage) <= PERCENTAGE_TOLERANCE);
  }

  private static List<ItemEntity> itemsAround(GameTestHelper helper) {
    return helper
        .getLevel()
        .getEntitiesOfClass(
            ItemEntity.class,
            new AABB(helper.absolutePos(CENTER)).inflate(SEARCH_RADIUS),
            ItemEntity::isAlive);
  }
}
