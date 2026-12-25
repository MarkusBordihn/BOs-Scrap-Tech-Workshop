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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.data.scrap.ScrapType;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.recipe.recycler.RecyclerByproduct;
import de.markusbordihn.scraptechworkshop.recipe.recycler.RecyclerRecipe;
import de.markusbordihn.scraptechworkshop.registry.item.HoloLogItemRegistry;
import de.markusbordihn.scraptechworkshop.registry.item.ScrapItemRegistry;
import de.markusbordihn.scraptechworkshop.tags.ScrapTypeBlockTags;
import java.io.IOException;
import java.io.Reader;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.commands.CommandFunction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

public final class SurvivalSourceTest {

  private static final String ADVANCEMENT_DIRECTORY = "advancements";
  private static final String LOOT_TABLE_DIRECTORY = "loot_tables";
  private static final String BLOCK_LOOT_TABLES = LOOT_TABLE_DIRECTORY + "/blocks/";
  private static final String INTRODUCTION = "introduction";
  private static final Pattern GIVE_COMMAND = Pattern.compile("give @s (\\S+)( \\d+)?");

  private SurvivalSourceTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void everyItemCanBeObtainedInSurvival(GameTestHelper helper) {
    Set<Item> obtainableItems = itemsFromLootTables(helper);
    obtainableItems.addAll(itemsFromScrapDrops());
    obtainableItems.addAll(itemsFromCode());
    obtainableItems.addAll(itemsFromAdvancements(helper));
    addRecipeResults(helper, obtainableItems);
    Set<Item> itemsWithoutASource = itemsWithoutASource();
    List<ResourceLocation> missingItems =
        BuiltInRegistries.ITEM.stream()
            .filter(item -> !isObtainable(obtainableItems, item))
            .filter(item -> !itemsWithoutASource.contains(item))
            .map(BuiltInRegistries.ITEM::getKey)
            .sorted()
            .toList();
    GameTestHelpers.assertTrue(
        helper, "Items without a source in survival: " + missingItems, missingItems.isEmpty());
    helper.succeed();
  }

  private static Set<Item> itemsWithoutASource() {
    return Set.of(
        ModItems.CREATIVE_SCRAP_MULTITOOL.get(),
        ModItems.CREATIVE_SPEED_UPGRADE.get(),
        ModItems.CREATIVE_FAST_CHARGE_UPGRADE.get(),
        ModItems.MIXED_SCRAP_ROBOT_SPAWN_EGG.get(),
        ModItems.SCRAP_WIND_TURBINE_BLADES.get(),
        ModItems.DAMAGED_ENERGY_CELL.get(),
        ModItems.DAMAGED_ENERGY_CELL_BLOCK.get(),
        ModItems.SLIGHTLY_DAMAGED_ENERGY_CELL_BLOCK.get(),
        HoloLogItemRegistry.getHoloPadItems().get(INTRODUCTION));
  }

  private static Set<Item> itemsFromCode() {
    return Set.of(
        ModBlockItems.MIXED_SCRAP_PILE.get(),
        ModBlockItems.METAL_SCRAP_PILE.get(),
        ModBlockItems.TECH_SCRAP_PILE.get(),
        ModItems.SLIGHTLY_DAMAGED_ENERGY_CELL.get(),
        ModItems.EMPTY_ENERGY_CELL.get(),
        ModItems.EMPTY_ENERGY_CELL_BLOCK.get(),
        HoloLogItemRegistry.getHoloCubeItems().get(INTRODUCTION));
  }

  private static Set<Item> itemsFromAdvancements(GameTestHelper helper) {
    Set<Item> items = new HashSet<>();
    helper
        .getLevel()
        .getServer()
        .getResourceManager()
        .listResources(
            ADVANCEMENT_DIRECTORY,
            advancement -> advancement.getNamespace().equals(Constants.MOD_ID))
        .values()
        .forEach(
            advancement -> {
              JsonObject rewards =
                  GsonHelper.getAsJsonObject(
                      readJson(advancement).getAsJsonObject(), "rewards", new JsonObject());
              if (rewards.has("function")) {
                addGivenItems(
                    helper,
                    new ResourceLocation(GsonHelper.getAsString(rewards, "function")),
                    items);
              }
            });
    return items;
  }

  private static void addGivenItems(
      GameTestHelper helper, ResourceLocation functionId, Set<Item> items) {
    CommandFunction function =
        helper.getLevel().getServer().getFunctions().get(functionId).orElseThrow();
    for (CommandFunction.Entry command : function.getEntries()) {
      Matcher matcher = GIVE_COMMAND.matcher(command.toString());
      if (matcher.matches()) {
        items.add(BuiltInRegistries.ITEM.get(new ResourceLocation(matcher.group(1))));
      }
    }
  }

  private static Set<Item> itemsFromScrapDrops() {
    Set<Item> items = new HashSet<>();
    for (ScrapType scrapType : ScrapType.values()) {
      if (BuiltInRegistries.BLOCK
          .getTagOrEmpty(ScrapTypeBlockTags.getBlockTagForScrapType(scrapType))
          .iterator()
          .hasNext()) {
        items.add(ScrapItemRegistry.getScrapItem(scrapType));
      }
    }
    return items;
  }

  private static Set<Item> itemsFromLootTables(GameTestHelper helper) {
    Set<Item> items = new HashSet<>();
    helper
        .getLevel()
        .getServer()
        .getResourceManager()
        .listResources(
            LOOT_TABLE_DIRECTORY,
            lootTable ->
                lootTable.getNamespace().equals(Constants.MOD_ID)
                    && !lootTable.getPath().startsWith(BLOCK_LOOT_TABLES))
        .values()
        .forEach(lootTable -> addItemEntries(readJson(lootTable), items));
    return items;
  }

  private static JsonElement readJson(Resource resource) {
    try (Reader reader = resource.openAsReader()) {
      return JsonParser.parseReader(reader);
    } catch (IOException e) {
      throw new IllegalStateException("Unable to read a loot table", e);
    }
  }

  private static void addItemEntries(JsonElement jsonElement, Set<Item> items) {
    if (jsonElement instanceof JsonArray jsonArray) {
      jsonArray.forEach(entry -> addItemEntries(entry, items));
    } else if (jsonElement instanceof JsonObject jsonObject) {
      if (jsonObject.has("type")
          && jsonObject.get("type").getAsString().equals("minecraft:item")) {
        items.add(
            BuiltInRegistries.ITEM.get(
                new ResourceLocation(jsonObject.get("name").getAsString())));
      }
      jsonObject.entrySet().forEach(entry -> addItemEntries(entry.getValue(), items));
    }
  }

  private static void addRecipeResults(GameTestHelper helper, Set<Item> obtainableItems) {
    List<Recipe<?>> recipes =
        helper.getLevel().getRecipeManager().getRecipes().stream()
            .filter(recipe -> recipe.getId().getNamespace().equals(Constants.MOD_ID))
            .toList();
    int knownItems;
    do {
      knownItems = obtainableItems.size();
      for (Recipe<?> recipe : recipes) {
        if (recipe instanceof RecyclerRecipe recyclerRecipe) {
          if (acceptedItems(recyclerRecipe).anyMatch(item -> isObtainable(obtainableItems, item))) {
            obtainableItems.add(recyclerRecipe.primaryOutput().getItem());
            recyclerRecipe.byproducts().stream()
                .map(RecyclerByproduct::getItem)
                .forEach(obtainableItems::add);
          }
        } else if (canBeMade(recipe, obtainableItems)) {
          obtainableItems.add(
              recipe.getResultItem(helper.getLevel().registryAccess()).getItem());
        }
      }
    } while (obtainableItems.size() > knownItems);
  }

  private static Stream<Item> acceptedItems(RecyclerRecipe recipe) {
    if (recipe.match().isItemMatch()) {
      return Stream.of(recipe.match().getItem());
    }

    return StreamSupport.stream(
            BuiltInRegistries.ITEM.getTagOrEmpty(recipe.match().getTag()).spliterator(), false)
        .map(Holder::value);
  }

  private static boolean canBeMade(Recipe<?> recipe, Set<Item> obtainableItems) {
    return recipe.getIngredients().stream()
        .filter(ingredient -> !ingredient.isEmpty())
        .allMatch(
            ingredient ->
                Arrays.stream(ingredient.getItems())
                    .map(ItemStack::getItem)
                    .anyMatch(item -> isObtainable(obtainableItems, item)));
  }

  private static boolean isObtainable(Set<Item> obtainableItems, Item item) {
    return !BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Constants.MOD_ID)
        || obtainableItems.contains(item);
  }
}
