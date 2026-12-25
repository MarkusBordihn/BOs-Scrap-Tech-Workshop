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

package de.markusbordihn.scraptechworkshop.language;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.data.collectorstation.CollectorStationStatus;
import de.markusbordihn.scraptechworkshop.data.energy.EnergyFlowStatus;
import de.markusbordihn.scraptechworkshop.data.energy.ExternalEnergyFlowStatus;
import de.markusbordihn.scraptechworkshop.data.scrap.ScrapType;
import de.markusbordihn.scraptechworkshop.entity.hololog.HoloLogHumanoidEntity;
import de.markusbordihn.scraptechworkshop.entity.robot.collectorstationrobot.CollectorStationRobotEntity;
import de.markusbordihn.scraptechworkshop.entity.robot.collectorstationrobot.CollectorStationRobotStaticEntity;
import de.markusbordihn.scraptechworkshop.entity.robot.scraprobot.MixedScrapRobotEntity;
import de.markusbordihn.scraptechworkshop.item.ScrapPileBlockItem;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class LanguageFileTest {

  private static Set<String> translationKeys(String language) throws IOException {
    String path = "/assets/" + Constants.MOD_ID + "/lang/" + language + ".json";
    try (InputStream inputStream = LanguageFileTest.class.getResourceAsStream(path);
        InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
      return new TreeSet<>(new Gson().fromJson(reader, JsonObject.class).keySet());
    }
  }

  private static void assertTranslated(String translationKey) throws IOException {
    assertTrue(
        translationKeys("en_us").contains(translationKey),
        "Missing in en_us.json, the player sees the raw key: " + translationKey);
  }

  @Test
  @DisplayName("English and German have the same keys")
  void languagesHaveTheSameKeys() throws IOException {
    Set<String> missingInGerman = translationKeys("en_us");
    missingInGerman.removeAll(translationKeys("de_de"));
    Set<String> missingInEnglish = translationKeys("de_de");
    missingInEnglish.removeAll(translationKeys("en_us"));

    assertEquals(Set.of(), missingInGerman, "Missing in de_de.json");
    assertEquals(Set.of(), missingInEnglish, "Missing in en_us.json");
  }

  @ParameterizedTest
  @DisplayName("Every status of the collector station has a text")
  @EnumSource(CollectorStationStatus.class)
  void collectorStationStatusHasAText(CollectorStationStatus status) throws IOException {
    assertTranslated(
        Constants.GUI_PREFIX + "collector_station.status." + status.getSerializedName());
  }

  @ParameterizedTest
  @DisplayName("Every battery status of the energy tab has a text")
  @EnumSource(EnergyFlowStatus.class)
  void batteryStatusHasAText(EnergyFlowStatus status) throws IOException {
    assertTranslated(
        Constants.GUI_PREFIX + "energy_tab.battery." + status.name().toLowerCase(Locale.ROOT));
  }

  @ParameterizedTest
  @DisplayName("Every external status of the energy tab has a text")
  @EnumSource(ExternalEnergyFlowStatus.class)
  void externalStatusHasAText(ExternalEnergyFlowStatus status) throws IOException {
    assertTranslated(
        Constants.GUI_PREFIX + "energy_tab.external." + status.name().toLowerCase(Locale.ROOT));
  }

  @ParameterizedTest
  @DisplayName("Every scrap box has a description")
  @EnumSource(ScrapType.class)
  void scrapBoxHasADescription(ScrapType scrapType) throws IOException {
    assertTranslated(
        "block." + Constants.MOD_ID + "." + scrapType.getBlockId() + ".description");
  }

  @ParameterizedTest
  @DisplayName("Every scrap pile has a name")
  @ValueSource(
      strings = {
        ScrapPileBlockItem.MIXED_ID,
        ScrapPileBlockItem.METAL_ID,
        ScrapPileBlockItem.TECH_ID
      })
  void scrapPileHasAName(String itemId) throws IOException {
    assertTranslated(Constants.ITEM_PREFIX + itemId);
  }

  @ParameterizedTest
  @DisplayName("Every entity has a name")
  @ValueSource(
      strings = {
        HoloLogHumanoidEntity.ID,
        CollectorStationRobotEntity.ID,
        CollectorStationRobotStaticEntity.ID,
        MixedScrapRobotEntity.ID
      })
  void entityHasAName(String entityId) throws IOException {
    assertTranslated("entity." + Constants.MOD_ID + "." + entityId);
  }
}
