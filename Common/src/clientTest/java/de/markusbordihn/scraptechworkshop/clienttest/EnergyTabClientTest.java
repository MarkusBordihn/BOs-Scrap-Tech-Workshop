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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiBounds;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EnergyTabClientTest extends ClientTestBase {

  private static final String ENERGY_CELL = modId("energy_cell");
  private static final String SCRAP_WIND_TURBINE = modId("scrap_wind_turbine");
  private static final int CELL_ENERGY = 2500;
  private static final int CELL_CAPACITY = 5000;
  private static final int SLOT_CENTER = 8;
  private static final int BATTERY_ICON_BELOW_BATTERY_SLOT = 27;
  private static final int EXTERNAL_ICON_BELOW_BATTERY_SLOT = 121;
  private static final int TURBINE_CHARGING_SLOT = 1;
  private static final long TICKS_BETWEEN_TWO_SINGLE_CLICKS = 10;

  private static void clickSlotWithTheMouse(int menuSlot) {
    GuiBounds slot = client.menuSlot(menuSlot).bounds();
    client
        .input()
        .mouseButton(
            Parameters.of()
                .with("x", slot.x() + SLOT_CENTER)
                .with("y", slot.y() + SLOT_CENTER));
    client.await(Until.ticksElapsed(TICKS_BETWEEN_TWO_SINGLE_CLICKS));
  }

  private static void hoverBelowSlot(int menuSlot, int distance) {
    GuiBounds slot = client.menuSlot(menuSlot).bounds();
    client
        .input()
        .mouseMove(
            Parameters.of().with("x", slot.x() + SLOT_CENTER).with("y", slot.y() + distance));
    client.await(Until.ticksElapsed(5));
  }

  private static int slotWithTheCell() {
    return client.menuSlots().stream()
        .filter(slot -> slot.item().item().equals(ENERGY_CELL))
        .mapToInt(slot -> Math.toIntExact(slot.index()))
        .findFirst()
        .orElseThrow();
  }

  private static void awaitCellIn(String description, int menuSlot) {
    client.awaitValue(
        description, () -> client.menuSlot(menuSlot).item().item(), ENERGY_CELL::equals);
  }

  @AfterEach
  void closeMachineScreen() {
    client.closeAllScreens();
  }

  @ParameterizedTest(name = "{0}")
  @DisplayName("The mouse puts a battery into the energy tab and takes it out again")
  @CsvSource({
    "recycler, 12",
    "recharge_station, 1",
    "basic_scrap_collector_station, 0",
    "scrap_wind_turbine, 0"
  })
  void mouseMovesTheBattery(String machine, int batteryMenuSlot) {
    placeBlock(modId(machine), modId(machine));
    giveChargedCell("energy_cell", CELL_ENERGY, CELL_CAPACITY);
    openMachineScreen();
    int inventorySlot = slotWithTheCell();

    clickSlotWithTheMouse(inventorySlot);
    clickSlotWithTheMouse(batteryMenuSlot);
    awaitCellIn("the cell in the energy tab", batteryMenuSlot);
    hoverBelowSlot(batteryMenuSlot, BATTERY_ICON_BELOW_BATTERY_SLOT);
    client.saveScreenshot("energy_tab_battery_" + machine);
    hoverBelowSlot(batteryMenuSlot, EXTERNAL_ICON_BELOW_BATTERY_SLOT);
    client.saveScreenshot("energy_tab_external_" + machine);

    clickSlotWithTheMouse(batteryMenuSlot);
    clickSlotWithTheMouse(inventorySlot);
    awaitCellIn("the cell in the inventory", inventorySlot);
  }

  @Test
  @DisplayName("The charging slot of the turbine shows the cell")
  void turbineShowsTheChargingCell() {
    placeBlock(SCRAP_WIND_TURBINE, SCRAP_WIND_TURBINE);
    giveChargedCell("energy_cell", CELL_ENERGY, CELL_CAPACITY);
    openMachineScreen();

    clickSlotWithTheMouse(slotWithTheCell());
    clickSlotWithTheMouse(TURBINE_CHARGING_SLOT);

    awaitCellIn("the cell in the charging slot", TURBINE_CHARGING_SLOT);
    client.hover(By.slot(TURBINE_CHARGING_SLOT));
    client.await(Until.ticksElapsed(5));
    client.saveScreenshot("turbine_charging_slot");
  }
}
