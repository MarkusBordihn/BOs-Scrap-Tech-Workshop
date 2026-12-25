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

import de.markusbordihn.scraptechworkshop.block.collectorstation.CollectorStationBlock;
import de.markusbordihn.scraptechworkshop.block.entity.collectorstation.CollectorStationBlockEntity;
import de.markusbordihn.scraptechworkshop.config.CollectorStationConfig;
import de.markusbordihn.scraptechworkshop.data.collectorstation.CollectorStationStatus;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public final class CollectorStationTest {

  private static final int FULL_ENERGY = 5000;
  private static final int PENDING_GRAVEL = 10;

  private CollectorStationTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 400)
  public static void storesTheCollectedScrap(GameTestHelper helper) {
    placeReturningStation(helper);
    helper
        .startSequence()
        .thenWaitUntil(() -> assertStatus(helper, CollectorStationStatus.CHARGING))
        .thenExecute(() -> assertStorageFilled(helper))
        .thenSucceed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 400)
  public static void storesTheCollectedScrapAfterLoading(GameTestHelper helper) {
    placeReturningStation(helper);
    helper
        .startSequence()
        .thenWaitUntil(() -> assertStatus(helper, CollectorStationStatus.PROCESSING))
        .thenExecute(() -> GameTestHelpers.saveAndReload(helper, CollectorStationBlockEntity.class))
        .thenWaitUntil(() -> assertStatus(helper, CollectorStationStatus.CHARGING))
        .thenExecute(() -> assertStorageFilled(helper))
        .thenSucceed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 500)
  public static void keepsTheLootWhileTheStorageIsFull(GameTestHelper helper) {
    placeReturningStation(helper);
    fillStorage(helper);
    helper
        .startSequence()
        .thenWaitUntil(() -> assertStatus(helper, CollectorStationStatus.PROCESSING))
        .thenIdle(100)
        .thenExecute(() -> assertStatus(helper, CollectorStationStatus.NO_STORAGE))
        .thenExecute(() -> emptyStorage(helper))
        .thenWaitUntil(() -> assertStatus(helper, CollectorStationStatus.CHARGING))
        .thenExecute(() -> assertStorageFilled(helper))
        .thenSucceed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 400)
  public static void splitsTheLootOverPartlyFilledSlots(GameTestHelper helper) {
    placeProcessingStation(helper);
    fillStorage(helper);
    CollectorStationBlockEntity station =
        GameTestHelpers.blockEntity(helper, CollectorStationBlockEntity.class);
    station.setItem(
        CollectorStationBlockEntity.FIRST_STORAGE_SLOT, new ItemStack(Items.GRAVEL, 60));
    station.setItem(
        CollectorStationBlockEntity.LAST_STORAGE_SLOT, new ItemStack(Items.GRAVEL, 61));
    helper
        .startSequence()
        .thenIdle(60)
        .thenExecute(() -> assertStoredGravel(helper, 128))
        .thenExecute(() -> assertStatus(helper, CollectorStationStatus.NO_STORAGE))
        .thenExecute(
            () ->
                station.setItem(
                    CollectorStationBlockEntity.FIRST_STORAGE_SLOT + 1, ItemStack.EMPTY))
        .thenWaitUntil(() -> assertStatus(helper, CollectorStationStatus.CHARGING))
        .thenExecute(() -> assertStoredGravel(helper, 121 + PENDING_GRAVEL))
        .thenSucceed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 400)
  public static void nextRunKeepsTheLootOfAnInterruptedRun(GameTestHelper helper) {
    CollectorStationBlockEntity station = placeReturningStation(helper);
    GameTestHelpers.updateTag(station, CollectorStationTest::addPendingGravel);
    helper
        .startSequence()
        .thenWaitUntil(() -> assertStatus(helper, CollectorStationStatus.CHARGING))
        .thenExecute(() -> assertStoredGravel(helper, PENDING_GRAVEL))
        .thenExecute(
            () ->
                GameTestHelpers.assertTrue(
                    helper,
                    "The loot of the second run is missing",
                    storedStacks(helper) > 1))
        .thenSucceed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void breakingWhileProcessingDropsTheLoot(GameTestHelper helper) {
    assertBreakingDropsTheLoot(helper, CENTER);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void breakingTheUpperHalfWhileProcessingDropsTheLoot(GameTestHelper helper) {
    assertBreakingDropsTheLoot(helper, CENTER.above());
  }

  private static void assertBreakingDropsTheLoot(GameTestHelper helper, BlockPos brokenHalf) {
    placeProcessingStation(helper);
    GameTestHelpers.breakBlock(
        helper,
        GameTestHelpers.createSurvivalPlayer(helper),
        brokenHalf,
        new ItemStack(Items.IRON_PICKAXE));
    GameTestHelpers.assertEquals(
        helper,
        "Dropped gravel of the unfinished run",
        PENDING_GRAVEL,
        GameTestHelpers.countDropped(helper, Items.GRAVEL));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void fullStorageStopsTheNextRunUntilThereIsSpace(GameTestHelper helper) {
    placeStation(
        helper,
        CollectorStationStatus.CHARGING,
        CollectorStationConfig.chargingTime - CollectorStationConfig.checkInterval);
    fillStorage(helper);
    helper
        .startSequence()
        .thenWaitUntil(() -> assertStatus(helper, CollectorStationStatus.NO_STORAGE))
        .thenIdle(2 * CollectorStationConfig.checkInterval)
        .thenExecute(() -> assertStatus(helper, CollectorStationStatus.NO_STORAGE))
        .thenExecute(
            () ->
                GameTestHelpers.blockEntity(helper, CollectorStationBlockEntity.class)
                    .setItem(CollectorStationBlockEntity.LAST_STORAGE_SLOT, ItemStack.EMPTY))
        .thenWaitUntil(() -> assertStatus(helper, CollectorStationStatus.COLLECTING))
        .thenSucceed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void speedUpgradeShortensTheRun(GameTestHelper helper) {
    int checksWithoutUpgrade = 6;
    CollectorStationBlockEntity station =
        placeStation(
            helper,
            CollectorStationStatus.COLLECTING,
            CollectorStationConfig.collectingTime
                - checksWithoutUpgrade * CollectorStationConfig.checkInterval);
    station.setItem(
        CollectorStationBlockEntity.FIRST_UPGRADE_SLOT,
        new ItemStack(ModItems.SPEED_UPGRADE.get()));
    helper.runAfterDelay(
        (checksWithoutUpgrade - 2) * CollectorStationConfig.checkInterval,
        () -> {
          assertStatus(helper, CollectorStationStatus.RETURNING);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void finishedRunCostsTheEnergyOfOneCycle(GameTestHelper helper) {
    placeProcessingStation(helper);
    helper
        .startSequence()
        .thenWaitUntil(() -> assertStatus(helper, CollectorStationStatus.CHARGING))
        .thenExecute(
            () -> assertEnergy(helper, FULL_ENERGY - CollectorStationConfig.energyPerCycle))
        .thenSucceed();
  }

  @GameTest(
      template = GameTestFunctions.TEMPLATE,
      batch = "station_energy_per_cycle",
      timeoutTicks = 200)
  public static void configuredEnergyIsUsedForOneCycle(GameTestHelper helper) {
    placeProcessingStation(helper);
    int configuredEnergy = CollectorStationConfig.energyPerCycle;
    CollectorStationConfig.energyPerCycle = 1234;
    helper.runAfterDelay(
        100,
        () -> {
          CollectorStationConfig.energyPerCycle = configuredEnergy;
          assertStatus(helper, CollectorStationStatus.CHARGING);
          assertEnergy(helper, FULL_ENERGY - 1234);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void startingTheNextRunCostsNoEnergy(GameTestHelper helper) {
    placeStation(
        helper,
        CollectorStationStatus.CHARGING,
        CollectorStationConfig.chargingTime - 3 * CollectorStationConfig.checkInterval);
    helper
        .startSequence()
        .thenWaitUntil(() -> assertStatus(helper, CollectorStationStatus.COLLECTING))
        .thenExecute(() -> assertEnergy(helper, FULL_ENERGY))
        .thenSucceed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void runWithTheLastEnergyIsFinished(GameTestHelper helper) {
    placeProcessingStation(helper);
    GameTestHelpers.blockEntity(helper, CollectorStationBlockEntity.class)
        .setCurrentEnergy(CollectorStationConfig.energyPerCycle + 10);
    helper
        .startSequence()
        .thenWaitUntil(() -> assertStatus(helper, CollectorStationStatus.NO_POWER))
        .thenExecute(() -> assertStoredGravel(helper, PENDING_GRAVEL))
        .thenExecute(() -> assertEnergy(helper, 10))
        .thenSucceed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void insertedBatteryPowersANewStation(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    CollectorStationBlockEntity station = placeStation(helper);
    helper.runAfterDelay(
        10, () -> shiftClick(station, player, new ItemStack(ModItems.ENERGY_CELL.get())));
    helper.runAfterDelay(
        150,
        () -> {
          GameTestHelpers.assertTrue(
              helper,
              "The station has no energy 140 ticks after a full cell was inserted",
              station.getCurrentEnergy() > 0);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void drainedBatteryBecomesAnEmptyCell(GameTestHelper helper) {
    CollectorStationBlockEntity station = placeStation(helper);
    station.setItem(
        CollectorStationBlockEntity.BATTERY_SLOT,
        GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 50));
    helper.succeedWhen(
        () ->
            GameTestHelpers.assertEquals(
                helper,
                "Battery after draining it",
                ModItems.EMPTY_ENERGY_CELL.get(),
                station.getItem(CollectorStationBlockEntity.BATTERY_SLOT).getItem()));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void keepsItemsAndEnergyAfterSavingAndLoading(GameTestHelper helper) {
    CollectorStationBlockEntity station = placeStation(helper);
    station.setCurrentEnergy(1234);
    station.setItem(
        CollectorStationBlockEntity.BATTERY_SLOT,
        GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 3000));
    station.setItem(CollectorStationBlockEntity.LAST_STORAGE_SLOT, new ItemStack(Items.GRAVEL, 3));
    station.setItem(
        CollectorStationBlockEntity.LAST_UPGRADE_SLOT, new ItemStack(ModItems.SPEED_UPGRADE.get()));
    CollectorStationBlockEntity loadedStation =
        GameTestHelpers.saveAndReload(helper, CollectorStationBlockEntity.class);
    GameTestHelpers.assertEquals(
        helper, "Energy after loading", 1234, loadedStation.getCurrentEnergy());
    GameTestHelpers.assertEquals(
        helper,
        "Energy of the loaded battery",
        3000,
        GameTestHelpers.storedEnergy(
            loadedStation.getItem(CollectorStationBlockEntity.BATTERY_SLOT)));
    GameTestHelpers.assertEquals(
        helper, "Gravel after loading", 3, GameTestHelpers.countItem(loadedStation, Items.GRAVEL));
    GameTestHelpers.assertEquals(
        helper,
        "Item in the last upgrade slot",
        ModItems.SPEED_UPGRADE.get(),
        loadedStation.getItem(CollectorStationBlockEntity.LAST_UPGRADE_SLOT).getItem());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void hopperEmptiesTheStorage(GameTestHelper helper) {
    CollectorStationBlockEntity station = placeStation(helper);
    station.setItem(
        CollectorStationBlockEntity.FIRST_STORAGE_SLOT, new ItemStack(Items.GRAVEL, 3));
    helper.setBlock(FLOOR, Blocks.HOPPER);
    helper.succeedWhen(
        () ->
            GameTestHelpers.assertEquals(
                helper,
                "Gravel in the hopper",
                3,
                GameTestHelpers.countItem(
                    GameTestHelpers.containerAt(helper, FLOOR), Items.GRAVEL)));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickPutsACellIntoTheBatterySlot(GameTestHelper helper) {
    assertShiftClickMovesTo(
        helper, ModItems.ENERGY_CELL.get(), CollectorStationBlockEntity.BATTERY_SLOT);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickPutsACellBlockIntoTheBatterySlot(GameTestHelper helper) {
    assertShiftClickMovesTo(
        helper, ModItems.ENERGY_CELL_BLOCK.get(), CollectorStationBlockEntity.BATTERY_SLOT);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickPutsAnUpgradeIntoTheUpgradeSlot(GameTestHelper helper) {
    assertShiftClickMovesTo(
        helper, ModItems.SPEED_UPGRADE.get(), CollectorStationBlockEntity.FIRST_UPGRADE_SLOT);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void smithingTemplateIsNoUpgrade(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    CollectorStationBlockEntity station = placeStation(helper);
    shiftClick(station, player, new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
    GameTestHelpers.assertTrue(
        helper,
        "Shift click put a smithing template into the upgrade slot",
        station.getItem(CollectorStationBlockEntity.FIRST_UPGRADE_SLOT).isEmpty());
    GameTestHelpers.assertEquals(
        helper,
        "Smithing templates left in the inventory",
        1,
        GameTestHelpers.countItem(
            player.getInventory(), Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickPutsAnEmptyCellIntoTheBatterySlot(GameTestHelper helper) {
    assertShiftClickMovesTo(
        helper, ModItems.EMPTY_ENERGY_CELL.get(), CollectorStationBlockEntity.BATTERY_SLOT);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickPutsOneUpgradeIntoEachUpgradeSlot(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    CollectorStationBlockEntity station = placeStation(helper);
    shiftClick(station, player, new ItemStack(ModItems.SPEED_UPGRADE.get(), 6));
    for (int slot = CollectorStationBlockEntity.FIRST_UPGRADE_SLOT;
        slot <= CollectorStationBlockEntity.LAST_UPGRADE_SLOT;
        slot++) {
      GameTestHelpers.assertEquals(
          helper, "Upgrades in slot " + slot, 1, station.getItem(slot).getCount());
    }
    GameTestHelpers.assertEquals(
        helper,
        "Upgrades left in the inventory",
        2,
        GameTestHelpers.countItem(player.getInventory(), ModItems.SPEED_UPGRADE.get()));
    helper.succeed();
  }

  private static CollectorStationBlockEntity placeStation(GameTestHelper helper) {
    GameTestHelpers.placeOnFloor(
        helper,
        GameTestHelpers.createSurvivalPlayer(helper),
        ModBlockItems.BASIC_SCRAP_COLLECTOR_STATION.get());
    return GameTestHelpers.blockEntity(helper, CollectorStationBlockEntity.class);
  }

  private static CollectorStationBlockEntity placeReturningStation(GameTestHelper helper) {
    return placeStation(
        helper, CollectorStationStatus.RETURNING, CollectorStationConfig.returningTime - 40);
  }

  private static void placeProcessingStation(GameTestHelper helper) {
    GameTestHelpers.updateTag(
        placeStation(helper, CollectorStationStatus.PROCESSING, 0),
        CollectorStationTest::addPendingGravel);
  }

  private static CollectorStationBlockEntity placeStation(
      GameTestHelper helper, CollectorStationStatus status, int stateTimer) {
    CollectorStationBlockEntity station = placeStation(helper);
    helper.setBlock(
        CENTER, helper.getBlockState(CENTER).setValue(CollectorStationBlock.STATE, status));
    GameTestHelpers.updateTag(
        station,
        compoundTag -> {
          compoundTag.putInt("Energy", FULL_ENERGY);
          compoundTag.putInt("StateTimer", stateTimer);
          compoundTag.putString("Biome", "minecraft:plains");
        });
    return station;
  }

  private static void addPendingGravel(CompoundTag compoundTag) {
    ListTag pendingItems = new ListTag();
    pendingItems.add(new ItemStack(Items.GRAVEL, PENDING_GRAVEL).save(new CompoundTag()));
    compoundTag.put("PendingItems", pendingItems);
  }

  private static void fillStorage(GameTestHelper helper) {
    setStorage(helper, new ItemStack(Items.DIRT, 64));
  }

  private static void emptyStorage(GameTestHelper helper) {
    setStorage(helper, ItemStack.EMPTY);
  }

  private static void setStorage(GameTestHelper helper, ItemStack itemStack) {
    CollectorStationBlockEntity station =
        GameTestHelpers.blockEntity(helper, CollectorStationBlockEntity.class);
    for (int slot = CollectorStationBlockEntity.FIRST_STORAGE_SLOT;
        slot <= CollectorStationBlockEntity.LAST_STORAGE_SLOT;
        slot++) {
      station.setItem(slot, itemStack.copy());
    }
  }

  private static long storedStacks(GameTestHelper helper) {
    CollectorStationBlockEntity station =
        GameTestHelpers.blockEntity(helper, CollectorStationBlockEntity.class);
    return IntStream.rangeClosed(
            CollectorStationBlockEntity.FIRST_STORAGE_SLOT,
            CollectorStationBlockEntity.LAST_STORAGE_SLOT)
        .filter(slot -> !station.getItem(slot).isEmpty())
        .count();
  }

  private static void assertStoredGravel(GameTestHelper helper, int expectedCount) {
    GameTestHelpers.assertEquals(
        helper,
        "Stored gravel",
        expectedCount,
        GameTestHelpers.countItem(
            GameTestHelpers.blockEntity(helper, CollectorStationBlockEntity.class),
            Items.GRAVEL));
  }

  private static void shiftClick(
      CollectorStationBlockEntity station, ServerPlayer player, ItemStack itemStack) {
    GameTestHelpers.shiftClickFromInventory(
        station.createMenu(1, player.getInventory(), player), player, itemStack);
  }

  private static void assertShiftClickMovesTo(GameTestHelper helper, Item item, int expectedSlot) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    CollectorStationBlockEntity station = placeStation(helper);
    shiftClick(station, player, new ItemStack(item));
    GameTestHelpers.assertEquals(
        helper, "Item in slot " + expectedSlot, item, station.getItem(expectedSlot).getItem());
    GameTestHelpers.assertEquals(
        helper,
        "Items left in the inventory",
        0,
        GameTestHelpers.countItem(player.getInventory(), item));
    helper.succeed();
  }

  private static void assertEnergy(GameTestHelper helper, int expectedEnergy) {
    GameTestHelpers.assertEquals(
        helper,
        "Energy of the station",
        expectedEnergy,
        GameTestHelpers.blockEntity(helper, CollectorStationBlockEntity.class).getCurrentEnergy());
  }

  private static void assertStatus(GameTestHelper helper, CollectorStationStatus expectedStatus) {
    GameTestHelpers.assertEquals(
        helper,
        "Status",
        expectedStatus,
        helper.getBlockState(CENTER).getValue(CollectorStationBlock.STATE));
  }

  private static void assertStorageFilled(GameTestHelper helper) {
    GameTestHelpers.assertTrue(
        helper,
        "The storage is empty after a collection run",
        !GameTestHelpers.blockEntity(helper, CollectorStationBlockEntity.class).isEmpty());
  }
}
