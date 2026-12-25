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

package de.markusbordihn.scraptechworkshop.energy.compat;

import de.markusbordihn.scraptechworkshop.energy.EnergyConverter;
import de.markusbordihn.scraptechworkshop.energy.EnergyPowerConsumer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;

public class EnergyDistributor {

  public static int distributeToAdjacentBlocks(
      Level level,
      BlockPos blockPos,
      int availableEnergyMah,
      int maxTransferRateMah,
      int distributionCount) {
    List<IEnergyStorage> receivers = findAdjacentReceivers(level, blockPos);
    if (receivers.isEmpty()) {
      return 0;
    }

    Collections.rotate(receivers, Math.floorMod(distributionCount, receivers.size()));
    int remainingMah = Math.min(availableEnergyMah, maxTransferRateMah);
    int totalDistributedMah = 0;
    for (IEnergyStorage receiver : receivers) {
      if (remainingMah <= 0) {
        break;
      }

      int acceptedForgeEnergy =
          receiver.receiveEnergy(
              EnergyConverter.milliampereHourToForgeEnergy(remainingMah), false);
      if (acceptedForgeEnergy > 0) {
        int transferredMah =
            EnergyConverter.forgeEnergyToMilliampereHourRoundedUp(acceptedForgeEnergy);
        totalDistributedMah += transferredMah;
        remainingMah -= transferredMah;
      }
    }

    return totalDistributedMah;
  }

  private static List<IEnergyStorage> findAdjacentReceivers(Level level, BlockPos blockPos) {
    List<IEnergyStorage> receivers = new ArrayList<>();
    for (Direction direction : Direction.values()) {
      BlockEntity adjacentBlockEntity = level.getBlockEntity(blockPos.relative(direction));
      if (adjacentBlockEntity != null && !(adjacentBlockEntity instanceof EnergyPowerConsumer)) {
        adjacentBlockEntity
            .getCapability(ForgeCapabilities.ENERGY, direction.getOpposite())
            .filter(IEnergyStorage::canReceive)
            .ifPresent(receivers::add);
      }
    }

    return receivers;
  }
}
