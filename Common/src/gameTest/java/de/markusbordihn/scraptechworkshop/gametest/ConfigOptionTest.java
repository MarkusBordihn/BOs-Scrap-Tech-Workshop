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

import de.markusbordihn.scraptechworkshop.block.collectorstation.CollectorStationBlock;
import de.markusbordihn.scraptechworkshop.block.entity.recycler.RecyclerBlockEntity;
import de.markusbordihn.scraptechworkshop.block.entity.recycler.RecyclerSlots;
import de.markusbordihn.scraptechworkshop.block.scrap.ScrapPileBlock;
import de.markusbordihn.scraptechworkshop.config.CollectorStationConfig;
import de.markusbordihn.scraptechworkshop.config.MultitoolConfig;
import de.markusbordihn.scraptechworkshop.config.RecyclerConfig;
import de.markusbordihn.scraptechworkshop.config.ScrapPileConfig;
import de.markusbordihn.scraptechworkshop.data.collectorstation.CollectorStationStatus;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public final class ConfigOptionTest {

  private static final int LONGER_THAN_THE_BUTTON_RECIPE_TICKS = 140;
  private static final int WAITING_TICKS = 60;
  private static final int RECYCLER_ENERGY = 10000;
  private static final float CONFIGURED_SPEED = 20.0F;

  private ConfigOptionTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void deniedItemIsNotRecycled(GameTestHelper helper) {
    Set<String> configuredItems = RecyclerConfig.deniedItems;
    RecyclerConfig.deniedItems = Set.of("minecraft:birch_button");
    assertBirchButtonIsNotRecycled(
        helper, "denied", () -> RecyclerConfig.deniedItems = configuredItems);
  }

  @GameTest(
      template = GameTestFunctions.TEMPLATE,
      batch = "recycler_allowed_items",
      timeoutTicks = 200)
  public static void onlyAllowedItemsAreRecycled(GameTestHelper helper) {
    Set<String> configuredItems = RecyclerConfig.allowedItems;
    RecyclerConfig.allowedItems = Set.of("minecraft:oak_button");
    assertBirchButtonIsNotRecycled(
        helper, "not allowed", () -> RecyclerConfig.allowedItems = configuredItems);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, batch = "station_without_battery")
  public static void stationWorksWithoutBatteryWhenNoneIsRequired(GameTestHelper helper) {
    GameTestHelpers.placeOnFloor(
        helper,
        GameTestHelpers.createSurvivalPlayer(helper),
        ModBlockItems.BASIC_SCRAP_COLLECTOR_STATION.get());
    boolean configuredValue = CollectorStationConfig.requiresBattery;
    CollectorStationConfig.requiresBattery = false;
    helper.runAfterDelay(
        WAITING_TICKS,
        () -> {
          CollectorStationConfig.requiresBattery = configuredValue;
          CollectorStationStatus status =
              helper.getBlockState(CENTER).getValue(CollectorStationBlock.STATE);
          GameTestHelpers.assertTrue(
              helper,
              "requiresBattery is false, but the station without battery shows " + status,
              status != CollectorStationStatus.NO_POWER);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void maximumSizeLimitsTheScrapPile(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, ModBlockItems.MIXED_SCRAP_PILE.get());
    int configuredSize = ScrapPileConfig.maxSize;
    ScrapPileConfig.maxSize = 2;
    try {
      for (int i = 0; i < 3; i++) {
        GameTestHelpers.useOnBlock(
            helper, player, new ItemStack(ModBlockItems.MIXED_SCRAP_PILE.get()), CENTER);
      }
    } finally {
      ScrapPileConfig.maxSize = configuredSize;
    }
    GameTestHelpers.assertEquals(
        helper,
        "Pile size with max_size 2",
        2,
        helper.getBlockState(CENTER).getValue(ScrapPileBlock.SIZE));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void multitoolUsesTheConfiguredSpeed(GameTestHelper helper) {
    ItemStack multitool =
        MultitoolTest.multitoolWith(
            new ItemStack(ModItems.ENERGY_CELL.get()), ItemStack.EMPTY);
    float configuredSpeed = MultitoolConfig.poweredSpeedPickaxe;
    MultitoolConfig.poweredSpeedPickaxe = CONFIGURED_SPEED;
    float speed;
    try {
      speed = multitool.getDestroySpeed(Blocks.STONE.defaultBlockState());
    } finally {
      MultitoolConfig.poweredSpeedPickaxe = configuredSpeed;
    }
    GameTestHelpers.assertEquals(
        helper, "Speed on stone with poweredSpeedPickaxe 20", CONFIGURED_SPEED, speed);
    helper.succeed();
  }

  private static void assertBirchButtonIsNotRecycled(
      GameTestHelper helper, String reason, Runnable restoreConfig) {
    RecyclerBlockEntity recycler = RecyclerTest.placeRecycler(helper, RECYCLER_ENERGY);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.BIRCH_BUTTON));
    helper.runAfterDelay(
        LONGER_THAN_THE_BUTTON_RECIPE_TICKS,
        () -> {
          restoreConfig.run();
          GameTestHelpers.assertEquals(
              helper,
              "Sticks from a button that is " + reason + " in the configuration",
              0,
              GameTestHelpers.countItem(recycler, Items.STICK));
          GameTestHelpers.assertTrue(
              helper,
              "The button that is " + reason + " is still in the input",
              recycler.getItem(RecyclerSlots.INPUT_SLOT).isEmpty());
          GameTestHelpers.assertEquals(
              helper,
              "Ejected buttons",
              1,
              RecyclerTest.countAround(helper, Items.BIRCH_BUTTON));
          helper.succeed();
        });
  }
}
