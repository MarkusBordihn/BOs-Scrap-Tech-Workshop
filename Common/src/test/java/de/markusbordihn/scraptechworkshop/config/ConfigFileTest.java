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

package de.markusbordihn.scraptechworkshop.config;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.markusbordihn.scraptechworkshop.Constants;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ConfigFileTest {

  @TempDir private Path configDirectory;

  @BeforeEach
  void useTemporaryDirectory() {
    Constants.CONFIG_DIR = this.configDirectory;
    Config.prepareConfiguration();
    RecyclerConfig.processTime = RecyclerConfig.DEFAULT_PROCESS_TIME;
    RecyclerConfig.deniedItems = Set.of();
  }

  private Path writeConfigFile(String fileName, String... lines) throws IOException {
    Path configFile = this.configFile(fileName);
    Files.createDirectories(configFile.getParent());
    return Files.write(configFile, List.of(lines));
  }

  private Path configFile(String fileName) {
    return this.configDirectory.resolve(Constants.MOD_ID).resolve(fileName);
  }

  @Test
  @DisplayName("Reads the values of the file")
  void readsTheValues() throws IOException {
    this.writeConfigFile(
        RecyclerConfig.CONFIG_FILE_NAME, "processTime=1234", "deniedItems=minecraft:dirt");

    RecyclerConfig.registerConfig();

    assertAll(
        () -> assertEquals(1234, RecyclerConfig.processTime),
        () -> assertEquals(Set.of("minecraft:dirt"), RecyclerConfig.deniedItems));
  }

  @Test
  @DisplayName("Adds missing options and keeps the existing ones")
  void addsMissingOptions() throws IOException {
    Path configFile =
        this.writeConfigFile(RecyclerConfig.CONFIG_FILE_NAME, "processTime=1234");

    RecyclerConfig.registerConfig();

    String fileContent = Files.readString(configFile);
    assertAll(
        () -> assertTrue(fileContent.contains("processTime=1234"), fileContent),
        () -> assertTrue(fileContent.contains("byproductMode="), fileContent));
  }

  @Test
  @DisplayName("A file of version 1.2.0 with the energy options still loads")
  void loadsAFileWithTheEnergyOptions() throws IOException {
    Path configFile =
        this.writeConfigFile(
            RecyclerConfig.CONFIG_FILE_NAME,
            "enableEnergy=true",
            "energyPerOperation=50",
            "processTime=1234",
            "deniedItems=minecraft:dirt");

    RecyclerConfig.registerConfig();

    String fileContent = Files.readString(configFile);
    assertAll(
        () -> assertEquals(1234, RecyclerConfig.processTime),
        () -> assertEquals(Set.of("minecraft:dirt"), RecyclerConfig.deniedItems),
        () -> assertTrue(fileContent.contains("processTime=1234"), fileContent));
  }

  @Test
  @DisplayName("A value that is not a number falls back to a valid one")
  void ignoresInvalidNumbers() throws IOException {
    this.writeConfigFile(CollectorStationConfig.CONFIG_FILE_NAME, "checkInterval=often");

    CollectorStationConfig.registerConfig();

    assertEquals(CollectorStationConfig.DEFAULT_CHECK_INTERVAL, CollectorStationConfig.checkInterval);
  }

  @Test
  @DisplayName("A file that cannot be read is not replaced by the defaults")
  void keepsAnUnreadableFile() throws IOException {
    Path configFile =
        this.writeConfigFile(
            RecyclerConfig.CONFIG_FILE_NAME, "deniedItems=\\user", "processTime=1234");

    RecyclerConfig.registerConfig();

    String fileContent = Files.readString(configFile);
    assertTrue(
        fileContent.contains("processTime=1234"),
        "The setting processTime=1234 of the owner is gone, the file is now:\n" + fileContent);
  }

  @Test
  @DisplayName("An item that is listed twice does not clear the list")
  void keepsAListWithADuplicate() throws IOException {
    Path configFile =
        this.writeConfigFile(
            RecyclerConfig.CONFIG_FILE_NAME,
            "deniedItems=minecraft:dirt,minecraft:stone,minecraft:dirt");

    RecyclerConfig.registerConfig();

    String fileContent = Files.readString(configFile);
    assertAll(
        () ->
            assertEquals(
                Set.of("minecraft:dirt", "minecraft:stone"), RecyclerConfig.deniedItems),
        () -> assertTrue(fileContent.contains("stone"), "Stone is gone from:\n" + fileContent));
  }

  @ParameterizedTest
  @DisplayName("The recycler gets a usable progress interval, zero crashes the server")
  @ValueSource(ints = {0, -5})
  void limitsTheProgressInterval(int configuredValue) throws IOException {
    this.writeConfigFile(
        RecyclerConfig.CONFIG_FILE_NAME, "progressUpdateInterval=" + configuredValue);

    RecyclerConfig.registerConfig();

    assertAtLeastOne("progressUpdateInterval", RecyclerConfig.progressUpdateInterval);
  }

  @ParameterizedTest
  @DisplayName("The recycler gets a usable process time")
  @ValueSource(ints = {0, -5})
  void limitsTheProcessTime(int configuredValue) throws IOException {
    this.writeConfigFile(RecyclerConfig.CONFIG_FILE_NAME, "processTime=" + configuredValue);

    RecyclerConfig.registerConfig();

    assertAtLeastOne("processTime", RecyclerConfig.processTime);
  }

  @ParameterizedTest
  @DisplayName("Scrap piles get a usable decay chance, zero crashes the server")
  @ValueSource(ints = {0, -5})
  void limitsTheDecayChance(int configuredValue) throws IOException {
    this.writeConfigFile(ScrapPileConfig.CONFIG_FILE_NAME, "decay_chance=" + configuredValue);

    ScrapPileConfig.registerConfig();

    assertAtLeastOne("decay_chance", ScrapPileConfig.decayChance);
  }

  @Test
  @DisplayName("A negative weight of a scrap becomes zero, it crashes the server")
  void limitsTheScrapWeight() throws IOException {
    this.writeConfigFile(ScrapPileConfig.CONFIG_FILE_NAME, "luminous_scrap_weight=-5");

    int defaultWeight = ScrapPileConfig.luminousScrapWeight;
    try {
      ScrapPileConfig.registerConfig();

      assertEquals(0, ScrapPileConfig.luminousScrapWeight);
    } finally {
      ScrapPileConfig.luminousScrapWeight = defaultWeight;
    }
  }

  @ParameterizedTest
  @DisplayName("The collector station gets a usable check interval, zero deletes its content")
  @ValueSource(ints = {0, -5})
  void limitsTheCheckInterval(int configuredValue) throws IOException {
    this.writeConfigFile(
        CollectorStationConfig.CONFIG_FILE_NAME, "checkInterval=" + configuredValue);

    CollectorStationConfig.registerConfig();

    assertAtLeastOne("checkInterval", CollectorStationConfig.checkInterval);
  }

  @ParameterizedTest(name = "{0} becomes {1}")
  @DisplayName("The energy per cycle never exceeds what the collector station can store")
  @CsvSource({"-5, 0", "100, 100", "5000, 4990"})
  void limitsTheEnergyPerCycle(int configuredValue, int expectedValue) throws IOException {
    this.writeConfigFile(
        CollectorStationConfig.CONFIG_FILE_NAME, "energyPerCycle=" + configuredValue);

    CollectorStationConfig.registerConfig();

    assertEquals(expectedValue, CollectorStationConfig.energyPerCycle);
  }

  @ParameterizedTest(name = "{0} becomes {1}")
  @DisplayName("The size of a scrap pile stays in the documented range of 1 to 4")
  @CsvSource({"0, 1", "3, 3", "9, 4"})
  void limitsThePileSize(int configuredValue, int expectedValue) throws IOException {
    this.writeConfigFile(ScrapPileConfig.CONFIG_FILE_NAME, "max_size=" + configuredValue);

    ScrapPileConfig.registerConfig();

    assertEquals(expectedValue, ScrapPileConfig.maxSize);
  }

  @ParameterizedTest(name = "{0} becomes {1}")
  @DisplayName("The reach of the multitool stays between 1 and 10")
  @CsvSource({"0, 1", "7, 7", "99, 10"})
  void limitsTheMultitoolReach(int configuredValue, int expectedValue) throws IOException {
    this.writeConfigFile(
        MultitoolConfig.CONFIG_FILE_NAME, "raycastDistance=" + configuredValue);

    MultitoolConfig.registerConfig();

    assertEquals(expectedValue, MultitoolConfig.raycastDistance);
  }

  private static void assertAtLeastOne(String option, int value) {
    assertTrue(value >= 1, option + ": expected at least 1 but was " + value);
  }
}
