# Signpost (decorative fork)

A NeoForge-only fork of [Gollorum's Signpost mod](https://modrinth.com/mod/signpost) for **Minecraft 1.21.1**.

## What this fork is

This is a **stripped-down, decoration-only** version of the Signpost mod, intended for use in a specific modpack alongside [Via Romana](https://github.com/RasaNovum/Via_Romana) for path-network mechanics. Sign posts retain their visual customization (rotation, materials, brush colors, free-text labels, multiple signs per post) but every gameplay system around them has been removed.

## What is removed vs. upstream

- **Waystone blocks and items** — all variants (default, generator, simple/detailed/aer/dwarf/ygnar)
- **Teleport functionality** — sign posts no longer transport players anywhere
- **Waystone library and discovery system** — no per-server destination registry, no "discovered" tracking
- **All worldgen** — no village structures, no jigsaw pieces, no biome accessor; sign posts can only be placed by players
- **GenerationWand item** — was a worldgen tool, no longer relevant
- **Confirm-teleport GUI, list-waystones command, repurposed_structures integration**
- **External-Waystones-mod compat** — assume no Blay's Waystones in target modpack
- **External-RepurposedStructures compat** — same
- **Fabric and Forge subprojects** — NeoForge only

The sign-edit GUI's destination-picker dropdown is replaced with a **free-text label** input. Players type whatever they want; it shows on the sign.

## What is kept

- 16 sign post block variants (oak, birch, spruce, jungle, acacia, dark oak, cherry, mangrove, bamboo, crimson, warped, brown mushroom, red mushroom, iron, stone, sandstone)
- Sign attachment (right-click post with a sign in hand)
- Sign rotation, materials, brush color, multiple signs per post
- Wrench (`tool` item) — opens the edit GUI on right-click; crouch + right-click flips a sign
- Brush — paints signs (existing paint flow)
- **Bare-hand right-click on a post → Via Romana's link/edit screen** (when Via Romana is installed)

## Via Romana integration

Via Romana doesn't auto-detect arbitrary "sign-like" blocks — its sign-edit-screen mixin is hardcoded to specific Screen classes (vanilla `AbstractSignEditScreen`, Via Romana's `WarpBlockScreen`, Supplementaries' `SignPostScreen`). To work around this, the integration in this fork is custom-coded:

- Sign post blocks are added to Via Romana's `via_romana:warp_block` block tag, so server-side validation accepts them as path-eligible.
- Bare-hand right-click on a post block triggers `ViaRomanaCompat` (in the `neoforge` subproject). On the client, it calls `ViaRomanaLinkScreen`, which replicates the state-determination logic from Via Romana's `SignEditHelper.createLinkButton` and opens the appropriate `LinkSignScreen` directly.
- The integration class is only loaded when `ModList.isLoaded("via_romana")` is true at mod-construction time, so it adds no runtime cost when Via Romana is absent.
- `ViaRomanaCompat` is loaded on dedicated servers as well, so it must not use any client class. Everything that does belongs in `ViaRomanaLinkScreen`.
- If Via Romana refactors any of the referenced classes (notably `LinkSignScreen` ctor, `LinkHandler.LinkData` ctor, `ClientPathData.getNearestNode` signature, or the `Node.LinkType`/`Node.Icon` enum constants), `ViaRomanaLinkScreen.java` will need updating. A `try { ... } catch (LinkageError | RuntimeException)` wrapper around the integration logs a warning and falls back to the post's default behavior so the game won't crash.

The vanilla `minecraft:signs` and `c:signs` block + item tags also list every post variant — these don't help with Via Romana itself but may be useful for other mods that detect sign blocks via the conventional tag.

## Targets

| | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.220+ |
| Java | 21 |
| Loader | NeoForge only (Fabric and Forge dropped) |

## Why this fork is not a general-purpose 1.21.1 port

This fork was built for **one specific modpack**. It is **not** a faithful port of the upstream Signpost mod — it deletes the entire teleport/waystone subsystem and all worldgen. If you want sign posts that actually teleport, use a properly maintained version of the original.

The upstream mod's branch history goes 1.21 → 1.21.4 → 1.21.5 → 1.21.6 → 1.21.10 → 1.21.11. This fork is rebased from the `0465f47` "Migration to 1.21.4" commit (the last point where the mod compiled cleanly against an early 1.21.x API), then back-ported to 1.21.1 with NeoForge 21.1.220.

## Building

Standard NeoForge gradle workflow:

```
./gradlew :neoforge:build
```

Jar appears at `neoforge/build/libs/`. Java 21 required (set `JAVA_HOME` to a Temurin or equivalent OpenJDK 21).

### Optional: Via Romana compileOnly deps

The Via Romana integration code in `neoforge/src/main/java/gollorum/signpost/compat/ViaRomanaLinkScreen.java` references classes from `via_romana` and `data_anchor` (Via Romana's networking library). These are declared as `compileOnly` dependencies in `neoforge/build.gradle`, sourced from local jars in `neoforge/libs/`:

- `neoforge/libs/via_romana.jar`
- `neoforge/libs/data_anchor.jar`

These jars are gitignored (third-party redistribution concerns). If you want to build the mod fresh from a clone, drop matching versions of those jars (download from Modrinth / their GitHub releases) into `neoforge/libs/` first. If the jars are absent the gradle dep is silently skipped — the build will then fail at compile because `ViaRomanaLinkScreen` won't resolve its imports. In that case, either supply the jars or remove that class and the call to it in `ViaRomanaCompat`.

## Credits

- Original mod: [**Gollorum**](https://modrinth.com/mod/signpost) ([source](https://github.com/Gollorum/Signpost))
- This fork: edwardg
- The downport, refactor, and Via Romana integration were done with [Claude Code](https://www.anthropic.com/claude-code) (Anthropic) under direction. Co-author lines on most commits reflect this.

## License

GNU General Public License (inherited from upstream).
