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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiBounds;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EnergyDisplayClientTest extends ClientTestBase {

  private static final double ENERGY_BAR_CENTER_X = 8.0;
  private static final double ENERGY_BAR_CENTER_Y = 74.0;

  private static final int ITEM_BAR_X = 2;
  private static final int ITEM_BAR_Y = 13;
  private static final int ITEM_BAR_WIDTH = 13;

  private static int shownItemBarWidth(GuiBounds slot) {
    BufferedImage image = captureImage();
    int row = Math.toIntExact(slot.y()) + ITEM_BAR_Y;
    int left = Math.toIntExact(slot.x()) + ITEM_BAR_X;
    int filledPixels = 0;
    for (int x = left; x < left + ITEM_BAR_WIDTH; x++) {
      if (isColored(image.getRGB(x, row))) {
        filledPixels++;
      }
    }
    return filledPixels;
  }

  @AfterEach
  void closeMachineScreen() {
    client.closeAllScreens();
  }

  @ParameterizedTest(name = "{0} with {1} of {2} mAh")
  @DisplayName("The energy bar of a machine shows the energy of the server")
  @CsvSource({
    "recycler, 0, 10000, 12",
    "recycler, 2500, 10000, 12",
    "recycler, 10000, 10000, 12",
    "recharge_station, 5000, 10000, 1",
    "basic_scrap_collector_station, 2500, 5000, 0",
    "scrap_wind_turbine, 2500, 5000, 0"
  })
  void machineShowsTheEnergyOfTheServer(
      String machine, int energy, int capacity, int batteryMenuSlot) {
    placeBlock(modId(machine), modId(machine));
    mergeBlockData("{Energy:" + energy + "}");

    openMachineScreen();
    int shownHeight = shownBarHeight(client.menuSlot(batteryMenuSlot).bounds());
    int serverEnergy = serverBlockData("Energy");
    GuiBounds batterySlot = client.menuSlot(batteryMenuSlot).bounds();
    client
        .input()
        .mouseMove(
            Parameters.of()
                .with("x", batterySlot.x() + ENERGY_BAR_CENTER_X)
                .with("y", batterySlot.y() + ENERGY_BAR_CENTER_Y));
    client.await(Until.ticksElapsed(5));
    client.saveScreenshot("energy_" + machine + "_" + energy);

    assertEquals(
        (double) serverEnergy / capacity * ENERGY_BAR_HEIGHT,
        shownHeight,
        BAR_TOLERANCE,
        "Height of the energy bar for " + serverEnergy + " of " + capacity + " mAh");
  }

  @ParameterizedTest(name = "{0} with {1} of {2} mAh")
  @DisplayName("The item bar of a cell shows its energy")
  @CsvSource({
    "energy_cell, 500, 5000",
    "energy_cell, 2500, 5000",
    "energy_cell_block, 2500, 10000",
    "energy_cell_block, 7500, 10000"
  })
  void cellShowsItsEnergy(String cell, int energy, int capacity) {
    placeBlock(modId("recharge_station"), modId("recharge_station"));
    giveChargedCell(cell, energy, capacity);

    openMachineScreen();
    int menuSlot =
        client.menuSlots().stream()
            .filter(slot -> slot.item().item().equals(modId(cell)))
            .mapToInt(slot -> Math.toIntExact(slot.index()))
            .findFirst()
            .orElseThrow();
    int shownWidth = shownItemBarWidth(client.menuSlot(menuSlot).bounds());
    client.hover(By.slot(menuSlot));
    client.await(Until.ticksElapsed(5));
    client.saveScreenshot("tooltip_" + cell + "_" + energy);

    assertEquals(
        (double) energy / capacity * ITEM_BAR_WIDTH,
        shownWidth,
        BAR_TOLERANCE,
        "Width of the item bar for " + energy + " of " + capacity + " mAh");
  }
}
