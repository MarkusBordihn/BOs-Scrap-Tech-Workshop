# Changelog for Scrap Tech Workshop

All notable changes to this project will be documented in this file.

## Note

This change log includes the summarized changes.
For the full changelog, please go to the [GitHub History][history] instead.

### v1.3.0

**BIG UPDATE AFTER MORE THAN A YEAR!**

**The last release (v1.2.0) was in November 2025 and I never got around to continuing since then.
Now I finally release all the changes I made, so this list is much longer than usual.**

- Fixed #1 again by supporting Forge 47.2.x and 47.3.x.
- Fixed server crash when a holo pad is used on a dedicated server.
- Fixed crash with negative or only zero weights in the scrap pile and fishing config.
- Fixed lost or duplicated items in recycler, collectors, charging slots and multitool.
- Fixed machines, scrap boxes and the holo cube not dropping themselves when broken.
- Fixed energy cells and multitools gaining energy by crafting, grindstone or anvil.
- Fixed energy being lost or created in the recharge station and with other mods on Forge.
- Fixed batteries in machines not being used, drained wrongly or thrown out on Fabric.
- Fixed wind turbine not supplying all machines at low output or by battery without wind.
- Fixed multitool ignoring energy cell blocks and the configured mining speeds.
- Fixed multitool giving no drops from snow and cobweb and tilling covered dirt.
- Fixed recycler ignoring speed upgrades, `allowedItems`, `deniedItems` and recipe `weight`.
- Fixed recycler recipes which never matched or ignored the chance of the main output.
- Fixed one invalid recycler recipe stopping all recipes and invalid config files being replaced.
- Fixed recycler progress and collector station robots being lost after rejoining.
- Fixed smelting of scrap and scrap boxes giving only one item instead of the full amount.
- Fixed collector station being invisible with full storage and ignoring `requiresBattery`.
- Fixed collector station accepting smithing templates as upgrades.
- Fixed missing desert and nether loot of the collector station and scrap in ocean ruins.
- Fixed floating scrap collector not working with hoppers and on open water.
- Fixed scrap piles growing for free, ignoring `max_size` and dropping the wrong variant.
- Fixed scrap drops from placed blocks, protected blocks and hooks on the ground.
- Fixed changed scrap tags being ignored after `/reload`.
- Fixed holograms starting again after rejoining and staying after `/kill`.
- Fixed holo cube being lost with a full inventory and its data being reset for all players.
- Fixed replicant test lamp staying dark when placed beside a redstone signal.
- Fixed turbine animation speed, jumping robot wheels and recharge station rendering on Fabric.
- Fixed overlapping tooltips, wrong energy values and missing texts and descriptions.
- Fixed missing recipe book unlocks and neon tube advancement being granted too early.
- Changed recycler to use the time of each recipe, most items are now recycled much faster.
  `processTime` only counts for recipes without their own time.
- Changed `process_time` of recycler recipes in data packs to be in ticks instead of seconds.
- Changed recycling results of many items, bricks and nether bricks no longer give ingots.
- Changed scrap without its own recipe to give metal scrap with a chance of 10%.
- Changed charging slots to hold only one energy cell.
- Changed neon tube to react only to a signal at the tube or a signal source directly beside it.
  A lever on the block which carries the tube no longer switches it.
- Changed `energyPerCycle` of the collector station to be the real consumption, default is 300 mAh.
  Existing config files keep their old value of 100, set it to 300 for the previous consumption.
- Changed fast charge upgrades in the collector station to save only time and no energy.
- Changed floating scrap collector to work only in water.
- Changed new replicant test lamps to be dark until they are clicked or powered.
- Changed silk touch on scrap piles to give one item for each size step.
- Changed scrap pile limit per chunk to work as configured, new areas can have fewer piles.
- Changed hoppers to take only fully charged cells from the recharge station and wind turbine.
- Changed machines beside a wind turbine on Forge to charge at the same rate as on Fabric.
- Changed Mekanism support to use Forge Energy.
- Changed the Forge version to load only on Minecraft 1.20.1.
- Removed unused `enableEnergy`, `energyPerOperation`, `collectionRadius` and `maxStorageSlots`.
- Added recipes for the speed upgrade, fast charge upgrade and refined copper wire.

### v1.2.0

- Refactored energy system for better mod compatibility and performance.
- Added energy cell block as upgrade of the energy cell item.
- Improved energy power tab with additional logic and textures.
- Improved energy handling and performance optimizations.
- Improved general UI design and layout for better user experience.

### v1.1.0

- Fixed smaller memory leak with to accurate checks.
- Fixed performance issue with block entities ticking all in the same tick.
- Added Scrap Wind Turbine block which generates energy from wind.
- Added Energy Generator interface for better energy generation handling.
- Added Wind calculator based on height, biome and surroundings for more realistic energy
  generation.
- Improved Replicant Test Lamp model and texture for better visual appearance and performance.
- Improved Energy Consumer and Energy Provider interfaces for better energy handling.
- Smaller code clean-ups and optimizations for less overhead and better maintainability.

### v1.0.0

- Fixed Neon Tube wall placement issues.
- Added Replicant Test Lamp decorative block.
- Refactored Block and Item registration for better maintainability.
- Unified creative tab into a single tab for better item and block discoverability.
- Smaller code clean-ups and optimizations.

### v0.19.0

- Optimized recycler model and textures for better performance and less overhead.
- Added neo tube block which brings light to dark areas and can be controlled with redstone.
- Fixed missing block attributes for correct rendering.

### v0.18.0

- Fixed #2 crash by adding correct loot table context for floating scrap collector.
- Fixed advancement triggers which are not working as intended.
- Fixed floating scrap collector and too high quality drops.
- Fixed overlapping slot tooltips when an item is in the slot.
- Fixed missing item descriptions.
- Fixed wrong texts for renamed items and blocks.
- Renamed advancements name and descriptions for better clarity.
- Added basic scrap loot tables for floating scrap collector.

### v0.17.0

- Added about 80 new scrap item progression for the recycler and scrap processing.
- Added handler to allow throw items directly into the recycler (from the top).
- Added proper validation for recycler recipes and scrap item processing.
- Fixed edge case with minecraft:air block being processed in the recycler.

### v0.16.0

- Fixed recharging station issues with different facing directions.
- Added reclaimed copper wire and refined copper wire items.
- Added floating scrap collector block.
- Added filter items for the floating scrap collector block.
- Added additional holo log for floating scrap collector and changed holo log order.
- Simplified Forge item registration.
- Fixed smaller issues and typos.

### v0.15.0

- Fixed issue with fishing in Fabric catching to many scrap items.
- Added Mekanism support to be able to use Mekanism energy storage items to power blocks.
- Added recharging station for batteries and energy storage items.
- Added composter support for scrap items.

### v0.14.0

- Replaced hard-coded break block list to a tag based system for better mod compatibility.
- Added additional blocks like dirt, sand, ... to the breakable blocks tag.
- Added anti-cheating for block breaking.
- Added proper energy system with mA, A and V units.
- Improved processing and performance.

### v0.13.0

- Larger refactor and rework of the mod structure and code base for better maintainability.
- Fixed scrap box model and texture issues.
- Added stackable scrap item boxes with optimized models.
- Added scrap to scrap box and scrap box to scrap recipes.
- Added scrap and scrap box furnace smelting recipes.

### v0.12.0

- Fixed #1 by adding legacy Forge mod loader support for 47.2.x.
- Fixed missing render types for Fabric.
- Added debug manager for less verbose logging on production systems.
- Added experimental scrap item boxes.
- Improved block, block item and item registry.
- Improved robot spawn conditions and balancing.
- Improved mod logo for better visibility.
- Improved wiki and documentation.

### v0.11.0

- Fixed multi-tool edge case issues.
- Reworked base robot entity, model and textures.
- Added mutli-tool creative item for better testing.
- Added different scrap collection station textures depending on the status.
- Added different robots for different use-cases.
- Added natural spawn for robots in the world.
- Improved robot pathing, movement and animations.
- Overworked textures for better visual appearance.

### v0.10.0

- Added experimental base robot entity and model.
- Added experimental collector stations.
- Added fast charge upgrade item.
- Added client-side only entity rendering and pathing for better performance.
- Improved multi-tool mode switching and handling.
- Improved existing menu handling and code structure.
- General performance improvements and optimizations.

### v0.9.0

- Fixed multi-tool mode switching issues.
- Fixed multi-tool mode missing secondary action.
- Fixed multi-tool holo texture for pickaxe and hoe modes.
- Fixed magnet fishing rod recipe issue.
- Added multi-tool secondary action rotation for blocks.
- Added EnergyCellConsumer interface for better energy handling.
- Added basic scrap collector station (unfished).
- Added experimental creative speed upgrade.

### v0.8.0

- Fixed holo log end effects and timing issues.
- Added holo log scavenging_briefing_03 with voice over.
- Added holo pad colors for easier identification.
- Optimized holo logs voice over sound files.

### v0.7.0

- Fixed advancement issues and automatic granting of advancements.
- Added new advancements for better gameplay experience and guidance.
- Added scrap fishing rod for more general scavenging.
- Added scrap magnet fishing rod for more technology scavenging.
- Added vanilla fishing rod support for scrap fishing.
- Added additional configuration options for scrap fishing.

### v0.6.0

- Fixed holo pad design and improved size.
- Fixed holo log timing issues and uncached parsing of holo log files.
- Fixed edge case were holo cube is not given to players in singleplayer mode.
- Added basic advancement system.
- Added holo log recipe display in the holo pads menu.
- Added holo log scavenging_briefing_01 with voice over.
- Added holo log scavenging_briefing_02 with voice over.
- Refactored holopad and holo log code for better support and handling.

### v0.5.0

- Refactored holo log player for better timing and handling.
- Fixed register issue with holocube block entity.
- Fixed multi-tool menu not opening in Fabric.
- Added holo pad model, texture and menu.
- Improved holocube texture, model and handling.
- General code improvements, clean-up and refactoring.

### v0.4.0

- Fixed serveral hololog and holocube related issues.
- Added hololog voice over support and sound files.
- Added hololog entity for better visuals.
- Improved holocube texture and model.
- Improved holocube handling.
- Removed hololog pause state to avoid issues with voice over timings.

### v0.3.0

- Added hololog support and hololog player.
- Added basic holocube model and texture.
- Added holocube support.

### v0.2.0

- Fixed multi-tool autoselection for targeted block.
- Added better energy management.
- Added multi-tool tool modes.
- Added better visually for the multitool display and hologram.
- Improved general assets and optimized sizes.
- Improved code structure and refactored code.

### v0.1.0

- First concept release of Scrap Tech Workshop mods for Fabric and Forge.

[history]: https://github.com/MarkusBordihn/BOs-Scrap-Tech-Workshop/commits/1.20.1
