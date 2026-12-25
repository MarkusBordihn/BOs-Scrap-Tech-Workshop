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

import de.markusbordihn.scraptechworkshop.block.entity.collectorstation.CollectorStationBlockEntity;
import de.markusbordihn.scraptechworkshop.block.entity.floatingscrapcollector.FloatingScrapCollectorSlots;
import de.markusbordihn.scraptechworkshop.block.entity.recycler.RecyclerSlots;
import de.markusbordihn.scraptechworkshop.block.scrapbox.ScrapBoxBlock;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.registry.item.HoloLogItemRegistry;
import de.markusbordihn.scraptechworkshop.registry.item.ScrapBoxBlockItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BlockDropTest {

  private static final float EXPLOSION_POWER = 4.0F;

  private BlockDropTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recyclerDropsItself(GameTestHelper helper) {
    assertDropsItself(helper, ModBlockItems.RECYCLER.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void rechargeStationDropsItself(GameTestHelper helper) {
    assertDropsItself(helper, ModBlockItems.RECHARGE_STATION.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void windTurbineDropsItself(GameTestHelper helper) {
    assertDropsItself(helper, ModBlockItems.SCRAP_WIND_TURBINE.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void collectorStationDropsItself(GameTestHelper helper) {
    assertDropsItself(helper, ModBlockItems.BASIC_SCRAP_COLLECTOR_STATION.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void floatingScrapCollectorDropsItself(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    FloatingScrapCollectorTest.placeInWater(helper);
    GameTestHelpers.breakBlock(helper, player, CENTER, new ItemStack(Items.DIAMOND_PICKAXE));
    assertDropped(helper, ModBlockItems.FLOATING_SCRAP_COLLECTOR.get(), 1);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void replicantTestLampDropsItself(GameTestHelper helper) {
    assertDropsItself(helper, ModBlockItems.REPLICANT_TEST_LAMP.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void neonTubeDropsItself(GameTestHelper helper) {
    assertDropsItself(helper, ModBlockItems.NEON_TUBE.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void upperWindTurbineHalfDropsOneTurbine(GameTestHelper helper) {
    assertUpperHalfDropsOneBlock(helper, ModBlockItems.SCRAP_WIND_TURBINE.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void upperCollectorStationHalfDropsOneStation(GameTestHelper helper) {
    assertUpperHalfDropsOneBlock(helper, ModBlockItems.BASIC_SCRAP_COLLECTOR_STATION.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void holoCubeDropsItself(GameTestHelper helper) {
    Item holoCubeItem = HoloLogItemRegistry.getHoloCubeItems().values().iterator().next();
    assertDropsItself(helper, holoCubeItem);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void scrapBoxesDropTheirStack(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    for (Item scrapBoxItem : ScrapBoxBlockItemRegistry.getAllScrapBoxItems().values()) {
      GameTestHelpers.placeOnFloor(helper, player, scrapBoxItem);
      helper.setBlock(CENTER, helper.getBlockState(CENTER).setValue(ScrapBoxBlock.STACKING, 3));
      GameTestHelpers.breakBlock(helper, player, CENTER, ItemStack.EMPTY);
      assertDropped(helper, scrapBoxItem, 3);
      removeDroppedItems(helper);
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void scrapBoxDropsWhenDestroyedWithoutAPlayer(GameTestHelper helper) {
    assertDropsWithoutAPlayer(
        helper, ScrapBoxBlockItemRegistry.getAllScrapBoxItems().values().iterator().next());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void holoCubeDropsWhenDestroyedWithoutAPlayer(GameTestHelper helper) {
    assertDropsWithoutAPlayer(
        helper, HoloLogItemRegistry.getHoloCubeItems().values().iterator().next());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, batch = "explosion")
  public static void explosionDropsEveryBlockOnce(GameTestHelper helper) {
    Vec3 explosionCenter = Vec3.atCenterOf(helper.absolutePos(CENTER));
    for (Item blockItem :
        new Item[] {
          ModBlockItems.RECYCLER.get(),
          ModBlockItems.RECHARGE_STATION.get(),
          ModBlockItems.SCRAP_WIND_TURBINE.get(),
          ModBlockItems.BASIC_SCRAP_COLLECTOR_STATION.get(),
          HoloLogItemRegistry.getHoloCubeItems().values().iterator().next(),
          ScrapBoxBlockItemRegistry.getAllScrapBoxItems().values().iterator().next()
        }) {
      GameTestHelpers.placeOnFloor(
          helper, GameTestHelpers.createSurvivalPlayer(helper), blockItem);
      helper
          .getLevel()
          .explode(
              null,
              explosionCenter.x,
              explosionCenter.y,
              explosionCenter.z,
              EXPLOSION_POWER,
              Level.ExplosionInteraction.TNT);
      helper.assertBlockPresent(Blocks.AIR, CENTER);
      assertDropped(helper, blockItem, 1);
      removeDroppedItems(helper);
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void pistonDropsTheHoloCubeOnce(GameTestHelper helper) {
    Item holoCubeItem = HoloLogItemRegistry.getHoloCubeItems().values().iterator().next();
    GameTestHelpers.placeOnFloor(
        helper, GameTestHelpers.createSurvivalPlayer(helper), holoCubeItem);
    BlockPos pistonPos = CENTER.west();
    helper.setBlock(
        pistonPos, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
    helper.setBlock(pistonPos.above(), Blocks.REDSTONE_BLOCK);
    helper.runAfterDelay(
        10,
        () -> {
          helper.assertBlockPresent(Blocks.PISTON_HEAD, CENTER);
          assertDropped(helper, holoCubeItem, 1);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void brokenRecyclerDropsItsContentOnce(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, ModBlockItems.RECYCLER.get());
    Container recycler = GameTestHelpers.containerAt(helper, CENTER);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.COBBLESTONE, 5));
    recycler.setItem(RecyclerSlots.FIRST_OUTPUT_SLOT, new ItemStack(Items.GRAVEL, 7));
    recycler.setItem(
        RecyclerSlots.BATTERY_SLOT, GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 1234));
    GameTestHelpers.breakBlock(helper, player, CENTER, new ItemStack(Items.DIAMOND_PICKAXE));
    assertDropped(helper, Items.COBBLESTONE, 5);
    assertDropped(helper, Items.GRAVEL, 7);
    assertDropped(helper, ModItems.ENERGY_CELL.get(), 1);
    GameTestHelpers.assertEquals(
        helper,
        "Energy of the dropped cell",
        1234,
        GameTestHelpers.droppedItems(helper).stream()
            .mapToInt(GameTestHelpers::storedEnergy)
            .sum());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void brokenRechargeStationDropsItsContentOnce(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, ModBlockItems.RECHARGE_STATION.get());
    fillWithEnergyCells(GameTestHelpers.containerAt(helper, CENTER));
    GameTestHelpers.breakBlock(helper, player, CENTER, new ItemStack(Items.DIAMOND_PICKAXE));
    assertDropped(helper, ModItems.ENERGY_CELL.get(), 2);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void brokenUpperTurbineHalfDropsTheContentOnce(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, ModBlockItems.SCRAP_WIND_TURBINE.get());
    fillWithEnergyCells(GameTestHelpers.containerAt(helper, CENTER));
    GameTestHelpers.breakBlock(
        helper, player, CENTER.above(), new ItemStack(Items.DIAMOND_PICKAXE));
    helper.assertBlockPresent(Blocks.AIR, CENTER);
    assertDropped(helper, ModItems.ENERGY_CELL.get(), 2);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void brokenCollectorStationDropsItsContentOnce(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, ModBlockItems.BASIC_SCRAP_COLLECTOR_STATION.get());
    GameTestHelpers.containerAt(helper, CENTER)
        .setItem(CollectorStationBlockEntity.FIRST_STORAGE_SLOT, new ItemStack(Items.GRAVEL, 7));
    GameTestHelpers.breakBlock(helper, player, CENTER, new ItemStack(Items.DIAMOND_PICKAXE));
    assertDropped(helper, Items.GRAVEL, 7);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void brokenCollectorStationDropsBatteryAndUpgradeOnce(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, ModBlockItems.BASIC_SCRAP_COLLECTOR_STATION.get());
    Container station = GameTestHelpers.containerAt(helper, CENTER);
    station.setItem(
        CollectorStationBlockEntity.BATTERY_SLOT, new ItemStack(ModItems.ENERGY_CELL.get()));
    station.setItem(
        CollectorStationBlockEntity.FIRST_UPGRADE_SLOT,
        new ItemStack(ModItems.SPEED_UPGRADE.get()));
    GameTestHelpers.breakBlock(
        helper, player, CENTER.above(), new ItemStack(Items.DIAMOND_PICKAXE));
    assertDropped(helper, ModItems.ENERGY_CELL.get(), 1);
    assertDropped(helper, ModItems.SPEED_UPGRADE.get(), 1);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void brokenFloatingScrapCollectorDropsItsContentOnce(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    FloatingScrapCollectorTest.placeInWater(helper);
    Container collector = GameTestHelpers.containerAt(helper, CENTER);
    collector.setItem(
        FloatingScrapCollectorSlots.NET_SLOT, new ItemStack(ModItems.BASIC_SCRAP_FILTER.get()));
    collector.setItem(
        FloatingScrapCollectorSlots.FIRST_OUTPUT_SLOT, new ItemStack(Items.STRING, 7));
    GameTestHelpers.breakBlock(helper, player, CENTER, new ItemStack(Items.DIAMOND_PICKAXE));
    assertDropped(helper, ModItems.BASIC_SCRAP_FILTER.get(), 1);
    assertDropped(helper, Items.STRING, 7);
    helper.succeed();
  }

  private static void fillWithEnergyCells(Container container) {
    for (int slot = 0; slot < container.getContainerSize(); slot++) {
      container.setItem(slot, new ItemStack(ModItems.ENERGY_CELL.get()));
    }
  }

  private static void assertDropsItself(GameTestHelper helper, Item blockItem) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, blockItem);
    GameTestHelpers.breakBlock(helper, player, CENTER, new ItemStack(Items.DIAMOND_PICKAXE));
    helper.assertBlockPresent(Blocks.AIR, CENTER);
    assertDropped(helper, blockItem, 1);
    helper.succeed();
  }

  private static void assertUpperHalfDropsOneBlock(GameTestHelper helper, Item blockItem) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, blockItem);
    GameTestHelpers.breakBlock(
        helper, player, CENTER.above(), new ItemStack(Items.DIAMOND_PICKAXE));
    helper.assertBlockPresent(Blocks.AIR, CENTER);
    assertDropped(helper, blockItem, 1);
    helper.succeed();
  }

  private static void assertDropsWithoutAPlayer(GameTestHelper helper, Item blockItem) {
    GameTestHelpers.placeOnFloor(
        helper, GameTestHelpers.createSurvivalPlayer(helper), blockItem);
    helper.getLevel().destroyBlock(helper.absolutePos(CENTER), true);
    assertDropped(helper, blockItem, 1);
    helper.succeed();
  }

  private static void assertDropped(GameTestHelper helper, Item item, int expectedCount) {
    GameTestHelpers.assertEquals(
        helper, "Dropped " + item, expectedCount, GameTestHelpers.countDropped(helper, item));
  }

  private static void removeDroppedItems(GameTestHelper helper) {
    BlockPos absoluteFloor = helper.absolutePos(FLOOR);
    helper
        .getLevel()
        .getEntitiesOfClass(ItemEntity.class, new AABB(absoluteFloor).inflate(3.0D))
        .forEach(ItemEntity::discard);
  }
}
