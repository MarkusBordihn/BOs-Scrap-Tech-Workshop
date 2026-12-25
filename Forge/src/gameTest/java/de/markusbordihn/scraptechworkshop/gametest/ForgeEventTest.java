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

import de.markusbordihn.scraptechworkshop.config.ScrapDropConfig;
import de.markusbordihn.scraptechworkshop.drop.ScrapDropHandler;
import de.markusbordihn.scraptechworkshop.item.ModItems;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;

public final class ForgeEventTest {

  private static final int ALWAYS = 100;

  private ForgeEventTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void protectedBlockGivesNoScrap(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    BlockPos protectedPos = helper.absolutePos(CENTER);
    ScrapDropHandler.forgetPlacedBlock(
        helper.getLevel(), protectedPos, Blocks.AIR.defaultBlockState());
    helper.setBlock(CENTER, Blocks.IRON_ORE);
    Consumer<BlockEvent.BreakEvent> protection =
        breakEvent -> {
          if (breakEvent.getPos().equals(protectedPos)) {
            breakEvent.setCanceled(true);
          }
        };
    int configuredChance = ScrapDropConfig.ironScrapDropChance;
    ScrapDropConfig.ironScrapDropChance = ALWAYS;
    MinecraftForge.EVENT_BUS.addListener(
        EventPriority.LOW, false, BlockEvent.BreakEvent.class, protection);
    try {
      player.gameMode.destroyBlock(protectedPos);
    } finally {
      MinecraftForge.EVENT_BUS.unregister(protection);
      ScrapDropConfig.ironScrapDropChance = configuredChance;
    }
    helper.assertBlockPresent(Blocks.IRON_ORE, CENTER);
    GameTestHelpers.assertEquals(
        helper,
        "Iron scrap from a block that another mod protected",
        0,
        GameTestHelpers.countDropped(helper, ModItems.IRON_SCRAP.get()));
    helper.succeed();
  }
}
