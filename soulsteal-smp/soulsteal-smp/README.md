# SoulSteal (Paper plugin)

Implementation of the [SoulSteal SMP design](docs/game-design-document.md) for Paper 1.21.x.

## Status: milestone 1 and 2 of the GDD build order

Built:

- Fragment ledger (1 soul = 5 Fragments) with SQLite persistence and an audit trail (`/soulsadmin ledger`, `/soulsadmin reverse`)
- Soul Gap rule: standard, bully (2 Fragments), Giant Slayer (+3 created, 4/day cap), Purge Reward for killing Void players
- Combat tag (30s), last-attacker credit for deaths after PvP, combat logging kills the player
- Respawn Ward, Newcomer Shield (3h playtime), Threshold Shield, Descent Shroud, pair kill limits, same-IP transfer block
- All tiers: HP modifiers, tab list, nametag prefix, below-name soul count, Soulless hides count
- Passives without Resonance: Last Stand, Second Breath, Crown's Reaping, Abyssal Hunger, Corrupted healing penalty, Damned no natural regen and lifesteal
- Crown Upkeep, Void Drift, Soul Seed, Overlord beacon pulses (chat)
- Crossroads choice (`/crossroads`), entering the Void at -1 (Blight is stored, Descent gives 8)
- Commands: `/souls [player|top]`, `/crossroads`, `/soulsadmin`

Not built yet (GDD milestones 3-7): Resonance, Soul Sigil and Arts, Blight spending and Void Altar, Siphon/Devour prompt (Siphon is automatic), Blight Toll, Soul Vessels, Erasure and the Veil Realm, revival, bounties, events, Rift Raids, endgame.

## Build

```
gradle build
```

The jar is written to `build/libs/`. Drop it in a Paper 1.21.4+ server's `plugins/` folder. Needs Java 21.

Unit tests (`gradle test`) cover the GDD section 11 worked examples.

## Config

All tuning knobs are in `src/main/resources/config.yml` (copied to `plugins/SoulSteal/config.yml` on first run). Reload with `/soulsadmin reload`.
