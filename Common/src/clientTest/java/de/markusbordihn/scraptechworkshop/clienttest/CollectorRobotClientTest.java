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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CollectorRobotClientTest extends ClientTestBase {

  private static final String STATION = modId("basic_scrap_collector_station");
  private static final int TICKS_BEFORE_CHARGING_ENDS = 1100;
  private static final int PORTAL_X = 2;
  private static final int PORTAL_Z = 0;
  private static final int PORTAL_COOLDOWN_TICKS = 20;
  private static final int ABOVE_THE_NETHER_ROOF = 200;
  private static final Duration TOO_SHORT_TO_WALK_OUT_OF_RADIUS = Duration.ofSeconds(2);
  private static final Duration DIMENSION_CHANGE_DURATION = Duration.ofSeconds(60);
  private static final Parameters ROBOT =
      Parameters.of("type", modId("collector_station_robot")).with("radius", 32);

  private static void sendTheRobotOut() {
    placeBlock(STATION, STATION);
    mergeBlockData("{Energy:5000}");
    client.await(
        Until.blockState(BLOCK_X, BLOCK_Y, BLOCK_Z, STATION, Map.of("state", "charging")));
    mergeBlockData("{StateTimer:" + TICKS_BEFORE_CHARGING_ENDS + "}");
    client.await(
        Until.blockState(BLOCK_X, BLOCK_Y, BLOCK_Z, STATION, Map.of("state", "collecting")));
    client.await(Until.entityPresent(ROBOT));
  }

  private static void assertRobotDisappearsWithTheStation() {
    client.setBlock(BLOCK_X, BLOCK_Y, BLOCK_Z, "minecraft:air");

    client.await(TOO_SHORT_TO_WALK_OUT_OF_RADIUS, Until.entityAbsent(ROBOT));
  }

  @Test
  @DisplayName("The robot disappears when its station is broken")
  void robotDisappearsWithItsStation() {
    sendTheRobotOut();
    client.saveScreenshot("collector_robot_out");

    assertRobotDisappearsWithTheStation();
  }

  @Test
  @DisplayName("The robot is back once after rejoining and disappears with its station")
  void robotReturnsAfterRejoining() {
    sendTheRobotOut();

    client.reopenWorld();
    client.await(Until.chunksRendered());
    client.await(Until.entityPresent(ROBOT));
    client.saveScreenshot("collector_robot_after_rejoining");

    assertEquals(1, countRobots(), "Robots after rejoining");
    assertRobotDisappearsWithTheStation();
  }

  @Test
  @DisplayName("The robot is there once after a visit to the Nether")
  void robotIsThereOnceAfterADimensionChange() {
    sendTheRobotOut();

    walkThroughAPortal(BLOCK_Y, "minecraft:the_nether");
    client.await(Until.entityAbsent(ROBOT));
    client.teleport(0.5, ABOVE_THE_NETHER_ROOF, 0.5);
    client.await(Until.chunksRendered());
    client.setBlock(PORTAL_X, ABOVE_THE_NETHER_ROOF - 1, PORTAL_Z, "minecraft:stone");
    walkThroughAPortal(ABOVE_THE_NETHER_ROOF, "minecraft:overworld");
    client.teleport(0.5, BLOCK_Y, 0.5, 0.0F, 25.0F);
    client.await(Until.chunksRendered());
    client.await(Until.entityPresent(ROBOT));
    client.saveScreenshot("collector_robot_after_the_nether");

    assertEquals(1, countRobots(), "Robots after the dimension change");
    assertRobotDisappearsWithTheStation();
  }

  private static void walkThroughAPortal(int portalY, String dimension) {
    client.setBlock(PORTAL_X, portalY, PORTAL_Z, "minecraft:nether_portal[axis=x]");
    client.await(Until.ticksElapsed(PORTAL_COOLDOWN_TICKS));
    client.teleport(PORTAL_X + 0.5, portalY, PORTAL_Z + 0.5);
    client.await(DIMENSION_CHANGE_DURATION, Until.dimension(dimension));
    client.await(Until.chunksRendered());
  }

  private static int countRobots() {
    return client.state().entitiesGet(ROBOT).entities().size();
  }
}
