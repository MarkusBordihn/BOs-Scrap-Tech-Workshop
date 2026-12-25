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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientBuilder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameLog;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.BlockFace;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestArea;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WorldSetup;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WorldType;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiBounds;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiSlot;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.RegisterExtension;

abstract class ClientTestBase {

  static final String MOD_ID = "scrap_tech_workshop";
  static final int FLOOR_Y = 99;
  static final int BLOCK_X = 0;
  static final int BLOCK_Y = FLOOR_Y + 1;
  static final int BLOCK_Z = 3;
  static final int ENERGY_BAR_HEIGHT = 60;
  static final int BAR_TOLERANCE = 1;

  private static final int ENERGY_BAR_BELOW_BATTERY_SLOT = 44;
  private static final int UNSHADED_BAR_COLUMN = 10;
  private static final String WORLD_SETUP_CAPABILITY = "world.setup";
  private static final long BLOCK_ENTITY_SYNC_TICKS = 10;
  private static final Pattern BLOCK_DATA = Pattern.compile("server value (\\d+)");

  @RegisterExtension
  static final GameClientExtension client =
      GameClientExtension.shared(ClientTestBase::configureLaunch);

  private static GameClientBuilder configureLaunch(GameClientBuilder builder) {
    return builder
        .withSuiteName("Scrap Tech Workshop")
        .withWindowSize(1280, 720)
        .withGuiScale(2)
        .withAllowedCommands("data", "item", "tellraw")
        .withWorld(WorldSetup.creative().withType(WorldType.VOID))
        .withRenderSettings(Parameters.of("clouds", "off"));
  }

  static String modId(String path) {
    return MOD_ID + ":" + path;
  }

  static void placeBlock(String item, String block) {
    client.setItemInSlot(0, item);
    client.equip(item);
    client.useOnBlock(BLOCK_X, FLOOR_Y, BLOCK_Z, BlockFace.UP);
    client.await(Until.blockState(BLOCK_X, BLOCK_Y, BLOCK_Z, block));
    client.clearInventory();
    client.await(Until.ticksElapsed(BLOCK_ENTITY_SYNC_TICKS));
  }

  static void mergeBlockData(String data) {
    client.runCommand("data merge block " + blockPosition() + " " + data);
    client.await(Until.ticksElapsed(BLOCK_ENTITY_SYNC_TICKS));
  }

  static int serverBlockData(String path) {
    GameLog.Mark mark = client.gameLog().mark();
    client.runCommand(
        "tellraw @s [\"server value \",{\"nbt\":\""
            + path
            + "\",\"block\":\""
            + blockPosition()
            + "\"}]");
    Matcher matcher = BLOCK_DATA.matcher(client.awaitLogLine(mark, BLOCK_DATA));
    if (!matcher.find()) {
      throw new IllegalStateException("No block data for " + path);
    }

    return Integer.parseInt(matcher.group(1));
  }

  static String blockPosition() {
    return BLOCK_X + " " + BLOCK_Y + " " + BLOCK_Z;
  }

  static void openMachineScreen() {
    client.openBlockScreen(BLOCK_X, BLOCK_Y, BLOCK_Z);
    client.await(Until.ticksElapsed(BLOCK_ENTITY_SYNC_TICKS));
  }

  static void quickMoveFromInventory(String item) {
    GuiSlot inventorySlot =
        client.menuSlots().stream()
            .filter(slot -> slot.item().item().equals(item))
            .findFirst()
            .orElseThrow(() -> new AssertionError("No slot with " + item));
    client.quickMoveSlot(Math.toIntExact(inventorySlot.index()));
  }

  static void giveChargedCell(String cell, int energy, int capacity) {
    client.runCommand(
        "item replace entity @s inventory.0 with "
            + modId(cell)
            + "{Damage:"
            + (capacity - energy)
            + "}");
    client.await(Until.itemCount(modId(cell), 1));
  }

  static BufferedImage captureImage() {
    try {
      return ImageIO.read(new ByteArrayInputStream(client.screenshot().imageBytes()));
    } catch (IOException e) {
      throw new UncheckedIOException("Unable to read the screenshot", e);
    }
  }

  static int shownBarHeight(GuiBounds batterySlot) {
    BufferedImage image = captureImage();
    int column = Math.toIntExact(batterySlot.x()) + UNSHADED_BAR_COLUMN;
    int top = Math.toIntExact(batterySlot.y()) + ENERGY_BAR_BELOW_BATTERY_SLOT;
    int filledPixels = 0;
    for (int y = top; y < top + ENERGY_BAR_HEIGHT; y++) {
      if (isColored(image.getRGB(column, y))) {
        filledPixels++;
      }
    }
    return filledPixels;
  }

  static boolean isColored(int color) {
    int red = color >> 16 & 0xFF;
    int green = color >> 8 & 0xFF;
    int blue = color & 0xFF;
    return red != green || green != blue;
  }

  @BeforeEach
  void prepareScene() {
    client.awaitCapability(WORLD_SETUP_CAPABILITY);
    client.fill(TestArea.between(-5, BLOCK_Y, -2, 5, BLOCK_Y + 5, 9), "minecraft:air");
    client.fill(TestArea.between(-5, FLOOR_Y, -2, 5, FLOOR_Y, 9), "minecraft:smooth_stone");
    client.clearInventory();
    client.teleport(0.5, BLOCK_Y, 0.5, 0, 25);
    client.await(Until.chunksRendered());
  }
}
