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

package de.markusbordihn.scraptechworkshop.block.entity.collectorstation;

import de.markusbordihn.scraptechworkshop.block.collectorstation.CollectorStationBlock;
import de.markusbordihn.scraptechworkshop.block.entity.AbstractWorkshopBlockEntity;
import de.markusbordihn.scraptechworkshop.config.CollectorStationConfig;
import de.markusbordihn.scraptechworkshop.data.collectorstation.CollectorStationStatus;
import de.markusbordihn.scraptechworkshop.data.energy.EnergyPowerData;
import de.markusbordihn.scraptechworkshop.energy.EnergyPowerConsumer;
import de.markusbordihn.scraptechworkshop.loot.ScrapLootGenerator;
import de.markusbordihn.scraptechworkshop.menu.CollectorStationMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class CollectorStationBlockEntity extends AbstractWorkshopBlockEntity
    implements EnergyPowerConsumer {

  public static final String STATE_TIMER_TAG = "StateTimer";
  public static final String BIOME_TAG = "Biome";
  public static final String PENDING_ITEMS_TAG = "PendingItems";

  public static final int BATTERY_SLOT = 0;
  public static final int FIRST_STORAGE_SLOT = 1;
  public static final int LAST_STORAGE_SLOT = 24;
  public static final int STORAGE_SLOTS = 24;
  public static final int FIRST_UPGRADE_SLOT = 25;
  public static final int LAST_UPGRADE_SLOT = 28;
  public static final int TOTAL_SLOTS = 29;
  private static final Logger log = LogManager.getLogger();
  private static final int ITEM_ADDITION_INTERVAL = 10;
  private static final float SOUND_VOLUME = 0.5f;
  private static final float SOUND_PITCH = 1.0f;
  private static final String TRANSLATION_KEY = "container.scrap_tech_workshop.collector_station";
  private static final int DATA_STATUS = 0;
  private static final int DATA_PROGRESS_PERCENTAGE = 1;
  private static final int DATA_COUNT = 2;
  private static final int ENERGY_CAPACITY_MAH = 5000;
  private static final int ENERGY_FLOW_DISPLAY_TICKS = 40;

  public static BlockEntityType<CollectorStationBlockEntity> TYPE;

  private final CollectorStationContainer container;
  private final int tickOffset;
  private final ContainerData energyContainerData = createEnergyContainerData();
  private final NonNullList<ItemStack> pendingItems = NonNullList.create();
  private int stateTimer = 0;
  private final ContainerData containerData =
      new ContainerData() {
        @Override
        public int get(int index) {
          return switch (index) {
            case DATA_STATUS -> getStatus().ordinal();
            case DATA_PROGRESS_PERCENTAGE -> getProgressPercentage();
            default -> 0;
          };
        }

        @Override
        public void set(int index, int value) {
          if (index == DATA_STATUS) {
            setStatus(CollectorStationStatus.values()[value]);
          }
        }

        @Override
        public int getCount() {
          return DATA_COUNT;
        }
      };
  private EnergyPowerData energyData = EnergyPowerData.empty();
  private String cachedBiome = "";
  private long lastEnergyReceiveTick = 0;
  private long lastEnergyDistributeTick = 0;

  public CollectorStationBlockEntity(final BlockPos blockPos, final BlockState blockState) {
    super(TYPE, blockPos, blockState);
    this.tickOffset =
        Math.abs(
            (blockPos.getX() * 31 + blockPos.getY() * 17 + blockPos.getZ() * 13)
                % CollectorStationConfig.checkInterval);
    this.container = new CollectorStationContainer(this);
  }

  public static void tick(
      final Level level,
      final BlockPos blockPos,
      final BlockState blockState,
      final CollectorStationBlockEntity blockEntity) {
    if (level.isClientSide) {
      blockEntity.clientTick(level, blockPos, blockState);
    } else {
      blockEntity.serverTick(level, blockPos, blockState);
    }
  }

  @Override
  public int getLastEnergyReceiveAmount() {
    return energyContainerData.get(4);
  }

  @Override
  public void setLastEnergyReceiveAmount(int amount) {
    energyContainerData.set(4, amount);
    if (this.level != null) {
      this.lastEnergyReceiveTick = this.level.getGameTime();
    }
  }

  @Override
  public int getLastEnergyDistributeAmount() {
    return energyContainerData.get(5);
  }

  @Override
  public void setLastEnergyDistributeAmount(int amount) {
    energyContainerData.set(5, amount);
    if (this.level != null) {
      this.lastEnergyDistributeTick = this.level.getGameTime();
    }
  }

  @Override
  protected NonNullList<ItemStack> getItems() {
    return container.getItems();
  }

  @Override
  protected WorldlyContainer getContainerDelegate() {
    return container;
  }

  private void clientTick(final Level level, final BlockPos blockPos, final BlockState blockState) {
    // Client-side robot management is handled by the entity itself via its tick() method
  }

  private void serverTick(final Level level, final BlockPos blockPos, final BlockState blockState) {
    CollectorStationStatus currentStatus = getStatus();

    long currentTime = level.getGameTime();
    if (lastEnergyReceiveTick > 0
        && currentTime - lastEnergyReceiveTick > ENERGY_FLOW_DISPLAY_TICKS) {
      energyContainerData.set(4, 0);
      lastEnergyReceiveTick = 0;
    }
    if (lastEnergyDistributeTick > 0
        && currentTime - lastEnergyDistributeTick > ENERGY_FLOW_DISPLAY_TICKS) {
      energyContainerData.set(5, 0);
      lastEnergyDistributeTick = 0;
    }

    updateEnergyFlow(currentTime);

    if (CollectorStationConfig.requiresBattery
        && !hasStableEnergy(CollectorStationConfig.energyPerCycle)) {
      if (currentStatus != CollectorStationStatus.NO_POWER) {
        setStatus(CollectorStationStatus.NO_POWER);
        stateTimer = 0;
      }
      return;
    }

    if ((currentTime + tickOffset) % CollectorStationConfig.checkInterval != 0) {
      return;
    }

    switch (getStatus()) {
      case NO_POWER:
        setStatus(CollectorStationStatus.CHARGING);
        stateTimer = 0;
        log.debug("[CollectorStation@{}] Status changed: NO_POWER -> CHARGING", blockPos);
        playSound(level, blockPos, SoundEvents.BEACON_POWER_SELECT, 0.3f, 1.2f);
        break;

      case CHARGING:
        int chargeMultiplier = getChargeMultiplierBonus();
        stateTimer += CollectorStationConfig.checkInterval * chargeMultiplier;
        if (stateTimer == CollectorStationConfig.checkInterval * chargeMultiplier) {
          playSound(level, blockPos, SoundEvents.BEACON_AMBIENT, 0.5f, 1.5f);
        }

        if (stateTimer >= CollectorStationConfig.chargingTime) {
          if (hasSpaceInStorage()) {
            setStatus(CollectorStationStatus.COLLECTING);
            stateTimer = 0;
            cachedBiome = level.getBiome(blockPos).unwrapKey().get().location().toString();
            log.debug(
                "[CollectorStation@{}] Status changed: CHARGING -> COLLECTING (Biome: {})",
                blockPos,
                cachedBiome);
            playSound(level, blockPos, SoundEvents.PISTON_EXTEND, SOUND_VOLUME, 0.8f);
          } else {
            setStatus(CollectorStationStatus.NO_STORAGE);
            stateTimer = 0;
            log.debug(
                "[CollectorStation@{}] Status changed: CHARGING -> NO_STORAGE (storage full)",
                blockPos);
            playSound(level, blockPos, SoundEvents.IRON_DOOR_CLOSE, SOUND_VOLUME, 0.7f);
          }
        }
        break;

      case NO_STORAGE:
        if (!this.pendingItems.isEmpty()) {
          if (this.storeNextPendingItem(blockPos)) {
            this.setStatus(CollectorStationStatus.PROCESSING);
            this.stateTimer = 0;
            log.debug("[CollectorStation@{}] Status changed: NO_STORAGE -> PROCESSING", blockPos);
            this.playSound(level, blockPos, SoundEvents.ITEM_PICKUP, 0.3f, 1.2f);
          }
        } else if (hasSpaceInStorage()) {
          setStatus(CollectorStationStatus.COLLECTING);
          stateTimer = 0;
          cachedBiome = level.getBiome(blockPos).unwrapKey().get().location().toString();
          log.debug(
              "[CollectorStation@{}] Status changed: NO_STORAGE -> COLLECTING (Biome: {})",
              blockPos,
              cachedBiome);
          playSound(level, blockPos, SoundEvents.PISTON_EXTEND, SOUND_VOLUME, 0.8f);
        }
        break;

      case COLLECTING:
        int speedMultiplier = getSpeedMultiplierBonus();
        stateTimer += CollectorStationConfig.checkInterval * speedMultiplier;
        if (stateTimer >= CollectorStationConfig.collectingTime) {
          setStatus(CollectorStationStatus.RETURNING);
          stateTimer = 0;
          log.debug(
              "[CollectorStation@{}] Status changed: COLLECTING -> RETURNING (collected for {} ticks)",
              blockPos,
              CollectorStationConfig.collectingTime);
          playSound(level, blockPos, SoundEvents.PISTON_CONTRACT, SOUND_VOLUME, 0.9f);
        }
        break;

      case RETURNING:
        stateTimer += CollectorStationConfig.checkInterval;
        if (stateTimer >= CollectorStationConfig.returningTime) {
          setStatus(CollectorStationStatus.PROCESSING);
          stateTimer = 0;
          log.debug("[CollectorStation@{}] Status changed: RETURNING -> PROCESSING", blockPos);
          playSound(level, blockPos, SoundEvents.ANVIL_LAND, 0.3f, 1.5f);
          this.pendingItems.addAll(
              ScrapLootGenerator.generateScrapForBiome(level, blockPos, cachedBiome));
          log.debug(
              "[CollectorStation@{}] {} scrap items to process",
              blockPos,
              pendingItems.size());
        }
        break;

      case PROCESSING:
        stateTimer += CollectorStationConfig.checkInterval;
        if (stateTimer % ITEM_ADDITION_INTERVAL == 0 && !this.pendingItems.isEmpty()) {
          if (!this.storeNextPendingItem(blockPos)) {
            this.setStatus(CollectorStationStatus.NO_STORAGE);
            this.stateTimer = 0;
            log.debug(
                "[CollectorStation@{}] Status changed: PROCESSING -> NO_STORAGE (storage full)",
                blockPos);
            this.playSound(level, blockPos, SoundEvents.IRON_DOOR_CLOSE, SOUND_VOLUME, 0.7f);
            break;
          }
          playSound(level, blockPos, SoundEvents.ITEM_PICKUP, 0.3f, 1.2f);
        }

        if (stateTimer >= CollectorStationConfig.processingTime && this.pendingItems.isEmpty()) {
          this.consumeEnergy(CollectorStationConfig.energyPerCycle);
          setStatus(CollectorStationStatus.CHARGING);
          stateTimer = 0;
          log.debug(
              "[CollectorStation@{}] Status changed: PROCESSING -> CHARGING (cycle complete)",
              blockPos);
          playSound(level, blockPos, SoundEvents.BEACON_DEACTIVATE, 0.4f, SOUND_PITCH);
        }
        break;
    }

    setChanged();
  }

  private boolean hasSpaceInStorage() {
    for (int i = FIRST_STORAGE_SLOT; i <= LAST_STORAGE_SLOT; i++) {
      ItemStack stack = container.getItem(i);
      if (stack.isEmpty() || stack.getCount() < stack.getMaxStackSize()) {
        return true;
      }
    }
    return false;
  }

  private int getSpeedMultiplierBonus() {
    int totalMultiplier = 1;
    for (int i = FIRST_UPGRADE_SLOT; i <= LAST_UPGRADE_SLOT; i++) {
      ItemStack stack = container.getItem(i);
      if (!stack.isEmpty()
          && stack.getItem()
              instanceof
              de.markusbordihn.scraptechworkshop.item.upgrade.SpeedUpgradeItem speedUpgrade) {
        totalMultiplier += speedUpgrade.getSpeedMultiplier() - 1;
      }
    }
    return totalMultiplier;
  }

  private int getChargeMultiplierBonus() {
    int totalMultiplier = 1;
    for (int i = FIRST_UPGRADE_SLOT; i <= LAST_UPGRADE_SLOT; i++) {
      ItemStack stack = container.getItem(i);
      if (!stack.isEmpty()
          && stack.getItem()
              instanceof
              de.markusbordihn.scraptechworkshop.item.upgrade.ChargeUpgradeItem chargeUpgrade) {
        totalMultiplier += chargeUpgrade.getChargeMultiplier() - 1;
      }
    }
    return totalMultiplier;
  }

  private boolean storeNextPendingItem(final BlockPos blockPos) {
    ItemStack pendingItem = this.pendingItems.get(0);

    for (int i = FIRST_STORAGE_SLOT; i <= LAST_STORAGE_SLOT && !pendingItem.isEmpty(); i++) {
      ItemStack slotStack = this.container.getItem(i);
      if (ItemStack.isSameItemSameTags(slotStack, pendingItem)) {
        int freeSpace = Math.max(0, slotStack.getMaxStackSize() - slotStack.getCount());
        slotStack.grow(pendingItem.split(freeSpace).getCount());
      }
    }

    for (int i = FIRST_STORAGE_SLOT; i <= LAST_STORAGE_SLOT && !pendingItem.isEmpty(); i++) {
      if (this.container.getItem(i).isEmpty()) {
        this.container.setItem(i, pendingItem.split(pendingItem.getMaxStackSize()));
      }
    }

    if (!pendingItem.isEmpty()) {
      log.debug("[CollectorStation@{}] No space for {}", blockPos, pendingItem);
      return false;
    }

    this.pendingItems.remove(0);
    return true;
  }

  public NonNullList<ItemStack> getPendingItems() {
    return this.pendingItems;
  }

  private void playSound(
      final Level level,
      final BlockPos blockPos,
      final SoundEvent sound,
      final float volume,
      final float pitch) {
    if (level != null && !level.isClientSide) {
      level.playSound(null, blockPos, sound, SoundSource.BLOCKS, volume, pitch);
    }
  }

  @Override
  public ItemStack getBattery() {
    return this.container.getItem(BATTERY_SLOT);
  }

  @Override
  public void setBattery(final ItemStack battery) {
    this.container.setItem(BATTERY_SLOT, battery);
  }

  @Override
  public EnergyPowerData getEnergyData() {
    return energyData;
  }

  @Override
  public void setEnergyData(EnergyPowerData data) {
    this.energyData = data.withBattery(container.getItem(BATTERY_SLOT));
    setChanged();
  }

  @Override
  public ContainerData getEnergyPowerData() {
    return energyContainerData;
  }

  @Override
  public int getEnergyCapacity() {
    return ENERGY_CAPACITY_MAH;
  }

  @Override
  public void markDirty() {
    setChanged();
  }

  public CollectorStationContainer getContainer() {
    return container;
  }

  public ContainerData getContainerData() {
    return containerData;
  }

  public CollectorStationStatus getStatus() {
    Level currentLevel = getLevel();
    if (currentLevel != null && getBlockState().hasProperty(CollectorStationBlock.STATE)) {
      return getBlockState().getValue(CollectorStationBlock.STATE);
    }
    return CollectorStationStatus.NO_POWER;
  }

  private void setStatus(CollectorStationStatus newStatus) {
    Level currentLevel = getLevel();
    if (currentLevel != null && getBlockState().hasProperty(CollectorStationBlock.STATE)) {
      BlockState currentState = getBlockState();
      if (currentState.getValue(CollectorStationBlock.STATE) != newStatus) {
        currentLevel.setBlock(
            worldPosition, currentState.setValue(CollectorStationBlock.STATE, newStatus), 3);
      }
    }
  }

  private int getProgressPercentage() {
    int statusDuration =
        switch (this.getStatus()) {
          case CHARGING -> CollectorStationConfig.chargingTime;
          case COLLECTING -> CollectorStationConfig.collectingTime;
          case RETURNING -> CollectorStationConfig.returningTime;
          case PROCESSING -> CollectorStationConfig.processingTime;
          case NO_STORAGE, NO_POWER -> 0;
        };
    return statusDuration > 0 ? (int) Math.min(100L, this.stateTimer * 100L / statusDuration) : 0;
  }

  public int getStateTimer() {
    return stateTimer;
  }

  @Override
  public void load(CompoundTag compoundTag) {
    super.load(compoundTag);
    stateTimer = compoundTag.getInt(STATE_TIMER_TAG);
    loadEnergyPowerConsumer(compoundTag);
    cachedBiome = compoundTag.getString(BIOME_TAG);
    energyData = getEnergyData();
    this.pendingItems.clear();
    if (compoundTag.contains(PENDING_ITEMS_TAG)) {
      ItemStack.CODEC
          .listOf()
          .parse(NbtOps.INSTANCE, compoundTag.get(PENDING_ITEMS_TAG))
          .resultOrPartial(log::error)
          .ifPresent(this.pendingItems::addAll);
    }
  }

  @Override
  protected void saveAdditional(CompoundTag compoundTag) {
    super.saveAdditional(compoundTag);
    compoundTag.putInt(STATE_TIMER_TAG, stateTimer);
    saveEnergyPowerConsumer(compoundTag);
    compoundTag.putString(BIOME_TAG, cachedBiome);
    if (!this.pendingItems.isEmpty()) {
      ItemStack.CODEC
          .listOf()
          .encodeStart(NbtOps.INSTANCE, this.pendingItems)
          .resultOrPartial(log::error)
          .ifPresent(pendingItemsTag -> compoundTag.put(PENDING_ITEMS_TAG, pendingItemsTag));
    }
  }

  @Override
  public Component getDisplayName() {
    return Component.translatable(TRANSLATION_KEY);
  }

  @Override
  public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player player) {
    return new CollectorStationMenu(windowId, playerInventory, this, containerData);
  }
}
