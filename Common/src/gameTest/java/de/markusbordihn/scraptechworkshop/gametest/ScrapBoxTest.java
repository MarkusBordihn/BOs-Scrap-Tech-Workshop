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

import de.markusbordihn.scraptechworkshop.registry.item.ScrapBoxBlockItemRegistry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class ScrapBoxTest {

  private static final int SCRAP_PER_BOX = 9;

  private ScrapBoxTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void everyBoxGivesItsScrapBack(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    for (Item boxItem : ScrapBoxBlockItemRegistry.getAllScrapBoxItems().values()) {
      ItemStack scrap = CraftingTestHelper.craft(helper, player, new ItemStack(boxItem));
      GameTestHelpers.assertEquals(
          helper, "Scrap from " + boxItem, SCRAP_PER_BOX, scrap.getCount());

      ItemStack box =
          CraftingTestHelper.craft(
              helper,
              player,
              Collections.nCopies(SCRAP_PER_BOX, scrap.copyWithCount(1))
                  .toArray(ItemStack[]::new));
      GameTestHelpers.assertEquals(helper, "Box from " + scrap, boxItem, box.getItem());
      GameTestHelpers.assertEquals(helper, "Count of " + boxItem, 1, box.getCount());
    }
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void everyBoxShowsItsDescription(GameTestHelper helper) {
    for (Item boxItem : ScrapBoxBlockItemRegistry.getAllScrapBoxItems().values()) {
      List<Component> tooltip = new ArrayList<>();
      boxItem.appendHoverText(
          new ItemStack(boxItem), helper.getLevel(), tooltip, TooltipFlag.NORMAL);
      String descriptionKey = boxItem.getDescriptionId() + ".description";
      GameTestHelpers.assertTrue(
          helper,
          "No " + descriptionKey + " in the tooltip: " + tooltip,
          tooltip.stream()
              .anyMatch(
                  line ->
                      line.getContents() instanceof TranslatableContents contents
                          && contents.getKey().equals(descriptionKey)));
    }
    helper.succeed();
  }
}
