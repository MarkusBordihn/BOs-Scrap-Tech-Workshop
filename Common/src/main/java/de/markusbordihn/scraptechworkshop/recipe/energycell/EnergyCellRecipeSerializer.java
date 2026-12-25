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

package de.markusbordihn.scraptechworkshop.recipe.energycell;

import com.google.gson.JsonObject;
import de.markusbordihn.scraptechworkshop.energy.EnergyCell;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

public class EnergyCellRecipeSerializer<V extends CraftingRecipe, R extends V>
    implements RecipeSerializer<R> {

  public static final EnergyCellRecipeSerializer<ShapedRecipe, ShapedEnergyCellRecipe> SHAPED =
      new EnergyCellRecipeSerializer<>(
          RecipeSerializer.SHAPED_RECIPE, ShapedEnergyCellRecipe::new);
  public static final EnergyCellRecipeSerializer<ShapelessRecipe, ShapelessEnergyCellRecipe>
      SHAPELESS =
          new EnergyCellRecipeSerializer<>(
              RecipeSerializer.SHAPELESS_RECIPE, ShapelessEnergyCellRecipe::new);

  private final RecipeSerializer<V> vanillaSerializer;
  private final Function<V, R> recipeFactory;

  private EnergyCellRecipeSerializer(
      final RecipeSerializer<V> vanillaSerializer, final Function<V, R> recipeFactory) {
    this.vanillaSerializer = vanillaSerializer;
    this.recipeFactory = recipeFactory;
  }

  static ItemStack moveEnergy(final Container ingredients, final ItemStack result) {
    if (!(result.getItem() instanceof EnergyCell resultCell)) {
      return result;
    }

    int energy = 0;
    for (int slot = 0; slot < ingredients.getContainerSize(); slot++) {
      ItemStack ingredient = ingredients.getItem(slot);
      if (ingredient.getItem() instanceof EnergyCell energyCell) {
        energy += energyCell.getEnergy(ingredient);
      }
    }
    resultCell.setEnergy(result, energy / result.getCount());
    return result;
  }

  @Override
  public R fromJson(final ResourceLocation recipeId, final JsonObject json) {
    return this.recipeFactory.apply(this.vanillaSerializer.fromJson(recipeId, json));
  }

  @Override
  public R fromNetwork(final ResourceLocation recipeId, final FriendlyByteBuf buffer) {
    return this.recipeFactory.apply(this.vanillaSerializer.fromNetwork(recipeId, buffer));
  }

  @Override
  public void toNetwork(final FriendlyByteBuf buffer, final R recipe) {
    this.vanillaSerializer.toNetwork(buffer, recipe);
  }
}
