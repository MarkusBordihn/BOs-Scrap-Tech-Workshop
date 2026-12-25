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
 * NOT LIMITED TO THE WARRANTIES OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.scraptechworkshop.block.entity.hololog;

import de.markusbordihn.scraptechworkshop.Constants;
import de.markusbordihn.scraptechworkshop.block.hololog.HoloCubeBlock;
import de.markusbordihn.scraptechworkshop.client.ClientHelper;
import de.markusbordihn.scraptechworkshop.client.renderer.hololog.HoloLogBlockPlayer;
import de.markusbordihn.scraptechworkshop.data.hololog.HoloLogData;
import de.markusbordihn.scraptechworkshop.data.hololog.HoloLogManager;
import de.markusbordihn.scraptechworkshop.data.hololog.HoloLogPlaybackContext;
import de.markusbordihn.scraptechworkshop.data.hololog.HoloLogStatus;
import de.markusbordihn.scraptechworkshop.data.hololog.WorldContext;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class HoloCubeBlockEntity extends BlockEntity {

  public static final String ID = "holocube";
  public static final int TOGGLE_PLAYBACK_EVENT = 1;
  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final String CUBE_UUID_TAG = "CubeUUID";
  private static final String HOLOLOG_ID_TAG = "HolologId";
  private static final String PLAYER_UUID_TAG = "PlayerUUID";
  private static final ResourceLocation DEFAULT_HOLO_LOG =
      new ResourceLocation(Constants.MOD_ID, "holologs/intro/introduction");

  private static final double MAX_PLAYER_DISTANCE = 32.0;
  private static final int AUTO_RESET_TICKS = 20;

  public static BlockEntityType<HoloCubeBlockEntity> TYPE;

  private UUID cubeUUID;
  private ResourceLocation holoLogId;
  private UUID playerUUID;
  private HoloLogBlockPlayer player;
  private long endedAtTick = -1;

  public HoloCubeBlockEntity(BlockPos pos, BlockState state) {
    super(TYPE, pos, state);
    this.cubeUUID = UUID.randomUUID();
  }

  public static void tick(
      final Level level,
      final BlockPos blockPos,
      final BlockState blockState,
      final HoloCubeBlockEntity blockEntity) {

    if (!level.isClientSide) {
      return;
    }

    if (blockEntity.endedAtTick >= 0) {
      if (level.getGameTime() - blockEntity.endedAtTick > AUTO_RESET_TICKS) {
        blockEntity.stopPlayback();
      }
    } else if (blockEntity.player != null) {
      if (!hasNonSpectatorPlayerInRange(level, blockPos)) {
        log.debug("[{}] No player in range, stopping playback", blockEntity.cubeUUID);
        blockEntity.stopPlayback();
      } else if (blockEntity.player.isPlaying()) {
        blockEntity.player.tick();
      }
    }

    HoloCubeBlock.updateStatus(level, blockPos, blockEntity.getPlaybackStatus());
  }

  private HoloLogStatus getPlaybackStatus() {
    if (this.endedAtTick >= 0) {
      return HoloLogStatus.ENDED;
    }

    return this.player != null ? HoloLogStatus.PLAYING : HoloLogStatus.READY;
  }

  @Override
  public boolean triggerEvent(int eventId, int parameter) {
    if (eventId != TOGGLE_PLAYBACK_EVENT) {
      return super.triggerEvent(eventId, parameter);
    }

    if (this.level != null && this.level.isClientSide) {
      this.togglePlayback(this.level);
    }
    return true;
  }

  private void togglePlayback(final Level level) {
    switch (this.getPlaybackStatus()) {
      case READY -> {
        if (hasNonSpectatorPlayerInRange(level, this.getBlockPos())) {
          this.startPlayback(level, this.getBlockPos(), this.getHoloLogId());
        }
      }
      case PLAYING -> this.endedAtTick = level.getGameTime();
      case ENDED -> this.stopPlayback();
    }
  }

  private static boolean hasNonSpectatorPlayerInRange(final Level level, final BlockPos blockPos) {
    return level.players().stream()
        .filter(player -> !player.isSpectator())
        .anyMatch(
            player -> {
              double distance =
                  player.distanceToSqr(
                      blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5);
              boolean inRange = distance <= MAX_PLAYER_DISTANCE * MAX_PLAYER_DISTANCE;
              if (log.isTraceEnabled()) {
                log.trace(
                    "Player {} at distance {} blocks (max: {}): {}",
                    player.getName().getString(),
                    Math.sqrt(distance),
                    MAX_PLAYER_DISTANCE,
                    inRange ? "IN RANGE" : "out of range");
              }
              return inRange;
            });
  }

  private void startPlayback(
      final Level level, final BlockPos blockPos, final ResourceLocation holoLogId) {
    log.info("[{}] startPlayback() called for hololog: {}", cubeUUID, holoLogId);

    if (holoLogId == null) {
      log.error("[{}] Cannot start playback: holoLogId is null", cubeUUID);
      return;
    }

    if (!level.isClientSide) {
      log.error("[{}] startPlayback() called on server side - this should never happen!", cubeUUID);
      return;
    }

    Optional<HoloLogData> optionalHoloLogData = HoloLogManager.loadHoloLog(holoLogId);
    if (optionalHoloLogData.isEmpty()) {
      log.error("[{}] Failed to load hololog data for: {}", cubeUUID, holoLogId);
      return;
    }

    HoloLogData holoLogData = optionalHoloLogData.get();
    log.info(
        "[{}] Hololog loaded successfully: {} (lines: {}, default delay: {}s)",
        cubeUUID,
        holoLogId,
        holoLogData.lines().size(),
        holoLogData.lineDelay());

    HoloLogPlaybackContext holoLogPlaybackContext = new WorldContext(level, blockPos);

    // Create player instance directly
    player =
        new HoloLogBlockPlayer(
            holoLogData,
            holoLogPlaybackContext,
            UUID.randomUUID(),
            ClientHelper::showHoloLogText,
            () -> {
              log.info("[{}] Playback finished", cubeUUID);
              this.endedAtTick = level.getGameTime();
            });

    // Start playback
    player.start();
    log.info("[{}] Playback started", cubeUUID);
  }

  private void stopPlayback() {
    this.endedAtTick = -1;
    if (player != null) {
      log.debug("[{}] Stopping playback", cubeUUID);
      player.stop();
      player = null;
    }
  }

  public void cleanup() {
    stopPlayback();
  }

  @Override
  public void setRemoved() {
    super.setRemoved();
    cleanup();
  }

  public UUID getCubeUUID() {
    return cubeUUID;
  }

  public ResourceLocation getHoloLogId() {
    return holoLogId != null ? holoLogId : DEFAULT_HOLO_LOG;
  }

  public void setHoloLogId(final ResourceLocation holoLogId) {
    log.debug("[{}] Setting holo log ID to: {}", cubeUUID, holoLogId);
    this.holoLogId = holoLogId;
    setChanged();
  }

  @Override
  public void load(CompoundTag compoundTag) {
    super.load(compoundTag);

    if (compoundTag.contains(CUBE_UUID_TAG)) {
      cubeUUID = compoundTag.getUUID(CUBE_UUID_TAG);
    }

    if (compoundTag.contains(HOLOLOG_ID_TAG)) {
      try {
        holoLogId = new ResourceLocation(compoundTag.getString(HOLOLOG_ID_TAG));
      } catch (Exception e) {
        log.warn("[{}] Failed to load hololog ID: {}", cubeUUID, e.getMessage());
        holoLogId = DEFAULT_HOLO_LOG;
      }
    }

    if (compoundTag.contains(PLAYER_UUID_TAG)) {
      playerUUID = compoundTag.getUUID(PLAYER_UUID_TAG);
    }

    log.debug("[{}] Loaded HoloCube data", cubeUUID);
  }

  @Override
  protected void saveAdditional(CompoundTag compoundTag) {
    super.saveAdditional(compoundTag);

    compoundTag.putUUID(CUBE_UUID_TAG, cubeUUID);

    if (holoLogId != null) {
      compoundTag.putString(HOLOLOG_ID_TAG, holoLogId.toString());
    }

    if (playerUUID != null) {
      compoundTag.putUUID(PLAYER_UUID_TAG, playerUUID);
    }
  }

  @Override
  public CompoundTag getUpdateTag() {
    CompoundTag tag = super.getUpdateTag();
    saveAdditional(tag);
    return tag;
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  private void syncToClient() {
    Level currentLevel = this.level;
    if (currentLevel != null && !currentLevel.isClientSide) {
      currentLevel.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
    }
  }

  public HoloLogBlockPlayer getPlayer() {
    return player;
  }

  @Override
  public void setChanged() {
    super.setChanged();
    syncToClient();
  }
}
