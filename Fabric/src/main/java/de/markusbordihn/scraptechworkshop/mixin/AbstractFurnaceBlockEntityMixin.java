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

package de.markusbordihn.scraptechworkshop.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Vanilla 1.20.1 ignores the result count once the result slot is filled, Forge patches this.
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {

  private static final int RESULT_SLOT = 2;

  @ModifyReturnValue(method = "canBurn", at = @At("RETURN"))
  private static boolean hasSpaceForTheResultCount(
      boolean canBurn,
      RegistryAccess registryAccess,
      Recipe<?> recipe,
      NonNullList<ItemStack> items,
      int maxStackSize) {
    if (!canBurn || items.get(RESULT_SLOT).isEmpty()) {
      return canBurn;
    }

    ItemStack resultStack = items.get(RESULT_SLOT);
    int resultCount = recipe.getResultItem(registryAccess).getCount();
    return resultCount <= 1
        || resultStack.getCount() + resultCount
            <= Math.min(maxStackSize, resultStack.getMaxStackSize());
  }

  @WrapOperation(
      method = "burn",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;grow(I)V"))
  private static void addTheResultCount(
      ItemStack resultStack,
      int count,
      Operation<Void> grow,
      RegistryAccess registryAccess,
      Recipe<?> recipe,
      NonNullList<ItemStack> items,
      int maxStackSize) {
    grow.call(resultStack, recipe.getResultItem(registryAccess).getCount());
  }
}
