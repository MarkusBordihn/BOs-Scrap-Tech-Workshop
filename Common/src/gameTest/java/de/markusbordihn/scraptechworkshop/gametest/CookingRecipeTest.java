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

import com.google.gson.JsonObject;
import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.data.scrap.ScrapType;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.registry.item.ScrapBoxBlockItemRegistry;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class CookingRecipeTest {

  private static final FileToIdConverter RECIPE_FILES = FileToIdConverter.json("recipes");
  private static final int FURNACE_INGREDIENT_SLOT = 0;
  private static final int FURNACE_FUEL_SLOT = 1;
  private static final int FURNACE_RESULT_SLOT = 2;

  private CookingRecipeTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void resultHasTheCountFromTheFile(GameTestHelper helper) {
    MinecraftServer server = helper.getLevel().getServer();
    List<String> mismatches = new ArrayList<>();
    RECIPE_FILES
        .listMatchingResources(server.getResourceManager())
        .forEach(
            (fileLocation, resource) -> {
              if (!fileLocation.getNamespace().equals(Constants.MOD_ID)) {
                return;
              }

              server
                  .getRecipeManager()
                  .byKey(RECIPE_FILES.fileToId(fileLocation))
                  .filter(AbstractCookingRecipe.class::isInstance)
                  .ifPresent(
                      recipe -> {
                        int resultCount =
                            recipe.getResultItem(server.registryAccess()).getCount();
                        try (Reader reader = resource.openAsReader()) {
                          JsonObject recipeJson = GsonHelper.parse(reader);
                          int fileCount = GsonHelper.getAsInt(recipeJson, "count", 1);
                          if (fileCount != resultCount) {
                            mismatches.add(
                                recipe.getId().getPath()
                                    + " ("
                                    + fileCount
                                    + " in the file, "
                                    + resultCount
                                    + " in the game)");
                          }
                        } catch (IOException e) {
                          helper.fail("Could not read " + fileLocation);
                        }
                      });
            });
    GameTestHelpers.assertTrue(
        helper, mismatches.size() + " recipes differ: " + mismatches, mismatches.isEmpty());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 450)
  public static void blastFurnaceGivesTheFullCountForEachBox(GameTestHelper helper) {
    Container furnace =
        placeFurnace(
            helper,
            Blocks.BLAST_FURNACE,
            new ItemStack(ScrapBoxBlockItemRegistry.getScrapBoxItem(ScrapType.COPPER), 2));
    helper.succeedWhen(() -> assertResult(helper, furnace, Items.COPPER_INGOT, 18, 0));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 450)
  public static void furnaceGivesTheFullCountForEachScrap(GameTestHelper helper) {
    Container furnace =
        placeFurnace(helper, Blocks.FURNACE, new ItemStack(ModItems.IRON_SCRAP.get(), 2));
    helper.succeedWhen(() -> assertResult(helper, furnace, Items.IRON_NUGGET, 4, 0));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 300)
  public static void furnaceWaitsUntilTheFullCountFits(GameTestHelper helper) {
    Container furnace =
        placeFurnace(
            helper,
            Blocks.BLAST_FURNACE,
            new ItemStack(ScrapBoxBlockItemRegistry.getScrapBoxItem(ScrapType.COPPER)));
    furnace.setItem(FURNACE_RESULT_SLOT, new ItemStack(Items.COPPER_INGOT, 56));
    helper.runAfterDelay(
        250,
        () -> {
          assertResult(helper, furnace, Items.COPPER_INGOT, 56, 1);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 150)
  public static void vanillaRecipeStillFillsTheLastPlace(GameTestHelper helper) {
    Container furnace =
        placeFurnace(helper, Blocks.BLAST_FURNACE, new ItemStack(Items.RAW_IRON, 2));
    furnace.setItem(FURNACE_RESULT_SLOT, new ItemStack(Items.IRON_INGOT, 63));
    helper.succeedWhen(() -> assertResult(helper, furnace, Items.IRON_INGOT, 64, 1));
  }

  private static Container placeFurnace(
      GameTestHelper helper, Block furnaceBlock, ItemStack ingredient) {
    helper.setBlock(GameTestHelpers.CENTER, furnaceBlock);
    Container furnace = GameTestHelpers.containerAt(helper, GameTestHelpers.CENTER);
    furnace.setItem(FURNACE_INGREDIENT_SLOT, ingredient);
    furnace.setItem(FURNACE_FUEL_SLOT, new ItemStack(Items.COAL));
    return furnace;
  }

  private static void assertResult(
      GameTestHelper helper,
      Container furnace,
      Item resultItem,
      int resultCount,
      int remainingIngredients) {
    GameTestHelpers.assertEquals(
        helper,
        "Remaining ingredients",
        remainingIngredients,
        furnace.getItem(FURNACE_INGREDIENT_SLOT).getCount());
    GameTestHelpers.assertEquals(
        helper,
        "Count of " + resultItem,
        resultCount,
        GameTestHelpers.countItem(furnace, resultItem));
  }
}
