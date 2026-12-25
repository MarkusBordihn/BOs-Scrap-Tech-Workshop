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

import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.block.deco.NeonTubeBlock;
import de.markusbordihn.scraptechworkshop.block.deco.ReplicantTestLampBlock;
import de.markusbordihn.scraptechworkshop.item.ModBlockItems;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class DecorationTest {

  private static final BlockPos SIGNAL = CENTER.east();

  private DecorationTest() {}

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void lampSwitchedOffByHandFollowsTheRedstoneSignal(GameTestHelper helper) {
    ServerPlayer player = placeLamp(helper);
    if (isLit(helper)) {
      useLamp(helper, player);
    }
    boolean isLitAfterSwitchingOff = isLit(helper);
    helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK);
    boolean isLitWithSignal = isLit(helper);
    helper.setBlock(SIGNAL, Blocks.AIR);
    GameTestHelpers.assertEquals(
        helper, "Lit after switching it off by hand", false, isLitAfterSwitchingOff);
    GameTestHelpers.assertEquals(helper, "Lit with a redstone signal", true, isLitWithSignal);
    GameTestHelpers.assertEquals(helper, "Lit after the signal ended", false, isLit(helper));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void lampCanBeSwitchedByHandAfterARedstoneSignal(GameTestHelper helper) {
    ServerPlayer player = placeLamp(helper);
    helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK);
    helper.setBlock(SIGNAL, Blocks.AIR);
    boolean isLitAfterSignal = isLit(helper);
    useLamp(helper, player);
    GameTestHelpers.assertEquals(
        helper, "Lit after switching it by hand", !isLitAfterSignal, isLit(helper));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void learningTheNeonTubeRecipeIsNotCraftingIt(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    ResourceLocation recipeId = new ResourceLocation(Constants.MOD_ID, "neon_tube");
    Advancement craftedNeonTube =
        helper
            .getLevel()
            .getServer()
            .getAdvancements()
            .getAdvancement(new ResourceLocation(Constants.MOD_ID, "deco/crafted_neon_tube"));
    player.awardRecipesByKey(new ResourceLocation[] {recipeId});
    GameTestHelpers.assertEquals(
        helper, "Neon tube recipe known", true, player.getRecipeBook().contains(recipeId));
    GameTestHelpers.assertEquals(
        helper,
        "Advancement for a crafted neon tube done after only learning the recipe",
        false,
        player.getAdvancements().getOrStartProgress(craftedNeonTube).isDone());
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void lampPlacedBesideASignalIsLit(GameTestHelper helper) {
    helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK);
    placeLamp(helper);
    GameTestHelpers.assertEquals(helper, "Lit beside a redstone block", true, isLit(helper));
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void neonTubeIgnoresADiagonalLever(GameTestHelper helper) {
    BlockPos diagonal = CENTER.east().north();
    placeLever(helper, diagonal);
    placeNeonTube(helper);
    assertTubeLit(helper, "after placing it", CENTER, true);
    helper.setBlock(SIGNAL, Blocks.STONE);
    assertTubeLit(helper, "after a change beside it", CENTER, true);
    helper.setBlock(SIGNAL, Blocks.AIR);
    helper.pullLever(diagonal);
    assertTubeLit(helper, "with the lever switched on", CENTER, true);
    helper.succeed();
  }

  @GameTest(template = GameTestFunctions.TEMPLATE)
  public static void leverBesideTheNeonTubeSwitchesTheWholeRow(GameTestHelper helper) {
    placeLever(helper, SIGNAL);
    placeNeonTube(helper);
    BlockPos secondTube = CENTER.west();
    helper.setBlock(secondTube, helper.getBlockState(CENTER));
    assertTubeLit(helper, "with the lever switched off", CENTER, false);
    assertTubeLit(helper, "with the lever switched off", secondTube, false);
    helper.pullLever(SIGNAL);
    assertTubeLit(helper, "with the lever switched on", CENTER, true);
    assertTubeLit(helper, "with the lever switched on", secondTube, true);
    helper.pullLever(SIGNAL);
    assertTubeLit(helper, "after switching the lever off", CENTER, false);
    helper.setBlock(SIGNAL, Blocks.AIR);
    assertTubeLit(helper, "without the lever", CENTER, true);
    assertTubeLit(helper, "without the lever", secondTube, true);
    helper.succeed();
  }

  private static void placeNeonTube(GameTestHelper helper) {
    GameTestHelpers.placeOnFloor(
        helper, GameTestHelpers.createSurvivalPlayer(helper), ModBlockItems.NEON_TUBE.get());
  }

  private static void placeLever(GameTestHelper helper, BlockPos blockPos) {
    helper.setBlock(blockPos.below(), Blocks.STONE);
    helper.setBlock(
        blockPos,
        Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
  }

  private static void assertTubeLit(
      GameTestHelper helper, String situation, BlockPos blockPos, boolean expected) {
    GameTestHelpers.assertEquals(
        helper,
        "Neon tube lit " + situation,
        expected,
        helper.getBlockState(blockPos).getValue(NeonTubeBlock.LIT));
  }

  private static ServerPlayer placeLamp(GameTestHelper helper) {
    ServerPlayer player = GameTestHelpers.createSurvivalPlayer(helper);
    GameTestHelpers.placeOnFloor(helper, player, ModBlockItems.REPLICANT_TEST_LAMP.get());
    return player;
  }

  private static void useLamp(GameTestHelper helper, ServerPlayer player) {
    BlockPos absolutePos = helper.absolutePos(CENTER);
    player.gameMode.useItemOn(
        player,
        helper.getLevel(),
        ItemStack.EMPTY,
        InteractionHand.MAIN_HAND,
        new BlockHitResult(Vec3.atCenterOf(absolutePos), Direction.UP, absolutePos, false));
  }

  private static boolean isLit(GameTestHelper helper) {
    return helper.getBlockState(CENTER).getValue(ReplicantTestLampBlock.LIT);
  }
}
