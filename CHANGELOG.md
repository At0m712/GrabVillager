# Changelog

## 2.0.0 — HUD Overhaul, Multi-Language & SMP Config Update

### Highlights
- **6 Languages Supported**: English (`en_us`), French (`fr_fr`), Spanish (`es_es`), Russian (`ru_ru`), Simplified Chinese (`zh_cn`), and Brazilian Portuguese (`pt_br`).
- **Upgraded Carried Villager HUD Badge**:
  - Displays a framed **pixel-art entity portrait icon** (Villagers with profession hat colors, Baby Villagers, Zombie Villagers, Wandering Traders, and Llamas).
  - Shows profession, trading tier, and **health (heart icon + `HP/MaxHP` + bottom mini HP bar)** — always visible by default (*Always* / *Injured* / *Off*).
  - Smart placement above hearts/armor in Survival and above the hotbar in Creative, with 4 anchors (*Hotbar*, *Top Center*, *Top Left*, *Top Right*) and X/Y offsets.
- **Customizable Throw Charge Gauge**:
  - **5 styles**: *Classic*, *Segmented*, *Pill*, *Minimal*, and *Ring* (12 crisp round dots with specular highlight).
  - **8 color themes**: *Vanilla*, *Ocean*, *Lava*, *Ender*, *Emerald*, *Sunset*, *Frost*, and animated *Rainbow*.
  - **6 screen anchors**, vertical/horizontal mode, scale (`0.5×` – `2.0×`), optional `%` / `MAX!` label, and non-overlapping hotbar placement.
- **Redesigned Scrollable Configuration Screen** (`/grabvillager` or Mod Menu / Mod List):
  - 3 clean tabs (**Gameplay**, **HUD**, **Audio**) with 31 options (12 server-synced SMP rules, 14 HUD/visual settings, 5 audio settings).
  - Live HUD preview card, SMP lock indicator, scrolling viewport, and *Reset Tab* / *Reset All* / *Cancel* / *Save* controls.
- **Gameplay & Audio Polish**:
  - `allowTools` now enabled by default so you can keep using tools/items while carrying a villager.
  - Removed particle trajectory preview for a cleaner, vanilla-friendly visual experience.
  - Configurable throw charge duration (`0.5s` – `3.0s`), zombie villager sunburn protection, baby throw celebration toggle, and individual sound controls with volume slider & test button.
  - Automatic server-to-client config sync on multiplayer (SMP) servers with clean restore on disconnect.

### Bug Fixes
- Fixed `EntityMixin` startup crash on Minecraft 1.21.1 and 1.20.1 (`EntityType.canSerialize()` redirect targeting a 1.21.2+ call).
- Fixed `PlayerModelMixin` targeting and outer sleeve layer synchronization on 1.21.1.
- Hardened passenger mounting checks (`player.isAlive() && player.getPassengers().isEmpty()`) across versions.
- Fixed HUD badge & charge gauge placement overlapping hearts/armor bars or clipping off-screen.
