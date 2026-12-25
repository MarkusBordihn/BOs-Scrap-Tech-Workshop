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

import de.markusbordihn.scraptechworkshop.block.entity.windturbine.ScrapWindTurbineBlockEntity;
import de.markusbordihn.scraptechworkshop.block.entity.windturbine.ScrapWindTurbineSlots;
import de.markusbordihn.scraptechworkshop.energy.EnergyPowerConsumer;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.registry.block.RechargeStationBlockRegistry;
import de.markusbordihn.scraptechworkshop.registry.block.RecyclerBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;

public final class WindTurbineTest {

  private static final int GENERATION_INTERVAL_TICKS = 20;
  private static final int TICKS_BEFORE_FIRST_GENERATION = GENERATION_INTERVAL_TICKS - 5;
  private static final int CAPACITY = 5000;
  private static final int CELL_ENERGY = 200;

  private WindTurbineTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 400)
  public static void generatesEnergyInOpenAir(GameTestHelper helper) {
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, 0);
    helper.succeedWhen(
        () ->
            GameTestHelpers.assertTrue(
                helper, "No energy was generated", turbine.getCurrentEnergy() > 0));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void powersANeighborRecycler(GameTestHelper helper) {
    assertPowersNeighbor(helper, RecyclerBlockRegistry.RECYCLER_BLOCK);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void powersANeighborRechargeStation(GameTestHelper helper) {
    assertPowersNeighbor(helper, RechargeStationBlockRegistry.RECHARGE_STATION_BLOCK);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void chargesACellWithoutGainOrLoss(GameTestHelper helper) {
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, 1000);
    turbine.setItem(
        ScrapWindTurbineSlots.CHARGING_BATTERY_SLOT,
        GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), CELL_ENERGY));
    helper.runAfterDelay(
        TICKS_BEFORE_FIRST_GENERATION,
        () -> {
          int cellEnergy = energyInSlot(turbine, ScrapWindTurbineSlots.CHARGING_BATTERY_SLOT);
          GameTestHelpers.assertTrue(helper, "The cell was not charged", cellEnergy > CELL_ENERGY);
          GameTestHelpers.assertEquals(
              helper,
              "Energy in turbine and cell",
              1000 + CELL_ENERGY,
              turbine.getCurrentEnergy() + cellEnergy);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void keepsEveryCellInsertedByAHopper(GameTestHelper helper) {
    BlockPos hopperPos = CENTER.west();
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, 0);
    turbine.setItem(
        ScrapWindTurbineSlots.ENERGY_TAB_BATTERY_SLOT,
        new ItemStack(ModItems.EMPTY_ENERGY_CELL.get(), 64));
    helper.setBlock(
        hopperPos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
    GameTestHelpers.containerAt(helper, hopperPos)
        .setItem(0, new ItemStack(ModItems.EMPTY_ENERGY_CELL.get(), 3));
    helper.runAfterDelay(50, () -> turbine.setCurrentEnergy(1000));
    helper.runAfterDelay(
        60,
        () -> {
          GameTestHelpers.assertEquals(
              helper,
              "Cells after inserting 67 empty cells",
              67,
              GameTestHelpers.countEnergyCells(turbine)
                  + GameTestHelpers.countEnergyCells(GameTestHelpers.containerAt(helper, hopperPos))
                  + GameTestHelpers.countDroppedEnergyCells(helper));
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void pipesInsertOneCellPerSlot(GameTestHelper helper) {
    GameTestHelpers.assertEquals(
        helper, "Stack limit for pipes", 1, placeTurbine(helper, 0).getMaxStackSize());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickPutsOneCellIntoEachSlot(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, 0);
    GameTestHelpers.shiftClickFromInventory(
        turbine.createMenu(1, player.getInventory(), player),
        player,
        new ItemStack(ModItems.EMPTY_ENERGY_CELL.get(), 16));
    for (int slot = 0; slot < ScrapWindTurbineSlots.TOTAL_SLOTS; slot++) {
      GameTestHelpers.assertEquals(
          helper, "Cells in slot " + slot, 1, turbine.getItem(slot).getCount());
    }
    GameTestHelpers.assertEquals(
        helper,
        "Cells left in the inventory",
        14,
        GameTestHelpers.countEnergyCells(player.getInventory()));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hopperInsertsAnEnergyCell(GameTestHelper helper) {
    assertHopperInserts(
        helper, GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), CELL_ENERGY));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hopperInsertsAnEmptyEnergyCellBlock(GameTestHelper helper) {
    assertHopperInserts(helper, new ItemStack(ModItems.EMPTY_ENERGY_CELL_BLOCK.get()));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hopperTakesTheChargedCellBlock(GameTestHelper helper) {
    placeTurbine(helper, 0)
        .setItem(
            ScrapWindTurbineSlots.CHARGING_BATTERY_SLOT,
            new ItemStack(ModItems.ENERGY_CELL_BLOCK.get()));
    helper.setBlock(FLOOR, Blocks.HOPPER);
    helper.succeedWhen(
        () ->
            GameTestHelpers.assertEquals(
                helper,
                "Cell blocks in the hopper",
                1,
                GameTestHelpers.countItem(
                    GameTestHelpers.containerAt(helper, FLOOR),
                    ModItems.ENERGY_CELL_BLOCK.get())));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void fullTurbineChargesAnEmptyCellInTheEnergyTab(GameTestHelper helper) {
    placeTurbine(helper, CAPACITY)
        .setItem(
            ScrapWindTurbineSlots.ENERGY_TAB_BATTERY_SLOT,
            new ItemStack(ModItems.EMPTY_ENERGY_CELL.get()));
    ScrapWindTurbineBlockEntity turbine =
        GameTestHelpers.saveAndReload(helper, ScrapWindTurbineBlockEntity.class);
    helper.runAfterDelay(
        TICKS_BEFORE_FIRST_GENERATION,
        () -> {
          int cellEnergy = energyInSlot(turbine, ScrapWindTurbineSlots.ENERGY_TAB_BATTERY_SLOT);
          GameTestHelpers.assertEquals(
              helper,
              "Energy in turbine and cell",
              CAPACITY,
              turbine.getCurrentEnergy() + cellEnergy);
          GameTestHelpers.assertTrue(helper, "The empty cell was not charged", cellEnergy > 0);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 400)
  public static void drainedBatteryBecomesAnEmptyCell(GameTestHelper helper) {
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, 0);
    turbine.setItem(
        ScrapWindTurbineSlots.ENERGY_TAB_BATTERY_SLOT,
        GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 50));
    helper.succeedWhen(
        () ->
            GameTestHelpers.assertEquals(
                helper,
                "Battery after draining it",
                ModItems.EMPTY_ENERGY_CELL.get(),
                turbine.getItem(ScrapWindTurbineSlots.ENERGY_TAB_BATTERY_SLOT).getItem()));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hopperLeavesTheUnchargedCell(GameTestHelper helper) {
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, CAPACITY);
    turbine.setItem(
        ScrapWindTurbineSlots.CHARGING_BATTERY_SLOT,
        new ItemStack(ModItems.EMPTY_ENERGY_CELL.get()));
    helper.setBlock(FLOOR, Blocks.HOPPER);
    helper.runAfterDelay(
        40,
        () -> {
          ItemStack takenCell = GameTestHelpers.containerAt(helper, FLOOR).getItem(0);
          GameTestHelpers.assertTrue(
              helper,
              "The hopper took a cell with " + GameTestHelpers.storedEnergy(takenCell) + " mAh",
              takenCell.isEmpty());
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickMovesACellBothWays(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, 0);
    AbstractContainerMenu menu = turbine.createMenu(1, player.getInventory(), player);
    GameTestHelpers.shiftClickFromInventory(
        menu, player, GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), CELL_ENERGY));
    GameTestHelpers.assertEquals(
        helper, "Cells in the turbine", 1, GameTestHelpers.countEnergyCells(turbine));
    for (int slot = 0; slot < ScrapWindTurbineSlots.TOTAL_SLOTS; slot++) {
      menu.clicked(slot, 0, ClickType.QUICK_MOVE, player);
    }
    GameTestHelpers.assertTrue(helper, "The turbine is not empty", turbine.isEmpty());
    GameTestHelpers.assertEquals(
        helper,
        "Cells in the inventory",
        1,
        GameTestHelpers.countEnergyCells(player.getInventory()));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void keepsItemsAndEnergyAfterSavingAndLoading(GameTestHelper helper) {
    placeTurbine(helper, 1234)
        .setItem(
            ScrapWindTurbineSlots.CHARGING_BATTERY_SLOT,
            GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), CELL_ENERGY));
    ScrapWindTurbineBlockEntity turbine =
        GameTestHelpers.saveAndReload(helper, ScrapWindTurbineBlockEntity.class);
    GameTestHelpers.assertEquals(helper, "Energy after loading", 1234, turbine.getCurrentEnergy());
    GameTestHelpers.assertEquals(
        helper,
        "Energy of the loaded cell",
        CELL_ENERGY,
        energyInSlot(turbine, ScrapWindTurbineSlots.CHARGING_BATTERY_SLOT));
    helper.succeed();
  }

  private static ScrapWindTurbineBlockEntity placeTurbine(GameTestHelper helper, int energy) {
    GameTestHelpers.placeOnFloor(
        helper,
        GameTestHelpers.createSurvivalPlayer(helper),
        ModBlockItems.SCRAP_WIND_TURBINE.get());
    ScrapWindTurbineBlockEntity turbine =
        GameTestHelpers.blockEntity(helper, ScrapWindTurbineBlockEntity.class);
    turbine.setCurrentEnergy(energy);
    return turbine;
  }

  private static int energyInSlot(ScrapWindTurbineBlockEntity turbine, int slot) {
    return GameTestHelpers.storedEnergy(turbine.getItem(slot));
  }

  private static void assertHopperInserts(GameTestHelper helper, ItemStack itemStack) {
    BlockPos hopperPos = CENTER.west();
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, 0);
    helper.setBlock(
        hopperPos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
    GameTestHelpers.containerAt(helper, hopperPos).setItem(0, itemStack.copy());
    helper.runAfterDelay(
        20,
        () -> {
          GameTestHelpers.assertEquals(
              helper,
              itemStack.getItem() + " in the turbine",
              1,
              GameTestHelpers.countItem(turbine, itemStack.getItem()));
          helper.succeed();
        });
  }

  private static void assertPowersNeighbor(GameTestHelper helper, Block consumerBlock) {
    BlockPos consumerPos = CENTER.east();
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, 1000);
    helper.setBlock(consumerPos, consumerBlock);
    helper.runAfterDelay(
        TICKS_BEFORE_FIRST_GENERATION,
        () -> {
          int consumerEnergy =
              ((EnergyPowerConsumer) GameTestHelpers.containerAt(helper, consumerPos))
                  .getCurrentEnergy();
          GameTestHelpers.assertTrue(helper, "The neighbor received no energy", consumerEnergy > 0);
          GameTestHelpers.assertEquals(
              helper,
              "Energy in turbine and neighbor",
              1000,
              turbine.getCurrentEnergy() + consumerEnergy);
          helper.succeed();
        });
  }
}
