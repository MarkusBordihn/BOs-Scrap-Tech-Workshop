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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameLog;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class HoloPadClientTest extends ClientTestBase {

  private static final String FIRST_TUTORIAL_HOLO_PAD =
      modId("holo_pad_scavenging_field_briefing_01");
  private static final String HOLO_PAD_SCREEN =
      "de.markusbordihn.scraptechworkshop.client.screen.HoloPadScreen";
  private static final String TUTORIAL_REWARD = "minecraft:cookie";
  private static final Pattern PLAYBACK_STARTED =
      Pattern.compile("Started hololog playback for: .*scavenging_field_briefing_01");
  private static final Pattern VOICE_OVER_STARTED = Pattern.compile("Started voice-over playback");
  private static final int VISIBLE_TEXT_TICKS = 100;
  private static final String SHORTEST_HOLO_PAD = modId("holo_pad_engineering_briefing_01");
  private static final By REPLAY_BUTTON =
      By.translationKey("gui.scrap_tech_workshop.holo_pad.replay");
  private static final By CLOSE_BUTTON =
      By.translationKey("gui.scrap_tech_workshop.holo_pad.close");
  private static final Pattern PLAYBACK_COMPLETED = Pattern.compile("Hololog playback completed");
  private static final Duration PLAYBACK_DURATION = Duration.ofMinutes(3);
  private static final int WINDOW_CHANGE_TICKS = 40;

  @Test
  @DisplayName("A right-click with the first HoloPad plays it and continues the tutorial")
  void firstHoloPadPlaysAndContinuesTheTutorial() {
    client.setItemInSlot(0, FIRST_TUTORIAL_HOLO_PAD);
    client.equip(FIRST_TUTORIAL_HOLO_PAD);
    client.lookAtPoint(BLOCK_X + 0.5, BLOCK_Y + 4.0, BLOCK_Z + 5.0);
    GameLog.Mark playback = client.gameLog().mark();

    client.useHeldItem();

    client.await(Until.screenInstanceOf(HOLO_PAD_SCREEN));
    client.awaitLogLine(playback, PLAYBACK_STARTED);
    client.awaitLogLine(playback, VOICE_OVER_STARTED);
    client.await(Until.itemCount(TUTORIAL_REWARD, 3));
    client.await(Until.ticksElapsed(VISIBLE_TEXT_TICKS));
    client.saveScreenshot("holo_pad_playing");
    client.closeAllScreens();
  }

  @Test
  @Timeout(value = 4, unit = TimeUnit.MINUTES)
  @DisplayName("The buttons after a playback survive a change of the window size")
  void buttonsSurviveAChangeOfTheWindowSize() {
    client.setItemInSlot(0, SHORTEST_HOLO_PAD);
    client.equip(SHORTEST_HOLO_PAD);
    client.lookAtPoint(BLOCK_X + 0.5, BLOCK_Y + 4.0, BLOCK_Z + 5.0);
    GameLog.Mark playback = client.gameLog().mark();
    client.useHeldItem();
    client.awaitLogLine(playback, PLAYBACK_COMPLETED, PLAYBACK_DURATION);
    client.await(Until.ticksElapsed(5));
    assertTrue(client.isVisible(REPLAY_BUTTON), "No replay button after the playback");

    client.window().set(Parameters.of("state", "maximized"));
    try {
      client.await(Until.ticksElapsed(WINDOW_CHANGE_TICKS));
      client.saveScreenshot("holo_pad_completed_maximized");
      assertTrue(
          client.isVisible(REPLAY_BUTTON), "The replay button is gone after maximizing the window");
      assertTrue(
          client.isVisible(CLOSE_BUTTON), "The close button is gone after maximizing the window");
    } finally {
      client.window().reset();
      client.closeAllScreens();
    }
  }
}
