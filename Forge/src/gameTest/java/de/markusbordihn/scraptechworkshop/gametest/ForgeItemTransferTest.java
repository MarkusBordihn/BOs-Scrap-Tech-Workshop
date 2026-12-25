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

import de.markusbordihn.scraptechworkshop.block.entity.AbstractWorkshopBlockEntity;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

public final class ForgeItemTransferTest {

  private static final int OFFERED_CELLS = 16;

  private ForgeItemTransferTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void rechargeStationTakesOneOfTheOfferedCells(GameTestHelper helper) {
    assertEachSlotTakesOneCell(helper, ModBlockItems.RECHARGE_STATION.get());
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void windTurbineTakesOneOfTheOfferedCells(GameTestHelper helper) {
    assertEachSlotTakesOneCell(helper, ModBlockItems.SCRAP_WIND_TURBINE.get());
  }

  private static void assertEachSlotTakesOneCell(GameTestHelper helper, Item blockItem) {
    GameTestHelpers.placeOnFloor(
        helper, GameTestHelpers.createSurvivalPlayer(helper), blockItem);
    IItemHandler itemHandler =
        new SidedInvWrapper(
            GameTestHelpers.blockEntity(helper, AbstractWorkshopBlockEntity.class), Direction.UP);
    GameTestHelpers.assertTrue(
        helper, blockItem + " offers no slot", itemHandler.getSlots() > 0);
    for (int slot = 0; slot < itemHandler.getSlots(); slot++) {
      ItemStack returnedCells =
          itemHandler.insertItem(
              slot, new ItemStack(ModItems.EMPTY_ENERGY_CELL.get(), OFFERED_CELLS), false);
      GameTestHelpers.assertEquals(
          helper,
          "Cells returned by slot " + slot,
          OFFERED_CELLS - 1,
          returnedCells.getCount());
      GameTestHelpers.assertEquals(
          helper, "Cells in slot " + slot, 1, itemHandler.getStackInSlot(slot).getCount());
    }
    helper.succeed();
  }
}
