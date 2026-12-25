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

package de.markusbordihn.scraptechworkshop.clienttest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MachineScreenClientTest extends ClientTestBase {

  private static final String RECYCLER = modId("recycler");
  private static final String RECHARGE_STATION = modId("recharge_station");
  private static final String BUTTON = "minecraft:oak_button";
  private static final String STICK = "minecraft:stick";
  private static final int INPUT_SLOT = 0;
  private static final int FIRST_OUTPUT_SLOT = 1;
  private static final int PROCESS_TICKS = 100;
  private static final int CELL_ENERGY = 100;
  private static final int CHARGED_CELL_ENERGY = 600;
  private static final int CELL_CAPACITY = 5000;
  private static final int FIRST_INVENTORY_SLOT = 9;

  private static String itemIn(int menuSlot) {
    return client.menuSlot(menuSlot).item().item();
  }

  private static long cellEnergyIn(int menuSlot) {
    return CELL_CAPACITY - client.menuSlot(menuSlot).item().damage();
  }

  @AfterEach
  void closeMachineScreen() {
    client.closeAllScreens();
  }

  @Test
  @DisplayName("The recycler screen opens and turns a button into a stick")
  void recyclerProcessesTheInput() {
    placeBlock(RECYCLER, RECYCLER);
    mergeBlockData("{Energy:10000}");
    client.setItemInSlot(FIRST_INVENTORY_SLOT, BUTTON);

    openMachineScreen();
    client.saveScreenshot("recycler_idle");
    quickMoveFromInventory(BUTTON);
    client.await(
        Until.blockState(BLOCK_X, BLOCK_Y, BLOCK_Z, RECYCLER, Map.of("status", "working")));
    client.await(Until.ticksElapsed(PROCESS_TICKS / 2));
    client.saveScreenshot("recycler_working");

    client.awaitValue(
        "a stick in the first output slot", () -> itemIn(FIRST_OUTPUT_SLOT), STICK::equals);
    client.saveScreenshot("recycler_done");
    client.quickMoveSlot(FIRST_OUTPUT_SLOT);
    client.awaitValue("the stick in the inventory", () -> client.itemCount(STICK), count -> count > 0);
    assertEquals(0, client.itemCount(BUTTON), "The button was not used");
    assertTrue(serverBlockData("Energy") < 10000, "The recycler used no energy");
  }

  @Test
  @DisplayName("The recycler block shows that it is working")
  void recyclerShowsTheWorkingState() {
    placeBlock(RECYCLER, RECYCLER);
    client.saveScreenshot("recycler_block_idle");

    mergeBlockData("{Energy:10000,Items:[{Slot:0b,id:\"minecraft:oak_log\",Count:8b}]}");

    client.await(
        Until.blockState(BLOCK_X, BLOCK_Y, BLOCK_Z, RECYCLER, Map.of("status", "working")));
    client.await(Until.ticksElapsed(20));
    client.saveScreenshot("recycler_block_working");
  }

  @Test
  @DisplayName("The recharge station screen opens and charges a cell")
  void rechargeStationChargesACell() {
    placeBlock(RECHARGE_STATION, RECHARGE_STATION);
    mergeBlockData("{Energy:5000}");
    giveChargedCell("energy_cell", CELL_ENERGY, CELL_CAPACITY);

    openMachineScreen();
    client.saveScreenshot("recharge_station_idle");
    quickMoveFromInventory(modId("energy_cell"));
    client.awaitValue(
        "a cell with " + CHARGED_CELL_ENERGY + " mAh",
        () -> cellEnergyIn(INPUT_SLOT),
        energy -> energy >= CHARGED_CELL_ENERGY && energy <= CELL_CAPACITY);
    client.await(Until.ticksElapsed(40));
    client.hover(By.slot(INPUT_SLOT));
    client.saveScreenshot("recharge_station_charging");
    assertTrue(serverBlockData("Energy") < 5000, "The station used no energy");
    client.closeAllScreens();
    client.await(Until.ticksElapsed(10));
    client.saveScreenshot("recharge_station_block_charging");
  }
}
