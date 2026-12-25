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

import de.markusbordihn.scraptechworkshop.block.entity.floatingscrapcollector.FloatingScrapCollectorBlockEntity;
import de.markusbordihn.scraptechworkshop.block.entity.floatingscrapcollector.FloatingScrapCollectorSlots;
import de.markusbordihn.scraptechworkshop.block.floatingscrapcollector.FloatingScrapCollectorBlock;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.registry.block.FloatingScrapCollectorBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class FloatingScrapCollectorTest {

  private static final float LOOKING_DOWN = 90.0F;
  private static final double REACH = 4.5D;

  private FloatingScrapCollectorTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void collectsScrapAndWearsTheFilter(GameTestHelper helper) {
    FloatingScrapCollectorBlockEntity collector = placeCollector(helper);
    GameTestHelpers.updateTag(collector, compoundTag -> compoundTag.putInt("MaxProgress", 20));
    ItemStack filter = new ItemStack(ModItems.BASIC_SCRAP_FILTER.get());
    collector.setItem(FloatingScrapCollectorSlots.NET_SLOT, filter);
    helper.succeedWhen(
        () -> {
          GameTestHelpers.assertTrue(
              helper,
              "Nothing was collected",
              !collector.getItem(FloatingScrapCollectorSlots.FIRST_OUTPUT_SLOT).isEmpty());
          GameTestHelpers.assertEquals(helper, "Damage of the filter", 1, filter.getDamageValue());
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void fineMeshFilterCollectsUntilItBreaks(GameTestHelper helper) {
    assertLastUseOfTheFilter(helper, ModItems.FINE_MESH_FILTER.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void magneticCoilFilterCollectsUntilItBreaks(GameTestHelper helper) {
    assertLastUseOfTheFilter(helper, ModItems.MAGNETIC_COIL_FILTER.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void electroCondensatorFilterCollectsUntilItBreaks(GameTestHelper helper) {
    assertLastUseOfTheFilter(helper, ModItems.ELECTRO_CONDENSATOR_FILTER.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void junkFilterCollectsUntilItBreaks(GameTestHelper helper) {
    assertLastUseOfTheFilter(helper, ModItems.JUNK_FILTER.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void dropsWhatDoesNotFit(GameTestHelper helper) {
    FloatingScrapCollectorBlockEntity collector = placeCollector(helper);
    for (int slot = FloatingScrapCollectorSlots.FIRST_OUTPUT_SLOT;
        slot < FloatingScrapCollectorSlots.TOTAL_SLOTS;
        slot++) {
      collector.setItem(slot, new ItemStack(Items.DIRT, 64));
    }
    collector.getItem(FloatingScrapCollectorSlots.FIRST_OUTPUT_SLOT).shrink(1);
    GameTestHelpers.updateTag(collector, compoundTag -> compoundTag.putInt("MaxProgress", 20));
    ItemStack filter = new ItemStack(ModItems.BASIC_SCRAP_FILTER.get());
    collector.setItem(FloatingScrapCollectorSlots.NET_SLOT, filter);
    helper.runAfterDelay(
        25,
        () -> {
          GameTestHelpers.assertEquals(helper, "Damage of the filter", 1, filter.getDamageValue());
          GameTestHelpers.assertTrue(
              helper,
              "The collected item did not fit into the output and is gone",
              !GameTestHelpers.droppedItems(helper).isEmpty());
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void canBePlacedOnOpenWater(GameTestHelper helper) {
    fillWithWater(helper, CENTER);
    helper.setBlock(FLOOR, Blocks.WATER);
    ItemStack collectors = new ItemStack(ModBlockItems.FLOATING_SCRAP_COLLECTOR.get(), 2);
    rightClickDownwards(helper, playerAbove(helper, CENTER), collectors);
    helper.assertBlockPresent(
        FloatingScrapCollectorBlockRegistry.FLOATING_SCRAP_COLLECTOR_BLOCK, CENTER);
    helper.assertBlockPresent(Blocks.WATER, FLOOR);
    GameTestHelpers.assertEquals(helper, "Remaining collectors", 1, collectors.getCount());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void floatsOnTheSurfaceWhenAimingAtTheGround(GameTestHelper helper) {
    BlockPos surface = CENTER.above();
    helper.setBlock(FLOOR, Blocks.STONE);
    fillWithWater(helper, CENTER);
    fillWithWater(helper, surface);
    rightClickDownwards(
        helper,
        playerAbove(helper, surface),
        new ItemStack(ModBlockItems.FLOATING_SCRAP_COLLECTOR.get()));
    helper.assertBlockPresent(
        FloatingScrapCollectorBlockRegistry.FLOATING_SCRAP_COLLECTOR_BLOCK, surface);
    helper.assertBlockPresent(Blocks.WATER, CENTER);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void cannotBePlacedOnLand(GameTestHelper helper) {
    helper.setBlock(FLOOR, Blocks.STONE);
    ItemStack collectors = new ItemStack(ModBlockItems.FLOATING_SCRAP_COLLECTOR.get(), 2);
    rightClickDownwards(helper, playerAbove(helper, CENTER), collectors);
    helper.assertBlockPresent(Blocks.AIR, CENTER);
    GameTestHelpers.assertEquals(helper, "Remaining collectors", 2, collectors.getCount());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void collectsNothingWithoutWater(GameTestHelper helper) {
    FloatingScrapCollectorBlockEntity collector = placeCollector(helper);
    helper.setBlock(
        CENTER,
        helper.getBlockState(CENTER).setValue(FloatingScrapCollectorBlock.WATERLOGGED, false));
    GameTestHelpers.updateTag(collector, compoundTag -> compoundTag.putInt("MaxProgress", 20));
    collector.setItem(
        FloatingScrapCollectorSlots.NET_SLOT, new ItemStack(ModItems.BASIC_SCRAP_FILTER.get()));
    helper.runAfterDelay(
        60,
        () -> {
          GameTestHelpers.assertTrue(
              helper,
              "The water was removed, but the collector still collected "
                  + collector.getItem(FloatingScrapCollectorSlots.FIRST_OUTPUT_SLOT),
              collector.getItem(FloatingScrapCollectorSlots.FIRST_OUTPUT_SLOT).isEmpty());
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hopperEmptiesTheOutput(GameTestHelper helper) {
    FloatingScrapCollectorBlockEntity collector = placeCollector(helper);
    collector.setItem(
        FloatingScrapCollectorSlots.FIRST_OUTPUT_SLOT, new ItemStack(Items.STRING, 2));
    helper.setBlock(FLOOR, Blocks.HOPPER);
    helper.runAfterDelay(
        40,
        () -> {
          GameTestHelpers.assertEquals(
              helper,
              "String in the hopper",
              2,
              GameTestHelpers.countItem(GameTestHelpers.containerAt(helper, FLOOR), Items.STRING));
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hopperInsertsAFilterAndLeavesIt(GameTestHelper helper) {
    FloatingScrapCollectorBlockEntity collector = placeCollector(helper);
    helper.setBlock(FLOOR, Blocks.HOPPER);
    helper.setBlock(CENTER.above(), Blocks.HOPPER);
    GameTestHelpers.containerAt(helper, CENTER.above())
        .setItem(0, new ItemStack(ModItems.BASIC_SCRAP_FILTER.get()));
    helper.runAfterDelay(
        40,
        () -> {
          GameTestHelpers.assertEquals(
              helper,
              "Item in the filter slot",
              ModItems.BASIC_SCRAP_FILTER.get(),
              collector.getItem(FloatingScrapCollectorSlots.NET_SLOT).getItem());
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickMovesFilterAndOutput(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    FloatingScrapCollectorBlockEntity collector = placeCollector(helper);
    AbstractContainerMenu menu = collector.createMenu(1, player.getInventory(), player);
    GameTestHelpers.shiftClickFromInventory(
        menu, player, new ItemStack(ModItems.BASIC_SCRAP_FILTER.get()));
    GameTestHelpers.assertEquals(
        helper,
        "Item in the filter slot",
        ModItems.BASIC_SCRAP_FILTER.get(),
        collector.getItem(FloatingScrapCollectorSlots.NET_SLOT).getItem());
    collector.setItem(
        FloatingScrapCollectorSlots.FIRST_OUTPUT_SLOT, new ItemStack(Items.STRING, 33));
    menu.clicked(FloatingScrapCollectorSlots.NET_SLOT, 0, ClickType.QUICK_MOVE, player);
    menu.clicked(FloatingScrapCollectorSlots.FIRST_OUTPUT_SLOT, 0, ClickType.QUICK_MOVE, player);
    GameTestHelpers.assertTrue(helper, "The collector is not empty", collector.isEmpty());
    GameTestHelpers.assertEquals(
        helper,
        "String in the inventory",
        33,
        GameTestHelpers.countItem(player.getInventory(), Items.STRING));
    GameTestHelpers.assertEquals(
        helper,
        "Filters in the inventory",
        1,
        GameTestHelpers.countItem(player.getInventory(), ModItems.BASIC_SCRAP_FILTER.get()));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void keepsItemsAndProgressAfterSavingAndLoading(GameTestHelper helper) {
    FloatingScrapCollectorBlockEntity collector = placeCollector(helper);
    GameTestHelpers.updateTag(collector, compoundTag -> compoundTag.putInt("Progress", 1500));
    collector.setItem(
        FloatingScrapCollectorSlots.FIRST_OUTPUT_SLOT, new ItemStack(Items.STRING, 33));
    FloatingScrapCollectorBlockEntity loadedCollector =
        GameTestHelpers.saveAndReload(helper, FloatingScrapCollectorBlockEntity.class);
    GameTestHelpers.assertEquals(
        helper,
        "String after loading",
        33,
        GameTestHelpers.countItem(loadedCollector, Items.STRING));
    GameTestHelpers.assertEquals(
        helper,
        "Progress after loading",
        1500,
        loadedCollector.saveWithoutMetadata().getInt("Progress"));
    helper.succeed();
  }

  private static void assertLastUseOfTheFilter(GameTestHelper helper, Item filterItem) {
    FloatingScrapCollectorBlockEntity collector = placeCollector(helper);
    GameTestHelpers.updateTag(collector, compoundTag -> compoundTag.putInt("MaxProgress", 20));
    ItemStack filter = new ItemStack(filterItem);
    filter.setDamageValue(filter.getMaxDamage() - 1);
    collector.setItem(FloatingScrapCollectorSlots.NET_SLOT, filter);
    helper.runAfterDelay(
        60,
        () -> {
          GameTestHelpers.assertTrue(
              helper,
              filterItem + " collected nothing",
              !collector.getItem(FloatingScrapCollectorSlots.FIRST_OUTPUT_SLOT).isEmpty());
          GameTestHelpers.assertTrue(
              helper,
              filterItem + " did not break",
              collector.getItem(FloatingScrapCollectorSlots.NET_SLOT).isEmpty());
          helper.succeed();
        });
  }

  private static void fillWithWater(GameTestHelper helper, BlockPos blockPos) {
    for (Direction direction : Direction.Plane.HORIZONTAL) {
      helper.setBlock(blockPos.relative(direction), Blocks.STONE);
    }
    helper.setBlock(blockPos, Blocks.WATER);
  }

  private static ServerPlayer playerAbove(GameTestHelper helper, BlockPos blockPos) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    Vec3 position = Vec3.atBottomCenterOf(helper.absolutePos(blockPos.above()));
    player.moveTo(position.x, position.y, position.z, 0.0F, LOOKING_DOWN);
    return player;
  }

  private static void rightClickDownwards(
      GameTestHelper helper, ServerPlayer player, ItemStack itemStack) {
    player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
    if (player.pick(REACH, 1.0F, false) instanceof BlockHitResult hitResult
        && hitResult.getType() == HitResult.Type.BLOCK
        && player
            .gameMode
            .useItemOn(
                player, helper.getLevel(), itemStack, InteractionHand.MAIN_HAND, hitResult)
            .consumesAction()) {
      return;
    }

    player.gameMode.useItem(player, helper.getLevel(), itemStack, InteractionHand.MAIN_HAND);
  }

  static void placeInWater(GameTestHelper helper) {
    helper.setBlock(FLOOR, Blocks.STONE);
    fillWithWater(helper, CENTER);
    rightClickDownwards(
        helper,
        playerAbove(helper, CENTER),
        new ItemStack(ModBlockItems.FLOATING_SCRAP_COLLECTOR.get()));
    helper.assertBlockPresent(
        FloatingScrapCollectorBlockRegistry.FLOATING_SCRAP_COLLECTOR_BLOCK, CENTER);
  }

  private static FloatingScrapCollectorBlockEntity placeCollector(GameTestHelper helper) {
    placeInWater(helper);
    return GameTestHelpers.blockEntity(helper, FloatingScrapCollectorBlockEntity.class);
  }
}
