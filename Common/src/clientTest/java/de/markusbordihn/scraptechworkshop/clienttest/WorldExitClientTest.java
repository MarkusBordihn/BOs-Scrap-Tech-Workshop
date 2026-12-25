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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameLog;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.BlockFace;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class WorldExitClientTest extends ClientTestBase {

  private static final String SHORTEST_HOLO_PAD = modId("holo_pad_engineering_briefing_01");
  private static final String INTRODUCTION_CUBE = modId("holo_cube_introduction");
  private static final By REPLAY_BUTTON =
      By.translationKey("gui.scrap_tech_workshop.holo_pad.replay");
  private static final Pattern PLAYBACK_COMPLETED = Pattern.compile("Hololog playback completed");
  private static final Pattern VOICE_OVER_STARTED = Pattern.compile("Started voice-over playback");
  private static final Duration PLAYBACK_DURATION = Duration.ofMinutes(3);

  @Test
  @Timeout(value = 8, unit = TimeUnit.MINUTES)
  @DisplayName("Leaving the world after two replays on a HoloPad causes no exception")
  void leavingAfterTwoReplaysCausesNoException() {
    client.setItemInSlot(0, SHORTEST_HOLO_PAD);
    client.equip(SHORTEST_HOLO_PAD);
    client.lookAtPoint(BLOCK_X + 0.5, BLOCK_Y + 4.0, BLOCK_Z + 5.0);
    GameLog.Mark playback = client.gameLog().mark();
    client.useHeldItem();
    for (int replay = 0; replay < 2; replay++) {
      client.awaitLogLine(playback, PLAYBACK_COMPLETED, PLAYBACK_DURATION);
      client.await(Until.ticksElapsed(5));
      client.saveScreenshot("holo_pad_completed");
      playback = client.gameLog().mark();
      client.click(REPLAY_BUTTON);
      client.awaitLogLine(playback, VOICE_OVER_STARTED);
    }
    client.closeAllScreens();

    assertWorldCanBeLeft();
  }

  @Test
  @DisplayName("Leaving the world while two cubes play causes no exception")
  void leavingWhileTwoCubesPlayCausesNoException() {
    for (int offset : new int[] {-1, 1}) {
      GameLog.Mark playback = client.gameLog().mark();
      client.setItemInSlot(0, INTRODUCTION_CUBE);
      client.equip(INTRODUCTION_CUBE);
      client.useOnBlock(BLOCK_X + offset, FLOOR_Y, BLOCK_Z, BlockFace.UP);
      client.awaitLogLine(playback, VOICE_OVER_STARTED);
    }
    client.saveScreenshot("two_cubes_playing");

    assertWorldCanBeLeft();
  }

  private static void assertWorldCanBeLeft() {
    GameLog.Mark leaving = client.gameLog().mark();

    assertDoesNotThrow(
        () -> client.reopenWorld(),
        () -> "The world could not be left, exceptions in the log: " + exceptionsSince(leaving));

    client.await(Until.chunksRendered());
    client.saveScreenshot("after_rejoining");
    List<String> exceptions = exceptionsSince(leaving);
    assertTrue(exceptions.isEmpty(), "Exceptions while leaving the world: " + exceptions);
  }

  private static List<String> exceptionsSince(GameLog.Mark mark) {
    return client.gameLog().linesSince(mark).stream()
        .filter(line -> line.contains("ConcurrentModificationException"))
        .toList();
  }
}
