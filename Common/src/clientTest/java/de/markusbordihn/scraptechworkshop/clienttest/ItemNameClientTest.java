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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiSlot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ItemNameClientTest extends ClientTestBase {

  @ParameterizedTest(name = "{0}")
  @DisplayName("The three scrap piles have different names")
  @CsvSource({
    "mixed_scrap_pile, Mixed Scrap Pile",
    "metal_scrap_pile, Metal Scrap Pile",
    "tech_scrap_pile, Tech Scrap Pile"
  })
  void scrapPileShowsItsName(String item, String expectedName) {
    placeBlock(modId("recharge_station"), modId("recharge_station"));
    client.setItemInSlot(0, modId(item));

    openMachineScreen();

    GuiSlot slot = slotWith(item);
    saveTooltipScreenshot(slot, item);
    client.closeAllScreens();
    assertEquals(expectedName, slot.item().displayName());
  }

  @Test
  @DisplayName("The scrap box shows its name")
  void scrapBoxShowsItsName() {
    String item = "iron_scrap_box";
    placeBlock(modId("recharge_station"), modId("recharge_station"));
    client.setItemInSlot(0, modId(item));

    openMachineScreen();

    GuiSlot slot = slotWith(item);
    saveTooltipScreenshot(slot, item);
    client.closeAllScreens();
    assertEquals("Iron Scrap Box", slot.item().displayName());
  }

  private static GuiSlot slotWith(String item) {
    return client.menuSlots().stream()
        .filter(slot -> slot.item().item().equals(modId(item)))
        .findFirst()
        .orElseThrow();
  }

  private static void saveTooltipScreenshot(GuiSlot slot, String item) {
    client.hover(By.slot(Math.toIntExact(slot.index())));
    client.await(Until.ticksElapsed(5));
    client.saveScreenshot("tooltip_" + item);
  }
}
