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

import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class MachineMenuTest {

  private static final double OUT_OF_REACH = 20.0D;

  private MachineMenuTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recyclerMenuCloses(GameTestHelper helper) {
    assertMenuCloses(helper, ModBlockItems.RECYCLER.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void rechargeStationMenuCloses(GameTestHelper helper) {
    assertMenuCloses(helper, ModBlockItems.RECHARGE_STATION.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void windTurbineMenuCloses(GameTestHelper helper) {
    assertMenuCloses(helper, ModBlockItems.SCRAP_WIND_TURBINE.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void collectorStationMenuCloses(GameTestHelper helper) {
    assertMenuCloses(helper, ModBlockItems.BASIC_SCRAP_COLLECTOR_STATION.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void floatingCollectorMenuCloses(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    FloatingScrapCollectorTest.placeInWater(helper);
    assertMenuCloses(helper, player);
  }

  private static void assertMenuCloses(GameTestHelper helper, Item machine) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, machine);
    assertMenuCloses(helper, player);
  }

  private static void assertMenuCloses(GameTestHelper helper, ServerPlayer player) {
    MenuProvider machine =
        (MenuProvider) helper.getLevel().getBlockEntity(helper.absolutePos(CENTER));
    AbstractContainerMenu menu = machine.createMenu(1, player.getInventory(), player);
    GameTestHelpers.assertTrue(
        helper, "The menu is closed beside the machine", menu.stillValid(player));

    player.setPos(player.getX() + OUT_OF_REACH, player.getY(), player.getZ());
    GameTestHelpers.assertTrue(
        helper, "The menu stays open far away from the machine", !menu.stillValid(player));

    player.setPos(player.getX() - OUT_OF_REACH, player.getY(), player.getZ());
    GameTestHelpers.breakBlock(helper, player, CENTER, ItemStack.EMPTY);
    GameTestHelpers.assertTrue(
        helper, "The menu stays open after breaking the machine", !menu.stillValid(player));
    helper.succeed();
  }
}
