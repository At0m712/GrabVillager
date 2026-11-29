# Grab Villager 1.0.4 (Minecraft 1.21.1 - Fabric & NeoForge)

### Full Feature Parity with 26.3:
- **Carried Villager HUD Badge**: Displays a discreet badge above the hotbar showing the carried villager's profession and level (or Baby / Unemployed / Zombie Villager / Wandering Trader), along with a heart icon and HP readout when injured.
- **Targeted Vehicle Placement**: Shift + Right-click directly on a Boat or Minecart while carrying a villager to seat them inside immediately.
- **Festive Baby Villager Reactions**: Baby villagers emit festive particles and cheerful celebration sounds when picked up and thrown.
- **Trajectory Preview**: Displays a dotted parabolic arc and impact marker while charging a throw, stopping on water and checking the villager's hitbox.
- **Multiplayer Catch Mechanic**: Throw a villager toward an empty-handed friend with clear line of sight to catch them mid-air.
- **Soft Block Cushion & Bounce**: Landing on Hay Bales, Beds, Water, Mud, Wool, or Slime prevents impact damage and triggers a playful bounce with custom sounds and particles.

### Bug Fixes & Improvements:
- Added aggro/target protection (`CarriedMobTargetMixin`) and target clearing when picking up mobs.
- Added auto-dismount when sleeping, gliding with Elytra, or entering a vehicle, plus improved first-person hiding.
- Added server-to-client config sync (`throwMultiplier` cap and `allowTools`), claim checks for dropping/throwing, disconnect cleanup, and proper datapack tag override support (`#grabvillager:grabbable`).
- Extended mid-air panic animation to Wandering Traders and Zombie Villagers, fixed GUI charge cancellation, and fixed Fabric remapped jar publishing.
