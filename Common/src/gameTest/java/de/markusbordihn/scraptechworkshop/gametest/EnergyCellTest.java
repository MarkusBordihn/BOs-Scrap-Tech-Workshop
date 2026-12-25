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
import de.markusbordihn.scraptechworkshop.energy.EnergyCell;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantments;

public final class EnergyCellTest {

  private EnergyCellTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void cellsMatchTheDocumentedValues(GameTestHelper helper) {
    assertCellValues(helper, ModItems.ENERGY_CELL.get(), 5000, 25, 100);
    assertCellValues(helper, ModItems.ENERGY_CELL_BLOCK.get(), 10000, 50, 200);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void chargingAndDischargingKeepsTheEnergySum(GameTestHelper helper) {
    for (Item cellItem :
        new Item[] {ModItems.ENERGY_CELL.get(), ModItems.ENERGY_CELL_BLOCK.get()}) {
      EnergyCell energyCell = (EnergyCell) cellItem;
      ItemStack itemStack = GameTestHelpers.energyCell(cellItem, 2500);
      int extractedEnergy = 0;
      for (int i = 0; i < 1000; i++) {
        extractedEnergy += energyCell.extractEnergy(itemStack);
      }
      GameTestHelpers.assertEquals(
          helper,
          "Extracted and remaining energy of " + cellItem,
          2500,
          extractedEnergy + energyCell.getEnergy(itemStack));

      int energyBeforeCharging = energyCell.getEnergy(itemStack);
      int addedEnergy = 0;
      for (int i = 0; i < 1000; i++) {
        addedEnergy += energyCell.addEnergy(itemStack);
      }
      GameTestHelpers.assertEquals(
          helper,
          "Energy of the charged " + cellItem,
          energyCell.getCapacity(),
          energyCell.getEnergy(itemStack));
      GameTestHelpers.assertEquals(
          helper,
          "Energy added to " + cellItem,
          energyCell.getCapacity() - energyBeforeCharging,
          addedEnergy);
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void craftingACellBlockCreatesNoEnergy(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ItemStack wire = new ItemStack(ModItems.RECLAIMED_COPPER_WIRE.get());
    ItemStack drainedCell = GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 100);
    ItemStack result =
        CraftingTestHelper.craft(
            helper,
            player,
            wire,
            drainedCell,
            wire,
            drainedCell,
            new ItemStack(Items.REDSTONE),
            drainedCell,
            wire,
            drainedCell,
            wire);
    GameTestHelpers.assertTrue(
        helper, "Expected a cell block, got " + result, result.is(ModItems.ENERGY_CELL_BLOCK.get()));
    int craftedEnergy = GameTestHelpers.storedEnergy(result);
    GameTestHelpers.assertTrue(
        helper,
        "Four cells with 400 mAh in total became a block with " + craftedEnergy + " mAh",
        craftedEnergy <= 400);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void splittingACellBlockCreatesNoEnergy(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ItemStack result =
        CraftingTestHelper.craft(
            helper, player, GameTestHelpers.energyCell(ModItems.ENERGY_CELL_BLOCK.get(), 1000));
    GameTestHelpers.assertTrue(
        helper, "Expected energy cells, got " + result, result.is(ModItems.ENERGY_CELL.get()));
    int craftedEnergy = result.getCount() * GameTestHelpers.storedEnergy(result);
    GameTestHelpers.assertTrue(
        helper,
        "A block with 1000 mAh became cells with " + craftedEnergy + " mAh in total",
        craftedEnergy <= 1000);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void combiningTwoCellsCreatesNoEnergy(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ItemStack cell = GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 1000);
    int combinedEnergy =
        GameTestHelpers.storedEnergy(CraftingTestHelper.craft(helper, player, cell, cell));
    GameTestHelpers.assertTrue(
        helper,
        "Two cells with 1000 mAh each became one cell with " + combinedEnergy + " mAh",
        combinedEnergy <= 2000);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void craftingKeepsTheEnergyOfTheCells(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ItemStack wire = new ItemStack(ModItems.RECLAIMED_COPPER_WIRE.get());
    ItemStack cellBlock =
        CraftingTestHelper.craft(
            helper,
            player,
            wire,
            GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 500),
            wire,
            GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 1000),
            new ItemStack(Items.REDSTONE),
            GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 2000),
            wire,
            GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 2500),
            wire);
    GameTestHelpers.assertEquals(
        helper, "Energy of the cell block", 6000, GameTestHelpers.storedEnergy(cellBlock));
    ItemStack cells = CraftingTestHelper.craft(helper, player, cellBlock);
    GameTestHelpers.assertEquals(helper, "Cells from the cell block", 4, cells.getCount());
    GameTestHelpers.assertEquals(
        helper, "Energy of each cell", 1500, GameTestHelpers.storedEnergy(cells));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void cellRecipesReachTheClientUnchanged(GameTestHelper helper) {
    assertSentUnchanged(helper, "energy_cell_block", 9, 1);
    assertSentUnchanged(helper, "energy_cell_from_block", 1, 4);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void grindstoneAndAnvilDoNotCombineTwoCells(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    CraftingTestHelper.assertCannotBeCombined(
        helper, player, GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 1000));
    CraftingTestHelper.assertCannotBeCombined(
        helper, player, GameTestHelpers.energyCell(ModItems.ENERGY_CELL_BLOCK.get(), 1000));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void grindstoneCreatesNoEnergyFromEnchantedCells(GameTestHelper helper) {
    for (Item cellItem :
        new Item[] {ModItems.ENERGY_CELL.get(), ModItems.ENERGY_CELL_BLOCK.get()}) {
      ItemStack enchantedCell = GameTestHelpers.energyCell(cellItem, 1000);
      enchantedCell.enchant(Enchantments.UNBREAKING, 1);
      ItemStack result =
          CraftingTestHelper.combineInGrindstone(
              helper, GameTestHelpers.createSurvivalPlayer(helper), enchantedCell);
      int combinedEnergy = result.getCount() * GameTestHelpers.storedEnergy(result);
      GameTestHelpers.assertTrue(
          helper,
          "Two of " + cellItem + " with 1000 mAh each became " + combinedEnergy + " mAh",
          combinedEnergy <= 2000);
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recipeBookPlacesFullCells(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ItemStack rechargedCell = GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 100);
    ((EnergyCell) ModItems.ENERGY_CELL.get()).setEnergy(rechargedCell, 5000);
    giveCellBlockIngredients(
        player,
        ModItems.ENERGY_CELL.get().getDefaultInstance(),
        new ItemStack(ModItems.ENERGY_CELL.get()),
        rechargedCell,
        savedCell(0));
    ItemStack cellBlock =
        CraftingTestHelper.craftFromRecipeBook(helper, player, "energy_cell_block");
    GameTestHelpers.assertEquals(
        helper,
        "Result of four full cells",
        ModItems.ENERGY_CELL_BLOCK.get(),
        cellBlock.getItem());

    player.getInventory().add(cellBlock);
    player.getInventory().tick();
    ItemStack cells =
        CraftingTestHelper.craftFromRecipeBook(helper, player, "energy_cell_from_block");
    GameTestHelpers.assertEquals(helper, "Cells from the cell block", 4, cells.getCount());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void recipeBookLosesNoPartlyChargedCells(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    giveCellBlockIngredients(
        player, savedCell(1000), savedCell(2000), savedCell(3000), savedCell(4000));
    CraftingTestHelper.craftFromRecipeBook(helper, player, "energy_cell_block");
    GameTestHelpers.assertEquals(
        helper,
        "Cells in the inventory",
        4,
        GameTestHelpers.countEnergyCells(player.getInventory()));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void savedCellKeepsItsEnergyAndBar(GameTestHelper helper) {
    ItemStack cell = savedCell(4000);
    GameTestHelpers.assertEquals(
        helper, "Energy of the saved cell", 1000, GameTestHelpers.storedEnergy(cell));
    GameTestHelpers.assertEquals(helper, "Bar width at 20 %", 3, cell.getBarWidth());
    GameTestHelpers.assertEquals(helper, "Stack size of a cell", 1, cell.getMaxStackSize());
    helper.succeed();
  }

  private static ItemStack savedCell(int damage) {
    CompoundTag savedCell = new CompoundTag();
    savedCell.putString("id", "scrap_tech_workshop:energy_cell");
    savedCell.putByte("Count", (byte) 1);
    CompoundTag itemTag = new CompoundTag();
    itemTag.putInt("Damage", damage);
    savedCell.put("tag", itemTag);
    return ItemStack.of(savedCell);
  }

  private static void giveCellBlockIngredients(ServerPlayer player, ItemStack... cells) {
    for (ItemStack cell : cells) {
      player.getInventory().add(cell);
    }
    player.getInventory().add(new ItemStack(ModItems.RECLAIMED_COPPER_WIRE.get(), 4));
    player.getInventory().add(new ItemStack(Items.REDSTONE));
    player.getInventory().tick();
  }

  private static void assertSentUnchanged(
      GameTestHelper helper, String recipeName, int ingredientCount, int resultCount) {
    Recipe<?> recipe =
        helper
            .getLevel()
            .getRecipeManager()
            .byKey(new ResourceLocation(Constants.MOD_ID, recipeName))
            .orElseThrow();
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    ClientboundUpdateRecipesPacket.toNetwork(buffer, recipe);
    Recipe<?> receivedRecipe = ClientboundUpdateRecipesPacket.fromNetwork(buffer);
    GameTestHelpers.assertEquals(
        helper, "Type of " + recipeName, recipe.getClass(), receivedRecipe.getClass());
    GameTestHelpers.assertEquals(
        helper,
        "Ingredients of " + recipeName,
        ingredientCount,
        receivedRecipe.getIngredients().size());
    for (int i = 0; i < ingredientCount; i++) {
      GameTestHelpers.assertEquals(
          helper,
          "Items of ingredient " + i + " of " + recipeName,
          itemsOf(recipe.getIngredients().get(i)),
          itemsOf(receivedRecipe.getIngredients().get(i)));
    }
    ItemStack receivedResult =
        receivedRecipe.getResultItem(helper.getLevel().registryAccess());
    GameTestHelpers.assertEquals(
        helper,
        "Result of " + recipeName,
        recipe.getResultItem(helper.getLevel().registryAccess()).getItem(),
        receivedResult.getItem());
    GameTestHelpers.assertEquals(
        helper, "Result count of " + recipeName, resultCount, receivedResult.getCount());
  }

  private static List<Item> itemsOf(Ingredient ingredient) {
    return Arrays.stream(ingredient.getItems()).map(ItemStack::getItem).toList();
  }

  private static void assertCellValues(
      GameTestHelper helper, Item cellItem, int capacity, int chargeRate, int dischargeRate) {
    EnergyCell energyCell = (EnergyCell) cellItem;
    GameTestHelpers.assertEquals(
        helper,
        "Energy of a new " + cellItem,
        capacity,
        GameTestHelpers.storedEnergy(new ItemStack(cellItem)));
    ItemStack halfFullCell = GameTestHelpers.energyCell(cellItem, capacity / 2);
    GameTestHelpers.assertEquals(
        helper,
        "Discharge rate of " + cellItem,
        dischargeRate,
        energyCell.extractEnergy(halfFullCell, capacity));
    GameTestHelpers.assertEquals(
        helper,
        "Charge rate of " + cellItem,
        chargeRate,
        energyCell.addEnergy(halfFullCell, capacity));
  }
}
