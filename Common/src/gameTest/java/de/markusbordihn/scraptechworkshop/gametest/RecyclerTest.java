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
import static de.markusbordihn.scraptechworkshop.gametest.GameTestHelpers.FLOOR;

import com.google.gson.JsonObject;
import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.block.entity.recycler.RecyclerBlockEntity;
import de.markusbordihn.scraptechworkshop.block.entity.recycler.RecyclerRecipeHandler;
import de.markusbordihn.scraptechworkshop.block.entity.recycler.RecyclerSlots;
import de.markusbordihn.scraptechworkshop.block.entity.recycler.RecyclerState;
import de.markusbordihn.scraptechworkshop.block.entity.recycler.RecyclerTickProcessor;
import de.markusbordihn.scraptechworkshop.block.recycler.RecyclerBlock;
import de.markusbordihn.scraptechworkshop.data.recycler.RecyclerStatus;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.menu.RecyclerMenu;
import de.markusbordihn.scraptechworkshop.recipe.recycler.RecyclerRecipe;
import de.markusbordihn.scraptechworkshop.recipe.recycler.RecyclerRecipeSerializer;
import de.markusbordihn.scraptechworkshop.recipe.recycler.RecyclerRecipeType;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RecyclerTest {

  private static final int BUTTON_RECIPE_TICKS = 100;
  private static final int ENERGY_CAPACITY = 10000;
  private static final int WOOL_RECIPE_TICKS = 160;
  private static final int MAXIMUM_STACK = 64;
  private static final int SCRAP_INPUT = 3;
  private static final int IRON_SCRAP_MINIMUM_ROLL = 2;
  private static final int FREE_SPACE_BELOW_MAXIMUM_ROLL = IRON_SCRAP_MINIMUM_ROLL + 1;
  private static final int OUTPUT_ROLL_TRIALS = 2000;
  private static final int FULL_SLOT_PERCENTAGE_WITHOUT_LOSS = 50;
  private static final int PERCENTAGE_TOLERANCE = 15;
  private static final String ONE_TICK_RECIPE_JSON =
      """
      {
        "match": {"item": "minecraft:dragon_breath"},
        "primary_output": {"item": "minecraft:stick", "count": 1},
        "process_time": 1
      }
      """;

  private RecyclerTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void processesOneInputIntoTheRecipeOutput(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper,ENERGY_CAPACITY);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON));
    helper.succeedWhen(
        () -> {
          assertCount(helper, recycler, Items.OAK_BUTTON, 0);
          assertCount(helper, recycler, Items.STICK, 1);
          GameTestHelpers.assertTrue(
              helper, "No energy was used", recycler.getCurrentEnergy() < ENERGY_CAPACITY);
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 400)
  public static void scrapWithoutItsOwnRecipeIsUsedUp(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper, ENERGY_CAPACITY);
    recycler.setItem(
        RecyclerSlots.INPUT_SLOT, new ItemStack(ModItems.PLASTIC_SCRAP.get(), SCRAP_INPUT));
    helper.succeedWhen(
        () -> {
          assertCount(helper, recycler, ModItems.PLASTIC_SCRAP.get(), 0);
          GameTestHelpers.assertTrue(
              helper,
              "More metal scrap than input",
              GameTestHelpers.countItem(recycler, ModItems.METAL_SCRAP.get()) <= SCRAP_INPUT);
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 400)
  public static void usesTheProcessTimeOfTheRecipe(GameTestHelper helper) {
    GameTestHelpers.placeOnFloor(
        helper, GameTestHelpers.createSurvivalPlayer(helper), ModBlockItems.RECYCLER.get());
    RecyclerBlockEntity recycler = GameTestHelpers.blockEntity(helper, RecyclerBlockEntity.class);
    recycler.setCurrentEnergy(ENERGY_CAPACITY);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.WHITE_WOOL));
    helper.runAfterDelay(
        WOOL_RECIPE_TICKS + 40,
        () -> {
          assertCount(helper, recycler, Items.WHITE_WOOL, 0);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 300)
  public static void savedRecyclerOfAnOlderVersionUsesTheRecipeTime(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper, ENERGY_CAPACITY);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON));
    GameTestHelpers.updateTag(
        recycler,
        compoundTag -> {
          compoundTag.putInt("Progress", 1500);
          compoundTag.putInt("MaxProgress", 2000);
        });
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS / 2, () -> assertCount(helper, recycler, Items.OAK_BUTTON, 1));
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS + 20,
        () -> {
          assertCount(helper, recycler, Items.STICK, 1);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void documentedInputsHaveARecipe(GameTestHelper helper) {
    List<Item> itemsWithoutRecipe =
        Stream.of(
                Items.WHITE_WOOL,
                Items.IRON_ORE,
                Items.COPPER_ORE,
                Items.AMETHYST_CLUSTER,
                Items.REPEATER,
                Items.COBBLESTONE)
            .filter(
                item ->
                    RecyclerRecipeHandler.findRecipe(helper.getLevel(), new ItemStack(item))
                        == null)
            .toList();
    GameTestHelpers.assertTrue(
        helper, "No recipe for " + itemsWithoutRecipe, itemsWithoutRecipe.isEmpty());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void everyRecipeTagContainsItems(GameTestHelper helper) {
    List<ResourceLocation> emptyTags =
        helper
            .getLevel()
            .getRecipeManager()
            .getAllRecipesFor(RecyclerRecipeType.INSTANCE)
            .stream()
            .filter(recipe -> !recipe.match().isItemMatch())
            .map(recipe -> recipe.match().getTag())
            .filter(tag -> !BuiltInRegistries.ITEM.getTagOrEmpty(tag).iterator().hasNext())
            .map(TagKey::location)
            .sorted()
            .toList();
    GameTestHelpers.assertTrue(
        helper,
        emptyTags.size() + " recipes match nothing, empty tags: " + emptyTags,
        emptyTags.isEmpty());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 300)
  public static void doesNotProcessWithoutEnergy(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper,0);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON, 2));
    helper.runAfterDelay(
        2 * BUTTON_RECIPE_TICKS,
        () -> {
          assertCount(helper, recycler, Items.OAK_BUTTON, 2);
          assertCount(helper, recycler, Items.STICK, 0);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 300)
  public static void keepsTheInputWhenTheEnergyRunsOut(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper, 10);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON));
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS + 20,
        () -> {
          GameTestHelpers.assertEquals(helper, "Energy left", 0, recycler.getCurrentEnergy());
          assertCount(helper, recycler, Items.OAK_BUTTON, 1);
          assertCount(helper, recycler, Items.STICK, 0);
          recycler.setCurrentEnergy(ENERGY_CAPACITY);
        });
    helper.runAfterDelay(
        2 * BUTTON_RECIPE_TICKS + 40,
        () -> {
          assertCount(helper, recycler, Items.OAK_BUTTON, 0);
          assertCount(helper, recycler, Items.STICK, 1);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, batch = "recycler_one_tick_recipe")
  public static void oneTickRecipeNeedsEnergy(GameTestHelper helper) {
    RecipeManager recipeManager = helper.getLevel().getRecipeManager();
    List<Recipe<?>> bundledRecipes = List.copyOf(recipeManager.getRecipes());
    List<Recipe<?>> recipes = new ArrayList<>(bundledRecipes);
    recipes.add(
        RecyclerRecipeSerializer.INSTANCE.fromJson(
            new ResourceLocation(Constants.MOD_ID, "one_tick"),
            GsonHelper.parse(ONE_TICK_RECIPE_JSON)));
    recipeManager.replaceRecipes(recipes);

    RecyclerBlockEntity recycler = placeRecycler(helper, 0);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.DRAGON_BREATH));
    helper.runAfterDelay(
        20,
        () -> {
          int inputCount = GameTestHelpers.countItem(recycler, Items.DRAGON_BREATH);
          int outputCount = GameTestHelpers.countItem(recycler, Items.STICK);
          recycler.setCurrentEnergy(ENERGY_CAPACITY);
          helper.runAfterDelay(
              20,
              () -> {
                recipeManager.replaceRecipes(bundledRecipes);
                GameTestHelpers.assertEquals(helper, "Input without energy", 1, inputCount);
                GameTestHelpers.assertEquals(helper, "Output without energy", 0, outputCount);
                assertCount(helper, recycler, Items.DRAGON_BREATH, 0);
                assertCount(helper, recycler, Items.STICK, 1);
                helper.succeed();
              });
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 300)
  public static void keepsTheInputWhileTheOutputIsFull(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper,ENERGY_CAPACITY);
    fillOutput(recycler.getContainer().getItems(), RecyclerSlots.LAST_OUTPUT_SLOT);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON, 2));
    helper.runAfterDelay(
        2 * BUTTON_RECIPE_TICKS,
        () -> {
          assertCount(helper, recycler, Items.OAK_BUTTON, 2);
          assertStatus(helper, RecyclerStatus.ERROR);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void losesNoOutputWhenItIsNearlyFull(GameTestHelper helper) {
    NonNullList<ItemStack> items = NonNullList.withSize(RecyclerSlots.TOTAL_SLOTS, ItemStack.EMPTY);
    ItemStack ironOre = new ItemStack(Items.IRON_ORE, MAXIMUM_STACK);
    RecyclerRecipe recipe = RecyclerRecipeHandler.findRecipe(helper.getLevel(), ironOre);
    int processedCount = 0;
    int fullSlotCount = 0;
    for (int i = 0; i < OUTPUT_ROLL_TRIALS; i++) {
      fillOutputExceptScrapSpace(items);
      ironOre.setCount(MAXIMUM_STACK);
      if (RecyclerRecipeHandler.canProcessRecipe(recipe, ironOre, items)) {
        RecyclerRecipeHandler.processRecipe(recipe, ironOre, items);
        processedCount++;
        if (items.get(RecyclerSlots.LAST_OUTPUT_SLOT).getCount() == MAXIMUM_STACK) {
          fullSlotCount++;
        }
      }
    }

    int fullSlotPercentage = processedCount == 0 ? 0 : 100 * fullSlotCount / processedCount;
    GameTestHelpers.assertTrue(
        helper,
        "Rolls of 2 and 3 fit and are equally common, but "
            + fullSlotPercentage
            + " % of the results filled the slot, so larger rolls were cut off",
        fullSlotPercentage <= FULL_SLOT_PERCENTAGE_WITHOUT_LOSS + PERCENTAGE_TOLERANCE);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 700)
  public static void wastesNoEnergyWhenTheOutputIsNearlyFull(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper, ENERGY_CAPACITY);
    fillOutputExceptScrapSpace(recycler.getContainer().getItems());
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
    helper.runAfterDelay(
        600,
        () -> {
          int usedEnergy = ENERGY_CAPACITY - recycler.getCurrentEnergy();
          GameTestHelpers.assertTrue(
              helper,
              "Used " + usedEnergy + " mAh in 600 ticks without finishing a 200 tick operation",
              recycler.getItem(RecyclerSlots.INPUT_SLOT).isEmpty() || usedEnergy == 0);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void breakingWhileProcessingReturnsTheInput(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    RecyclerBlockEntity recycler = placeRecycler(helper,ENERGY_CAPACITY);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON, 3));
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS / 2,
        () -> {
          assertStatus(helper, RecyclerStatus.WORKING);
          GameTestHelpers.breakBlock(helper, player, CENTER, new ItemStack(Items.IRON_PICKAXE));
          GameTestHelpers.assertEquals(
              helper,
              "Dropped buttons",
              3,
              GameTestHelpers.countDropped(helper, Items.OAK_BUTTON));
          GameTestHelpers.assertEquals(
              helper,
              "Dropped sticks",
              0,
              GameTestHelpers.countDropped(helper, Items.STICK));
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 400)
  public static void changingTheInputRestartsTheProgress(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper,ENERGY_CAPACITY);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON));
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS - 10,
        () -> recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.WHITE_WOOL)));
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS + 10,
        () -> {
          assertCount(helper, recycler, Items.WHITE_WOOL, 1);
          assertCount(helper, recycler, ModItems.FIBER_SCRAP.get(), 0);
          assertCount(helper, recycler, Items.STICK, 0);
        });
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS + WOOL_RECIPE_TICKS + 40,
        () -> {
          assertCount(helper, recycler, Items.WHITE_WOOL, 0);
          assertCount(helper, recycler, Items.STICK, 0);
          GameTestHelpers.assertTrue(
              helper,
              "The wool was not recycled",
              GameTestHelpers.countItem(recycler, ModItems.FIBER_SCRAP.get()) > 0);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void ejectsUnknownItemsWithoutLoss(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper,ENERGY_CAPACITY);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.DRAGON_BREATH, 3));
    helper.runAfterDelay(
        150,
        () -> {
          assertCount(helper, recycler, Items.DRAGON_BREATH, 0);
          GameTestHelpers.assertEquals(
              helper, "Ejected items", 3, countAround(helper, Items.DRAGON_BREATH));
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 400)
  public static void ejectedItemsFlyAwayFromTheRecycler(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper,ENERGY_CAPACITY);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.DRAGON_BREATH, 8));
    Direction front = helper.getBlockState(CENTER).getValue(RecyclerBlock.FACING);
    helper.onEachTick(
        () ->
            itemsAround(helper, Items.DRAGON_BREATH)
                .forEach(
                    itemEntity ->
                        GameTestHelpers.assertTrue(
                            helper,
                            "An ejected item moves back to the recycler",
                            itemEntity.getDeltaMovement().dot(Vec3.atLowerCornerOf(front.getNormal()))
                                <= 0.0D)));
    helper.runAfterDelay(
        360,
        () -> {
          assertCount(helper, recycler, Items.DRAGON_BREATH, 0);
          GameTestHelpers.assertEquals(
              helper, "Ejected items", 8, countAround(helper, Items.DRAGON_BREATH));
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void thrownItemsAreTakenAndSaved(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper,0);
    Vec3 aboveTheRecycler = new Vec3(1.5D, 2.2D, 1.5D);
    dropItem(helper, aboveTheRecycler, new ItemStack(Items.OAK_BUTTON, 3));
    helper
        .startSequence()
        .thenIdle(20)
        .thenExecute(
            () -> {
              assertCount(helper, recycler, Items.OAK_BUTTON, 3);
              helper.getLevel().getChunkAt(recycler.getBlockPos()).setUnsaved(false);
              dropItem(helper, aboveTheRecycler, new ItemStack(Items.OAK_BUTTON, 2));
            })
        .thenWaitUntil(() -> assertCount(helper, recycler, Items.OAK_BUTTON, 5))
        .thenExecute(
            () -> {
              GameTestHelpers.assertTrue(
                  helper,
                  "The grown input is not marked for saving",
                  helper.getLevel().getChunkAt(recycler.getBlockPos()).isUnsaved());
              GameTestHelpers.assertEquals(
                  helper, "Buttons on the ground", 0, countAround(helper, Items.OAK_BUTTON));
            })
        .thenSucceed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void comparatorFollowsTheProgress(GameTestHelper helper) {
    BlockPos comparatorPos = CENTER.east();
    RecyclerBlockEntity recycler = placeRecycler(helper,ENERGY_CAPACITY);
    helper.setBlock(comparatorPos.below(), Blocks.STONE);
    helper.setBlock(
        comparatorPos,
        Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
    helper.runAfterDelay(
        5,
        () -> {
          GameTestHelpers.assertEquals(
              helper, "Signal when idle", 0, comparatorSignal(helper, comparatorPos));
          recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON));
        });
    helper.runAfterDelay(
        5 + BUTTON_RECIPE_TICKS / 2,
        () -> {
          int signal = comparatorSignal(helper, comparatorPos);
          GameTestHelpers.assertTrue(
              helper, "Signal at half of the progress: " + signal, signal >= 4 && signal <= 9);
        });
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS + 20,
        () -> {
          assertCount(helper, recycler, Items.STICK, 1);
          GameTestHelpers.assertEquals(
              helper, "Signal when done", 0, comparatorSignal(helper, comparatorPos));
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void stackBetweenTwoRecyclersIsNotDuplicated(GameTestHelper helper) {
    BlockPos neighborPos = CENTER.east();
    placeRecycler(helper,0);
    helper.setBlock(neighborPos, helper.getBlockState(CENTER));
    dropItem(helper, new Vec3(2.0D, 2.2D, 1.5D), new ItemStack(Items.IRON_INGOT, MAXIMUM_STACK));
    helper.runAfterDelay(
        40,
        () -> {
          int recyclerCount =
              GameTestHelpers.countItem(
                      GameTestHelpers.containerAt(helper, CENTER), Items.IRON_INGOT)
                  + GameTestHelpers.countItem(
                      GameTestHelpers.containerAt(helper, neighborPos), Items.IRON_INGOT);
          GameTestHelpers.assertTrue(helper, "No recycler took the items", recyclerCount > 0);
          GameTestHelpers.assertEquals(
              helper,
              "Iron ingots after dropping 64 between two recyclers",
              MAXIMUM_STACK,
              recyclerCount + countAround(helper, Items.IRON_INGOT));
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void insertedBatteryPowersANewRecycler(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, ModBlockItems.RECYCLER.get());
    RecyclerBlockEntity recycler = GameTestHelpers.blockEntity(helper, RecyclerBlockEntity.class);
    helper.runAfterDelay(
        10,
        () ->
            GameTestHelpers.shiftClickFromInventory(
                openMenu(recycler, player), player, new ItemStack(ModItems.ENERGY_CELL.get())));
    helper.runAfterDelay(
        150,
        () -> {
          assertCount(helper, recycler, ModItems.ENERGY_CELL.get(), 1);
          GameTestHelpers.assertTrue(
              helper,
              "The recycler has no energy 140 ticks after a full cell was inserted",
              recycler.getCurrentEnergy() > 0);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 300)
  public static void batteryTransferKeepsTheEnergySum(GameTestHelper helper) {
    RecyclerBlockEntity recycler =
        reloadWithBattery(
            helper, 0, GameTestHelpers.energyCell(ModItems.ENERGY_CELL_BLOCK.get(), 6000));
    helper.runAfterDelay(
        200,
        () -> {
          GameTestHelpers.assertTrue(
              helper, "The battery was not used", recycler.getCurrentEnergy() > 0);
          GameTestHelpers.assertEquals(
              helper,
              "Energy in battery and recycler",
              6000,
              batteryEnergy(recycler) + recycler.getCurrentEnergy());
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void drainedBatteryBecomesAnEmptyCell(GameTestHelper helper) {
    RecyclerBlockEntity recycler =
        reloadWithBattery(helper, 0, GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 50));
    helper.runAfterDelay(
        150,
        () -> {
          GameTestHelpers.assertTrue(
              helper, "The battery was not used", recycler.getCurrentEnergy() > 0);
          GameTestHelpers.assertEquals(
              helper,
              "Battery after draining it",
              ModItems.EMPTY_ENERGY_CELL.get(),
              recycler.getItem(RecyclerSlots.BATTERY_SLOT).getItem());
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void acceptedEnergyIsStoredInAnEmptyCell(GameTestHelper helper) {
    RecyclerBlockEntity recycler =
        reloadWithBattery(
            helper, ENERGY_CAPACITY, new ItemStack(ModItems.EMPTY_ENERGY_CELL.get()));
    int acceptedEnergy = recycler.receiveEnergy(100, false);
    GameTestHelpers.assertEquals(
        helper,
        "Stored part of the accepted energy",
        acceptedEnergy,
        recycler.getCurrentEnergy() - ENERGY_CAPACITY + batteryEnergy(recycler));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void acceptsNoEnergyForAStackOfEmptyCells(GameTestHelper helper) {
    RecyclerBlockEntity recycler =
        reloadWithBattery(
            helper, ENERGY_CAPACITY, new ItemStack(ModItems.EMPTY_ENERGY_CELL.get(), 16));
    GameTestHelpers.assertTrue(
        helper, "The recycler asks for energy", !recycler.canAcceptExternalEnergy());
    GameTestHelpers.assertEquals(
        helper, "Reported free space", 0, recycler.getTotalSpaceAvailable());
    GameTestHelpers.assertEquals(
        helper, "Accepted energy", 0, recycler.receiveEnergy(100, false));
    assertCount(helper, recycler, ModItems.EMPTY_ENERGY_CELL.get(), 16);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickPutsOneEmptyCellIntoTheBatterySlot(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    RecyclerBlockEntity recycler = placeRecycler(helper,0);
    GameTestHelpers.shiftClickFromInventory(
        openMenu(recycler, player),
        player,
        new ItemStack(ModItems.EMPTY_ENERGY_CELL.get(), 16));
    GameTestHelpers.assertEquals(
        helper,
        "Cells in the battery slot",
        1,
        recycler.getItem(RecyclerSlots.BATTERY_SLOT).getCount());
    assertCount(helper, recycler, ModItems.EMPTY_ENERGY_CELL.get(), 1);
    GameTestHelpers.assertEquals(
        helper,
        "Cells left in the inventory",
        15,
        GameTestHelpers.countEnergyCells(player.getInventory()));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickMovesItemsBothWays(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    RecyclerBlockEntity recycler = placeRecycler(helper,0);
    RecyclerMenu menu = openMenu(recycler, player);
    GameTestHelpers.shiftClickFromInventory(menu, player, new ItemStack(Items.OAK_BUTTON, 40));
    GameTestHelpers.assertEquals(
        helper,
        "Buttons in the input",
        40,
        recycler.getItem(RecyclerSlots.INPUT_SLOT).getCount());
    GameTestHelpers.assertEquals(
        helper,
        "Buttons left in the inventory",
        0,
        GameTestHelpers.countItem(player.getInventory(), Items.OAK_BUTTON));

    GameTestHelpers.shiftClickFromInventory(
        menu, player, new ItemStack(ModItems.ENERGY_CELL.get()));
    GameTestHelpers.assertEquals(
        helper,
        "Item in the battery slot",
        ModItems.ENERGY_CELL.get(),
        recycler.getItem(RecyclerSlots.BATTERY_SLOT).getItem());

    recycler.setItem(
        RecyclerSlots.FIRST_OUTPUT_SLOT, new ItemStack(Items.STICK, 12));
    menu.clicked(RecyclerSlots.INPUT_SLOT, 0, ClickType.QUICK_MOVE, player);
    menu.clicked(RecyclerSlots.FIRST_OUTPUT_SLOT, 0, ClickType.QUICK_MOVE, player);
    GameTestHelpers.assertEquals(
        helper,
        "Buttons back in the inventory",
        40,
        GameTestHelpers.countItem(player.getInventory(), Items.OAK_BUTTON));
    GameTestHelpers.assertEquals(
        helper,
        "Sticks in the inventory",
        12,
        GameTestHelpers.countItem(player.getInventory(), Items.STICK));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickPutsACellBlockIntoTheBatterySlot(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    RecyclerBlockEntity recycler = placeRecycler(helper,0);
    GameTestHelpers.shiftClickFromInventory(
        openMenu(recycler, player), player, new ItemStack(ModItems.ENERGY_CELL_BLOCK.get()));
    GameTestHelpers.assertEquals(
        helper,
        "Item in the battery slot",
        ModItems.ENERGY_CELL_BLOCK.get(),
        recycler.getItem(RecyclerSlots.BATTERY_SLOT).getItem());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void upgradeSlotAcceptsASpeedUpgrade(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    RecyclerBlockEntity recycler = placeRecycler(helper,0);
    RecyclerMenu menu = openMenu(recycler, player);
    menu.setCarried(new ItemStack(ModItems.SPEED_UPGRADE.get()));
    menu.clicked(RecyclerSlots.FIRST_UPGRADE_SLOT, 0, ClickType.PICKUP, player);
    GameTestHelpers.assertEquals(
        helper,
        "Item in the upgrade slot",
        ModItems.SPEED_UPGRADE.get(),
        recycler.getItem(RecyclerSlots.FIRST_UPGRADE_SLOT).getItem());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void upgradeSlotTakesOneUpgrade(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    RecyclerBlockEntity recycler = placeRecycler(helper,0);
    RecyclerMenu menu = openMenu(recycler, player);
    menu.setCarried(new ItemStack(ModItems.SPEED_UPGRADE.get(), 3));
    menu.clicked(RecyclerSlots.FIRST_UPGRADE_SLOT, 0, ClickType.PICKUP, player);
    GameTestHelpers.assertEquals(
        helper,
        "Upgrades in the slot",
        1,
        recycler.getItem(RecyclerSlots.FIRST_UPGRADE_SLOT).getCount());
    GameTestHelpers.assertEquals(
        helper, "Upgrades left on the cursor", 2, menu.getCarried().getCount());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickKeepsSurplusUpgradesInTheInventory(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    RecyclerBlockEntity recycler = placeRecycler(helper,0);
    GameTestHelpers.shiftClickFromInventory(
        openMenu(recycler, player), player, new ItemStack(ModItems.SPEED_UPGRADE.get(), 5));
    GameTestHelpers.assertEquals(
        helper,
        "Upgrades in the first slot",
        1,
        recycler.getItem(RecyclerSlots.FIRST_UPGRADE_SLOT).getCount());
    GameTestHelpers.assertEquals(
        helper,
        "Upgrades in the second slot",
        1,
        recycler.getItem(RecyclerSlots.LAST_UPGRADE_SLOT).getCount());
    GameTestHelpers.assertTrue(
        helper,
        "An upgrade is in the input",
        recycler.getItem(RecyclerSlots.INPUT_SLOT).isEmpty());
    GameTestHelpers.assertEquals(
        helper,
        "Upgrades left in the inventory",
        3,
        GameTestHelpers.countItem(player.getInventory(), ModItems.SPEED_UPGRADE.get()));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void speedUpgradesShortenTheWork(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper,ENERGY_CAPACITY);
    recycler.setItem(
        RecyclerSlots.FIRST_UPGRADE_SLOT, new ItemStack(ModItems.SPEED_UPGRADE.get()));
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON));
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS / 2 + 5,
        () -> {
          assertCount(helper, recycler, Items.STICK, 1);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void creativeSpeedUpgradeWorksTenTimesFaster(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper, ENERGY_CAPACITY);
    recycler.setItem(
        RecyclerSlots.FIRST_UPGRADE_SLOT, new ItemStack(ModItems.CREATIVE_SPEED_UPGRADE.get()));
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON));
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS / 10 + 5,
        () -> {
          assertCount(helper, recycler, Items.STICK, 1);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 400)
  public static void hoppersFillTheInputAndEmptyTheOutput(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper,ENERGY_CAPACITY);
    helper.setBlock(FLOOR, Blocks.HOPPER);
    helper.setBlock(CENTER.above(), Blocks.HOPPER);
    GameTestHelpers.containerAt(helper, CENTER.above())
        .setItem(0, new ItemStack(Items.OAK_BUTTON, 2));
    helper.succeedWhen(
        () -> {
          assertCount(helper, recycler, Items.OAK_BUTTON, 0);
          GameTestHelpers.assertEquals(
              helper,
              "Sticks in the lower hopper",
              2,
              GameTestHelpers.countItem(
                  GameTestHelpers.containerAt(helper, FLOOR), Items.STICK));
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 500)
  public static void continuesAfterSavingAndLoading(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper,ENERGY_CAPACITY);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON, 2));
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS / 2,
        () -> {
          int energyBefore = recycler.getCurrentEnergy();
          RecyclerBlockEntity loadedRecycler =
              GameTestHelpers.saveAndReload(helper, RecyclerBlockEntity.class);
          assertCount(helper, loadedRecycler, Items.OAK_BUTTON, 2);
          GameTestHelpers.assertEquals(
              helper, "Energy after loading", energyBefore, loadedRecycler.getCurrentEnergy());
        });
    helper.runAfterDelay(
        4 * BUTTON_RECIPE_TICKS,
        () -> {
          RecyclerBlockEntity loadedRecycler =
              GameTestHelpers.blockEntity(helper, RecyclerBlockEntity.class);
          assertCount(helper, loadedRecycler, Items.OAK_BUTTON, 0);
          assertCount(helper, loadedRecycler, Items.STICK, 2);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, timeoutTicks = 200)
  public static void keepsTheProgressAfterSavingAndLoading(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper, ENERGY_CAPACITY);
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON));
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS / 2,
        () -> GameTestHelpers.saveAndReload(helper, RecyclerBlockEntity.class));
    helper.runAfterDelay(
        BUTTON_RECIPE_TICKS + 10,
        () -> {
          assertCount(
              helper,
              GameTestHelpers.blockEntity(helper, RecyclerBlockEntity.class),
              Items.STICK,
              1);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void waitingRecyclerReportsNoChange(GameTestHelper helper) {
    RecyclerBlockEntity recycler = placeRecycler(helper, ENERGY_CAPACITY);
    GameTestHelpers.assertTrue(helper, "The empty recycler changed", !hasActiveTickChange(recycler));
    recycler.setItem(RecyclerSlots.INPUT_SLOT, new ItemStack(Items.OAK_BUTTON));
    GameTestHelpers.assertTrue(
        helper, "The working recycler did not change", hasActiveTickChange(recycler));
    fillOutput(recycler.getContainer().getItems(), RecyclerSlots.LAST_OUTPUT_SLOT);
    GameTestHelpers.assertTrue(helper, "The full recycler changed", !hasActiveTickChange(recycler));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void prefersTheRecipeWithTheHigherWeight(GameTestHelper helper) {
    RecipeManager recipeManager = helper.getLevel().getRecipeManager();
    List<Recipe<?>> bundledRecipes = List.copyOf(recipeManager.getRecipes());
    List<Recipe<?>> recipes = new ArrayList<>(bundledRecipes);
    ResourceLocation heavyRecipe = new ResourceLocation(Constants.MOD_ID, "recycler/a_heavy");
    ResourceLocation lightRecipe = new ResourceLocation(Constants.MOD_ID, "recycler/z_light");
    recipes.add(weightedRecipe(heavyRecipe, 50));
    recipes.add(weightedRecipe(lightRecipe, 2));
    ResourceLocation selectedRecipe;
    try {
      recipeManager.replaceRecipes(recipes);
      selectedRecipe =
          RecyclerRecipeHandler.findRecipe(helper.getLevel(), new ItemStack(Items.DRAGON_BREATH))
              .getId();
    } finally {
      recipeManager.replaceRecipes(bundledRecipes);
    }
    GameTestHelpers.assertEquals(helper, "Selected recipe", heavyRecipe, selectedRecipe);
    helper.succeed();
  }

  private static RecyclerRecipe weightedRecipe(ResourceLocation recipeId, int weight) {
    JsonObject recipeJson = GsonHelper.parse(ONE_TICK_RECIPE_JSON);
    recipeJson.addProperty("weight", weight);
    return RecyclerRecipeSerializer.INSTANCE.fromJson(recipeId, recipeJson);
  }

  private static boolean hasActiveTickChange(RecyclerBlockEntity recycler) {
    RecyclerState state =
        new RecyclerState(
            recycler.getLevel(),
            recycler.getBlockPos(),
            recycler.getContainer().getItems(),
            0,
            0,
            0,
            0,
            null,
            1,
            ENERGY_CAPACITY,
            0);
    RecyclerTickProcessor.processActiveStatus(state, recycler.getBlockState());
    return RecyclerTickProcessor.processActiveStatus(state, recycler.getBlockState()).hasChanged();
  }

  static RecyclerBlockEntity placeRecycler(GameTestHelper helper, int energy) {
    GameTestHelpers.placeOnFloor(
        helper, GameTestHelpers.createSurvivalPlayer(helper), ModBlockItems.RECYCLER.get());
    RecyclerBlockEntity recycler = GameTestHelpers.blockEntity(helper, RecyclerBlockEntity.class);
    GameTestHelpers.updateTag(recycler, compoundTag -> compoundTag.putInt("Energy", energy));
    return recycler;
  }

  private static RecyclerBlockEntity reloadWithBattery(
      GameTestHelper helper, int energy, ItemStack battery) {
    placeRecycler(helper,energy).setItem(RecyclerSlots.BATTERY_SLOT, battery);
    return GameTestHelpers.saveAndReload(helper, RecyclerBlockEntity.class);
  }

  private static RecyclerMenu openMenu(RecyclerBlockEntity recycler, ServerPlayer player) {
    return (RecyclerMenu) recycler.createMenu(1, player.getInventory(), player);
  }

  private static int batteryEnergy(RecyclerBlockEntity recycler) {
    return GameTestHelpers.storedEnergy(recycler.getItem(RecyclerSlots.BATTERY_SLOT));
  }

  private static void fillOutput(NonNullList<ItemStack> items, int lastSlot) {
    for (int slot = RecyclerSlots.FIRST_OUTPUT_SLOT; slot <= lastSlot; slot++) {
      items.set(slot, new ItemStack(Items.DIRT, MAXIMUM_STACK));
    }
  }

  private static void fillOutputExceptScrapSpace(NonNullList<ItemStack> items) {
    fillOutput(items, RecyclerSlots.LAST_OUTPUT_SLOT - 1);
    items.set(
        RecyclerSlots.LAST_OUTPUT_SLOT,
        new ItemStack(ModItems.IRON_SCRAP.get(), MAXIMUM_STACK - FREE_SPACE_BELOW_MAXIMUM_ROLL));
  }

  private static void assertStatus(GameTestHelper helper, RecyclerStatus expectedStatus) {
    GameTestHelpers.assertEquals(
        helper,
        "Status",
        expectedStatus,
        helper.getBlockState(CENTER).getValue(RecyclerBlock.STATUS));
  }

  private static void assertCount(
      GameTestHelper helper, RecyclerBlockEntity recycler, Item item, int expectedCount) {
    GameTestHelpers.assertEquals(
        helper,
        "Count of " + item + " in the recycler",
        expectedCount,
        GameTestHelpers.countItem(recycler, item));
  }

  private static int comparatorSignal(GameTestHelper helper, BlockPos comparatorPos) {
    return ((ComparatorBlockEntity)
            helper.getLevel().getBlockEntity(helper.absolutePos(comparatorPos)))
        .getOutputSignal();
  }

  private static void dropItem(GameTestHelper helper, Vec3 relativePosition, ItemStack itemStack) {
    Vec3 position = helper.absoluteVec(relativePosition);
    helper
        .getLevel()
        .addFreshEntity(
            new ItemEntity(
                helper.getLevel(),
                position.x,
                position.y,
                position.z,
                itemStack,
                0.0D,
                0.0D,
                0.0D));
  }

  static int countAround(GameTestHelper helper, Item item) {
    return itemsAround(helper, item).stream()
        .mapToInt(itemEntity -> itemEntity.getItem().getCount())
        .sum();
  }

  private static List<ItemEntity> itemsAround(GameTestHelper helper, Item item) {
    return helper
        .getLevel()
        .getEntitiesOfClass(
            ItemEntity.class,
            new AABB(helper.absolutePos(CENTER)).inflate(4.0D),
            itemEntity -> itemEntity.isAlive() && itemEntity.getItem().is(item));
  }
}
