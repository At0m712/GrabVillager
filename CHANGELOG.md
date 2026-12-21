# Changelog

## 2.0.0 — Polish & SMP Ready
- **Bug Fixes & SMP Stability**:
  - Safely dismount carried villagers when a player disconnects in multiplayer.
  - Wake sleeping villagers and cleanly drop leashes when picking them up.
  - Prevent off-hand items (buckets, torches, food) from double-triggering on grab or vehicle loading.
  - Restored pre-dismount vehicle capacity check, authoritative `#grabvillager:grabbable` datapack tag override, trading block while carrying, and GUI charge cancellation.
  - Restored Carried Villager HUD badge, parabolic trajectory preview, co-op mid-air catch mechanic, soft block bounce, and Zombie Villager mid-air panic animation.
  - Fixed species-accurate voices on catch and soft block bounce.
- **Animations**:
  - Smooth partial-tick interpolation for charge progress, carry posture, and 3-phase throw animations (60/144+ FPS fluid, including remote players).
  - Dedicated lower pivot for baby villagers and horizontal carry posture for llamas.
  - Subtle carrying bob, max-charge tremble, and flight pitch tilt aligned with trajectory.
- **Sound Design**:
  - Added air whoosh SFX on throw, subtle full-charge chime, soft wool drop sound, and gentle rejection cue for full vehicles.
  - Master sound toggle and volume slider across all mod sounds.
- **Config & UI**:
  - Auto-generates `config/grabvillager.json` on first launch with 9 server-synced gameplay rules, 8 client HUD options, and 4 audio settings.
  - Overhauled 3-tab configuration screen (**Gameplay** | **HUD & Visuals** | **Audio**) with tooltips, live animated HUD preview, center bar, reset defaults, cancel, and save.
  - Full English and French localization.
