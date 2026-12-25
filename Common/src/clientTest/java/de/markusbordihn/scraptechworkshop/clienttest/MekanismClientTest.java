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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.EnabledIfModLoaded;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@EnabledIfModLoaded("mekanism")
class MekanismClientTest extends ClientTestBase {

  private static final String STATION = modId("recharge_station");
  private static final String CUBE_FACING_THE_STATION = "mekanism:basic_energy_cube[facing=west]";
  private static final int STATION_CAPACITY = 10000;
  private static final int CUBE_JOULES = 40000;
  private static final int CUBE_ENERGY = 5000;
  private static final int ROUNDING_LOSS = 10;
  private static final int BATTERY_MENU_SLOT = 1;
  private static final Duration TRANSFER_DURATION = Duration.ofSeconds(20);

  @AfterEach
  void closeMachineScreen() {
    client.closeAllScreens();
  }

  @Test
  @DisplayName("The recharge station shows the energy of a Mekanism energy cube")
  void stationShowsTheEnergyOfAnEnergyCube() {
    placeBlock(STATION, STATION);
    client.setBlock(BLOCK_X + 1, BLOCK_Y, BLOCK_Z, CUBE_FACING_THE_STATION);
    client.runCommand(
        "data merge block "
            + (BLOCK_X + 1)
            + " "
            + BLOCK_Y
            + " "
            + BLOCK_Z
            + " {EnergyContainers:[{Container:0b,stored:\""
            + CUBE_JOULES
            + "\"}]}");
    client.awaitValue(
        "the energy of the cube in the station",
        () -> serverBlockData("Energy"),
        energy -> energy >= CUBE_ENERGY - ROUNDING_LOSS,
        TRANSFER_DURATION);
    client.await(Until.ticksElapsed(20));

    openMachineScreen();
    int shownHeight = shownBarHeight(client.menuSlot(BATTERY_MENU_SLOT).bounds());
    int serverEnergy = serverBlockData("Energy");
    client.saveScreenshot("recharge_station_with_energy_cube");

    assertTrue(serverEnergy <= CUBE_ENERGY, "More energy than the cube had: " + serverEnergy);
    assertEquals(
        (double) serverEnergy / STATION_CAPACITY * ENERGY_BAR_HEIGHT,
        shownHeight,
        BAR_TOLERANCE,
        "Height of the energy bar for " + serverEnergy + " mAh");
  }
}
