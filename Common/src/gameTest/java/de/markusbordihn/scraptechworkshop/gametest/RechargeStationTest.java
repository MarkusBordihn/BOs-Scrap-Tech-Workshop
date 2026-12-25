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

import de.markusbordihn.scraptechworkshop.block.entity.rechargestation.RechargeStationBlockEntity;
import de.markusbordihn.scraptechworkshop.block.entity.rechargestation.RechargeStationSlots;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class RechargeStationTest {

  private static final int START_ENERGY = 2000;
  private static final int DEPLETED_CELL_ENERGY = 1000;

  private RechargeStationTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void chargesACellWithoutGainOrLoss(GameTestHelper helper) {
    RechargeStationBlockEntity station = placeStation(helper, START_ENERGY);
    station.setItem(RechargeStationSlots.INPUT_SLOT, depletedCell());
    helper.runAfterDelay(
        100,
        () -> {
          int cellEnergy = energyInSlot(station, RechargeStationSlots.INPUT_SLOT);
          GameTestHelpers.assertTrue(
              helper, "The cell was not charged", cellEnergy > DEPLETED_CELL_ENERGY);
          GameTestHelpers.assertEquals(
              helper,
              "Energy in station and cell",
              START_ENERGY + DEPLETED_CELL_ENERGY,
              station.getCurrentEnergy() + cellEnergy);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void chargesAnEmptyCell(GameTestHelper helper) {
    RechargeStationBlockEntity station = placeStation(helper, START_ENERGY);
    station.setItem(
        RechargeStationSlots.INPUT_SLOT, new ItemStack(ModItems.EMPTY_ENERGY_CELL.get()));
    helper.runAfterDelay(
        100,
        () -> {
          GameTestHelpers.assertEquals(
              helper,
              "Item in the station",
              ModItems.ENERGY_CELL.get(),
              station.getItem(RechargeStationSlots.INPUT_SLOT).getItem());
          GameTestHelpers.assertEquals(
              helper,
              "Energy in station and cell",
              START_ENERGY,
              station.getCurrentEnergy() + energyInSlot(station, RechargeStationSlots.INPUT_SLOT));
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void finishesACellWithoutLoss(GameTestHelper helper) {
    int missingEnergy = 7;
    RechargeStationBlockEntity station = placeStation(helper, START_ENERGY);
    station.setItem(
        RechargeStationSlots.INPUT_SLOT,
        GameTestHelpers.energyCell(ModItems.ENERGY_CELL_BLOCK.get(), 10000 - missingEnergy));
    helper.runAfterDelay(
        60,
        () -> {
          GameTestHelpers.assertEquals(
              helper,
              "Energy of the charged cell block",
              10000,
              energyInSlot(station, RechargeStationSlots.INPUT_SLOT));
          GameTestHelpers.assertEquals(
              helper,
              "Energy left in the station",
              START_ENERGY - missingEnergy,
              station.getCurrentEnergy());
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void keepsEveryCellOfAStack(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    RechargeStationBlockEntity station = placeStation(helper, START_ENERGY);
    GameTestHelpers.shiftClickFromInventory(
        openMenu(station, player), player, new ItemStack(ModItems.EMPTY_ENERGY_CELL.get(), 16));
    helper.runAfterDelay(
        20,
        () -> {
          GameTestHelpers.assertEquals(
              helper,
              "Cells after shift-clicking 16 empty cells",
              16,
              GameTestHelpers.countEnergyCells(station)
                  + GameTestHelpers.countEnergyCells(player.getInventory())
                  + GameTestHelpers.countDroppedEnergyCells(helper));
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void pipesInsertOneCellPerSlot(GameTestHelper helper) {
    GameTestHelpers.assertEquals(
        helper, "Stack limit for pipes", 1, placeStation(helper, 0).getMaxStackSize());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void keepsAStackThatIsAlreadyInTheInput(GameTestHelper helper) {
    RechargeStationBlockEntity station = placeStation(helper, START_ENERGY);
    station.setItem(
        RechargeStationSlots.INPUT_SLOT, new ItemStack(ModItems.EMPTY_ENERGY_CELL.get(), 16));
    helper.runAfterDelay(
        40,
        () -> {
          GameTestHelpers.assertEquals(
              helper, "Cells in the station", 16, GameTestHelpers.countEnergyCells(station));
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickPutsOneCellIntoEachSlot(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    RechargeStationBlockEntity station = placeStation(helper, 0);
    GameTestHelpers.shiftClickFromInventory(
        openMenu(station, player), player, new ItemStack(ModItems.EMPTY_ENERGY_CELL.get(), 16));
    for (int slot = 0; slot < RechargeStationSlots.TOTAL_SLOTS; slot++) {
      GameTestHelpers.assertEquals(
          helper, "Cells in slot " + slot, 1, station.getItem(slot).getCount());
    }
    GameTestHelpers.assertEquals(
        helper,
        "Cells left in the inventory",
        14,
        GameTestHelpers.countEnergyCells(player.getInventory()));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickMovesACellBothWays(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    RechargeStationBlockEntity station = placeStation(helper, 0);
    AbstractContainerMenu menu = openMenu(station, player);
    GameTestHelpers.shiftClickFromInventory(menu, player, depletedCell());
    GameTestHelpers.assertEquals(
        helper,
        "Energy of the inserted cell",
        DEPLETED_CELL_ENERGY,
        energyInSlot(station, RechargeStationSlots.INPUT_SLOT));
    menu.clicked(RechargeStationSlots.INPUT_SLOT, 0, ClickType.QUICK_MOVE, player);
    GameTestHelpers.assertTrue(helper, "The station is not empty", station.isEmpty());
    GameTestHelpers.assertEquals(
        helper,
        "Cells in the inventory",
        1,
        GameTestHelpers.countEnergyCells(player.getInventory()));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void insertedBatteryPowersANewStation(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, ModBlockItems.RECHARGE_STATION.get());
    RechargeStationBlockEntity station =
        GameTestHelpers.blockEntity(helper, RechargeStationBlockEntity.class);
    helper.runAfterDelay(
        10,
        () -> {
          AbstractContainerMenu menu = openMenu(station, player);
          menu.setCarried(new ItemStack(ModItems.ENERGY_CELL.get()));
          menu.clicked(RechargeStationSlots.BATTERY_SLOT, 0, ClickType.PICKUP, player);
        });
    helper.runAfterDelay(
        150,
        () -> {
          GameTestHelpers.assertEquals(
              helper,
              "Item in the battery slot",
              ModItems.ENERGY_CELL.get(),
              station.getItem(RechargeStationSlots.BATTERY_SLOT).getItem());
          GameTestHelpers.assertTrue(
              helper,
              "The station has no energy 140 ticks after a full cell was inserted",
              station.getCurrentEnergy() > 0);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void drainedBatteryBecomesAnEmptyCell(GameTestHelper helper) {
    RechargeStationBlockEntity station = placeStation(helper, 0);
    station.setItem(
        RechargeStationSlots.BATTERY_SLOT,
        GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 50));
    helper.succeedWhen(
        () ->
            GameTestHelpers.assertEquals(
                helper,
                "Battery after draining it",
                ModItems.EMPTY_ENERGY_CELL.get(),
                station.getItem(RechargeStationSlots.BATTERY_SLOT).getItem()));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hopperInsertsAnEnergyCell(GameTestHelper helper) {
    assertHopperInserts(helper, depletedCell());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hopperInsertsAnEmptyEnergyCell(GameTestHelper helper) {
    assertHopperInserts(helper, new ItemStack(ModItems.EMPTY_ENERGY_CELL.get()));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hopperInsertsAnEnergyCellBlock(GameTestHelper helper) {
    assertHopperInserts(
        helper, GameTestHelpers.energyCell(ModItems.ENERGY_CELL_BLOCK.get(), 1000));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hopperTakesTheChargedCell(GameTestHelper helper) {
    RechargeStationBlockEntity station = placeStation(helper, START_ENERGY);
    station.setItem(RechargeStationSlots.INPUT_SLOT, new ItemStack(ModItems.ENERGY_CELL.get()));
    helper.setBlock(FLOOR, Blocks.HOPPER);
    helper.succeedWhen(
        () ->
            GameTestHelpers.assertEquals(
                helper,
                "Cells in the hopper",
                1,
                GameTestHelpers.countEnergyCells(GameTestHelpers.containerAt(helper, FLOOR))));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hopperLeavesTheUnchargedCell(GameTestHelper helper) {
    RechargeStationBlockEntity station = placeStation(helper, START_ENERGY);
    station.setItem(RechargeStationSlots.INPUT_SLOT, depletedCell());
    helper.setBlock(FLOOR, Blocks.HOPPER);
    helper.runAfterDelay(
        40,
        () -> {
          GameTestHelpers.assertEquals(
              helper,
              "Cells taken before they were charged",
              0,
              GameTestHelpers.countEnergyCells(GameTestHelpers.containerAt(helper, FLOOR)));
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void keepsItemsAndEnergyAfterSavingAndLoading(GameTestHelper helper) {
    RechargeStationBlockEntity station = placeStation(helper, START_ENERGY);
    station.setItem(RechargeStationSlots.INPUT_SLOT, depletedCell());
    station.setItem(
        RechargeStationSlots.BATTERY_SLOT,
        GameTestHelpers.energyCell(ModItems.ENERGY_CELL_BLOCK.get(), 3000));
    RechargeStationBlockEntity loadedStation =
        GameTestHelpers.saveAndReload(helper, RechargeStationBlockEntity.class);
    GameTestHelpers.assertEquals(
        helper, "Energy after loading", START_ENERGY, loadedStation.getCurrentEnergy());
    GameTestHelpers.assertEquals(
        helper,
        "Energy of the loaded cell",
        DEPLETED_CELL_ENERGY,
        energyInSlot(loadedStation, RechargeStationSlots.INPUT_SLOT));
    GameTestHelpers.assertEquals(
        helper,
        "Energy of the loaded battery",
        3000,
        energyInSlot(loadedStation, RechargeStationSlots.BATTERY_SLOT));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void clientUpdateRemovesTakenItems(GameTestHelper helper) {
    RechargeStationBlockEntity station = placeStation(helper, 0);
    station.setItem(RechargeStationSlots.INPUT_SLOT, depletedCell());
    RechargeStationBlockEntity clientStation =
        (RechargeStationBlockEntity)
            BlockEntity.loadStatic(
                station.getBlockPos(), station.getBlockState(), station.saveWithFullMetadata());
    station.removeItem(RechargeStationSlots.INPUT_SLOT, 1);
    clientStation.load(station.getUpdateTag());
    GameTestHelpers.assertTrue(
        helper,
        "The client still has " + clientStation.getInputItem() + " after it was taken",
        clientStation.getInputItem().isEmpty());
    helper.succeed();
  }

  private static RechargeStationBlockEntity placeStation(GameTestHelper helper, int energy) {
    GameTestHelpers.placeOnFloor(
        helper, GameTestHelpers.createSurvivalPlayer(helper), ModBlockItems.RECHARGE_STATION.get());
    RechargeStationBlockEntity station =
        GameTestHelpers.blockEntity(helper, RechargeStationBlockEntity.class);
    station.setCurrentEnergy(energy);
    return station;
  }

  private static AbstractContainerMenu openMenu(
      RechargeStationBlockEntity station, ServerPlayer player) {
    return station.createMenu(1, player.getInventory(), player);
  }

  private static ItemStack depletedCell() {
    return GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), DEPLETED_CELL_ENERGY);
  }

  private static int energyInSlot(RechargeStationBlockEntity station, int slot) {
    return GameTestHelpers.storedEnergy(station.getItem(slot));
  }

  private static void assertHopperInserts(GameTestHelper helper, ItemStack itemStack) {
    RechargeStationBlockEntity station = placeStation(helper, 0);
    helper.setBlock(CENTER.above(), Blocks.HOPPER);
    GameTestHelpers.containerAt(helper, CENTER.above()).setItem(0, itemStack.copy());
    helper.runAfterDelay(
        40,
        () -> {
          GameTestHelpers.assertEquals(
              helper,
              "Item in the station",
              itemStack.getItem(),
              station.getItem(RechargeStationSlots.INPUT_SLOT).getItem());
          helper.succeed();
        });
  }
}
