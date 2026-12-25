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

import com.mojang.datafixers.util.Pair;
import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.data.loot.VanillaChestLootData;
import de.markusbordihn.scraptechworkshop.data.scrap.ScrapType;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import de.markusbordihn.scraptechworkshop.tags.ModBlockTags;
import de.markusbordihn.scraptechworkshop.tags.ScrapTypeBlockTags;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public final class VanillaIntegrationTest {

  private static final int OPENED_CHESTS = 200;

  private VanillaIntegrationTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void everyListedChestContainsScrap(GameTestHelper helper) {
    ServerLevel level = helper.getLevel();
    LootParams lootParams =
        new LootParams.Builder(level)
            .withParameter(
                LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(CENTER)))
            .create(LootContextParamSets.CHEST);
    List<ResourceLocation> chestsWithoutScrap = new ArrayList<>();
    for (ResourceLocation chest : VanillaChestLootData.getAllInjections().keySet()) {
      LootTable lootTable = level.getServer().getLootData().getLootTable(chest);
      boolean hasScrap = false;
      for (int i = 0; i < OPENED_CHESTS && !hasScrap; i++) {
        hasScrap =
            lootTable.getRandomItems(lootParams).stream()
                .anyMatch(VanillaIntegrationTest::isWorkshopItem);
      }
      if (!hasScrap) {
        chestsWithoutScrap.add(chest);
      }
    }
    GameTestHelpers.assertTrue(
        helper, "Chests without scrap: " + chestsWithoutScrap, chestsWithoutScrap.isEmpty());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void organicScrapCanBeComposted(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    for (Item scrap :
        new Item[] {
          ModItems.BIO_SCRAP.get(), ModItems.FIBER_SCRAP.get(), ModItems.WOOD_SCRAP.get()
        }) {
      helper.setBlock(CENTER, Blocks.COMPOSTER);
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(scrap, 2));
      GameTestHelpers.rightClickBlock(helper, player, CENTER);
      GameTestHelpers.assertEquals(
          helper,
          "Fill level after " + scrap,
          1,
          helper.getBlockState(CENTER).getValue(ComposterBlock.LEVEL));
      GameTestHelpers.assertEquals(
          helper, "Remaining " + scrap, 1, player.getMainHandItem().getCount());
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void changedScrapTagsTakeEffect(GameTestHelper helper) {
    GameTestHelpers.assertTrue(
        helper,
        "Bedrock already gives scrap",
        ScrapTypeBlockTags.getScrapTypeForBlock(Blocks.BEDROCK) == null);
    Map<TagKey<Block>, List<Holder<Block>>> loadedTags =
        BuiltInRegistries.BLOCK
            .getTags()
            .collect(
                Collectors.toMap(Pair::getFirst, tag -> tag.getSecond().stream().toList()));
    Map<TagKey<Block>, List<Holder<Block>>> changedTags = new HashMap<>(loadedTags);
    changedTags.put(
        ModBlockTags.SCRAP_DROP_CRYSTAL, List.of(Blocks.BEDROCK.builtInRegistryHolder()));
    ScrapType scrapType;
    BuiltInRegistries.BLOCK.bindTags(changedTags);
    try {
      scrapType = ScrapTypeBlockTags.getScrapTypeForBlock(Blocks.BEDROCK);
    } finally {
      BuiltInRegistries.BLOCK.bindTags(loadedTags);
    }
    GameTestHelpers.assertEquals(
        helper, "Scrap of bedrock with the changed tag", ScrapType.CRYSTAL, scrapType);
    helper.succeed();
  }

  private static boolean isWorkshopItem(ItemStack itemStack) {
    return BuiltInRegistries.ITEM
        .getKey(itemStack.getItem())
        .getNamespace()
        .equals(Constants.MOD_ID);
  }
}
