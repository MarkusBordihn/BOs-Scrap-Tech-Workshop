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
import static org.junit.jupiter.api.Assertions.assertFalse;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameLog;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestArea;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ScreenClientTest extends ClientTestBase {

  private static final String SCREEN_PACKAGE = "de.markusbordihn.scraptechworkshop.client.screen.";
  private static final String FLOATING_COLLECTOR = modId("floating_scrap_collector");
  private static final String FILTER = modId("basic_scrap_filter");
  private static final String HOLO_PAD = modId("holo_pad_engineering_briefing_01");
  private static final String ESCAPE_KEY = "escape";
  private static final String RECIPE_BOOK_BUTTON =
      "net.minecraft.client.gui.components.ImageButton";
  private static final String[] UNLOCKING_ITEMS = {
    modId("metal_scrap"),
    modId("iron_scrap"),
    modId("tech_scrap"),
    "minecraft:piston",
    "minecraft:hopper",
    "minecraft:string"
  };

  private static void closeWithEscape(GameLog.Mark opening) {
    client.pressKey(ESCAPE_KEY);
    client.await(Until.noScreen());
    client.await(Until.ticksElapsed(5));
    List<String> exceptions =
        client.gameLog().linesSince(opening).stream()
            .filter(line -> line.contains("Exception"))
            .toList();
    assertEquals(List.of(), exceptions, "Exceptions in the log");
  }

  @AfterEach
  void closeScreens() {
    client.closeAllScreens();
  }

  @ParameterizedTest(name = "{0}")
  @DisplayName("The screen of a machine opens with a right-click and closes with Escape")
  @ValueSource(
      strings = {
        "recycler",
        "recharge_station",
        "scrap_wind_turbine",
        "basic_scrap_collector_station"
      })
  void machineScreenOpensAndCloses(String machine) {
    placeBlock(modId(machine), modId(machine));
    GameLog.Mark opening = client.gameLog().mark();

    openMachineScreen();

    assertFalse(client.menuSlots().isEmpty(), "The screen has no slots");
    client.saveScreenshot("screen_" + machine);
    closeWithEscape(opening);
  }

  @Test
  @DisplayName("The floating collector opens with a right-click, takes a filter and closes with Escape")
  void floatingCollectorScreenOpensAndCloses() {
    client.fill(
        TestArea.between(BLOCK_X - 1, FLOOR_Y, BLOCK_Z - 1, BLOCK_X + 1, FLOOR_Y, BLOCK_Z + 1),
        "minecraft:water");
    client.setBlock(
        BLOCK_X, FLOOR_Y, BLOCK_Z, FLOATING_COLLECTOR + "[waterlogged=true]");
    client.setItemInSlot(0, FILTER);
    client.equip("minecraft:air");
    client.await(Until.ticksElapsed(10));
    GameLog.Mark opening = client.gameLog().mark();

    client.openBlockScreen(BLOCK_X, FLOOR_Y, BLOCK_Z);
    quickMoveFromInventory(FILTER);

    client.awaitValue("no filter in the inventory", () -> client.itemCount(FILTER), count -> count == 0);
    client.saveScreenshot("screen_floating_scrap_collector");
    closeWithEscape(opening);
  }

  @Test
  @DisplayName("The holo pad opens with a right-click and closes with Escape")
  void holoPadScreenOpensAndCloses() {
    client.setItemInSlot(0, HOLO_PAD);
    client.equip(HOLO_PAD);
    client.lookAtPoint(BLOCK_X + 0.5, BLOCK_Y + 4.0, BLOCK_Z + 5.0);
    GameLog.Mark opening = client.gameLog().mark();

    client.useHeldItem();
    client.await(Until.screenInstanceOf(SCREEN_PACKAGE + "HoloPadScreen"));

    client.saveScreenshot("screen_holo_pad");
    closeWithEscape(opening);
  }

  @Test
  @DisplayName("The recipe book opens without errors after recipes of the mod were unlocked")
  void recipeBookOpensAfterUnlockingRecipes() {
    client.setBlock(BLOCK_X, BLOCK_Y, BLOCK_Z, "minecraft:crafting_table");
    for (int slot = 0; slot < UNLOCKING_ITEMS.length; slot++) {
      client.setItemInSlot(slot, UNLOCKING_ITEMS[slot]);
    }
    client.await(Until.ticksElapsed(20));
    GameLog.Mark opening = client.gameLog().mark();

    client.openBlockScreen(BLOCK_X, BLOCK_Y, BLOCK_Z);
    client.click(By.className(RECIPE_BOOK_BUTTON));
    client.await(Until.ticksElapsed(10));

    client.saveScreenshot("screen_recipe_book");
    closeWithEscape(opening);
  }
}
