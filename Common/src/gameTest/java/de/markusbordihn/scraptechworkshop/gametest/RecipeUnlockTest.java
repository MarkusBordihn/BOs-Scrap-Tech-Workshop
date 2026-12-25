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
import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.recipe.recycler.RecyclerRecipe;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Recipe;

public final class RecipeUnlockTest {

  private static final String UNLOCK_DIRECTORY = "recipes/";

  private RecipeUnlockTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void everyRecipeIsUnlockedInTheRecipeBook(GameTestHelper helper) {
    Set<ResourceLocation> unlockedRecipes = new HashSet<>();
    for (Advancement advancement : unlockAdvancements(helper)) {
      unlockedRecipes.addAll(List.of(advancement.getRewards().getRecipes()));
    }
    List<ResourceLocation> lockedRecipes =
        helper.getLevel().getRecipeManager().getRecipes().stream()
            .filter(recipe -> !(recipe instanceof RecyclerRecipe))
            .map(Recipe::getId)
            .filter(recipeId -> recipeId.getNamespace().equals(Constants.MOD_ID))
            .filter(recipeId -> !unlockedRecipes.contains(recipeId))
            .sorted()
            .toList();
    GameTestHelpers.assertTrue(
        helper, "Recipes without an unlock: " + lockedRecipes, lockedRecipes.isEmpty());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void unlocksReferToExistingRecipesAndTags(GameTestHelper helper) {
    List<String> invalidReferences = new ArrayList<>();
    for (Advancement advancement : unlockAdvancements(helper)) {
      for (ResourceLocation recipeId : advancement.getRewards().getRecipes()) {
        if (helper.getLevel().getRecipeManager().byKey(recipeId).isEmpty()) {
          invalidReferences.add(advancement.getId() + " unlocks " + recipeId);
        }
      }
      for (ResourceLocation tagId : requiredItemTags(advancement)) {
        if (!BuiltInRegistries.ITEM
            .getTagOrEmpty(TagKey.create(Registries.ITEM, tagId))
            .iterator()
            .hasNext()) {
          invalidReferences.add(advancement.getId() + " needs an item of the empty tag " + tagId);
        }
      }
    }
    GameTestHelpers.assertTrue(
        helper, "Invalid references: " + invalidReferences, invalidReferences.isEmpty());
    helper.succeed();
  }

  private static List<Advancement> unlockAdvancements(GameTestHelper helper) {
    return helper.getLevel().getServer().getAdvancements().getAllAdvancements().stream()
        .filter(advancement -> advancement.getId().getNamespace().equals(Constants.MOD_ID))
        .filter(advancement -> advancement.getId().getPath().startsWith(UNLOCK_DIRECTORY))
        .toList();
  }

  private static List<ResourceLocation> requiredItemTags(Advancement advancement) {
    List<ResourceLocation> tagIds = new ArrayList<>();
    for (Criterion criterion : advancement.getCriteria().values()) {
      JsonObject conditions = criterion.getTrigger().serializeToJson(SerializationContext.INSTANCE);
      if (conditions.get("items") instanceof JsonArray itemPredicates) {
        for (JsonElement itemPredicate : itemPredicates) {
          if (itemPredicate.getAsJsonObject().has("tag")) {
            tagIds.add(
                new ResourceLocation(itemPredicate.getAsJsonObject().get("tag").getAsString()));
          }
        }
      }
    }
    return tagIds;
  }
}
