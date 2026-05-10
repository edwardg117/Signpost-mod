# Signpost (decorative fork)

A NeoForge-only fork of [Gollorum's Signpost mod](https://modrinth.com/mod/signpost) for **Minecraft 1.21.1**.

## What this fork is

This is a **stripped-down, decoration-only** version of the Signpost mod, intended for use in a specific modpack alongside [Via Romana](https://github.com/RasaNovum/Via_Romana) for path-network mechanics. Sign posts retain their visual customization (rotation, materials, brush colors, free-text labels, multiple signs per post) but every gameplay system around them has been removed.

## What is removed vs. upstream

- **Wayshrine / waystone blocks and items** — all variants (default, generator, simple/detailed/aer/dwarf/ygnar)
- **Teleport functionality** — sign posts no longer transport players anywhere
- **Wayshrine library and discovery system** — no per-server destination registry, no "discovered" tracking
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

## Via Romana integration

Sign post blocks are tagged `minecraft:signs` and `c:signs`. Via Romana detects sign blocks via these tags and injects its own UI / path-network behavior. No dedicated integration code exists in this mod — it relies entirely on Via Romana's tag-based detection.

## Targets

| | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.220+ |
| Java | 21 |
| Loader | NeoForge only (Fabric and Forge dropped) |

## Why this fork is not a general-purpose 1.21.1 port

This fork was built for **one specific modpack**. It is **not** a faithful port of the upstream Signpost mod — it deletes the entire teleport/wayshrine subsystem and all worldgen. If you want sign posts that actually teleport, use a properly maintained version of the original.

The upstream mod's branch history goes 1.21 → 1.21.4 → 1.21.5 → 1.21.6 → 1.21.10 → 1.21.11. This fork is rebased from the `0465f47` "Migration to 1.21.4" commit (the last point where the mod compiled cleanly against an early 1.21.x API), then back-ported to 1.21.1 with NeoForge 21.1.220.

## Building

Standard NeoForge gradle workflow:

```
./gradlew :neoforge:build
```

Jar appears at `neoforge/build/libs/`. Java 21 required (set `JAVA_HOME` to a Temurin or equivalent OpenJDK 21).

## Credits

- Original mod: [**Gollorum**](https://modrinth.com/mod/signpost) ([source](https://github.com/Gollorum/Signpost))
- This fork: edwardg

## License

GNU General Public License (inherited from upstream).
