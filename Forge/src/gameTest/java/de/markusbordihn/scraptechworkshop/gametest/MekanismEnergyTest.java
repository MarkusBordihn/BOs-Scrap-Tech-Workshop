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

import de.markusbordihn.scraptechworkshop.block.entity.windturbine.ScrapWindTurbineBlockEntity;
import de.markusbordihn.scraptechworkshop.energy.EnergyPowerConsumer;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.registry.block.RechargeStationBlockRegistry;
import de.markusbordihn.scraptechworkshop.registry.block.RecyclerBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.registries.ForgeRegistries;

public final class MekanismEnergyTest {

  static final String MEKANISM_ID = "mekanism";

  private static final String ENERGY_CUBE = "basic_energy_cube";
  private static final String UNIVERSAL_CABLE = "basic_universal_cable";
  private static final BlockPos NEIGHBOR = CENTER.east();
  private static final int TICKS_BEFORE_FIRST_GENERATION = 15;
  private static final int TRANSFER_TICKS = 40;
  private static final int TURBINE_ENERGY = 1000;
  private static final int CUBE_FORGE_ENERGY = 16000;
  private static final int REQUESTED_FORGE_ENERGY = 160;
  private static final int ROUNDING_LOSS = 5;

  private MekanismEnergyTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void turbineChargesAnEnergyCube(GameTestHelper helper) {
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper);
    helper.setBlock(NEIGHBOR, energyCube(Direction.UP));
    helper.runAfterDelay(
        TICKS_BEFORE_FIRST_GENERATION,
        () -> {
          int cubeEnergy = energyStorage(helper, NEIGHBOR, Direction.WEST).getEnergyStored();
          GameTestHelpers.assertTrue(helper, "The energy cube was not charged", cubeEnergy > 0);
          GameTestHelpers.assertEquals(
              helper,
              "Forge Energy in the cube",
              toForgeEnergy(TURBINE_ENERGY - turbine.getCurrentEnergy()),
              cubeEnergy);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void energyCubePowersARechargeStation(GameTestHelper helper) {
    assertEnergyCubePowers(helper, RechargeStationBlockRegistry.RECHARGE_STATION_BLOCK);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void energyCubePowersARecycler(GameTestHelper helper) {
    assertEnergyCubePowers(helper, RecyclerBlockRegistry.RECYCLER_BLOCK);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void turbinePowersARechargeStationThroughACable(GameTestHelper helper) {
    BlockPos stationPos = NEIGHBOR.south();
    helper.setBlock(stationPos, RechargeStationBlockRegistry.RECHARGE_STATION_BLOCK);
    helper.setBlock(NEIGHBOR, mekanismBlock(UNIVERSAL_CABLE));
    placeTurbine(helper);
    helper.succeedWhen(
        () ->
            GameTestHelpers.assertTrue(
                helper,
                "No energy reached the recharge station",
                energyConsumer(helper, stationPos).getCurrentEnergy() > 0));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void askingChangesNothing(GameTestHelper helper) {
    ScrapWindTurbineBlockEntity turbine = placeTurbine(helper);
    IEnergyStorage turbineStorage = energyStorage(helper, CENTER, Direction.EAST);
    for (int request = 0; request < 2; request++) {
      GameTestHelpers.assertEquals(
          helper,
          "Forge Energy offered by the turbine",
          REQUESTED_FORGE_ENERGY,
          turbineStorage.extractEnergy(REQUESTED_FORGE_ENERGY, true));
    }
    GameTestHelpers.assertEquals(
        helper, "Energy in the turbine", TURBINE_ENERGY, turbine.getCurrentEnergy());
    helper.succeed();
  }

  private static void assertEnergyCubePowers(GameTestHelper helper, Block machine) {
    helper.setBlock(NEIGHBOR, machine);
    helper.setBlock(CENTER, energyCube(Direction.EAST));
    IEnergyStorage cubeStorage = energyStorage(helper, CENTER, Direction.WEST);
    int filledEnergy = 0;
    while (filledEnergy < CUBE_FORGE_ENERGY) {
      int acceptedEnergy = cubeStorage.receiveEnergy(CUBE_FORGE_ENERGY - filledEnergy, false);
      GameTestHelpers.assertTrue(helper, "The energy cube takes no energy", acceptedEnergy > 0);
      filledEnergy += acceptedEnergy;
    }
    int startEnergy = filledEnergy;
    helper.runAfterDelay(
        TRANSFER_TICKS,
        () -> {
          int machineEnergy = energyConsumer(helper, NEIGHBOR).getCurrentEnergy();
          GameTestHelpers.assertTrue(
              helper, "The energy cube did not power " + machine, machineEnergy > 0);
          int totalEnergy = cubeStorage.getEnergyStored() + toForgeEnergy(machineEnergy);
          GameTestHelpers.assertTrue(
              helper,
              "Forge Energy in cube and machine: started with "
                  + startEnergy
                  + " and ended with "
                  + totalEnergy,
              totalEnergy <= startEnergy && totalEnergy >= startEnergy - ROUNDING_LOSS);
          helper.succeed();
        });
  }

  private static ScrapWindTurbineBlockEntity placeTurbine(GameTestHelper helper) {
    GameTestHelpers.placeOnFloor(
        helper,
        GameTestHelpers.createSurvivalPlayer(helper),
        ModBlockItems.SCRAP_WIND_TURBINE.get());
    ScrapWindTurbineBlockEntity turbine =
        GameTestHelpers.blockEntity(helper, ScrapWindTurbineBlockEntity.class);
    turbine.setCurrentEnergy(TURBINE_ENERGY);
    return turbine;
  }

  private static BlockState energyCube(Direction front) {
    return mekanismBlock(ENERGY_CUBE)
        .defaultBlockState()
        .setValue(BlockStateProperties.FACING, front);
  }

  private static Block mekanismBlock(String name) {
    return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(MEKANISM_ID, name));
  }

  private static EnergyPowerConsumer energyConsumer(GameTestHelper helper, BlockPos blockPos) {
    return (EnergyPowerConsumer)
        helper.getLevel().getBlockEntity(helper.absolutePos(blockPos));
  }

  private static IEnergyStorage energyStorage(
      GameTestHelper helper, BlockPos blockPos, Direction side) {
    return helper
        .getLevel()
        .getBlockEntity(helper.absolutePos(blockPos))
        .getCapability(ForgeCapabilities.ENERGY, side)
        .orElseThrow(() -> new IllegalStateException("No Forge Energy at " + blockPos));
  }

  private static int toForgeEnergy(int milliampereHours) {
    return milliampereHours * 16 / 5;
  }
}
