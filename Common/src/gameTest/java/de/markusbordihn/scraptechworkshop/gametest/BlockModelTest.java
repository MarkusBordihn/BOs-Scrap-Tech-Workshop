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

package de.markusbordihn.scraptechworkshop.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.registry.block.CollectorStationBlockRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public final class BlockModelTest {

  private static final String ASSETS_PATH = "/assets/" + Constants.MOD_ID + "/";
  private static final Set<String> PROPERTIES_WITHOUT_OWN_MODEL = Set.of("facing", "waterlogged");

  private BlockModelTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void everyBlockStateHasAModel(GameTestHelper helper) {
    Map<String, Integer> affectedStates = new TreeMap<>();
    for (Block block : BuiltInRegistries.BLOCK) {
      ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(block);
      if (!blockId.getNamespace().equals(Constants.MOD_ID)) {
        continue;
      }

      JsonObject blockStateFile = readAsset("blockstates/" + blockId.getPath() + ".json");
      for (BlockState blockState : block.getStateDefinition().getPossibleStates()) {
        if (blockState.getRenderShape() != RenderShape.MODEL) {
          continue;
        }

        List<String> models = findModels(blockStateFile, blockState);
        if (models.isEmpty()) {
          affectedStates.merge(
              "no model for " + shortName(blockState), 1, Integer::sum);
        }
        for (String model : models) {
          if (!hasModelFile(model)) {
            affectedStates.merge(
                blockId.getPath() + " uses the missing model " + model, 1, Integer::sum);
          }
        }
      }
    }
    GameTestHelpers.assertTrue(
        helper, "Problem and number of block states: " + affectedStates, affectedStates.isEmpty());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void collectorStationShowsOneModelPerState(GameTestHelper helper) {
    Block station = CollectorStationBlockRegistry.BASIC_SCRAP_COLLECTOR_STATION_BLOCK;
    JsonObject blockStateFile =
        readAsset("blockstates/" + BuiltInRegistries.BLOCK.getKey(station).getPath() + ".json");
    Map<String, List<String>> overlappingModels = new TreeMap<>();
    for (BlockState blockState : station.getStateDefinition().getPossibleStates()) {
      List<String> models = findModels(blockStateFile, blockState);
      if (models.size() > 1) {
        overlappingModels.put(shortName(blockState), models);
      }
    }
    GameTestHelpers.assertTrue(
        helper, "Several models at once: " + overlappingModels, overlappingModels.isEmpty());
    helper.succeed();
  }

  private static List<String> findModels(JsonObject blockStateFile, BlockState blockState) {
    List<String> models = new ArrayList<>();
    if (blockStateFile.has("variants")) {
      GsonHelper.getAsJsonObject(blockStateFile, "variants")
          .entrySet()
          .forEach(
              variant -> {
                if (matchesVariant(blockState, variant.getKey())) {
                  models.add(modelOf(variant.getValue()));
                }
              });
      return models;
    }

    for (JsonElement part : GsonHelper.getAsJsonArray(blockStateFile, "multipart")) {
      JsonObject conditions = GsonHelper.getAsJsonObject(part.getAsJsonObject(), "when");
      boolean matches =
          conditions.entrySet().stream()
              .allMatch(
                  condition ->
                      hasValue(blockState, condition.getKey(), condition.getValue().getAsString()));
      if (matches) {
        models.add(modelOf(part.getAsJsonObject().get("apply")));
      }
    }
    return models;
  }

  private static boolean matchesVariant(BlockState blockState, String variantKey) {
    if (variantKey.isEmpty()) {
      return true;
    }

    for (String condition : variantKey.split(",")) {
      String[] nameAndValue = condition.split("=");
      if (!hasValue(blockState, nameAndValue[0], nameAndValue[1])) {
        return false;
      }
    }
    return true;
  }

  private static boolean hasValue(BlockState blockState, String propertyName, String value) {
    return blockState.getProperties().stream()
        .filter(property -> property.getName().equals(propertyName))
        .anyMatch(property -> valueName(blockState, property).equals(value));
  }

  private static <T extends Comparable<T>> String valueName(
      BlockState blockState, Property<T> property) {
    return property.getName(blockState.getValue(property));
  }

  private static String modelOf(JsonElement variant) {
    JsonElement firstVariant = variant.isJsonArray() ? variant.getAsJsonArray().get(0) : variant;
    return GsonHelper.getAsString(firstVariant.getAsJsonObject(), "model");
  }

  private static boolean hasModelFile(String model) {
    ResourceLocation modelId = new ResourceLocation(model);
    return !modelId.getNamespace().equals(Constants.MOD_ID)
        || BlockModelTest.class.getResource(ASSETS_PATH + "models/" + modelId.getPath() + ".json")
            != null;
  }

  private static JsonObject readAsset(String path) {
    try (InputStream inputStream = BlockModelTest.class.getResourceAsStream(ASSETS_PATH + path)) {
      return GsonHelper.parse(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read " + path, e);
    }
  }

  private static String shortName(BlockState blockState) {
    String blockPath = BuiltInRegistries.BLOCK.getKey(blockState.getBlock()).getPath();
    return blockState.getProperties().stream()
        .filter(property -> !PROPERTIES_WITHOUT_OWN_MODEL.contains(property.getName()))
        .map(property -> property.getName() + "=" + valueName(blockState, property))
        .collect(Collectors.joining(",", blockPath + "[", "]"));
  }
}
