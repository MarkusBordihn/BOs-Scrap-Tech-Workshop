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

import de.markusbordihn.scraptechworkshop.Constants;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

final class CraftingTestHelper {

  private static final int FIRST_GRID_SLOT = 1;
  private static final int COMBINED_RESULT_SLOT = 2;

  private CraftingTestHelper() {}

  static ItemStack craft(GameTestHelper helper, ServerPlayer player, ItemStack... ingredients) {
    CraftingMenu craftingMenu =
        new CraftingMenu(1, player.getInventory(), levelAccess(helper));
    for (int i = 0; i < ingredients.length; i++) {
      craftingMenu.getSlot(FIRST_GRID_SLOT + i).set(ingredients[i].copy());
    }
    return takeResult(helper, player, craftingMenu);
  }

  static ItemStack craftFromRecipeBook(
      GameTestHelper helper, ServerPlayer player, String recipeName) {
    Recipe<?> recipe =
        helper
            .getLevel()
            .getRecipeManager()
            .byKey(new ResourceLocation(Constants.MOD_ID, recipeName))
            .orElseThrow();
    player.getRecipeBook().add(recipe);
    CraftingMenu craftingMenu =
        new CraftingMenu(1, player.getInventory(), levelAccess(helper));
    craftingMenu.handlePlacement(false, recipe, player);
    ItemStack result = takeResult(helper, player, craftingMenu);
    craftingMenu.removed(player);
    return result;
  }

  static ItemStack combineInGrindstone(
      GameTestHelper helper, ServerPlayer player, ItemStack itemStack) {
    GrindstoneMenu grindstoneMenu =
        new GrindstoneMenu(1, player.getInventory(), levelAccess(helper));
    for (int slot : new int[] {0, 1}) {
      GameTestHelpers.assertTrue(
          helper,
          itemStack + " does not fit into the grindstone",
          grindstoneMenu.getSlot(slot).mayPlace(itemStack));
      grindstoneMenu.getSlot(slot).set(itemStack.copy());
    }
    return grindstoneMenu.getSlot(COMBINED_RESULT_SLOT).getItem().copy();
  }

  private static ItemStack takeResult(
      GameTestHelper helper, ServerPlayer player, CraftingMenu craftingMenu) {
    if (!craftingMenu.getSlot(CraftingMenu.RESULT_SLOT).hasItem()) {
      return ItemStack.EMPTY;
    }

    int ingredientCount = countGridItems(craftingMenu);
    int usedSlotCount = countUsedGridSlots(craftingMenu);
    craftingMenu.clicked(CraftingMenu.RESULT_SLOT, 0, ClickType.PICKUP, player);
    GameTestHelpers.assertEquals(
        helper,
        "Ingredients left in the grid",
        ingredientCount - usedSlotCount,
        countGridItems(craftingMenu));
    ItemStack result = craftingMenu.getCarried();
    craftingMenu.setCarried(ItemStack.EMPTY);
    return result;
  }

  private static int countGridItems(CraftingMenu craftingMenu) {
    return gridSlots(craftingMenu).stream().mapToInt(slot -> slot.getItem().getCount()).sum();
  }

  private static int countUsedGridSlots(CraftingMenu craftingMenu) {
    return (int) gridSlots(craftingMenu).stream().filter(Slot::hasItem).count();
  }

  private static List<Slot> gridSlots(CraftingMenu craftingMenu) {
    return craftingMenu.slots.subList(FIRST_GRID_SLOT, craftingMenu.getSize());
  }

  static void assertCannotBeCombined(
      GameTestHelper helper, ServerPlayer player, ItemStack itemStack) {
    for (AbstractContainerMenu menu :
        List.of(
            new GrindstoneMenu(1, player.getInventory(), levelAccess(helper)),
            new AnvilMenu(1, player.getInventory(), levelAccess(helper)))) {
      for (int slot : new int[] {0, 1}) {
        if (menu.getSlot(slot).mayPlace(itemStack)) {
          menu.getSlot(slot).set(itemStack.copy());
        }
      }
      ItemStack result = menu.getSlot(COMBINED_RESULT_SLOT).getItem();
      GameTestHelpers.assertTrue(
          helper,
          "Two of " + itemStack + " became " + result + " in " + menu.getClass().getSimpleName(),
          result.isEmpty());
    }
  }

  private static ContainerLevelAccess levelAccess(GameTestHelper helper) {
    return ContainerLevelAccess.create(
        helper.getLevel(), helper.absolutePos(GameTestHelpers.CENTER));
  }
}
