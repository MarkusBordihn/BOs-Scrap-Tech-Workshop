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

import static org.junit.jupiter.api.Assertions.assertTrue;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.BlockFace;
import java.awt.image.BufferedImage;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BlockPlacementClientTest extends ClientTestBase {

  private static final int MINIMUM_BLOCK_PIXELS = 300;
  private static final int COLOR_TOLERANCE = 24;
  private static final int VIEW_YAW = 20;
  private static final int MAXIMUM_MISSING_TEXTURE_PIXELS = 20;
  private static final int STORAGE_SLOTS = 24;
  private static final int TICKS_BEFORE_CHARGING_ENDS = 1100;
  private static final String[] SCRAP_BOXES = {
    "alloy", "coil", "copper", "fastener", "gold", "iron", "metal", "crystal", "mineral", "bio",
    "fiber", "rubber", "wood", "ceramic", "glass", "insulation", "luminous", "plastic", "capacitor",
    "circuit", "energy_cell", "tech"
  };

  private static void lookPastTheBlock() {
    client.teleport(0.5, BLOCK_Y, 0.5, VIEW_YAW, 25);
    client.await(Until.chunksRendered());
    client.await(Until.settled(5));
  }

  private static BufferedImage captureScene() {
    lookPastTheBlock();
    return captureImage();
  }

  private static void assertRendered(String description, BufferedImage emptyScene) {
    BufferedImage scene = captureImage();
    int blockPixels = countBlockPixels(scene, emptyScene, false);
    int missingTexturePixels = countBlockPixels(scene, emptyScene, true);
    assertTrue(
        blockPixels >= MINIMUM_BLOCK_PIXELS,
        description + " is invisible, only " + blockPixels + " pixels changed");
    assertTrue(
        missingTexturePixels <= MAXIMUM_MISSING_TEXTURE_PIXELS,
        description + " shows the missing texture on " + missingTexturePixels + " pixels");
  }

  private static int countBlockPixels(
      BufferedImage scene, BufferedImage emptyScene, boolean onlyMissingTexture) {
    int blockPixels = 0;
    for (int x = 0; x < scene.getWidth() * 5 / 8; x++) {
      for (int y = 0; y < scene.getHeight() * 3 / 4; y++) {
        int color = scene.getRGB(x, y);
        if (isDifferent(color, emptyScene.getRGB(x, y))
            && (!onlyMissingTexture || isMissingTextureColor(color))) {
          blockPixels++;
        }
      }
    }
    return blockPixels;
  }

  // The light on the floor changes slightly around every placed block.
  private static boolean isDifferent(int color, int emptyColor) {
    return Math.abs((color >> 16 & 0xFF) - (emptyColor >> 16 & 0xFF)) > COLOR_TOLERANCE
        || Math.abs((color >> 8 & 0xFF) - (emptyColor >> 8 & 0xFF)) > COLOR_TOLERANCE
        || Math.abs((color & 0xFF) - (emptyColor & 0xFF)) > COLOR_TOLERANCE;
  }

  private static boolean isMissingTextureColor(int color) {
    int red = color >> 16 & 0xFF;
    int green = color >> 8 & 0xFF;
    int blue = color & 0xFF;
    return red > 90 && green < 8 && Math.abs(red - blue) < 8;
  }

  @ParameterizedTest(name = "{0}")
  @DisplayName("A placed block shows its model and texture")
  @CsvSource({
    "recycler, recycler",
    "recharge_station, recharge_station",
    "scrap_wind_turbine, scrap_wind_turbine",
    "basic_scrap_collector_station, basic_scrap_collector_station",
    "neon_tube, neon_tube",
    "replicant_test_lamp, replicant_test_lamp",
    "mixed_scrap_pile, scrap_pile",
    "metal_scrap_pile, scrap_pile",
    "tech_scrap_pile, scrap_pile",
    "holo_cube_introduction, holo_cube"
  })
  void placedBlockIsRendered(String item, String block) {
    BufferedImage emptyScene = captureScene();

    placeBlock(modId(item), modId(block));

    lookPastTheBlock();
    client.saveScreenshot("placed_" + item);
    assertRendered(item, emptyScene);
  }

  @Test
  @DisplayName("A floating scrap collector on water shows its model and texture")
  void floatingScrapCollectorIsRendered() {
    client.setBlock(BLOCK_X, FLOOR_Y, BLOCK_Z, "minecraft:water");
    BufferedImage emptyScene = captureScene();
    String collector = modId("floating_scrap_collector");
    client.setItemInSlot(0, collector);
    client.equip(collector);

    client.lookAtPoint(BLOCK_X + 0.5, FLOOR_Y + 0.85, BLOCK_Z + 0.5);
    client.await(Until.ticksElapsed(5));
    client.useHeldItem();

    boolean placedInWater =
        client.tryAwait(Until.blockState(BLOCK_X, FLOOR_Y, BLOCK_Z, collector));
    if (!placedInWater) {
      client.await(Until.blockState(BLOCK_X, BLOCK_Y, BLOCK_Z, collector));
    }
    client.clearInventory();
    lookPastTheBlock();
    client.saveScreenshot("placed_floating_scrap_collector");
    assertRendered("floating_scrap_collector", emptyScene);
  }

  @Test
  @DisplayName("All scrap boxes show their model and texture")
  void scrapBoxesAreRendered() {
    BufferedImage emptyScene = captureScene();
    for (int i = 0; i < SCRAP_BOXES.length; i++) {
      client.setBlock(
          i % 8 - 4, BLOCK_Y + i / 8, 5 + i / 8, modId(SCRAP_BOXES[i] + "_scrap_box"));
    }
    lookPastTheBlock();
    client.saveScreenshot("scrap_boxes");
    assertRendered("scrap boxes", emptyScene);
  }

  @Test
  @DisplayName("A collector station with full storage stays visible")
  void collectorStationWithFullStorageIsRendered() {
    BufferedImage emptyScene = captureScene();
    String station = modId("basic_scrap_collector_station");
    placeBlock(station, station);

    for (int slot = 1; slot <= STORAGE_SLOTS; slot++) {
      client.runCommand(
          "item replace block "
              + blockPosition()
              + " container."
              + slot
              + " with minecraft:dirt 64");
    }
    mergeBlockData("{Energy:5000}");
    client.await(
        Until.blockState(BLOCK_X, BLOCK_Y, BLOCK_Z, station, Map.of("state", "charging")));
    lookPastTheBlock();
    client.saveScreenshot("collector_station_charging");
    int chargingPixels = countBlockPixels(captureImage(), emptyScene, false);
    mergeBlockData("{StateTimer:" + TICKS_BEFORE_CHARGING_ENDS + "}");

    client.await(
        Until.blockState(BLOCK_X, BLOCK_Y, BLOCK_Z, station, Map.of("state", "no_storage")));
    lookPastTheBlock();
    client.saveScreenshot("collector_station_no_storage");
    int fullStoragePixels = countBlockPixels(captureImage(), emptyScene, false);
    openMachineScreen();
    client.saveScreenshot("collector_station_no_storage_screen");
    client.closeAllScreens();
    assertTrue(
        fullStoragePixels * 2 >= chargingPixels,
        "The collector station covers "
            + chargingPixels
            + " pixels while charging, but only "
            + fullStoragePixels
            + " pixels with full storage");
  }

  @Test
  @DisplayName("Placing against a side face turns the neon tube to the wall")
  void neonTubeCanBePlacedOnAWall() {
    client.setBlock(BLOCK_X, BLOCK_Y, BLOCK_Z + 1, "minecraft:smooth_stone");
    BufferedImage emptyScene = captureScene();
    String neonTube = modId("neon_tube");
    client.setItemInSlot(0, neonTube);
    client.equip(neonTube);

    client.useOnBlock(BLOCK_X, BLOCK_Y, BLOCK_Z + 1, BlockFace.NORTH);

    client.await(
        Until.blockState(BLOCK_X, BLOCK_Y, BLOCK_Z, neonTube, Map.of("face", "wall")));
    client.clearInventory();
    lookPastTheBlock();
    client.saveScreenshot("neon_tube_on_wall");
    assertRendered("neon_tube", emptyScene);
  }
}
