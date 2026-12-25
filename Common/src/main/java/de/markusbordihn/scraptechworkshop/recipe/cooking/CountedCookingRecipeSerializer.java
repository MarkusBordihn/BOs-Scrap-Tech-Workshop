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

package de.markusbordihn.scraptechworkshop.recipe.cooking;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmeltingRecipe;

public class CountedCookingRecipeSerializer<T extends AbstractCookingRecipe>
    implements RecipeSerializer<T> {

  public static final CountedCookingRecipeSerializer<SmeltingRecipe> SMELTING =
      new CountedCookingRecipeSerializer<>(RecipeSerializer.SMELTING_RECIPE);
  public static final CountedCookingRecipeSerializer<BlastingRecipe> BLASTING =
      new CountedCookingRecipeSerializer<>(RecipeSerializer.BLASTING_RECIPE);

  private static final String COUNT_FIELD = "count";

  private final RecipeSerializer<T> vanillaSerializer;

  private CountedCookingRecipeSerializer(final RecipeSerializer<T> vanillaSerializer) {
    this.vanillaSerializer = vanillaSerializer;
  }

  @Override
  public T fromJson(final ResourceLocation recipeId, final JsonObject json) {
    T recipe = this.vanillaSerializer.fromJson(recipeId, json);
    ItemStack result = recipe.getResultItem(RegistryAccess.EMPTY);
    int count = GsonHelper.getAsInt(json, COUNT_FIELD, 1);
    if (count < 1 || count > result.getMaxStackSize()) {
      throw new JsonSyntaxException("Invalid result count " + count + " in recipe " + recipeId);
    }

    result.setCount(count);
    return recipe;
  }

  @Override
  public T fromNetwork(final ResourceLocation recipeId, final FriendlyByteBuf buffer) {
    return this.vanillaSerializer.fromNetwork(recipeId, buffer);
  }

  @Override
  public void toNetwork(final FriendlyByteBuf buffer, final T recipe) {
    this.vanillaSerializer.toNetwork(buffer, recipe);
  }
}
