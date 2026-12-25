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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.BlockPosition;
import java.awt.image.BufferedImage;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class HoloCubeClientTest extends ClientTestBase {

  private static final String HOLO_CUBE = modId("holo_cube");
  private static final String INTRODUCTION_CUBE = modId("holo_cube_introduction");
  private static final int MINIMUM_HOLOGRAM_PIXELS = 1500;
  private static final Duration INTRODUCTION_DURATION = Duration.ofSeconds(180);

  private static void awaitStatus(String status, Duration timeout) {
    client.await(
        timeout,
        Until.blockState(BLOCK_X, BLOCK_Y, BLOCK_Z, HOLO_CUBE, Map.of("status", status)));
  }

  private static int changedPixelsAboveTheCube(BufferedImage before, BufferedImage after) {
    int changedPixels = 0;
    for (int x = before.getWidth() * 2 / 5; x < before.getWidth() * 3 / 5; x++) {
      for (int y = 0; y < before.getHeight() / 2; y++) {
        if (before.getRGB(x, y) != after.getRGB(x, y)) {
          changedPixels++;
        }
      }
    }
    return changedPixels;
  }

  @Test
  @DisplayName("The introduction cube shows its hologram and its text")
  void introductionShowsHologramAndText() {
    client.clearChat();
    client.equip("minecraft:air");
    BufferedImage emptyScene = captureImage();

    placeBlock(INTRODUCTION_CUBE, HOLO_CUBE);

    awaitStatus("playing", Duration.ofSeconds(10));
    client.await(Until.chatMessage("Hololog"));
    client.saveScreenshot("holo_cube_playing");
    int hologramPixels = changedPixelsAboveTheCube(emptyScene, captureImage());
    assertTrue(
        hologramPixels >= MINIMUM_HOLOGRAM_PIXELS,
        "No hologram above the cube, only " + hologramPixels + " pixels changed");
  }

  @Test
  @DisplayName("A click on a playing cube ends the playback")
  void clickEndsThePlayback() {
    placeBlock(INTRODUCTION_CUBE, HOLO_CUBE);
    awaitStatus("playing", Duration.ofSeconds(10));

    client.lookAtPoint(BLOCK_X + 0.5, BLOCK_Y + 0.2, BLOCK_Z + 0.5);
    client.await(Until.targetBlockAt(new BlockPosition(BLOCK_X, BLOCK_Y, BLOCK_Z)));
    client.useHeldItem();

    awaitStatus("ready", Duration.ofSeconds(10));
    client.await(Until.ticksElapsed(10));
    client.saveScreenshot("holo_cube_stopped");
  }

  @Test
  @DisplayName("A cube stored as playing by an older version does not start by itself")
  void cubeStoredAsPlayingDoesNotStart() {
    client.clearChat();
    client.setBlock(BLOCK_X, BLOCK_Y, BLOCK_Z, HOLO_CUBE + "[status=playing]");

    awaitStatus("ready", Duration.ofSeconds(10));
    assertFalse(
        client.tryAwait(Duration.ofSeconds(3), Until.chatMessage("Hololog")),
        "The stored cube started its playback");
  }

  @Test
  @Timeout(value = 5, unit = TimeUnit.MINUTES)
  @DisplayName("A finished playback stays finished after rejoining the world")
  void finishedPlaybackStaysFinishedAfterRejoining() {
    placeBlock(INTRODUCTION_CUBE, HOLO_CUBE);
    awaitStatus("playing", Duration.ofSeconds(10));
    awaitStatus("ready", INTRODUCTION_DURATION);
    client.await(Until.ticksElapsed(20));

    client.reopenWorld();
    client.await(Until.chunksRendered());

    client.saveScreenshot("holo_cube_after_rejoining");
    assertFalse(
        client.tryAwait(
            Duration.ofSeconds(3),
            Until.blockState(BLOCK_X, BLOCK_Y, BLOCK_Z, HOLO_CUBE, Map.of("status", "playing"))),
        "The cube was ready before leaving the world and plays again after rejoining");
  }
}
