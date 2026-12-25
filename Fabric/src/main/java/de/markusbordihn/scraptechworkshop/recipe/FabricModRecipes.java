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

package de.markusbordihn.scraptechworkshop.recipe;

import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.recipe.cooking.CountedCookingRecipeSerializer;
import de.markusbordihn.scraptechworkshop.recipe.energycell.EnergyCellRecipeSerializer;
import de.markusbordihn.scraptechworkshop.recipe.recycler.RecyclerRecipeSerializer;
import de.markusbordihn.scraptechworkshop.recipe.recycler.RecyclerRecipeType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

public class FabricModRecipes {

  private FabricModRecipes() {}

  public static void registerRecipes() {
    // Register recycler recipe type and serializer
    Registry.register(
        BuiltInRegistries.RECIPE_TYPE,
        new ResourceLocation(Constants.MOD_ID, "recycler"),
        RecyclerRecipeType.INSTANCE);

    Registry.register(
        BuiltInRegistries.RECIPE_SERIALIZER,
        new ResourceLocation(Constants.MOD_ID, "recycler"),
        RecyclerRecipeSerializer.INSTANCE);

    Registry.register(
        BuiltInRegistries.RECIPE_SERIALIZER,
        new ResourceLocation(Constants.MOD_ID, "energy_cell_shaped"),
        EnergyCellRecipeSerializer.SHAPED);

    Registry.register(
        BuiltInRegistries.RECIPE_SERIALIZER,
        new ResourceLocation(Constants.MOD_ID, "energy_cell_shapeless"),
        EnergyCellRecipeSerializer.SHAPELESS);

    Registry.register(
        BuiltInRegistries.RECIPE_SERIALIZER,
        new ResourceLocation(Constants.MOD_ID, "smelting"),
        CountedCookingRecipeSerializer.SMELTING);

    Registry.register(
        BuiltInRegistries.RECIPE_SERIALIZER,
        new ResourceLocation(Constants.MOD_ID, "blasting"),
        CountedCookingRecipeSerializer.BLASTING);
  }
}
