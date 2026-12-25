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

package de.markusbordihn.scraptechworkshop.item;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class FloatingBlockItem extends DescriptiveBlockItem {

  public FloatingBlockItem(final Block block, final Properties properties) {
    super(block, properties);
  }

  private static boolean isOpenWater(Level level, BlockPos blockPos) {
    return level.getBlockState(blockPos).is(Blocks.WATER);
  }

  @Override
  public InteractionResult useOn(UseOnContext context) {
    return isOpenWater(context.getLevel(), context.getClickedPos())
        ? super.useOn(context)
        : InteractionResult.PASS;
  }

  @Override
  public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    BlockHitResult hitResult =
        getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
    if (hitResult.getType() == HitResult.Type.MISS) {
      return InteractionResultHolder.pass(itemStack);
    }

    if (!isOpenWater(level, hitResult.getBlockPos())) {
      if (!level.isClientSide) {
        player.displayClientMessage(
            Component.translatable(this.getDescriptionId() + ".needs_water"), true);
      }
      return InteractionResultHolder.fail(itemStack);
    }

    // ItemStack.useOn fires the block place event on Forge, BlockItem.useOn alone does not.
    InteractionResult result = itemStack.useOn(new UseOnContext(player, hand, hitResult));
    return new InteractionResultHolder<>(result, itemStack);
  }
}
