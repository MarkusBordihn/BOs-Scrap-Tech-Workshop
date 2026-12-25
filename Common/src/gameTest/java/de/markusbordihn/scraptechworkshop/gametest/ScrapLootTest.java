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

import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.loot.ScrapLootGenerator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

public final class ScrapLootTest {

  private static final String BIOME_BATCH = "loot_biomes";
  private static final int TRIALS = 500;
  private static final int BIOME_FILL_RADIUS = 8;

  private ScrapLootTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE, batch = BIOME_BATCH)
  public static void desertGivesItsOwnScrap(GameTestHelper helper) {
    assertLoot(
        helper, Biomes.DESERT, ModItems.CIRCUIT_SCRAP.get(), ModItems.COPPER_SCRAP.get());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, batch = BIOME_BATCH)
  public static void netherGivesItsOwnScrapButNoNetherite(GameTestHelper helper) {
    for (ResourceKey<Biome> biome :
        List.of(
            Biomes.NETHER_WASTES,
            Biomes.CRIMSON_FOREST,
            Biomes.WARPED_FOREST,
            Biomes.SOUL_SAND_VALLEY,
            Biomes.BASALT_DELTAS)) {
      Set<Item> loot =
          assertLoot(helper, biome, ModItems.COIL_SCRAP.get(), ModItems.COPPER_SCRAP.get());
      GameTestHelpers.assertTrue(
          helper,
          "Netherite scrap in " + biome.location(),
          !loot.contains(Items.NETHERITE_SCRAP));
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE, batch = BIOME_BATCH)
  public static void otherHotAndColdBiomesKeepTheirScrap(GameTestHelper helper) {
    assertLoot(helper, Biomes.SAVANNA, ModItems.COPPER_SCRAP.get(), ModItems.GOLD_SCRAP.get());
    assertLoot(helper, Biomes.SNOWY_TAIGA, ModItems.METAL_SCRAP.get(), ModItems.WOOD_SCRAP.get());
    helper.succeed();
  }

  private static Set<Item> assertLoot(
      GameTestHelper helper, ResourceKey<Biome> biome, Item ownScrap, Item foreignScrap) {
    BlockPos blockPos = helper.absolutePos(CENTER);
    ResourceKey<Biome> previousBiome =
        helper.getLevel().getBiome(blockPos).unwrapKey().orElseThrow();
    Set<Item> loot = new HashSet<>();
    fillBiome(helper, blockPos, biome);
    try {
      GameTestHelpers.assertTrue(
          helper,
          "The biome was not changed to " + biome.location(),
          helper.getLevel().getBiome(blockPos).is(biome));
      for (int i = 0; i < TRIALS; i++) {
        ScrapLootGenerator.generateScrapForBiome(
                helper.getLevel(), blockPos, biome.location().toString())
            .stream()
            .map(ItemStack::getItem)
            .forEach(loot::add);
      }
    } finally {
      fillBiome(helper, blockPos, previousBiome);
    }
    GameTestHelpers.assertTrue(
        helper, "No " + ownScrap + " in " + biome.location() + ": " + loot, loot.contains(ownScrap));
    GameTestHelpers.assertTrue(
        helper,
        foreignScrap + " of another biome in " + biome.location() + ": " + loot,
        !loot.contains(foreignScrap));
    return loot;
  }

  private static void fillBiome(
      GameTestHelper helper, BlockPos blockPos, ResourceKey<Biome> biome) {
    BlockPos from =
        blockPos
            .offset(-BIOME_FILL_RADIUS, 0, -BIOME_FILL_RADIUS)
            .atY(
                Math.max(
                    helper.getLevel().getMinBuildHeight(), blockPos.getY() - BIOME_FILL_RADIUS));
    BlockPos to = blockPos.offset(BIOME_FILL_RADIUS, BIOME_FILL_RADIUS, BIOME_FILL_RADIUS);
    CommandSourceStack commandSource =
        helper
            .getLevel()
            .getServer()
            .createCommandSourceStack()
            .withLevel(helper.getLevel())
            .withSuppressedOutput();
    helper
        .getLevel()
        .getServer()
        .getCommands()
        .performPrefixedCommand(
            commandSource,
            "fillbiome %d %d %d %d %d %d %s"
                .formatted(
                    from.getX(),
                    from.getY(),
                    from.getZ(),
                    to.getX(),
                    to.getY(),
                    to.getZ(),
                    biome.location()));
  }
}
