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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameLog;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import java.util.List;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StartupClientTest extends ClientTestBase {

  private static final Pattern RESOURCE_PROBLEM =
      Pattern.compile(
          "Unable to load model|missing model for variant|Missing textures in model"
              + "|Exception loading blockstate|Missing sound for event|Unable to parse");

  @Test
  @DisplayName("The game starts with the mod and reaches a world")
  void reachesAWorldWithTheMod() {
    assertTrue(client.isModLoaded(MOD_ID), "The mod is not loaded");
    client.assertState(Until.worldLoaded(true), Until.playerAvailable(true));
    client.saveScreenshot("world");
  }

  @Test
  @DisplayName("The game log contains no missing models, textures or sounds of the mod")
  void loadsAllModelsTexturesAndSounds() {
    List<String> problems =
        client.gameLog().linesSince(new GameLog.Mark(0)).stream()
            .filter(line -> line.contains(MOD_ID))
            .filter(line -> RESOURCE_PROBLEM.matcher(line).find())
            .map(line -> line.replaceFirst("^.*?\\]: |^.*?\\) ", ""))
            .collect(
                Collectors.groupingBy(
                    line -> line.replaceFirst("#.*$", ""), TreeMap::new, Collectors.counting()))
            .entrySet()
            .stream()
            .map(problem -> problem.getValue() + "x " + problem.getKey())
            .toList();
    assertTrue(
        problems.isEmpty(),
        "Expected no resource problems but was:\n" + String.join("\n", problems));
  }
}
