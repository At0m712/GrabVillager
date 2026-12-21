# Changelog

## 2.1.0 — Local Test Build (Not Published)
- **6 Languages**: Added Spanish (`es_es`), Russian (`ru_ru`), Simplified Chinese (`zh_cn`), and Brazilian Portuguese (`pt_br`) alongside English (`en_us`) and French (`fr_fr`).
- **Fixed & Upgraded Villager HUD Badge**:
  - Health (heart icon + `HP/MaxHP` + bottom mini HP bar) is now **always shown by default** (configurable: *Always* / *Injured* / *Off*).
  - Fixed rendering bounds with `guiGraphics.guiWidth()`/`guiHeight()`, `hideGui` check, and automatic shift above the hotbar so badge and throw gauge never overlap.
  - Added 4 badge anchors (*Hotbar*, *Top Center*, *Top Left*, *Top Right*) plus X/Y offsets and a Reset Badge button.
- **Upgraded Throw Charge Gauge**:
  - **5 styles**: *Classic* (beveled with ticks), *Segmented* (10 blocks), *Pill* (chamfered rounded capsule), *Minimal* (slim modern line), and *Ring* (16-segment radial crosshair ring).
  - **8 color themes**: *Vanilla*, *Ocean*, *Lava*, *Ender*, *Emerald*, *Sunset*, *Frost*, and animated *Rainbow*.
  - **6 screen anchors**: *Hotbar*, *Crosshair*, *Top Center*, *Left Side*, *Right Side*, *Bottom Right*.
  - Expanded scale range (`0.5×` – `2.0×`) and optional `%` / `MAX!` indicator.
- **Redesigned Scrollable Settings Menu**:
  - Framed dark glass panel with header status pill (*SMP Locked* / *Local Config*), colored active tab underline, scissored section headers, mouse-wheel scrolling, and scrollbar.
  - Added new options: `chargeTimeTicks` (0.5s – 3.0s), `protectZombieSunburn`, `babyThrowCelebration`, and `enableMobVoices` (total 32 options: 12 server-synced gameplay + 15 HUD/visual + 5 audio).
  - 4-button footer: *Reset Tab*, *Reset All*, *Cancel*, and *Save* (with `*` unsaved-changes indicator).
