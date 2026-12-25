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

import de.markusbordihn.scraptechworkshop.block.entity.collectorstation.CollectorStationBlockEntity;
import de.markusbordihn.scraptechworkshop.block.entity.recycler.RecyclerBlockEntity;
import de.markusbordihn.scraptechworkshop.block.entity.recycler.RecyclerSlots;
import de.markusbordihn.scraptechworkshop.block.entity.windturbine.ScrapWindTurbineBlockEntity;
import de.markusbordihn.scraptechworkshop.block.entity.windturbine.ScrapWindTurbineSlots;
import de.markusbordihn.scraptechworkshop.data.energy.EnergyFlowStatus;
import de.markusbordihn.scraptechworkshop.energy.EnergyPowerConsumer;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.registry.block.RechargeStationBlockRegistry;
import de.markusbordihn.scraptechworkshop.registry.block.RecyclerBlockRegistry;
import de.markusbordihn.scraptechworkshop.registry.block.ScrapWindTurbineBlockRegistry;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

public final class EnergyDistributionTest {

  private static final int TICKS_BEFORE_FIRST_GENERATION = 15;
  private static final int TICKS_WITH_SEVERAL_BATTERY_UPDATES = 60;
  private static final int TICKS_UNTIL_THE_ROOF_BLOCKS_THE_SKY = 10;
  private static final int LOW_TURBINE_ENERGY = 40;
  private static final int TURBINE_CAPACITY = 5000;
  private static final int RECYCLER_CAPACITY = 10000;
  private static final int CELL_ENERGY = 1000;

  private EnergyDistributionTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void lowTurbineSuppliesEveryNeighbor(GameTestHelper helper) {
    List<BlockPos> consumerPositions = List.of(CENTER.north(), CENTER.south(), CENTER.east());
    helper.setBlock(CENTER.north(), RecyclerBlockRegistry.RECYCLER_BLOCK);
    helper.setBlock(CENTER.south(), RecyclerBlockRegistry.RECYCLER_BLOCK);
    helper.setBlock(CENTER.east(), RechargeStationBlockRegistry.RECHARGE_STATION_BLOCK);
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, LOW_TURBINE_ENERGY);
    helper.runAfterDelay(
        TICKS_BEFORE_FIRST_GENERATION,
        () -> {
          int energySum = turbine.getCurrentEnergy();
          for (BlockPos consumerPos : consumerPositions) {
            int consumerEnergy = consumerAt(helper, consumerPos).getCurrentEnergy();
            GameTestHelpers.assertTrue(
                helper, "The machine at " + consumerPos + " got no energy", consumerEnergy > 0);
            energySum += consumerEnergy;
          }
          GameTestHelpers.assertEquals(
              helper, "Energy in turbine and machines", LOW_TURBINE_ENERGY, energySum);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void singleUnitsReachEveryMachineInTurn(GameTestHelper helper) {
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, 0);
    for (Direction direction : Direction.Plane.HORIZONTAL) {
      helper.setBlock(CENTER.relative(direction), RecyclerBlockRegistry.RECYCLER_BLOCK);
    }
    for (int i = 0; i < 4; i++) {
      turbine.setCurrentEnergy(1);
      turbine.distributeEnergy(
          helper.getLevel(),
          helper.absolutePos(CENTER),
          ScrapWindTurbineSlots.CHARGING_BATTERY_SLOT,
          1);
    }
    for (Direction direction : Direction.Plane.HORIZONTAL) {
      GameTestHelpers.assertEquals(
          helper,
          "Energy of the machine in the " + direction,
          1,
          consumerAt(helper, CENTER.relative(direction)).getCurrentEnergy());
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void lowTurbineSuppliesMachinesAndItsChargingSlot(GameTestHelper helper) {
    helper.setBlock(CENTER.north(), RecyclerBlockRegistry.RECYCLER_BLOCK);
    helper.setBlock(CENTER.south(), RecyclerBlockRegistry.RECYCLER_BLOCK);
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, LOW_TURBINE_ENERGY);
    turbine.setItem(
        ScrapWindTurbineSlots.CHARGING_BATTERY_SLOT,
        GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), CELL_ENERGY));
    helper.runAfterDelay(
        TICKS_BEFORE_FIRST_GENERATION,
        () -> {
          int northEnergy = consumerAt(helper, CENTER.north()).getCurrentEnergy();
          int southEnergy = consumerAt(helper, CENTER.south()).getCurrentEnergy();
          int cellEnergy =
              GameTestHelpers.storedEnergy(
                  turbine.getItem(ScrapWindTurbineSlots.CHARGING_BATTERY_SLOT));
          GameTestHelpers.assertTrue(helper, "The north recycler got no energy", northEnergy > 0);
          GameTestHelpers.assertTrue(helper, "The south recycler got no energy", southEnergy > 0);
          GameTestHelpers.assertTrue(helper, "The cell got no energy", cellEnergy > CELL_ENERGY);
          GameTestHelpers.assertEquals(
              helper,
              "Energy in turbine, machines and cell",
              LOW_TURBINE_ENERGY + CELL_ENERGY,
              turbine.getCurrentEnergy() + northEnergy + southEnergy + cellEnergy);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void twoTurbinesSupplyOneRecycler(GameTestHelper helper) {
    RecyclerBlockEntity recycler = RecyclerTest.placeRecycler(helper, 0);
    ScrapWindTurbineBlockEntity westTurbine = setTurbine(helper, CENTER.west());
    ScrapWindTurbineBlockEntity eastTurbine = setTurbine(helper, CENTER.east());
    helper.runAfterDelay(
        TICKS_BEFORE_FIRST_GENERATION,
        () -> {
          GameTestHelpers.assertTrue(
              helper, "The west turbine gave nothing", westTurbine.getCurrentEnergy() < CELL_ENERGY);
          GameTestHelpers.assertTrue(
              helper, "The east turbine gave nothing", eastTurbine.getCurrentEnergy() < CELL_ENERGY);
          GameTestHelpers.assertEquals(
              helper,
              "Energy in turbines and recycler",
              2 * CELL_ENERGY,
              westTurbine.getCurrentEnergy()
                  + eastTurbine.getCurrentEnergy()
                  + recycler.getCurrentEnergy());
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void turbineSuppliesACollectorStation(GameTestHelper helper) {
    GameTestHelpers.placeOnFloor(
        helper,
        GameTestHelpers.createSurvivalPlayer(helper),
        ModBlockItems.BASIC_SCRAP_COLLECTOR_STATION.get());
    CollectorStationBlockEntity station =
        GameTestHelpers.blockEntity(helper, CollectorStationBlockEntity.class);
    ScrapWindTurbineBlockEntity turbine = setTurbine(helper, CENTER.east());
    turbine.setCurrentEnergy(LOW_TURBINE_ENERGY);
    helper.runAfterDelay(
        TICKS_BEFORE_FIRST_GENERATION,
        () -> {
          GameTestHelpers.assertTrue(
              helper, "The station got no energy", station.getCurrentEnergy() > 0);
          GameTestHelpers.assertEquals(
              helper,
              "Energy in turbine and station",
              LOW_TURBINE_ENERGY,
              turbine.getCurrentEnergy() + station.getCurrentEnergy());
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void turbineBatteryWorksWithoutWind(GameTestHelper helper) {
    helper.setBlock(CENTER.east(), RecyclerBlockRegistry.RECYCLER_BLOCK);
    withTurbineAndBatteryUnderARoof(
        helper,
        0,
        turbine ->
            helper.succeedWhen(
                () -> {
                  int recyclerEnergy = consumerAt(helper, CENTER.east()).getCurrentEnergy();
                  GameTestHelpers.assertTrue(
                      helper, "The recycler got no energy", recyclerEnergy > 0);
                  GameTestHelpers.assertEquals(
                      helper, "Wind speed under a roof", 0, turbine.getWindSpeed());
                  GameTestHelpers.assertEquals(
                      helper,
                      "Energy in turbine, battery and recycler",
                      CELL_ENERGY,
                      turbine.getCurrentEnergy()
                          + turbineBatteryEnergy(turbine)
                          + recyclerEnergy);
                }));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void fullTurbineGeneratesNothing(GameTestHelper helper) {
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, TURBINE_CAPACITY);
    GameTestHelpers.assertTrue(
        helper, "The full turbine generated energy", !turbine.generateEnergy(100));
    GameTestHelpers.assertEquals(
        helper, "Energy of the full turbine", TURBINE_CAPACITY, turbine.getCurrentEnergy());
    turbine.setCurrentEnergy(TURBINE_CAPACITY - 1);
    turbine.generateEnergy(100);
    GameTestHelpers.assertEquals(
        helper, "Energy of the nearly full turbine", TURBINE_CAPACITY, turbine.getCurrentEnergy());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void fullTurbineChargesAPartlyFullBattery(GameTestHelper helper) {
    withTurbineAndBatteryUnderARoof(
        helper,
        TURBINE_CAPACITY,
        turbine ->
            helper.runAfterDelay(
                TICKS_WITH_SEVERAL_BATTERY_UPDATES,
                () -> {
                  GameTestHelpers.assertTrue(
                      helper,
                      "The battery was not charged",
                      turbineBatteryEnergy(turbine) > CELL_ENERGY);
                  GameTestHelpers.assertEquals(
                      helper,
                      "Energy in turbine and battery",
                      TURBINE_CAPACITY + CELL_ENERGY,
                      turbine.getCurrentEnergy() + turbineBatteryEnergy(turbine));
                  helper.succeed();
                }));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void simulatedEnergyEqualsAcceptedEnergy(GameTestHelper helper) {
    RecyclerBlockEntity recycler = RecyclerTest.placeRecycler(helper, 0);
    List<ItemStack> batteries =
        List.of(
            ItemStack.EMPTY,
            new ItemStack(ModItems.EMPTY_ENERGY_CELL.get()),
            new ItemStack(ModItems.EMPTY_ENERGY_CELL_BLOCK.get()),
            GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), CELL_ENERGY),
            GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 4990),
            new ItemStack(ModItems.ENERGY_CELL.get()));
    for (ItemStack battery : batteries) {
      for (int energy : new int[] {0, RECYCLER_CAPACITY - 10, RECYCLER_CAPACITY}) {
        for (int amount : new int[] {0, 1, 100, 1000}) {
          recycler.setItem(RecyclerSlots.BATTERY_SLOT, battery.copy());
          recycler.setCurrentEnergy(energy);
          String situation = amount + " mAh for " + energy + " mAh and " + battery;
          int energyBefore = storedEnergy(recycler);
          int simulatedEnergy = recycler.receiveEnergy(amount, true);
          GameTestHelpers.assertEquals(
              helper, "Energy after asking, " + situation, energyBefore, storedEnergy(recycler));
          int acceptedEnergy = recycler.receiveEnergy(amount, false);
          GameTestHelpers.assertEquals(
              helper, "Accepted energy, " + situation, simulatedEnergy, acceptedEnergy);
          GameTestHelpers.assertEquals(
              helper,
              "Energy after accepting, " + situation,
              energyBefore + acceptedEnergy,
              storedEnergy(recycler));
        }
      }
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 400)
  public static void statusIsIdleOnceNoEnergyFlows(GameTestHelper helper) {
    int machineEnergy = 9100;
    int batteryEnergy = 5000;
    RecyclerBlockEntity recycler = RecyclerTest.placeRecycler(helper, machineEnergy);
    recycler.setItem(
        RecyclerSlots.BATTERY_SLOT,
        GameTestHelpers.energyCell(ModItems.ENERGY_CELL_BLOCK.get(), batteryEnergy));
    helper.runAfterDelay(
        300,
        () -> {
          int machineEnergyBefore = recycler.getCurrentEnergy();
          helper.runAfterDelay(
              50,
              () -> {
                GameTestHelpers.assertEquals(
                    helper, "Energy flow", machineEnergyBefore, recycler.getCurrentEnergy());
                GameTestHelpers.assertEquals(
                    helper,
                    "Energy in recycler and battery",
                    machineEnergy + batteryEnergy,
                    storedEnergy(recycler));
                GameTestHelpers.assertEquals(
                    helper, "Status", EnergyFlowStatus.IDLE, recycler.getEnergyFlowStatus());
                helper.succeed();
              });
        });
  }

  private static void withTurbineAndBatteryUnderARoof(
      GameTestHelper helper, int energy, Consumer<ScrapWindTurbineBlockEntity> check) {
    helper.setBlock(CENTER.above(2), Blocks.STONE);
    helper.runAfterDelay(
        TICKS_UNTIL_THE_ROOF_BLOCKS_THE_SKY,
        () -> {
          ScrapWindTurbineBlockEntity turbine = placeTurbine(helper, energy);
          turbine.setItem(
              ScrapWindTurbineSlots.ENERGY_TAB_BATTERY_SLOT,
              GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), CELL_ENERGY));
          check.accept(turbine);
        });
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

  private static ScrapWindTurbineBlockEntity setTurbine(GameTestHelper helper, BlockPos blockPos) {
    helper.setBlock(blockPos, ScrapWindTurbineBlockRegistry.SCRAP_WIND_TURBINE_BLOCK);
    ScrapWindTurbineBlockEntity turbine =
        (ScrapWindTurbineBlockEntity) GameTestHelpers.containerAt(helper, blockPos);
    turbine.setCurrentEnergy(CELL_ENERGY);
    return turbine;
  }

  private static EnergyPowerConsumer consumerAt(GameTestHelper helper, BlockPos blockPos) {
    return (EnergyPowerConsumer) GameTestHelpers.containerAt(helper, blockPos);
  }

  private static int turbineBatteryEnergy(ScrapWindTurbineBlockEntity turbine) {
    return GameTestHelpers.storedEnergy(
        turbine.getItem(ScrapWindTurbineSlots.ENERGY_TAB_BATTERY_SLOT));
  }

  private static int storedEnergy(RecyclerBlockEntity recycler) {
    return recycler.getCurrentEnergy()
        + GameTestHelpers.storedEnergy(recycler.getItem(RecyclerSlots.BATTERY_SLOT));
  }
}
