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
import com.google.gson.JsonPrimitive;
import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.block.entity.recycler.RecyclerRecipeHandler;
import de.markusbordihn.scraptechworkshop.config.RecyclerConfig;
import de.markusbordihn.scraptechworkshop.data.scrap.ScrapType;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.recipe.recycler.RecyclerByproduct;
import de.markusbordihn.scraptechworkshop.recipe.recycler.RecyclerOutput;
import de.markusbordihn.scraptechworkshop.recipe.recycler.RecyclerRecipe;
import de.markusbordihn.scraptechworkshop.recipe.recycler.RecyclerRecipeSerializer;
import de.markusbordihn.scraptechworkshop.registry.item.ScrapBoxBlockItemRegistry;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;

public final class RecyclerRecipeTest {

  private static final String RECIPE_JSON =
      """
      {
        "type": "scrap_tech_workshop:recycler",
        "match": {"item": "%s"},
        "primary_output": {"item": "%s", "count": 1}
      }
      """;
  private static final String ITEM_TAG_DIRECTORY = "tags/items";
  private static final ResourceLocation RECYCLED_INGOTS =
      new ResourceLocation(Constants.MOD_ID, "recycler/ingots");
  private static final ResourceLocation ANY_SCRAP_RECIPE =
      new ResourceLocation(Constants.MOD_ID, "recycler/fallback/scrap_items");
  private static final int ANY_SCRAP_OUTPUT_PERCENTAGE = 10;
  private static final String MALFORMED_ID = "Missing Mod:item";
  private static final int TRIALS = 2000;
  private static final double DIRT_OUTPUT_CHANCE_IN_THE_FILE = 0.02D;
  private static final int DIRT_OUTPUT_PERCENTAGE_IN_THE_FILE = 2;
  private static final int PERCENTAGE_TOLERANCE = 3;
  private static final int DIRT_PROCESS_TICKS_IN_THE_FILE = 300;
  private static final Set<Item> NUGGETS_AND_SCRAP_THAT_SMELTS_INTO_ONE =
      Set.of(
          Items.IRON_NUGGET,
          Items.GOLD_NUGGET,
          ModItems.ALLOY_SCRAP.get(),
          ModItems.FASTENER_SCRAP.get(),
          ModItems.METAL_SCRAP.get());
  private static final double INGOT = 9.0D;
  private static final Map<Item, Double> CRAFTING_COSTS_IN_NUGGETS =
      Map.ofEntries(
          Map.entry(Items.IRON_INGOT, INGOT),
          Map.entry(Items.GOLD_INGOT, INGOT),
          Map.entry(Items.IRON_BARS, 6 * INGOT / 16),
          Map.entry(Items.RAIL, 6 * INGOT / 16),
          Map.entry(Items.DETECTOR_RAIL, INGOT),
          Map.entry(Items.LANTERN, 8.0D),
          Map.entry(Items.SOUL_LANTERN, 8.0D),
          Map.entry(Items.CHAIN, INGOT + 2),
          Map.entry(Items.BUCKET, 3 * INGOT),
          Map.entry(Items.SHEARS, 2 * INGOT),
          Map.entry(Items.FLINT_AND_STEEL, INGOT),
          Map.entry(Items.IRON_DOOR, 2 * INGOT),
          Map.entry(Items.IRON_TRAPDOOR, 4 * INGOT),
          Map.entry(Items.HOPPER, 5 * INGOT),
          Map.entry(Items.MINECART, 5 * INGOT),
          Map.entry(Items.COMPASS, 4 * INGOT),
          Map.entry(Items.CLOCK, 4 * INGOT),
          Map.entry(Items.CAULDRON, 7 * INGOT),
          Map.entry(Items.IRON_SHOVEL, INGOT),
          Map.entry(Items.IRON_SWORD, 2 * INGOT),
          Map.entry(Items.IRON_HOE, 2 * INGOT),
          Map.entry(Items.IRON_PICKAXE, 3 * INGOT),
          Map.entry(Items.IRON_AXE, 3 * INGOT),
          Map.entry(Items.IRON_BOOTS, 4 * INGOT),
          Map.entry(Items.GOLDEN_SHOVEL, INGOT),
          Map.entry(Items.GOLDEN_SWORD, 2 * INGOT),
          Map.entry(Items.GOLDEN_HOE, 2 * INGOT),
          Map.entry(Items.GOLDEN_PICKAXE, 3 * INGOT),
          Map.entry(Items.GOLDEN_AXE, 3 * INGOT),
          Map.entry(Items.GOLDEN_BOOTS, 4 * INGOT),
          Map.entry(ModItems.ALLOY_SCRAP.get(), 1.0D),
          Map.entry(ModItems.FASTENER_SCRAP.get(), 1.0D),
          Map.entry(ModItems.METAL_SCRAP.get(), 1.0D),
          Map.entry(ModItems.REFINED_COPPER_WIRE.get(), 1.0D),
          Map.entry(ModItems.SPEED_UPGRADE.get(), 3.0D),
          Map.entry(ModItems.FAST_CHARGE_UPGRADE.get(), 2.0D));

  private RecyclerRecipeTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recipeWithAnUnknownItemDoesNotStopOtherRecipes(GameTestHelper helper) {
    assertOnlyTheInvalidRecipeIsSkipped(
        helper, recipeFor("missing_mod:missing_item", "minecraft:stick"));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recipeWithAnUnknownOutputDoesNotStopOtherRecipes(GameTestHelper helper) {
    assertOnlyTheInvalidRecipeIsSkipped(
        helper, recipeFor("minecraft:oak_button", "missing_mod:missing_item"));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recipeWithAMalformedInputIdDoesNotStopOtherRecipes(GameTestHelper helper) {
    assertOnlyTheInvalidRecipeIsSkipped(helper, recipeFor(MALFORMED_ID, "minecraft:stick"));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recipeWithAMalformedTagDoesNotStopOtherRecipes(GameTestHelper helper) {
    JsonObject recipe = recipeFor("minecraft:oak_button", "minecraft:stick");
    JsonObject match = new JsonObject();
    match.addProperty("tag", MALFORMED_ID);
    recipe.add("match", match);
    assertOnlyTheInvalidRecipeIsSkipped(helper, recipe);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recipeWithAMalformedOutputIdDoesNotStopOtherRecipes(GameTestHelper helper) {
    assertOnlyTheInvalidRecipeIsSkipped(helper, recipeFor("minecraft:oak_button", MALFORMED_ID));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recipeWithAMalformedByproductIdDoesNotStopOtherRecipes(
      GameTestHelper helper) {
    JsonObject byproduct = new JsonObject();
    byproduct.addProperty("item", MALFORMED_ID);
    assertOnlyTheInvalidRecipeIsSkipped(helper, recipeWithByproduct(byproduct));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recipeWithATextAsByproductDoesNotStopOtherRecipes(GameTestHelper helper) {
    assertOnlyTheInvalidRecipeIsSkipped(
        helper, recipeWithByproduct(new JsonPrimitive("minecraft:stick")));
  }

  private static JsonObject recipeWithByproduct(JsonElement byproduct) {
    JsonArray byproducts = new JsonArray();
    byproducts.add(byproduct);
    JsonObject recipe = recipeFor("minecraft:oak_button", "minecraft:stick");
    recipe.add("byproducts", byproducts);
    return recipe;
  }

  private static void assertOnlyTheInvalidRecipeIsSkipped(
      GameTestHelper helper, JsonObject invalidRecipe) {
    ResourceLocation invalidRecipeId = new ResourceLocation(Constants.MOD_ID, "invalid");
    ResourceLocation validRecipeId = new ResourceLocation(Constants.MOD_ID, "valid");
    LoadableRecipeManager recipeManager = new LoadableRecipeManager();
    try {
      recipeManager.load(
          Map.of(
              invalidRecipeId,
              invalidRecipe,
              validRecipeId,
              recipeFor("minecraft:oak_button", "minecraft:stick")));
    } catch (RuntimeException e) {
      helper.fail("One invalid recipe stops the loading of all recipes: " + e);
    }
    GameTestHelpers.assertTrue(
        helper,
        "The valid recipe was not loaded beside the invalid one",
        recipeManager.byKey(validRecipeId).isPresent());
    GameTestHelpers.assertTrue(
        helper,
        "The invalid recipe was loaded",
        recipeManager.byKey(invalidRecipeId).isEmpty());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void scrapWithoutItsOwnRecipeSometimesGivesMetalScrap(GameTestHelper helper) {
    ItemStack scrap = new ItemStack(ModItems.PLASTIC_SCRAP.get());
    RecyclerRecipe recipe = RecyclerRecipeHandler.findRecipe(helper.getLevel(), scrap);
    GameTestHelpers.assertEquals(helper, "Recipe of " + scrap, ANY_SCRAP_RECIPE, recipe.getId());
    int metalScrapCount = 0;
    for (int i = 0; i < TRIALS; i++) {
      metalScrapCount +=
          recipe.getOutputsForInput(scrap).stream()
              .filter(output -> output.is(ModItems.METAL_SCRAP.get()))
              .mapToInt(ItemStack::getCount)
              .sum();
    }
    GameTestHelpers.assertTrue(
        helper, "No metal scrap in " + TRIALS + " operations", metalScrapCount > 0);
    int metalScrapPercentage = 100 * metalScrapCount / TRIALS;
    GameTestHelpers.assertTrue(
        helper,
        "Metal scrap in " + metalScrapPercentage + " % of the operations",
        metalScrapPercentage <= ANY_SCRAP_OUTPUT_PERCENTAGE + PERCENTAGE_TOLERANCE);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void scrapOfIronAlwaysGivesOneMetalScrap(GameTestHelper helper) {
    for (Item item :
        new Item[] {
          ModItems.METAL_SCRAP.get(), ModItems.ALLOY_SCRAP.get(), ModItems.FASTENER_SCRAP.get()
        }) {
      ItemStack scrap = new ItemStack(item);
      RecyclerRecipe recipe = RecyclerRecipeHandler.findRecipe(helper.getLevel(), scrap);
      for (int i = 0; i < TRIALS; i++) {
        List<ItemStack> outputs = recipe.getOutputsForInput(scrap);
        GameTestHelpers.assertTrue(
            helper,
            scrap + " gave " + outputs + " in operation " + (i + 1) + " with " + recipe.getId(),
            outputs.size() == 1
                && outputs.get(0).is(ModItems.METAL_SCRAP.get())
                && outputs.get(0).getCount() == 1);
      }
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recyclingABoxGivesNineScrap(GameTestHelper helper) {
    for (ScrapType scrapType :
        new ScrapType[] {
          ScrapType.ALLOY,
          ScrapType.COPPER,
          ScrapType.GOLD,
          ScrapType.IRON,
          ScrapType.METAL,
          ScrapType.TECH
        }) {
      ItemStack box = new ItemStack(ScrapBoxBlockItemRegistry.getScrapBoxItem(scrapType));
      RecyclerOutput output =
          RecyclerRecipeHandler.findRecipe(helper.getLevel(), box).primaryOutput();
      GameTestHelpers.assertEquals(helper, "Minimum for " + box, 9, output.getMinCount());
      GameTestHelpers.assertEquals(helper, "Maximum for " + box, 9, output.getMaxCount());
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recyclingGivesNotMoreMetalThanCraftingNeeds(GameTestHelper helper) {
    List<String> gains = new ArrayList<>();
    CRAFTING_COSTS_IN_NUGGETS.forEach(
        (item, cost) -> {
          double returnedNuggets = averageNuggetsFrom(helper, item);
          if (returnedNuggets > cost) {
            gains.add(item + " costs " + cost + " nuggets and returns " + returnedNuggets);
          }
        });
    GameTestHelpers.assertTrue(helper, "Gain by recycling: " + gains, gains.isEmpty());
    helper.succeed();
  }

  private static double averageNuggetsFrom(GameTestHelper helper, Item item) {
    RecyclerRecipe recipe =
        RecyclerRecipeHandler.findRecipe(helper.getLevel(), new ItemStack(item));
    if (recipe == null) {
      return 0.0D;
    }

    RecyclerOutput output = recipe.primaryOutput();
    double primaryNuggets =
        averageNuggetsFor(helper, output.getItem(), output.getMinCount(), output.getMaxCount());
    double nuggets = primaryNuggets * output.getChance();
    for (RecyclerByproduct byproduct : recipe.byproducts()) {
      double byproductNuggets =
          averageNuggetsFor(
              helper, byproduct.getItem(), byproduct.getMinCount(), byproduct.getMaxCount());
      nuggets += byproductNuggets * byproduct.getChance();
    }
    return nuggets;
  }

  private static double averageNuggetsFor(
      GameTestHelper helper, Item output, int minimumCount, int maximumCount) {
    double nuggetsPerItem = 0.0D;
    if (NUGGETS_AND_SCRAP_THAT_SMELTS_INTO_ONE.contains(output)) {
      nuggetsPerItem = 1.0D;
    } else if (output == ModItems.IRON_SCRAP.get()
        || output == ModItems.GOLD_SCRAP.get()
        || hasNoRecipeOfItsOwn(helper, output)) {
      nuggetsPerItem = averageNuggetsFrom(helper, output);
    }
    return nuggetsPerItem * (minimumCount + maximumCount) / 2.0D;
  }

  private static boolean hasNoRecipeOfItsOwn(GameTestHelper helper, Item item) {
    RecyclerRecipe recipe =
        RecyclerRecipeHandler.findRecipe(helper.getLevel(), new ItemStack(item));
    return recipe != null && recipe.getId().equals(ANY_SCRAP_RECIPE);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void primaryOutputUsesItsChance(GameTestHelper helper) {
    assertDirtUsesItsChance(
        helper,
        RecyclerRecipeHandler.findRecipe(helper.getLevel(), new ItemStack(Items.DIRT)));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void clientKnowsTheChanceAndTimeOfTheRecipe(GameTestHelper helper) {
    RecyclerRecipe recipe =
        RecyclerRecipeHandler.findRecipe(helper.getLevel(), new ItemStack(Items.DIRT));
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    ClientboundUpdateRecipesPacket.toNetwork(buffer, recipe);
    RecyclerRecipe receivedRecipe =
        (RecyclerRecipe) ClientboundUpdateRecipesPacket.fromNetwork(buffer);
    GameTestHelpers.assertEquals(
        helper, "Process time of dirt", DIRT_PROCESS_TICKS_IN_THE_FILE, receivedRecipe.processTime());
    assertDirtUsesItsChance(helper, receivedRecipe);
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void bricksGiveNoIronNuggets(GameTestHelper helper) {
    for (Item brick : List.of(Items.BRICK, Items.NETHER_BRICK)) {
      GameTestHelpers.assertTrue(
          helper, brick + " is recycled into iron nuggets", !givesIronNuggets(helper, brick));
    }
    GameTestHelpers.assertTrue(
        helper,
        "An iron ingot is not recycled into iron nuggets",
        givesIronNuggets(helper, Items.IRON_INGOT));
    helper.succeed();
  }

  private static boolean givesIronNuggets(GameTestHelper helper, Item item) {
    RecyclerRecipe recipe =
        RecyclerRecipeHandler.findRecipe(helper.getLevel(), new ItemStack(item));
    return recipe != null && recipe.primaryOutput().getItem() == Items.IRON_NUGGET;
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void ingotsOfOtherModsAreRecycled(GameTestHelper helper) {
    TagLoader<Item> tagLoader =
        new TagLoader<>(BuiltInRegistries.ITEM::getOptional, ITEM_TAG_DIRECTORY);
    Map<ResourceLocation, List<TagLoader.EntryWithSource>> tagEntries =
        tagLoader.load(helper.getLevel().getServer().getResourceManager());
    Item ingotOfAnotherMod = Items.STICK;
    TagLoader.EntryWithSource ingotEntry =
        new TagLoader.EntryWithSource(
            TagEntry.element(BuiltInRegistries.ITEM.getKey(ingotOfAnotherMod)), "another_mod");
    for (ResourceLocation loaderTag :
        List.of(new ResourceLocation("forge", "ingots"), new ResourceLocation("c", "ingots"))) {
      Map<ResourceLocation, List<TagLoader.EntryWithSource>> extendedEntries =
          new HashMap<>(tagEntries);
      List<TagLoader.EntryWithSource> ingotEntries =
          new ArrayList<>(tagEntries.getOrDefault(loaderTag, List.of()));
      ingotEntries.add(ingotEntry);
      extendedEntries.put(loaderTag, ingotEntries);
      GameTestHelpers.assertTrue(
          helper,
          "An ingot in " + loaderTag + " is not recycled",
          tagLoader.build(extendedEntries).get(RECYCLED_INGOTS).contains(ingotOfAnotherMod));
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recipeWithoutATimeUsesTheConfiguredTime(GameTestHelper helper) {
    RecyclerRecipe recipe =
        RecyclerRecipeSerializer.INSTANCE.fromJson(
            new ResourceLocation(Constants.MOD_ID, "without_time"),
            recipeFor("minecraft:oak_button", "minecraft:stick"));
    GameTestHelpers.assertEquals(
        helper, "Process time", RecyclerConfig.processTime, recipe.getProcessTimeOrDefault());
    helper.succeed();
  }

  private static void assertDirtUsesItsChance(GameTestHelper helper, RecyclerRecipe recipe) {
    ItemStack dirt = new ItemStack(Items.DIRT);
    int outputCount = 0;
    for (int i = 0; i < TRIALS; i++) {
      boolean hasOutput =
          recipe.getOutputsForInput(dirt).stream()
              .anyMatch(output -> output.is(ModItems.MINERAL_SCRAP.get()));
      if (hasOutput) {
        outputCount++;
      }
    }
    GameTestHelpers.assertEquals(
        helper,
        "Chance of the primary output of dirt",
        DIRT_OUTPUT_CHANCE_IN_THE_FILE,
        recipe.primaryOutput().getChance());
    GameTestHelpers.assertTrue(
        helper, "Dirt gave no mineral scrap in " + TRIALS + " operations", outputCount > 0);
    int outputPercentage = 100 * outputCount / TRIALS;
    GameTestHelpers.assertTrue(
        helper,
        "Dirt gives mineral scrap in "
            + outputPercentage
            + " % of the operations, the recipe file says "
            + DIRT_OUTPUT_PERCENTAGE_IN_THE_FILE
            + " %",
        outputPercentage <= DIRT_OUTPUT_PERCENTAGE_IN_THE_FILE + PERCENTAGE_TOLERANCE);
    helper.succeed();
  }

  private static JsonObject recipeFor(String inputItem, String outputItem) {
    return GsonHelper.parse(RECIPE_JSON.formatted(inputItem, outputItem));
  }

  private static final class LoadableRecipeManager extends RecipeManager {

    private void load(Map<ResourceLocation, JsonElement> recipes) {
      this.apply(recipes, null, InactiveProfiler.INSTANCE);
    }
  }
}
