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

import de.markusbordihn.scraptechworkshop.block.entity.recycler.RecyclerBlockEntity;
import de.markusbordihn.scraptechworkshop.block.entity.windturbine.ScrapWindTurbineBlockEntity;
import de.markusbordihn.scraptechworkshop.energy.EnergyConverter;
import de.markusbordihn.scraptechworkshop.energy.EnergyPowerConsumer;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.registry.block.RechargeStationBlockRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;

public final class ForgeEnergyTest {

  private static final int LARGEST_AMOUNT = 20;
  private static final int TURBINE_ENERGY = 5000;
  private static final int LOW_TURBINE_ENERGY = 30;
  private static final int TICKS_BEFORE_FIRST_GENERATION = 15;
  private static final int FOREIGN_CAPACITY = 100000;
  private static final int NO_CHARGING_SLOT = -1;

  private ForgeEnergyTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recyclerAcceptsNoMoreThanOffered(GameTestHelper helper) {
    IEnergyStorage energyStorage = placeEnergyStorage(helper, ModBlockItems.RECYCLER.get());
    assertNeverExceedsTheRequest(
        helper, "accepted", amount -> energyStorage.receiveEnergy(amount, false));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void turbineGivesNoMoreThanRequested(GameTestHelper helper) {
    IEnergyStorage energyStorage =
        placeEnergyStorage(helper, ModBlockItems.SCRAP_WIND_TURBINE.get());
    GameTestHelpers.updateTag(
        helper.getLevel().getBlockEntity(helper.absolutePos(CENTER)),
        compoundTag -> compoundTag.putInt("Energy", TURBINE_ENERGY));
    GameTestHelpers.assertTrue(
        helper, "The turbine holds no energy", energyStorage.getEnergyStored() > LARGEST_AMOUNT);
    assertNeverExceedsTheRequest(
        helper, "given", amount -> energyStorage.extractEnergy(amount, true));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recyclerStoresNoMoreThanItTook(GameTestHelper helper) {
    IEnergyStorage energyStorage = placeEnergyStorage(helper, ModBlockItems.RECYCLER.get());
    EnergyPowerConsumer recycler =
        GameTestHelpers.blockEntity(helper, RecyclerBlockEntity.class);
    List<String> gains = new ArrayList<>();
    for (int amount = 1; amount <= LARGEST_AMOUNT; amount++) {
      int energyBefore = recycler.getCurrentEnergy();
      int takenForgeEnergy = energyStorage.receiveEnergy(amount, false);
      int storedEnergy = recycler.getCurrentEnergy() - energyBefore;
      if (storedEnergy * 16 > takenForgeEnergy * 5) {
        gains.add(storedEnergy + " mAh for " + takenForgeEnergy + " FE");
      }
    }
    GameTestHelpers.assertTrue(helper, "Energy from nothing: " + gains, gains.isEmpty());
    GameTestHelpers.assertTrue(
        helper, "The recycler stored no energy", recycler.getCurrentEnergy() > 0);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void turbineGivesNoMoreThanItLost(GameTestHelper helper) {
    IEnergyStorage energyStorage =
        placeEnergyStorage(helper, ModBlockItems.SCRAP_WIND_TURBINE.get());
    ScrapWindTurbineBlockEntity turbine =
        GameTestHelpers.blockEntity(helper, ScrapWindTurbineBlockEntity.class);
    turbine.setCurrentEnergy(TURBINE_ENERGY);
    List<String> gains = new ArrayList<>();
    for (int amount = 1; amount <= LARGEST_AMOUNT; amount++) {
      int energyBefore = turbine.getCurrentEnergy();
      int givenForgeEnergy = energyStorage.extractEnergy(amount, false);
      int lostEnergy = energyBefore - turbine.getCurrentEnergy();
      if (givenForgeEnergy * 5 > lostEnergy * 16) {
        gains.add(givenForgeEnergy + " FE for " + lostEnergy + " mAh");
      }
    }
    GameTestHelpers.assertTrue(helper, "Energy from nothing: " + gains, gains.isEmpty());
    GameTestHelpers.assertTrue(
        helper, "The turbine gave no energy", turbine.getCurrentEnergy() < TURBINE_ENERGY);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void nearlyEmptyTurbineChargesItsNeighborWithoutLoss(GameTestHelper helper) {
    BlockPos stationPos = CENTER.east();
    helper.setBlock(stationPos, RechargeStationBlockRegistry.RECHARGE_STATION_BLOCK);
    placeEnergyStorage(helper, ModBlockItems.SCRAP_WIND_TURBINE.get());
    ScrapWindTurbineBlockEntity turbine =
        GameTestHelpers.blockEntity(helper, ScrapWindTurbineBlockEntity.class);
    turbine.setCurrentEnergy(LOW_TURBINE_ENERGY);
    EnergyPowerConsumer station =
        (EnergyPowerConsumer)
            helper.getLevel().getBlockEntity(helper.absolutePos(stationPos));
    helper.runAfterDelay(
        TICKS_BEFORE_FIRST_GENERATION,
        () -> {
          GameTestHelpers.assertTrue(
              helper, "The station was not charged", station.getCurrentEnergy() > 0);
          GameTestHelpers.assertEquals(
              helper,
              "Energy in turbine and station",
              LOW_TURBINE_ENERGY,
              turbine.getCurrentEnergy() + station.getCurrentEnergy());
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void turbineSuppliesTheBlocksOfOtherModsInTurn(GameTestHelper helper) {
    placeEnergyStorage(helper, ModBlockItems.SCRAP_WIND_TURBINE.get());
    ScrapWindTurbineBlockEntity turbine =
        GameTestHelpers.blockEntity(helper, ScrapWindTurbineBlockEntity.class);
    EnergyStorage northStorage = setForeignEnergyStorage(helper, CENTER.north());
    EnergyStorage southStorage = setForeignEnergyStorage(helper, CENTER.south());
    for (int i = 0; i < 2; i++) {
      turbine.setCurrentEnergy(LOW_TURBINE_ENERGY);
      turbine.distributeEnergy(
          helper.getLevel(), helper.absolutePos(CENTER), NO_CHARGING_SLOT, LOW_TURBINE_ENERGY);
      GameTestHelpers.assertEquals(
          helper, "Energy left in the turbine", 0, turbine.getCurrentEnergy());
    }
    int expectedForgeEnergy = EnergyConverter.milliampereHourToForgeEnergy(LOW_TURBINE_ENERGY);
    GameTestHelpers.assertEquals(
        helper, "FE in the north block", expectedForgeEnergy, northStorage.getEnergyStored());
    GameTestHelpers.assertEquals(
        helper, "FE in the south block", expectedForgeEnergy, southStorage.getEnergyStored());
    helper.succeed();
  }

  private static EnergyStorage setForeignEnergyStorage(GameTestHelper helper, BlockPos blockPos) {
    EnergyStorage energyStorage = new EnergyStorage(FOREIGN_CAPACITY);
    helper.setBlock(blockPos, Blocks.BARREL);
    helper
        .getLevel()
        .setBlockEntity(
            new BarrelBlockEntity(helper.absolutePos(blockPos), helper.getBlockState(blockPos)) {
              @Override
              public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
                return ForgeCapabilities.ENERGY.orEmpty(
                    capability, LazyOptional.of(() -> energyStorage));
              }
            });
    return energyStorage;
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void removedMachinesReleaseTheirEnergyStorage(GameTestHelper helper) {
    for (Item machine :
        List.of(ModBlockItems.RECYCLER.get(), ModBlockItems.SCRAP_WIND_TURBINE.get())) {
      placeEnergyStorage(helper, machine);
      LazyOptional<IEnergyStorage> cachedStorage =
          helper
              .getLevel()
              .getBlockEntity(helper.absolutePos(CENTER))
              .getCapability(ForgeCapabilities.ENERGY, Direction.NORTH);
      helper.setBlock(CENTER, Blocks.AIR);
      GameTestHelpers.assertTrue(
          helper, machine + " is still usable after its removal", !cachedStorage.isPresent());
    }
    helper.succeed();
  }

  private static IEnergyStorage placeEnergyStorage(GameTestHelper helper, Item blockItem) {
    GameTestHelpers.placeOnFloor(
        helper, GameTestHelpers.createSurvivalPlayer(helper), blockItem);
    return helper
        .getLevel()
        .getBlockEntity(helper.absolutePos(CENTER))
        .getCapability(ForgeCapabilities.ENERGY, Direction.NORTH)
        .orElseThrow(() -> new IllegalStateException(blockItem + " has no Forge Energy"));
  }

  private static void assertNeverExceedsTheRequest(
      GameTestHelper helper, String action, IntUnaryOperator transfer) {
    List<String> excesses = new ArrayList<>();
    for (int amount = 1; amount <= LARGEST_AMOUNT; amount++) {
      int transferredAmount = transfer.applyAsInt(amount);
      if (transferredAmount > amount) {
        excesses.add(transferredAmount + " of " + amount);
      }
    }
    GameTestHelpers.assertTrue(
        helper, "More Forge Energy " + action + " than requested: " + excesses, excesses.isEmpty());
    helper.succeed();
  }
}
