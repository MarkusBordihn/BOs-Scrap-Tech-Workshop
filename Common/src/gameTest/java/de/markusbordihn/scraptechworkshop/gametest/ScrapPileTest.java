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

import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.block.scrap.ScrapPileBlock;
import de.markusbordihn.scraptechworkshop.block.scrap.ScrapPileDecay;
import de.markusbordihn.scraptechworkshop.block.scrap.ScrapPileMerger;
import de.markusbordihn.scraptechworkshop.config.ScrapPileConfig;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.registry.block.ScrapPileBlockRegistry;
import de.markusbordihn.scraptechworkshop.spawner.ScrapPileSpawner;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class ScrapPileTest {

  private static final int BROKEN_PILES = 50;

  private ScrapPileTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void everyPileItemUsesItsOwnName(GameTestHelper helper) {
    for (Item scrapPile :
        new Item[] {
          ModBlockItems.MIXED_SCRAP_PILE.get(),
          ModBlockItems.METAL_SCRAP_PILE.get(),
          ModBlockItems.TECH_SCRAP_PILE.get()
        }) {
      GameTestHelpers.assertEquals(
          helper,
          "Name of " + scrapPile,
          Constants.ITEM_PREFIX + BuiltInRegistries.ITEM.getKey(scrapPile).getPath(),
          scrapPile.getDescriptionId());
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void stackingOnThePileUsesOneItem(GameTestHelper helper) {
    assertGrowingUsesOneItem(helper, true);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void stackingFromTheFloorUsesOneItem(GameTestHelper helper) {
    assertGrowingUsesOneItem(helper, false);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void silkTouchReturnsThePlacedPile(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ItemStack silkTouchShovel = new ItemStack(Items.IRON_SHOVEL);
    silkTouchShovel.enchant(Enchantments.SILK_TOUCH, 1);
    List<String> wrongDrops = new ArrayList<>();
    for (Item scrapPile :
        new Item[] {
          ModBlockItems.MIXED_SCRAP_PILE.get(),
          ModBlockItems.METAL_SCRAP_PILE.get(),
          ModBlockItems.TECH_SCRAP_PILE.get()
        }) {
      helper.setBlock(CENTER, Blocks.AIR);
      GameTestHelpers.placeOnFloor(helper, player, scrapPile);
      List<ItemStack> drops =
          Block.getDrops(
              helper.getBlockState(CENTER),
              helper.getLevel(),
              helper.absolutePos(CENTER),
              null,
              player,
              silkTouchShovel);
      if (drops.size() != 1 || !drops.get(0).is(scrapPile)) {
        wrongDrops.add(scrapPile + " gives " + drops);
      }
    }
    GameTestHelpers.assertTrue(
        helper, "Wrong drops with Silk Touch: " + wrongDrops, wrongDrops.isEmpty());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void silkTouchReturnsEveryPlacedItem(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    Item scrapPile = ModBlockItems.METAL_SCRAP_PILE.get();
    GameTestHelpers.placeOnFloor(helper, player, scrapPile);
    GameTestHelpers.useOnBlock(helper, player, new ItemStack(scrapPile), CENTER);
    GameTestHelpers.useOnBlock(helper, player, new ItemStack(scrapPile), CENTER);
    GameTestHelpers.assertEquals(helper, "Pile size", 3, sizeAt(helper, CENTER));
    ItemStack silkTouchShovel = new ItemStack(Items.IRON_SHOVEL);
    silkTouchShovel.enchant(Enchantments.SILK_TOUCH, 1);
    GameTestHelpers.breakBlock(helper, player, CENTER, silkTouchShovel);
    GameTestHelpers.assertEquals(
        helper, "Dropped piles", 3, GameTestHelpers.countDropped(helper, scrapPile));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void pickingGivesThePlacedPile(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    for (Item scrapPile :
        new Item[] {
          ModBlockItems.MIXED_SCRAP_PILE.get(),
          ModBlockItems.METAL_SCRAP_PILE.get(),
          ModBlockItems.TECH_SCRAP_PILE.get()
        }) {
      helper.setBlock(CENTER, Blocks.AIR);
      GameTestHelpers.placeOnFloor(helper, player, scrapPile);
      BlockState blockState = helper.getBlockState(CENTER);
      GameTestHelpers.assertEquals(
          helper,
          "Item of the picked block",
          scrapPile,
          blockState
              .getBlock()
              .getCloneItemStack(helper.getLevel(), helper.absolutePos(CENTER), blockState)
              .getItem());
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void growingInCreativeKeepsTheItems(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    player.setGameMode(GameType.CREATIVE);
    GameTestHelpers.placeOnFloor(helper, player, ModBlockItems.MIXED_SCRAP_PILE.get());
    ItemStack scrapPiles = new ItemStack(ModBlockItems.MIXED_SCRAP_PILE.get(), 8);
    GameTestHelpers.useOnBlock(helper, player, scrapPiles, FLOOR);
    GameTestHelpers.assertEquals(helper, "Pile size", 2, sizeAt(helper, CENTER));
    GameTestHelpers.assertEquals(helper, "Remaining items", 8, scrapPiles.getCount());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void mergingRespectsTheMaximumSize(GameTestHelper helper) {
    BlockState scrapPile = ScrapPileBlockRegistry.SCRAP_PILE_BLOCK.defaultBlockState();
    helper.setBlock(CENTER, scrapPile);
    helper.setBlock(CENTER.east(), scrapPile.setValue(ScrapPileBlock.SIZE, 2));
    int configuredSize = ScrapPileConfig.maxSize;
    ScrapPileConfig.maxSize = 2;
    try {
      ScrapPileMerger.attemptMergeWithNeighbors(
          helper.getLevel(), helper.absolutePos(CENTER), helper.getBlockState(CENTER));
    } finally {
      ScrapPileConfig.maxSize = configuredSize;
    }
    GameTestHelpers.assertEquals(helper, "Size of the grown pile", 2, sizeAt(helper, CENTER));
    GameTestHelpers.assertEquals(
        helper, "Size of the other pile", 1, sizeAt(helper, CENTER.east()));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void chunkWithEnoughPilesIsFull(GameTestHelper helper) {
    BlockState scrapPile = ScrapPileBlockRegistry.SCRAP_PILE_BLOCK.defaultBlockState();
    for (int i = 0; i < ScrapPileConfig.spawnChunkCap; i++) {
      helper.setBlock(FLOOR.above(i), scrapPile);
    }
    ServerLevel overworld = helper.getLevel();
    ChunkPos chunkPos = new ChunkPos(helper.absolutePos(FLOOR));
    GameTestHelpers.assertTrue(
        helper,
        "A chunk with " + ScrapPileConfig.spawnChunkCap + " piles can get more",
        ScrapPileSpawner.isChunkFull(overworld, chunkPos));
    GameTestHelpers.assertTrue(
        helper,
        "The same chunk of the nether is full as well",
        !ScrapPileSpawner.isChunkFull(overworld.getServer().getLevel(Level.NETHER), chunkPos));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void rightClickTakesOneScrapAfterTheOther(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    placePile(helper, 2);
    GameTestHelpers.rightClickBlock(helper, player, CENTER);
    GameTestHelpers.assertEquals(helper, "Size after one click", 1, sizeAt(helper, CENTER));
    int scrapAfterOneClick = countInventory(player);
    GameTestHelpers.assertTrue(helper, "The first click gave nothing", scrapAfterOneClick > 0);
    GameTestHelpers.rightClickBlock(helper, player, CENTER);
    helper.assertBlockPresent(Blocks.AIR, CENTER);
    GameTestHelpers.assertTrue(
        helper, "The second click gave nothing", countInventory(player) > scrapAfterOneClick);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void fullInventoryDropsTheScrap(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
      player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
    }
    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 64));
    placePile(helper, 1);
    GameTestHelpers.rightClickBlock(helper, player, CENTER);
    helper.assertBlockPresent(Blocks.AIR, CENTER);
    GameTestHelpers.assertTrue(
        helper, "The scrap is lost", !GameTestHelpers.droppedItems(helper).isEmpty());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void walkingOverThePileTakesOneScrapPerDelay(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    placePile(helper, 3);
    stepOnPile(helper, player);
    stepOnPile(helper, player);
    GameTestHelpers.assertEquals(helper, "Size after two steps", 2, sizeAt(helper, CENTER));
    GameTestHelpers.assertTrue(
        helper, "The player got no scrap", countInventory(player) > 0);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void disabledPickupLeavesThePile(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    placePile(helper, 3);
    boolean configuredPickup = ScrapPileConfig.autoPickupEnabled;
    ScrapPileConfig.autoPickupEnabled = false;
    try {
      stepOnPile(helper, player);
    } finally {
      ScrapPileConfig.autoPickupEnabled = configuredPickup;
    }
    GameTestHelpers.assertEquals(helper, "Size of the pile", 3, sizeAt(helper, CENTER));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void pickupWithoutDelayTakesTheWholePile(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    placePile(helper, 3);
    int configuredDelay = ScrapPileConfig.autoPickupDelayTicks;
    ScrapPileConfig.autoPickupDelayTicks = 0;
    try {
      stepOnPile(helper, player);
    } finally {
      ScrapPileConfig.autoPickupDelayTicks = configuredDelay;
    }
    helper.assertBlockPresent(Blocks.AIR, CENTER);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void fortuneGivesMoreScrap(GameTestHelper helper) {
    ItemStack fortuneShovel = new ItemStack(Items.IRON_SHOVEL);
    fortuneShovel.enchant(Enchantments.BLOCK_FORTUNE, 3);
    placePile(helper, 4);
    int normalDrops = countDropStacks(helper, new ItemStack(Items.IRON_SHOVEL));
    GameTestHelpers.assertEquals(
        helper, "Stacks without Fortune", 4 * BROKEN_PILES, normalDrops);
    GameTestHelpers.assertTrue(
        helper,
        "Fortune gives no additional scrap",
        countDropStacks(helper, fortuneShovel) > normalDrops);
    boolean configuredFortune = ScrapPileConfig.fortuneEnabled;
    ScrapPileConfig.fortuneEnabled = false;
    int dropsWithDisabledFortune;
    try {
      dropsWithDisabledFortune = countDropStacks(helper, fortuneShovel);
    } finally {
      ScrapPileConfig.fortuneEnabled = configuredFortune;
    }
    GameTestHelpers.assertEquals(
        helper, "Stacks with disabled Fortune", normalDrops, dropsWithDisabledFortune);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void decayShrinksThePileUntilItIsGone(GameTestHelper helper) {
    placePile(helper, 2);
    decayPile(helper);
    GameTestHelpers.assertEquals(helper, "Size after decay", 1, sizeAt(helper, CENTER));
    decayPile(helper);
    helper.assertBlockPresent(Blocks.AIR, CENTER);
    helper.succeed();
  }

  private static void placePile(GameTestHelper helper, int size) {
    helper.setBlock(FLOOR, Blocks.STONE);
    helper.setBlock(
        CENTER,
        ScrapPileBlockRegistry.SCRAP_PILE_BLOCK
            .defaultBlockState()
            .setValue(ScrapPileBlock.SIZE, size));
  }

  private static void stepOnPile(GameTestHelper helper, ServerPlayer player) {
    BlockState scrapPile = helper.getBlockState(CENTER);
    scrapPile
        .getBlock()
        .stepOn(helper.getLevel(), helper.absolutePos(CENTER), scrapPile, player);
  }

  private static void decayPile(GameTestHelper helper) {
    ScrapPileDecay.handleDecay(
        helper.getBlockState(CENTER),
        helper.getLevel(),
        helper.absolutePos(CENTER),
        helper.getLevel().getRandom());
  }

  private static int countDropStacks(GameTestHelper helper, ItemStack tool) {
    int stacks = 0;
    for (int i = 0; i < BROKEN_PILES; i++) {
      stacks +=
          Block.getDrops(
                  helper.getBlockState(CENTER),
                  helper.getLevel(),
                  helper.absolutePos(CENTER),
                  null,
                  null,
                  tool)
              .size();
    }
    return stacks;
  }

  private static int countInventory(ServerPlayer player) {
    return player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum();
  }

  private static int sizeAt(GameTestHelper helper, BlockPos blockPos) {
    return helper.getBlockState(blockPos).getValue(ScrapPileBlock.SIZE);
  }

  private static void assertGrowingUsesOneItem(GameTestHelper helper, boolean clickOnPile) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, ModBlockItems.MIXED_SCRAP_PILE.get());
    ItemStack scrapPiles = new ItemStack(ModBlockItems.MIXED_SCRAP_PILE.get(), 8);
    GameTestHelpers.useOnBlock(helper, player, scrapPiles, clickOnPile ? CENTER : FLOOR);
    GameTestHelpers.assertEquals(
        helper, "Pile size", 2, helper.getBlockState(CENTER).getValue(ScrapPileBlock.SIZE));
    GameTestHelpers.assertEquals(helper, "Remaining items", 7, scrapPiles.getCount());
    helper.succeed();
  }
}
