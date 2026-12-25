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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestArea;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FloatingCollectorClientTest extends ClientTestBase {

  private static final String COLLECTOR = modId("floating_scrap_collector");
  private static final int POOL_BOTTOM_Y = FLOOR_Y - 4;
  private static final double WATER_SURFACE_Y = FLOOR_Y + 0.88;

  private static void placeOnTheWaterInSurvival(String screenshot) {
    client.setItemInSlot(0, COLLECTOR);
    client.equip(COLLECTOR);
    try (GameClient.TemporaryChange survival = client.setGameMode(GameMode.SURVIVAL)) {
      client.lookAtPoint(0.5, WATER_SURFACE_Y, 1.3);
      client.await(Until.ticksElapsed(5));
      client.useHeldItem();
      client.await(Until.blockState(0, FLOOR_Y, 1, COLLECTOR));
      client.await(Until.ticksElapsed(10));
      client.await(Until.chunksRendered());
      client.await(Until.settled(5));
      client.saveScreenshot(screenshot);
      assertEquals(0, client.itemCount(COLLECTOR), "Collectors left in the inventory");
    }
  }

  @AfterEach
  void removePool() {
    client.fill(TestArea.between(-3, POOL_BOTTOM_Y, 0, 3, FLOOR_Y, 6), "minecraft:air");
  }

  @Test
  @DisplayName("A right-click on open water places the collector on the surface")
  void collectorIsPlacedOnOpenWater() {
    client.fill(TestArea.between(-3, POOL_BOTTOM_Y, 0, 3, FLOOR_Y, 6), "minecraft:smooth_stone");
    client.fill(TestArea.between(-2, POOL_BOTTOM_Y + 1, 1, 2, FLOOR_Y, 5), "minecraft:water");

    placeOnTheWaterInSurvival("collector_on_open_water");
  }

  @Test
  @DisplayName("Aiming at the ground of shallow water places the collector on the surface")
  void collectorIsPlacedAboveTheGround() {
    client.fill(TestArea.between(-3, POOL_BOTTOM_Y, 0, 3, FLOOR_Y, 6), "minecraft:smooth_stone");
    client.fill(TestArea.between(-2, FLOOR_Y - 1, 1, 2, FLOOR_Y, 5), "minecraft:water");

    placeOnTheWaterInSurvival("collector_on_shallow_water");
  }
}
