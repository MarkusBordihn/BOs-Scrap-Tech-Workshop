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

import com.mojang.authlib.GameProfile;
import de.markusbordihn.scraptechworkshop.energy.EnergyCell;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class GameTestHelpers {

  public static final BlockPos FLOOR = new BlockPos(1, 0, 1);
  public static final BlockPos CENTER = new BlockPos(1, 1, 1);

  private static final String PLAYER_NAME = "test-player";
  private static final double DROP_SEARCH_RADIUS = 1.5D;

  private GameTestHelpers() {}

  public static void assertTrue(GameTestHelper helper, String message, boolean condition) {
    if (!condition) {
      helper.fail(message);
    }
  }

  public static void assertNotNull(GameTestHelper helper, String message, Object object) {
    assertTrue(helper, message, object != null);
  }

  public static void assertEquals(
      GameTestHelper helper, String description, Object expected, Object actual) {
    assertTrue(
        helper,
        description + ": expected " + expected + " but was " + actual,
        expected.equals(actual));
  }

  public static ServerPlayer createSurvivalPlayer(GameTestHelper helper) {
    ServerLevel level = helper.getLevel();
    ServerPlayer player =
        new ServerPlayer(
            level.getServer(), level, new GameProfile(UUID.randomUUID(), PLAYER_NAME));
    Connection connection = new Connection(PacketFlow.SERVERBOUND);
    new EmbeddedChannel(connection);
    new ServerGamePacketListenerImpl(level.getServer(), connection, player);
    player.setGameMode(GameType.SURVIVAL);
    Vec3 position = helper.absoluteVec(new Vec3(1.5D, 1.0D, -1.5D));
    player.moveTo(position.x, position.y, position.z, 0.0F, 0.0F);
    return player;
  }

  public static void placeOnFloor(GameTestHelper helper, ServerPlayer player, Item blockItem) {
    helper.setBlock(FLOOR, Blocks.STONE);
    useOnBlock(helper, player, new ItemStack(blockItem), FLOOR);
    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    assertTrue(
        helper,
        blockItem + " could not be placed",
        helper.getBlockState(CENTER).getBlock().asItem() != Blocks.AIR.asItem());
  }

  public static InteractionResult useOnBlock(
      GameTestHelper helper, ServerPlayer player, ItemStack itemStack, BlockPos blockPos) {
    player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
    BlockPos absolutePos = helper.absolutePos(blockPos);
    BlockHitResult hitResult =
        new BlockHitResult(
            Vec3.atCenterOf(absolutePos).add(0.0D, 0.5D, 0.0D), Direction.UP, absolutePos, false);
    return itemStack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hitResult));
  }

  public static void rightClickBlock(
      GameTestHelper helper, ServerPlayer player, BlockPos blockPos) {
    BlockPos absolutePos = helper.absolutePos(blockPos);
    player.gameMode.useItemOn(
        player,
        helper.getLevel(),
        player.getMainHandItem(),
        InteractionHand.MAIN_HAND,
        new BlockHitResult(Vec3.atCenterOf(absolutePos), Direction.UP, absolutePos, false));
  }

  public static void breakBlock(
      GameTestHelper helper, ServerPlayer player, BlockPos blockPos, ItemStack tool) {
    player.setItemInHand(InteractionHand.MAIN_HAND, tool);
    assertTrue(
        helper,
        "The player could not break the block at " + blockPos,
        player.gameMode.destroyBlock(helper.absolutePos(blockPos)));
  }

  public static List<ItemStack> droppedItems(GameTestHelper helper) {
    return helper
        .getLevel()
        .getEntitiesOfClass(
            ItemEntity.class,
            new AABB(helper.absolutePos(CENTER)).inflate(DROP_SEARCH_RADIUS),
            ItemEntity::isAlive)
        .stream()
        .map(ItemEntity::getItem)
        .toList();
  }

  public static int countDropped(GameTestHelper helper, Item item) {
    return droppedItems(helper).stream()
        .filter(itemStack -> itemStack.is(item))
        .mapToInt(ItemStack::getCount)
        .sum();
  }

  public static int countDroppedEnergyCells(GameTestHelper helper) {
    return countDropped(helper, ModItems.EMPTY_ENERGY_CELL.get())
        + countDropped(helper, ModItems.ENERGY_CELL.get());
  }

  public static int countEnergyCells(Container container) {
    return countItem(container, ModItems.EMPTY_ENERGY_CELL.get())
        + countItem(container, ModItems.ENERGY_CELL.get());
  }

  public static Container containerAt(GameTestHelper helper, BlockPos blockPos) {
    return (Container) helper.getLevel().getBlockEntity(helper.absolutePos(blockPos));
  }

  public static <T extends BlockEntity> T blockEntity(
      GameTestHelper helper, Class<T> blockEntityClass) {
    return blockEntityClass.cast(
        helper.getLevel().getBlockEntity(helper.absolutePos(CENTER)));
  }

  public static void updateTag(BlockEntity blockEntity, Consumer<CompoundTag> change) {
    CompoundTag compoundTag = blockEntity.saveWithoutMetadata();
    change.accept(compoundTag);
    blockEntity.load(compoundTag);
  }

  public static <T extends BlockEntity> T saveAndReload(
      GameTestHelper helper, Class<T> blockEntityClass) {
    ServerLevel level = helper.getLevel();
    BlockPos absolutePos = helper.absolutePos(CENTER);
    CompoundTag savedTag = level.getBlockEntity(absolutePos).saveWithFullMetadata();
    level.removeBlockEntity(absolutePos);
    level.setBlockEntity(
        BlockEntity.loadStatic(absolutePos, level.getBlockState(absolutePos), savedTag));
    return blockEntity(helper, blockEntityClass);
  }

  public static int menuSlotOf(AbstractContainerMenu menu, ServerPlayer player, int inventorySlot) {
    for (Slot slot : menu.slots) {
      if (slot.container == player.getInventory() && slot.getContainerSlot() == inventorySlot) {
        return menu.slots.indexOf(slot);
      }
    }
    throw new IllegalArgumentException("No menu slot for inventory slot " + inventorySlot);
  }

  public static void shiftClickFromInventory(
      AbstractContainerMenu menu, ServerPlayer player, ItemStack itemStack) {
    int inventorySlot = 9;
    player.getInventory().setItem(inventorySlot, itemStack);
    menu.clicked(menuSlotOf(menu, player, inventorySlot), 0, ClickType.QUICK_MOVE, player);
  }

  public static int countItem(Container container, Item item) {
    int count = 0;
    for (int slot = 0; slot < container.getContainerSize(); slot++) {
      ItemStack itemStack = container.getItem(slot);
      if (itemStack.is(item)) {
        count += itemStack.getCount();
      }
    }
    return count;
  }

  public static ItemStack energyCell(Item cellItem, int energy) {
    ItemStack itemStack = new ItemStack(cellItem);
    ((EnergyCell) cellItem).setEnergy(itemStack, energy);
    return itemStack;
  }

  public static int storedEnergy(ItemStack itemStack) {
    return itemStack.getItem() instanceof EnergyCell energyCell
        ? energyCell.getEnergy(itemStack)
        : 0;
  }
}
