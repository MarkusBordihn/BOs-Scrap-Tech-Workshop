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

import de.markusbordihn.scraptechworkshop.block.BlockEvents;
import de.markusbordihn.scraptechworkshop.config.ScrapDropConfig;
import de.markusbordihn.scraptechworkshop.drop.ScrapDropHandler;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.server.ServerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ScrapDropTest {

  private static final int ALWAYS = 100;

  private ScrapDropTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void naturalBlockGivesScrap(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    forgetPlacedBlock(helper, CENTER);
    helper.setBlock(CENTER, Blocks.IRON_ORE);
    assertScrapAfterBreaking(helper, player, CENTER, 1);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void placedBlockGivesNoScrap(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    helper.setBlock(FLOOR, Blocks.STONE);
    rightClickTop(helper, player, new ItemStack(Items.IRON_ORE), FLOOR);
    assertScrapAfterBreaking(helper, player, CENTER, 0);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void blockPlacedIntoGrassGivesNoScrap(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    helper.setBlock(FLOOR, Blocks.GRASS_BLOCK);
    helper.setBlock(CENTER, Blocks.GRASS);
    rightClickTop(helper, player, new ItemStack(Items.IRON_ORE), CENTER);
    assertScrapAfterBreaking(helper, player, CENTER, 0);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void openingABarrelKeepsTheScrapOfItsNeighbour(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    forgetPlacedBlock(helper, CENTER.above());
    helper.setBlock(CENTER, Blocks.BARREL);
    helper.setBlock(CENTER.above(), Blocks.IRON_ORE);
    rightClickTop(helper, player, ItemStack.EMPTY, CENTER);
    player.closeContainer();
    assertScrapAfterBreaking(helper, player, CENTER.above(), 1);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void breakingInCreativeForgetsThePlacedBlock(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    helper.setBlock(FLOOR, Blocks.STONE);
    rightClickTop(helper, player, new ItemStack(Items.IRON_ORE), FLOOR);
    player.setGameMode(GameType.CREATIVE);
    GameTestHelpers.breakBlock(helper, player, CENTER, ItemStack.EMPTY);
    player.setGameMode(GameType.SURVIVAL);
    helper.setBlock(CENTER, Blocks.IRON_ORE);
    assertScrapAfterBreaking(helper, player, CENTER, 1);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void placedBlockOnlyCountsInItsDimension(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    forgetPlacedBlock(helper, CENTER);
    BlockEvents.handleBlockPlaceEvent(
        Blocks.IRON_ORE.defaultBlockState(),
        helper.absolutePos(CENTER),
        helper.getLevel().getServer().getLevel(Level.NETHER),
        player);
    helper.setBlock(CENTER, Blocks.IRON_ORE);
    assertScrapAfterBreaking(helper, player, CENTER, 1);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void stoppedServerForgetsPlacedBlocks(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    helper.setBlock(FLOOR, Blocks.STONE);
    rightClickTop(helper, player, new ItemStack(Items.IRON_ORE), FLOOR);
    ServerEvents.handleServerStoppedEvent(helper.getLevel().getServer());
    assertScrapAfterBreaking(helper, player, CENTER, 1);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void upperHalfOfAPlacedDoorGivesNoScrap(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    placeDoor(helper, player);
    assertScrapAfterBreaking(helper, player, CENTER.above(), ModItems.FASTENER_SCRAP.get(), 0);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void lowerHalfOfADoorPlacedIntoGrassGivesNoScrap(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    helper.setBlock(CENTER.above(), Blocks.GRASS);
    placeDoor(helper, player);
    assertScrapAfterBreaking(helper, player, CENTER, ModItems.FASTENER_SCRAP.get(), 0);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void brokenDoorIsForgottenAsAWhole(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    placeDoor(helper, player);
    GameTestHelpers.breakBlock(helper, player, CENTER, ItemStack.EMPTY);
    helper.setBlock(CENTER.above(), Blocks.IRON_ORE);
    assertScrapAfterBreaking(helper, player, CENTER.above(), 1);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void placedBlockWithoutScrapIsNotRemembered(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    helper.setBlock(FLOOR, Blocks.STONE);
    rightClickTop(helper, player, new ItemStack(Items.DIRT), FLOOR);
    helper.assertBlockPresent(Blocks.DIRT, CENTER);
    helper.setBlock(CENTER, Blocks.IRON_ORE);
    assertScrapAfterBreaking(helper, player, CENTER, 1);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hardenedConcretePowderGivesNoScrap(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    helper.setBlock(FLOOR, Blocks.STONE);
    rightClickTop(helper, player, new ItemStack(Items.WHITE_CONCRETE_POWDER), FLOOR);
    helper.assertBlockPresent(Blocks.WHITE_CONCRETE_POWDER, CENTER);
    helper.setBlock(CENTER, Blocks.WHITE_CONCRETE);
    assertScrapAfterBreaking(helper, player, CENTER, ModItems.INSULATION_SCRAP.get(), 0);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void copperWithoutItsWaxGivesNoScrap(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    helper.setBlock(FLOOR, Blocks.STONE);
    rightClickTop(helper, player, new ItemStack(Items.WAXED_COPPER_BLOCK), FLOOR);
    rightClickTop(helper, player, new ItemStack(Items.IRON_AXE), CENTER);
    helper.assertBlockPresent(Blocks.COPPER_BLOCK, CENTER);
    assertScrapAfterBreaking(helper, player, CENTER, ModItems.COPPER_SCRAP.get(), 0);
  }

  private static void placeDoor(GameTestHelper helper, ServerPlayer player) {
    helper.setBlock(FLOOR, Blocks.STONE);
    rightClickTop(helper, player, new ItemStack(Items.IRON_DOOR), FLOOR);
    helper.assertBlockPresent(Blocks.IRON_DOOR, CENTER);
    helper.assertBlockPresent(Blocks.IRON_DOOR, CENTER.above());
  }

  private static void forgetPlacedBlock(GameTestHelper helper, BlockPos blockPos) {
    ScrapDropHandler.forgetPlacedBlock(
        helper.getLevel(), helper.absolutePos(blockPos), Blocks.AIR.defaultBlockState());
  }

  private static void rightClickTop(
      GameTestHelper helper, ServerPlayer player, ItemStack itemStack, BlockPos blockPos) {
    player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
    BlockPos absolutePos = helper.absolutePos(blockPos);
    player.gameMode.useItemOn(
        player,
        helper.getLevel(),
        itemStack,
        InteractionHand.MAIN_HAND,
        new BlockHitResult(
            Vec3.atCenterOf(absolutePos).add(0.0D, 0.5D, 0.0D), Direction.UP, absolutePos, false));
  }

  private static void assertScrapAfterBreaking(
      GameTestHelper helper, ServerPlayer player, BlockPos blockPos, int expectedCount) {
    helper.assertBlockPresent(Blocks.IRON_ORE, blockPos);
    assertScrapAfterBreaking(
        helper, player, blockPos, ModItems.IRON_SCRAP.get(), expectedCount);
  }

  private static void assertScrapAfterBreaking(
      GameTestHelper helper,
      ServerPlayer player,
      BlockPos blockPos,
      Item scrap,
      int expectedCount) {
    int copperChance = ScrapDropConfig.copperScrapDropChance;
    int fastenerChance = ScrapDropConfig.fastenerScrapDropChance;
    int ironChance = ScrapDropConfig.ironScrapDropChance;
    int plasticChance = ScrapDropConfig.plasticScrapDropChance;
    ScrapDropConfig.copperScrapDropChance = ALWAYS;
    ScrapDropConfig.fastenerScrapDropChance = ALWAYS;
    ScrapDropConfig.ironScrapDropChance = ALWAYS;
    ScrapDropConfig.plasticScrapDropChance = ALWAYS;
    try {
      GameTestHelpers.breakBlock(helper, player, blockPos, ItemStack.EMPTY);
    } finally {
      ScrapDropConfig.copperScrapDropChance = copperChance;
      ScrapDropConfig.fastenerScrapDropChance = fastenerChance;
      ScrapDropConfig.ironScrapDropChance = ironChance;
      ScrapDropConfig.plasticScrapDropChance = plasticChance;
    }
    GameTestHelpers.assertEquals(
        helper,
        scrap + " with a drop chance of 100 %",
        expectedCount,
        GameTestHelpers.countDropped(helper, scrap));
    helper.succeed();
  }
}
