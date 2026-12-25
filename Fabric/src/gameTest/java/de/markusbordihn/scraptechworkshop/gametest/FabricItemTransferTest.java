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

import static de.markusbordihn.scraptechworkshop.gametest.GameTestHelpers.CENTER;

import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;

public final class FabricItemTransferTest {

  private static final long OFFERED_CELLS = 16;

  private FabricItemTransferTest() {}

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
    InventoryStorage storage =
        (InventoryStorage)
            ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(CENTER), Direction.UP);
    GameTestHelpers.assertTrue(
        helper,
        blockItem + " offers no slot",
        storage != null && !storage.getSlots().isEmpty());
    ItemVariant emptyCell = ItemVariant.of(ModItems.EMPTY_ENERGY_CELL.get());
    try (Transaction transaction = Transaction.openOuter()) {
      for (SingleSlotStorage<ItemVariant> slot : storage.getSlots()) {
        GameTestHelpers.assertEquals(
            helper, "Cells taken by a slot", 1L, slot.insert(emptyCell, OFFERED_CELLS, transaction));
      }
      transaction.commit();
    }
    for (SingleSlotStorage<ItemVariant> slot : storage.getSlots()) {
      GameTestHelpers.assertEquals(helper, "Cells in a slot", 1L, slot.getAmount());
    }
    helper.succeed();
  }
}
