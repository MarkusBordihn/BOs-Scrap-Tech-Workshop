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

package de.markusbordihn.scraptechworkshop.drop;

import de.markusbordihn.scraptechworkshop.config.ScrapDropConfig;
import de.markusbordihn.scraptechworkshop.data.scrap.ScrapDropData;
import de.markusbordihn.scraptechworkshop.data.scrap.ScrapSoundType;
import de.markusbordihn.scraptechworkshop.data.scrap.ScrapType;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.tags.ScrapTypeBlockTags;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public class ScrapDropHandler {

  private static final Random RANDOM = new Random();
  private static final Set<GlobalPos> PLAYER_PLACED_BLOCKS = new HashSet<>();

  private ScrapDropHandler() {}

  public static void handleBlockPlaced(
      final ServerLevel serverLevel, final BlockPos blockPos, final BlockState blockState) {
    if (canGiveScrap(blockState.getBlock())) {
      PLAYER_PLACED_BLOCKS.addAll(getOccupiedPositions(serverLevel, blockPos, blockState));
    }
  }

  public static boolean forgetPlacedBlock(
      final ServerLevel serverLevel, final BlockPos blockPos, final BlockState blockState) {
    return PLAYER_PLACED_BLOCKS.removeAll(getOccupiedPositions(serverLevel, blockPos, blockState));
  }

  private static boolean canGiveScrap(final Block block) {
    boolean becomesAnotherBlock =
        block instanceof ConcretePowderBlock
            || HoneycombItem.WAX_OFF_BY_BLOCK.get().containsKey(block);
    return becomesAnotherBlock || ScrapTypeBlockTags.getScrapTypeForBlock(block) != null;
  }

  private static Set<GlobalPos> getOccupiedPositions(
      final ServerLevel serverLevel, final BlockPos blockPos, final BlockState blockState) {
    GlobalPos position = GlobalPos.of(serverLevel.dimension(), blockPos.immutable());
    Direction directionToOtherHalf = getDirectionToOtherHalf(blockState);
    if (directionToOtherHalf == null) {
      return Set.of(position);
    }

    return Set.of(
        position, GlobalPos.of(serverLevel.dimension(), blockPos.relative(directionToOtherHalf)));
  }

  private static Direction getDirectionToOtherHalf(final BlockState blockState) {
    if (blockState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
      return blockState.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER
          ? Direction.UP
          : Direction.DOWN;
    }

    return blockState.getBlock() instanceof BedBlock
        ? BedBlock.getConnectedDirection(blockState)
        : null;
  }

  public static void reset() {
    PLAYER_PLACED_BLOCKS.clear();
  }

  public static void handleBlockBreak(
      final ServerLevel serverLevel, final BlockPos blockPos, final BlockState brokenState) {
    if (forgetPlacedBlock(serverLevel, blockPos, brokenState)) {
      return;
    }

    ScrapType scrapType = ScrapTypeBlockTags.getScrapTypeForBlock(brokenState.getBlock());
    if (scrapType == null) {
      return;
    }

    ScrapDropData dropData = getScrapDropDataForType(scrapType);
    if (dropData == null || !dropData.isEnabled()) {
      return;
    }

    float dropChance = dropData.dropChance() / 100.0f;
    if (RANDOM.nextFloat() < dropChance) {
      ItemStack scrapStack = new ItemStack(dropData.scrapItem(), 1);
      ItemEntity itemEntity =
          new ItemEntity(
              serverLevel,
              blockPos.getX() + 0.5,
              blockPos.getY() + 0.5,
              blockPos.getZ() + 0.5,
              scrapStack);
      serverLevel.addFreshEntity(itemEntity);

      playDropSound(serverLevel, blockPos, scrapType);
    }
  }

  private static void playDropSound(
      final ServerLevel level, final BlockPos pos, final ScrapType scrapType) {
    if (!ScrapDropConfig.enableDropSounds || ScrapDropConfig.dropSoundVolume <= 0.0f) {
      return;
    }
    SoundEvent soundEvent = ScrapSoundType.forScrapType(scrapType).getSoundEvent();
    level.playSound(
        null,
        pos,
        soundEvent,
        SoundSource.BLOCKS,
        Math.min(1.0f, ScrapDropConfig.dropSoundVolume),
        0.8f + RANDOM.nextFloat() * 0.4f);
  }

  private static ScrapDropData getScrapDropDataForType(final ScrapType scrapType) {
    return switch (scrapType) {
      case BIO -> new ScrapDropData(ModItems.BIO_SCRAP.get(), ScrapDropConfig.bioScrapDropChance);
      case CERAMIC ->
          new ScrapDropData(ModItems.CERAMIC_SCRAP.get(), ScrapDropConfig.ceramicScrapDropChance);
      case COPPER ->
          new ScrapDropData(ModItems.COPPER_SCRAP.get(), ScrapDropConfig.copperScrapDropChance);
      case CRYSTAL ->
          new ScrapDropData(ModItems.CRYSTAL_SCRAP.get(), ScrapDropConfig.crystalScrapDropChance);
      case FASTENER ->
          new ScrapDropData(ModItems.FASTENER_SCRAP.get(), ScrapDropConfig.fastenerScrapDropChance);
      case FIBER ->
          new ScrapDropData(ModItems.FIBER_SCRAP.get(), ScrapDropConfig.fiberScrapDropChance);
      case GLASS ->
          new ScrapDropData(ModItems.GLASS_SCRAP.get(), ScrapDropConfig.glassScrapDropChance);
      case GOLD ->
          new ScrapDropData(ModItems.GOLD_SCRAP.get(), ScrapDropConfig.goldScrapDropChance);
      case IRON ->
          new ScrapDropData(ModItems.IRON_SCRAP.get(), ScrapDropConfig.ironScrapDropChance);
      case LUMINOUS ->
          new ScrapDropData(ModItems.LUMINOUS_SCRAP.get(), ScrapDropConfig.luminousScrapDropChance);
      case METAL ->
          new ScrapDropData(ModItems.METAL_SCRAP.get(), ScrapDropConfig.metalScrapDropChance);
      case MINERAL ->
          new ScrapDropData(ModItems.MINERAL_SCRAP.get(), ScrapDropConfig.mineralScrapDropChance);
      case PLASTIC ->
          new ScrapDropData(ModItems.PLASTIC_SCRAP.get(), ScrapDropConfig.plasticScrapDropChance);
      case RUBBER ->
          new ScrapDropData(ModItems.RUBBER_SCRAP.get(), ScrapDropConfig.rubberScrapDropChance);
      case TECH ->
          new ScrapDropData(ModItems.TECH_SCRAP.get(), ScrapDropConfig.techScrapDropChance);
      case WOOD ->
          new ScrapDropData(ModItems.WOOD_SCRAP.get(), ScrapDropConfig.woodScrapDropChance);

      // Additional tech scrap items using existing tech drop chance
      case CIRCUIT ->
          new ScrapDropData(ModItems.CIRCUIT_SCRAP.get(), ScrapDropConfig.techScrapDropChance);
      case COIL ->
          new ScrapDropData(ModItems.COIL_SCRAP.get(), ScrapDropConfig.techScrapDropChance);
      case CAPACITOR ->
          new ScrapDropData(ModItems.CAPACITOR_SCRAP.get(), ScrapDropConfig.techScrapDropChance);
      case ENERGY_CELL ->
          new ScrapDropData(ModItems.ENERGY_CELL_SCRAP.get(), ScrapDropConfig.techScrapDropChance);

      // Additional material and synthetic scrap items
      case ALLOY ->
          new ScrapDropData(ModItems.ALLOY_SCRAP.get(), ScrapDropConfig.metalScrapDropChance);
      case INSULATION ->
          new ScrapDropData(
              ModItems.INSULATION_SCRAP.get(), ScrapDropConfig.plasticScrapDropChance);
    };
  }
}
