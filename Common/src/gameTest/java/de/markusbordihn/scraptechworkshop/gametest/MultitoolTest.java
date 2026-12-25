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

import de.markusbordihn.scraptechworkshop.config.MultitoolConfig;
import de.markusbordihn.scraptechworkshop.data.multitool.BatteryLevel;
import de.markusbordihn.scraptechworkshop.data.multitool.ScrapMultitoolData;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.item.tool.ScrapMultitoolItem;
import de.markusbordihn.scraptechworkshop.menu.ScrapMultitoolMenu;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;

public final class MultitoolTest {

  private static final int HELD_SLOT = 0;
  private static final int OTHER_SLOT = 9;
  private static final int BATTERY_MENU_SLOT = 0;
  private static final int FIRST_MODULE_MENU_SLOT = 1;

  private MultitoolTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void menuStoresBatteryAndModules(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ScrapMultitoolMenu menu = openMenu(player, new ItemStack(ModItems.SCRAP_MULTITOOL.get()));
    GameTestHelpers.shiftClickFromInventory(
        menu, player, GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 4000));
    GameTestHelpers.shiftClickFromInventory(
        menu, player, new ItemStack(ModItems.SPEED_UPGRADE.get()));
    menu.removed(player);
    ScrapMultitoolData storedData = ScrapMultitoolData.fromItemStack(player.getMainHandItem());
    GameTestHelpers.assertEquals(
        helper, "Energy of the battery", 4000, GameTestHelpers.storedEnergy(storedData.battery()));
    GameTestHelpers.assertEquals(helper, "Stored modules", 1, countModules(storedData));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void swappingTheOpenedToolCopiesNothing(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    player
        .getInventory()
        .setItem(OTHER_SLOT, multitoolWith(ItemStack.EMPTY, ItemStack.EMPTY));
    ScrapMultitoolMenu menu =
        openMenu(
            player,
            multitoolWith(
                GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 4000),
                new ItemStack(ModItems.SPEED_UPGRADE.get())));
    menu.clicked(
        GameTestHelpers.menuSlotOf(menu, player, OTHER_SLOT), HELD_SLOT, ClickType.SWAP, player);
    menu.removed(player);
    assertOneBatteryAndModule(helper, player, HELD_SLOT, OTHER_SLOT);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void swappingTheOpenedOffHandToolCopiesNothing(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    player
        .getInventory()
        .setItem(OTHER_SLOT, multitoolWith(ItemStack.EMPTY, ItemStack.EMPTY));
    ScrapMultitoolMenu menu =
        openOffHandMenu(
            player,
            multitoolWith(
                GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 4000),
                new ItemStack(ModItems.SPEED_UPGRADE.get())));
    menu.clicked(
        GameTestHelpers.menuSlotOf(menu, player, OTHER_SLOT),
        Inventory.SLOT_OFFHAND,
        ClickType.SWAP,
        player);
    menu.removed(player);
    assertOneBatteryAndModule(helper, player, Inventory.SLOT_OFFHAND, OTHER_SLOT);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void menuIsOnlyValidWhileTheToolIsHeld(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ScrapMultitoolMenu menu = openMenu(player, new ItemStack(ModItems.SCRAP_MULTITOOL.get()));
    GameTestHelpers.shiftClickFromInventory(
        menu, player, new ItemStack(ModItems.ENERGY_CELL.get()));
    GameTestHelpers.assertTrue(
        helper, "The menu is invalid after inserting a battery", menu.stillValid(player));
    menu.clicked(
        GameTestHelpers.menuSlotOf(menu, player, OTHER_SLOT), HELD_SLOT, ClickType.SWAP, player);
    GameTestHelpers.assertTrue(
        helper, "The menu is still valid after the tool was moved", !menu.stillValid(player));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void openedToolCannotBeMovedOrThrown(GameTestHelper helper) {
    for (ClickType clickType : new ClickType[] {ClickType.QUICK_MOVE, ClickType.THROW}) {
      ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
      ScrapMultitoolMenu menu = openMenu(player, new ItemStack(ModItems.SCRAP_MULTITOOL.get()));
      menu.clicked(GameTestHelpers.menuSlotOf(menu, player, HELD_SLOT), 0, clickType, player);
      GameTestHelpers.assertEquals(
          helper,
          "Item in the hand after " + clickType,
          ModItems.SCRAP_MULTITOOL.get(),
          player.getMainHandItem().getItem());
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void openedOffHandToolLocksNoHotbarSlot(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ScrapMultitoolMenu menu =
        openOffHandMenu(player, new ItemStack(ModItems.SCRAP_MULTITOOL.get()));
    for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
      player.getInventory().setItem(slot, new ItemStack(Items.STICK));
      menu.clicked(GameTestHelpers.menuSlotOf(menu, player, slot), 0, ClickType.PICKUP, player);
      GameTestHelpers.assertEquals(
          helper, "Item taken from hotbar slot " + slot, Items.STICK, menu.getCarried().getItem());
      menu.setCarried(ItemStack.EMPTY);
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void openedToolCannotBeTaken(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ScrapMultitoolMenu menu = openMenu(player, new ItemStack(ModItems.SCRAP_MULTITOOL.get()));
    menu.clicked(
        GameTestHelpers.menuSlotOf(menu, player, HELD_SLOT), 0, ClickType.PICKUP, player);
    GameTestHelpers.assertTrue(
        helper, "The tool was taken out of its own menu", menu.getCarried().isEmpty());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void twoToolsCannotBeCraftedTogether(GameTestHelper helper) {
    ItemStack multitool =
        multitoolWith(
            new ItemStack(ModItems.ENERGY_CELL.get()), new ItemStack(ModItems.SPEED_UPGRADE.get()));
    ItemStack result =
        CraftingTestHelper.craft(
            helper, GameTestHelpers.createSurvivalPlayer(helper), multitool, multitool);
    GameTestHelpers.assertTrue(
        helper, "Two multitools can be crafted into " + result, result.isEmpty());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void grindstoneAndAnvilDoNotCombineTwoTools(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ItemStack multitool =
        multitoolWith(
            GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 1000),
            new ItemStack(ModItems.SPEED_UPGRADE.get()));
    CraftingTestHelper.assertCannotBeCombined(helper, player, multitool);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void stackFromTheGrindstoneOpensNoMenu(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ItemStack multitool = multitoolWith(ItemStack.EMPTY, ItemStack.EMPTY);
    multitool.enchant(Enchantments.BLOCK_EFFICIENCY, 1);
    ItemStack combinedTools =
        CraftingTestHelper.combineInGrindstone(helper, player, multitool);
    if (combinedTools.getCount() > 1) {
      player.setShiftKeyDown(true);
      player.setItemInHand(InteractionHand.MAIN_HAND, combinedTools);
      combinedTools.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
      GameTestHelpers.assertTrue(
          helper,
          "The menu opened for a stack of " + combinedTools,
          player.containerMenu == player.inventoryMenu);
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void savedMultitoolWithDamageKeepsItsBattery(GameTestHelper helper) {
    CompoundTag savedMultitool =
        multitoolWith(
                GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 1000), ItemStack.EMPTY)
            .save(new CompoundTag());
    savedMultitool.getCompound("tag").putInt("Damage", 200);
    ItemStack multitool = ItemStack.of(savedMultitool);
    ((ScrapMultitoolItem) multitool.getItem()).syncEnergyDisplay(multitool);
    GameTestHelpers.assertEquals(
        helper,
        "Energy of the battery",
        1000,
        GameTestHelpers.storedEnergy(ScrapMultitoolData.fromItemStack(multitool).battery()));
    GameTestHelpers.assertEquals(helper, "Bar width at 20 %", 3, multitool.getBarWidth());
    GameTestHelpers.assertTrue(
        helper,
        "The tool has no power",
        multitool.getDestroySpeed(Blocks.STONE.defaultBlockState()) > 1.0F);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickPutsOneModuleIntoEachSlot(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ItemStack speedUpgrade = new ItemStack(ModItems.SPEED_UPGRADE.get());
    ScrapMultitoolMenu menu =
        openMenu(player, multitoolWith(ItemStack.EMPTY, speedUpgrade.copy()));
    GameTestHelpers.shiftClickFromInventory(menu, player, speedUpgrade.copyWithCount(16));
    for (int i = 0; i < ScrapMultitoolData.MODULE_SLOTS; i++) {
      GameTestHelpers.assertEquals(
          helper,
          "Modules in module slot " + i,
          1,
          menu.getSlot(FIRST_MODULE_MENU_SLOT + i).getItem().getCount());
    }
    GameTestHelpers.assertEquals(
        helper,
        "Modules left in the inventory",
        17 - ScrapMultitoolData.MODULE_SLOTS,
        GameTestHelpers.countItem(player.getInventory(), ModItems.SPEED_UPGRADE.get()));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void shiftClickPutsEveryCellIntoTheBatterySlot(GameTestHelper helper) {
    for (ItemStack cells :
        new ItemStack[] {
          new ItemStack(ModItems.ENERGY_CELL_BLOCK.get()),
          new ItemStack(ModItems.EMPTY_ENERGY_CELL.get(), 16),
          new ItemStack(ModItems.EMPTY_ENERGY_CELL_BLOCK.get(), 16)
        }) {
      ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
      ScrapMultitoolMenu menu = openMenu(player, multitoolWith(ItemStack.EMPTY, ItemStack.EMPTY));
      GameTestHelpers.shiftClickFromInventory(menu, player, cells.copy());
      ItemStack battery = menu.getSlot(BATTERY_MENU_SLOT).getItem();
      GameTestHelpers.assertEquals(
          helper, "Item in the battery slot", cells.getItem(), battery.getItem());
      GameTestHelpers.assertEquals(
          helper, "Count of " + cells + " in the battery slot", 1, battery.getCount());
      GameTestHelpers.assertEquals(
          helper,
          "Count of " + cells + " left in the inventory",
          cells.getCount() - 1,
          GameTestHelpers.countItem(player.getInventory(), cells.getItem()));
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void barShowsTheEnergyOfTheBattery(GameTestHelper helper) {
    ItemStack multitool =
        multitoolWith(
            GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), 1000), ItemStack.EMPTY);
    ((ScrapMultitoolItem) multitool.getItem()).syncEnergyDisplay(multitool);
    GameTestHelpers.assertEquals(helper, "Bar width at 20 %", 3, multitool.getBarWidth());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void energyCellPowersTheTool(GameTestHelper helper) {
    assertPowered(helper, new ItemStack(ModItems.ENERGY_CELL.get()));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void acceptedCellBlockPowersTheTool(GameTestHelper helper) {
    assertPowered(helper, new ItemStack(ModItems.ENERGY_CELL_BLOCK.get()));
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void cellBlockShowsItsLevelOnTheTool(GameTestHelper helper) {
    ScrapMultitoolData multitoolData =
        ScrapMultitoolData.createDefault()
            .withBattery(new ItemStack(ModItems.ENERGY_CELL_BLOCK.get()));
    GameTestHelpers.assertEquals(
        helper,
        "Battery level of a full cell block",
        BatteryLevel.BATTERY_LEVEL_100,
        multitoolData.getBatteryLevel());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void smithingTemplateIsNoModule(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ScrapMultitoolMenu menu = openMenu(player, new ItemStack(ModItems.SCRAP_MULTITOOL.get()));
    ItemStack smithingTemplate = new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
    GameTestHelpers.assertTrue(
        helper,
        "The module slot accepts a smithing template",
        !menu.getSlot(FIRST_MODULE_MENU_SLOT).mayPlace(smithingTemplate));
    GameTestHelpers.shiftClickFromInventory(menu, player, smithingTemplate);
    GameTestHelpers.assertTrue(
        helper,
        "Shift click put a smithing template into the module slot",
        !menu.getSlot(FIRST_MODULE_MENU_SLOT).hasItem());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void dropsTheSameAsTheIronTools(GameTestHelper helper) {
    assertDropsLike(helper, Blocks.STONE, Items.IRON_PICKAXE);
    assertDropsLike(helper, Blocks.IRON_ORE, Items.IRON_PICKAXE);
    assertDropsLike(helper, Blocks.OAK_LOG, Items.IRON_AXE);
    assertDropsLike(helper, Blocks.SNOW, Items.IRON_SHOVEL);
    assertDropsLike(helper, Blocks.SNOW_BLOCK, Items.IRON_SHOVEL);
    assertDropsLike(helper, Blocks.COBWEB, Items.IRON_SWORD);
    helper.succeed();
  }

  private static void assertDropsLike(GameTestHelper helper, Block block, Item ironTool) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    helper.setBlock(GameTestHelpers.FLOOR, Blocks.STONE);
    helper.setBlock(GameTestHelpers.CENTER, block);
    List<ItemStack> expectedDrops =
        Block.getDrops(
            block.defaultBlockState(),
            helper.getLevel(),
            helper.absolutePos(GameTestHelpers.CENTER),
            null,
            player,
            new ItemStack(ironTool));
    GameTestHelpers.assertTrue(
        helper, ironTool + " drops nothing from " + block, !expectedDrops.isEmpty());
    GameTestHelpers.breakBlock(
        helper,
        player,
        GameTestHelpers.CENTER,
        multitoolWith(new ItemStack(ModItems.ENERGY_CELL.get()), ItemStack.EMPTY));
    for (ItemStack expectedDrop : expectedDrops) {
      GameTestHelpers.assertEquals(
          helper,
          "Dropped " + expectedDrop.getItem() + " from " + block,
          expectedDrop.getCount(),
          GameTestHelpers.countDropped(helper, expectedDrop.getItem()));
    }
    helper.killAllEntities();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void coveredDirtIsNotTilled(GameTestHelper helper) {
    helper.setBlock(GameTestHelpers.CENTER.east(), Blocks.FARMLAND);
    helper.setBlock(GameTestHelpers.CENTER, Blocks.DIRT);
    helper.setBlock(GameTestHelpers.CENTER.above(), Blocks.STONE);
    useOnCenter(helper);
    helper.assertBlockPresent(Blocks.DIRT, GameTestHelpers.CENTER);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void uncoveredDirtBesideFarmlandIsTilled(GameTestHelper helper) {
    helper.setBlock(GameTestHelpers.CENTER.east(), Blocks.FARMLAND);
    helper.setBlock(GameTestHelpers.CENTER, Blocks.DIRT);
    useOnCenter(helper);
    helper.assertBlockPresent(Blocks.FARMLAND, GameTestHelpers.CENTER);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void farmlandWithACropStays(GameTestHelper helper) {
    helper.setBlock(GameTestHelpers.CENTER, Blocks.FARMLAND);
    helper.setBlock(GameTestHelpers.CENTER.above(), Blocks.WHEAT);
    useOnCenter(helper);
    helper.assertBlockPresent(Blocks.FARMLAND, GameTestHelpers.CENTER);
    helper.assertBlockPresent(Blocks.WHEAT, GameTestHelpers.CENTER.above());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void copperIsScrapedAndUnwaxed(GameTestHelper helper) {
    helper.setBlock(GameTestHelpers.CENTER, Blocks.EXPOSED_COPPER);
    useOnCenter(helper);
    helper.assertBlockPresent(Blocks.COPPER_BLOCK, GameTestHelpers.CENTER);
    helper.setBlock(GameTestHelpers.CENTER, Blocks.WAXED_EXPOSED_COPPER);
    useOnCenter(helper);
    helper.assertBlockPresent(Blocks.EXPOSED_COPPER, GameTestHelpers.CENTER);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void grassBecomesAPathAndThenFarmland(GameTestHelper helper) {
    helper.setBlock(GameTestHelpers.CENTER, Blocks.GRASS_BLOCK);
    useOnCenter(helper);
    helper.assertBlockPresent(Blocks.DIRT_PATH, GameTestHelpers.CENTER);
    useOnCenter(helper);
    helper.assertBlockPresent(Blocks.FARMLAND, GameTestHelpers.CENTER);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void campfireIsExtinguished(GameTestHelper helper) {
    helper.setBlock(GameTestHelpers.CENTER, Blocks.CAMPFIRE);
    useOnCenter(helper);
    helper.assertBlockProperty(GameTestHelpers.CENTER, CampfireBlock.LIT, false);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void miningAttackingAndUsingCostEnergy(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    helper.setBlock(GameTestHelpers.CENTER, Blocks.STONE);
    GameTestHelpers.breakBlock(helper, player, GameTestHelpers.CENTER, chargedMultitool(1000));
    int expectedEnergy = 1000 - MultitoolConfig.energyPerBlock;
    GameTestHelpers.assertEquals(
        helper, "Energy after mining", expectedEnergy, heldToolEnergy(player));

    player.attack(helper.spawnWithNoFreeWill(EntityType.PIG, GameTestHelpers.CENTER));
    expectedEnergy -= MultitoolConfig.energyPerAttack;
    GameTestHelpers.assertEquals(
        helper, "Energy after an attack", expectedEnergy, heldToolEnergy(player));

    helper.killAllEntities();
    helper.setBlock(GameTestHelpers.CENTER, Blocks.OAK_LOG);
    GameTestHelpers.useOnBlock(helper, player, player.getMainHandItem(), GameTestHelpers.CENTER);
    expectedEnergy -= MultitoolConfig.energyPerUse;
    helper.assertBlockPresent(Blocks.STRIPPED_OAK_LOG, GameTestHelpers.CENTER);
    GameTestHelpers.assertEquals(
        helper, "Energy after stripping a log", expectedEnergy, heldToolEnergy(player));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void drainedToolLosesItsPowerAndKeepsAnEmptyCell(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    helper.setBlock(GameTestHelpers.CENTER, Blocks.STONE);
    GameTestHelpers.breakBlock(
        helper,
        player,
        GameTestHelpers.CENTER,
        chargedMultitool(1 + MultitoolConfig.energyPerBlock));
    ItemStack multitool = player.getMainHandItem();
    GameTestHelpers.assertEquals(
        helper,
        "Battery of the drained tool",
        ModItems.EMPTY_ENERGY_CELL.get(),
        ScrapMultitoolData.fromItemStack(multitool).battery().getItem());
    GameTestHelpers.assertEquals(
        helper,
        "Speed of the drained tool",
        1.0F,
        multitool.getDestroySpeed(Blocks.STONE.defaultBlockState()));
    helper.setBlock(GameTestHelpers.CENTER, Blocks.OAK_LOG);
    GameTestHelpers.useOnBlock(helper, player, multitool, GameTestHelpers.CENTER);
    helper.assertBlockPresent(Blocks.OAK_LOG, GameTestHelpers.CENTER);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void creativeToolNeedsNoBattery(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    helper.setBlock(GameTestHelpers.CENTER, Blocks.STONE);
    GameTestHelpers.breakBlock(
        helper,
        player,
        GameTestHelpers.CENTER,
        new ItemStack(ModItems.CREATIVE_SCRAP_MULTITOOL.get()));
    GameTestHelpers.assertTrue(
        helper,
        "The creative tool has no power",
        player.getMainHandItem().getDestroySpeed(Blocks.STONE.defaultBlockState()) > 1.0F);
    helper.succeed();
  }

  private static ItemStack chargedMultitool(int energy) {
    return multitoolWith(
        GameTestHelpers.energyCell(ModItems.ENERGY_CELL.get(), energy), ItemStack.EMPTY);
  }

  private static int heldToolEnergy(ServerPlayer player) {
    return GameTestHelpers.storedEnergy(
        ScrapMultitoolData.fromItemStack(player.getMainHandItem()).battery());
  }

  private static void useOnCenter(GameTestHelper helper) {
    GameTestHelpers.useOnBlock(
        helper,
        GameTestHelpers.createSurvivalPlayer(helper),
        multitoolWith(new ItemStack(ModItems.ENERGY_CELL.get()), ItemStack.EMPTY),
        GameTestHelpers.CENTER);
  }

  private static void assertPowered(GameTestHelper helper, ItemStack battery) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ScrapMultitoolMenu menu = openMenu(player, new ItemStack(ModItems.SCRAP_MULTITOOL.get()));
    menu.setCarried(battery.copy());
    menu.clicked(BATTERY_MENU_SLOT, 0, ClickType.PICKUP, player);
    menu.removed(player);
    GameTestHelpers.assertTrue(
        helper,
        "The battery slot refused " + battery,
        menu.getSlot(BATTERY_MENU_SLOT).hasItem());
    float speed = player.getMainHandItem().getDestroySpeed(Blocks.STONE.defaultBlockState());
    GameTestHelpers.assertTrue(
        helper,
        "The tool accepted " + battery + " but mines stone with speed " + speed,
        speed > 1.0F);
    helper.succeed();
  }

  private static int countModules(ScrapMultitoolData multitoolData) {
    int moduleCount = 0;
    for (ItemStack module : multitoolData.modules()) {
      moduleCount += module == null ? 0 : module.getCount();
    }
    return moduleCount;
  }

  static ItemStack multitoolWith(ItemStack battery, ItemStack module) {
    ItemStack multitool = new ItemStack(ModItems.SCRAP_MULTITOOL.get());
    ScrapMultitoolData multitoolData = ScrapMultitoolData.createDefault().withBattery(battery);
    multitoolData.modules()[0] = module;
    multitoolData.saveToItemStack(multitool);
    return multitool;
  }

  private static void assertOneBatteryAndModule(
      GameTestHelper helper, ServerPlayer player, int... toolSlots) {
    int batteryCount = 0;
    int moduleCount = 0;
    for (int slot : toolSlots) {
      ScrapMultitoolData storedData =
          ScrapMultitoolData.fromItemStack(player.getInventory().getItem(slot));
      batteryCount += storedData.battery().getCount();
      moduleCount += countModules(storedData);
    }
    GameTestHelpers.assertEquals(helper, "Batteries in both tools", 1, batteryCount);
    GameTestHelpers.assertEquals(helper, "Modules in both tools", 1, moduleCount);
  }

  private static ScrapMultitoolMenu openMenu(ServerPlayer player, ItemStack multitool) {
    player.getInventory().selected = HELD_SLOT;
    player.getInventory().setItem(HELD_SLOT, multitool);
    return new ScrapMultitoolMenu(
        1, player.getInventory(), player.getMainHandItem(), InteractionHand.MAIN_HAND, HELD_SLOT);
  }

  private static ScrapMultitoolMenu openOffHandMenu(ServerPlayer player, ItemStack multitool) {
    player.setItemInHand(InteractionHand.OFF_HAND, multitool);
    return new ScrapMultitoolMenu(
        1,
        player.getInventory(),
        player.getOffhandItem(),
        InteractionHand.OFF_HAND,
        Inventory.SLOT_OFFHAND);
  }
}
