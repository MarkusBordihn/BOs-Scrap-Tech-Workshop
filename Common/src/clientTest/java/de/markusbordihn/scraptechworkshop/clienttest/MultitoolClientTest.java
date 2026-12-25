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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient.HeldInput;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MultitoolClientTest extends ClientTestBase {

  private static final String MULTITOOL_SCREEN =
      "de.markusbordihn.scraptechworkshop.client.screen.ScrapMultitoolScreen";
  private static final long SNEAK_SYNC_TICKS = 5;
  private static final int BATTERY_SLOT = 0;

  @AfterEach
  void removeMultitool() {
    client.closeAllScreens();
    client.runCommand("item replace entity @s weapon.offhand with minecraft:air");
  }

  @ParameterizedTest(name = "{0}")
  @DisplayName("Sneaking and right-clicking opens the multitool screen")
  @ValueSource(strings = {"mainhand", "offhand"})
  void multitoolOpensFromBothHands(String hand) {
    giveChargedCell("energy_cell", 1000, 5000);
    client.runCommand(
        "item replace entity @s weapon." + hand + " with " + modId("scrap_multitool"));
    client.await(Until.ticksElapsed(SNEAK_SYNC_TICKS));

    try (HeldInput sneak = client.holdBinding("key.sneak")) {
      client.await(Until.ticksElapsed(SNEAK_SYNC_TICKS));
      client.useHeldItem();
      client.await(Until.screenInstanceOf(MULTITOOL_SCREEN));
    }

    quickMoveFromInventory(modId("energy_cell"));
    client.awaitValue(
        "the cell in the battery slot",
        () -> client.menuSlot(BATTERY_SLOT).item().item(),
        modId("energy_cell")::equals);
    client.saveScreenshot("multitool_" + hand);
  }
}
