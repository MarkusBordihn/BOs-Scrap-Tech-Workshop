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

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.data.holocube.HoloCubePlayerData;
import de.markusbordihn.scraptechworkshop.entity.hololog.HoloLogHumanoidEntity;
import de.markusbordihn.scraptechworkshop.item.hololog.HoloCubeItem;
import de.markusbordihn.scraptechworkshop.item.hololog.HoloPadItem;
import de.markusbordihn.scraptechworkshop.player.PlayerEvents;
import de.markusbordihn.scraptechworkshop.registry.entity.HoloLogEntityRegistry;
import de.markusbordihn.scraptechworkshop.registry.item.HoloLogItemRegistry;
import de.markusbordihn.scraptechworkshop.saveddata.HoloCubeStorage;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.advancements.Advancement;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class HoloLogTest {

  private static final int DEATH_ANIMATION_TICKS = 20;
  private static final String FIRST_TUTORIAL_HOLO_LOG = "tutorial/scavenging_field_briefing_01";
  private static final ResourceLocation READ_FIRST_HOLO_PAD =
      new ResourceLocation(Constants.MOD_ID, "hololog/read_scav_pad_01");

  private HoloLogTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void holoPadsCanBeUsedOnTheServer(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    Map<String, HoloPadItem> holoPads = HoloLogItemRegistry.getHoloPadItems();
    List<String> refusedHoloPads =
        holoPads.entrySet().stream()
            .filter(holoPad -> !isUsable(helper, player, holoPad.getValue()))
            .map(Map.Entry::getKey)
            .toList();
    GameTestHelpers.assertTrue(
        helper,
        refusedHoloPads.size()
            + " of "
            + holoPads.size()
            + " HoloPads are refused as invalid: "
            + refusedHoloPads,
        refusedHoloPads.isEmpty());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void serverKnowsTheTitleOfAHoloPad(GameTestHelper helper) {
    GameTestHelpers.assertEquals(
        helper,
        "The name of the first tutorial HoloPad",
        "HoloPad: Scavenging Field Briefing 01",
        new ItemStack(firstTutorialHoloPad()).getHoverName().getString());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void readingTheFirstHoloPadGrantsTheAdvancement(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    Advancement advancement =
        helper.getLevel().getServer().getAdvancements().getAdvancement(READ_FIRST_HOLO_PAD);

    isUsable(helper, player, firstTutorialHoloPad());

    GameTestHelpers.assertTrue(
        helper,
        "The advancement " + READ_FIRST_HOLO_PAD + " is not granted",
        player.getAdvancements().getOrStartProgress(advancement).isDone());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void summonedHologramCanBeKilled(GameTestHelper helper) {
    HoloLogHumanoidEntity hologram =
        helper.spawn(HoloLogEntityRegistry.HOLO_LOG_HUMANOID_ENTITY_TYPE, CENTER);
    hologram.kill();
    helper.runAfterDelay(
        2 * DEATH_ANIMATION_TICKS,
        () -> {
          boolean isRemoved = hologram.isRemoved();
          hologram.discard();
          GameTestHelpers.assertTrue(
              helper, "The hologram is still there after the kill command", isRemoved);
          helper.succeed();
        });
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void introductionCubeIsDroppedOnceWithAFullInventory(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
      player.getInventory().setItem(slot, new ItemStack(Items.STONE, Items.STONE.getMaxStackSize()));
    }
    PlayerEvents.handlePlayerJoin(player);
    GameTestHelpers.assertEquals(
        helper, "Cubes dropped at the first login", 1, countHoloCubesAt(player));
    PlayerEvents.handlePlayerJoin(player);
    GameTestHelpers.assertEquals(
        helper, "Cubes after the second login", 1, countHoloCubesAt(player));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void damagedEntryDoesNotDeleteTheOtherPlayers(GameTestHelper helper) {
    UUID firstPlayer = new UUID(1, 1);
    UUID damagedPlayer = new UUID(2, 2);
    UUID lastPlayer = new UUID(3, 3);
    ResourceLocation holoLogId = new ResourceLocation(Constants.MOD_ID, "introduction");
    HoloCubeStorage storage = new HoloCubeStorage();
    for (UUID player : List.of(firstPlayer, damagedPlayer, lastPlayer)) {
      storage.addHoloCube(HoloCubePlayerData.create(player, holoLogId));
    }
    CompoundTag savedStorage = storage.save(new CompoundTag());
    String savedText = savedStorage.toString().replace(damagedPlayer.toString(), "damaged");
    HoloCubeStorage loadedStorage = HoloCubeStorage.load(parse(savedText));
    GameTestHelpers.assertTrue(
        helper,
        "The first player lost the entry",
        loadedStorage.hasReceivedHoloCube(firstPlayer, holoLogId));
    GameTestHelpers.assertTrue(
        helper,
        "The last player lost the entry",
        loadedStorage.hasReceivedHoloCube(lastPlayer, holoLogId));
    helper.succeed();
  }

  private static CompoundTag parse(String savedText) {
    try {
      return TagParser.parseTag(savedText);
    } catch (CommandSyntaxException e) {
      throw new IllegalStateException(e);
    }
  }

  private static int countHoloCubesAt(ServerPlayer player) {
    return player
        .serverLevel()
        .getEntitiesOfClass(
            ItemEntity.class,
            player.getBoundingBox().inflate(1.0D),
            itemEntity -> itemEntity.getItem().getItem() instanceof HoloCubeItem)
        .size();
  }

  private static HoloPadItem firstTutorialHoloPad() {
    return HoloLogItemRegistry.getHoloPadItems().values().stream()
        .filter(holoPad -> holoPad.getHoloLogId().getPath().endsWith(FIRST_TUTORIAL_HOLO_LOG))
        .findFirst()
        .orElseThrow();
  }

  private static boolean isUsable(
      GameTestHelper helper, ServerPlayer player, HoloPadItem holoPadItem) {
    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(holoPadItem));
    return holoPadItem
        .use(helper.getLevel(), player, InteractionHand.MAIN_HAND)
        .getResult()
        .consumesAction();
  }
}
