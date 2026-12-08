# SoulSteal SMP: Game Design Document

**Version 1.0.** Design phase only; no code until this document is approved.

## Contents

1. [Vision and Design Pillars](#1-vision-and-design-pillars)
2. [Core Rules](#2-core-rules)
3. [Resonance and Soul Arts](#3-resonance-and-soul-arts)
4. [The Ascendant Path (Positive Souls)](#4-the-ascendant-path-positive-souls)
5. [Gaining Souls](#5-gaining-souls)
6. [The Void Path (Negative Souls)](#6-the-void-path-negative-souls)
7. [Recovery, Redemption and Revival](#7-recovery-redemption-and-revival)
8. [Anti-Exploit Rules and Balance](#8-anti-exploit-rules-and-balance)
9. [Server Events](#9-server-events)
10. [Endgame](#10-endgame)
11. [Worked Examples](#11-worked-examples)
12. [Implementation Prep](#12-implementation-prep-for-the-coding-phase)
13. [Decisions to Confirm Before Coding](#13-decisions-to-confirm-before-coding)

---

## 1. Vision and Design Pillars

SoulSteal SMP is a competitive survival server where your soul count is your rank, your power curve, your target on the map and your story. Lifesteal asks how many hearts you have. SoulSteal asks what kind of player you are becoming, because the soul count changes how you play, not just how much health you carry.

### Pillars

1. **Two paths, one ladder.** The Ascendant path (positive souls) and the Void path (negative souls) are equally strong and play differently. Neither is the punishment for the other.
2. **Power is visible and costs something.** Every tier has a signature ability and a matching drawback or public cost.
3. **Snowballing is taxed, comebacks are built in.** Being on top makes you hunted. Being on the bottom makes you dangerous.
4. **PvP decides, PvE assists.** Souls mostly move through player conflict, with capped PvE income to keep the server alive.
5. **Everything is a number.** Every rule below can be put straight into a config file, so the server is scriptable, tunable and testable.

### How this differs from Lifesteal

| Lifesteal | SoulSteal |
|---|---|
| Hearts equal max health directly | Souls decide a tier; health is only one small part of the tier |
| Dying is only a loss | Dying can be a path (Void), a comeback (Giant Slayer) or a choice (Blight Toll) |
| Ban at 0 hearts | No permanent elimination: Erasure sends you to the Veil Realm with a way back |
| Strongest player snowballs unchecked | Soul Gap scaling, Hunted status and Crown Upkeep push back on snowballing |
| One playstyle | Two opposed progression paths with their own ability trees and endgames |

---

## 2. Core Rules

### 2.1 Souls and Fragments

- Every player starts with **10 souls**, which is the bottom of the Stable tier.
- Internally, souls are stored as **Fragments**: 1 soul = 5 Fragments. This allows partial transfers, which the balance systems rely on.
- A player's tier is decided by their whole souls, which is Fragments divided by 5 and truncated toward zero. For example, +3.8 souls counts as 3 and -0.4 souls counts as 0.
- There is no maximum and the practical floor is -11, which triggers Soul Erasure.
- The soul count shows on the tab list, above the nametag (as a tier icon plus number) and in the scoreboard.

### 2.2 What causes soul movement

| Event | Victim | Killer |
|---|---|---|
| Valid player kill (standard) | -1 soul | +1 soul (positive/Soulless killer) or Siphon/Devour choice (Corrupted killer) |
| Player kill with a large Soul Gap (see 2.3) | Scaled loss | Scaled gain plus possible bonus |
| Death to mobs, environment or fall damage with no PvP tag | No soul loss. Lose 25% of current Resonance and receive 3 minutes of Respawn Ward | n/a |
| Death within 30 seconds of PvP damage (any cause, including lava, void or fall) | Treated as a player kill by the last damager | As above |
| Combat logging (disconnect while tagged) | Treated as death; a body stays 30 seconds, then the player is killed | Last damager credited |
| Kill during Respawn Ward | The victim loses no soul; the killer gets loot only | None |

### 2.3 The Soul Gap rule (anti-bullying and anti-snowball)

Soul Gap **G = killer souls minus victim souls**, measured at the moment of the kill.

| Gap | Transfer |
|---|---|
| G >= +10 (bullying a much weaker player) | Only 2 Fragments move (0.4 soul). The victim also gets a 10-minute Respawn Ward. |
| -9 <= G <= +9 | Standard: 5 Fragments (1 soul) |
| G <= -10 (**Giant Slayer**: a much weaker player kills a stronger one) | The victim loses 5 Fragments, and the killer gains 5 plus 3 bonus Fragments created by the server (1.6 souls total), and a public announcement fires |

The 3 created Fragments are the only inflation source in PvP, and they are capped at 4 Giant Slayer bonuses per player per day.

### 2.4 Combat tag, respawn and protections

- **Combat Tag:** 30 seconds after dealing or taking player damage.
- **Respawn Ward:** 3 minutes after any death. You cannot lose a soul, and the ward breaks early if you attack a player.
- **Newcomer Shield:** a new player cannot be soul-stolen during their first 3 hours of playtime. They can fight, and they drop items normally.
- **Minimum playtime to count as a victim:** 3 hours played, which makes freshly made alts worthless as soul sources.

### 2.5 Soul Vessels (withdrawing souls)

- A player with 6 or more souls can withdraw 1 soul at a Soul Altar. It takes a 10-second channel, only outside combat, and is limited to 1 per 24 hours.
- This produces a **Soul Vessel** item imprinted with the original owner's name and withdrawal time.
- Using a Vessel (60-second channel, outside combat) gives the user +1 soul. Vessels cannot be used within 12 hours of being created, which prevents instant laundering.
- Vessels drop on death and can be traded, stolen, hoarded or used for revival (see section 7). They are the server's soul currency.

---

## 3. Resonance and Soul Arts

Tiers also give access to **Soul Arts**, which are cast using **Resonance**. This is the main way tiers change PvP.

Resonance is a combat resource (default maximum 100, shown as a bar under the hotbar):

- +5 per melee hit landed, +3 per ranged hit, +20 per kill.
- It decays 2 per second after 5 seconds out of combat.
- A tier can raise the cap and the gain rate.
- You respawn at 0 (Hollow respawns at 50).

**Soul Sigil:** every player carries a non-droppable soulbound item. Right-click casts the selected Art and Sneak+Right-click cycles the loadout. The loadout can be changed only outside combat.

Loadout slots are decided by tier. Arts are tier-gated, so falling to a lower tier loses access to higher-tier Arts until you climb back.

---

## 4. The Ascendant Path (Positive Souls)

### 4.1 Tier overview

| Souls | Tier | Max HP (base 20) | Resonance cap / gain | Art slots |
|---|---|---|---|---|
| 20+ | Soul Overlord | 24 to 30 | 130 / +25% | 3 |
| 15-19 | Awakened | 22 | 115 / +10% | 2 |
| 10-14 | Stable | 20 | 100 / normal | 1 |
| 5-9 | Fading | 18 | 100 / +10% | 1 |
| 1-4 | Hollow | 16 | 100 / normal | 1 |
| 0 | Soulless | 18 | 100 / normal | 1 |

HP is only a small part of tier power. A Stable player and an Overlord both fight in the same combat system. The Overlord's edge comes from Arts, auras and kill rewards, and from carrying the costs below.

### 4.2 Tier details

#### Soul Overlord (20+)

- **Max HP:** 24 at 20 souls, +1 HP for every 5 souls above 20, capped at 30 HP (reached at 50 souls). Souls above 50 add rank and reward scaling but no more health, so there is no maximum soul count but there is a health ceiling.
- **Crown's Reaping (passive):** each player kill heals 4 HP and grants +20 Resonance.
- **Presence (passive):** allies within 16 blocks gain 2 absorption hearts that regenerate every 30 seconds.
- **Drawback, Hunted:** every 10 minutes a Soul Beacon pulses your location to within about 200 blocks on the server map and in chat as a direction hint. An automatic bounty is placed on you, equal to 1 Fragment per 5 souls above 20, paid by the server.
- **Drawback, Crown Upkeep:** you lose 1 Fragment per day unless you kill a player or finish a Soul Trial in the last 48 hours. This stops idle hoarding.
- **Overlord ranks (cosmetic title plus reward scaling):** Overlord I (20-24), II (25-34), III (35-49), IV (50+).

#### Awakened (15-19)

- **Second Breath (passive):** once every 10 minutes, dropping below 30% health grants Regeneration II for 5 seconds and removes one negative potion effect.
- **Aura Mark:** a faint particle aura makes you identifiable at range. Your exact soul count shows to anyone using Soul Sight.
- This tier is the first real power step, and falling out of it (to 14 or below) costs you the second Art slot.

#### Stable (10-14)

- **Steady Soul (passive):** Resonance decays 25% slower, and you can use Soul Sight at 20 blocks.
- **Anchored:** soul loss from a kill gives you an extra 2-minute Respawn Ward. This tier is the baseline players want to hold onto, and you start here.
- No drawback.

#### Fading (5-9)

- **Fading Resolve (passive):** +10% Resonance gain and +1 Resonance per hit.
- **Thin Blood:** -2 HP and -10% food-based natural regeneration.
- **Short Sight:** you cannot read enemy soul counts beyond 8 blocks.
- Fading is designed as a danger zone, but not a miserable one.

#### Hollow (1-4)

- **Last Stand (passive):** once every 10 minutes, a lethal hit leaves you at 2 HP with Resistance III for 4 seconds instead.
- **Scavenger:** +25% mob loot and a Resonance start of 50 on respawn.
- **Frail:** -4 HP.
- The Soul Gap rule already protects Hollow players from large-gap bullying, and Giant Slayer makes them dangerous targets for Overlords.

#### Soulless (0): the Crossroads

- **Blank Slate:** you do not show on Soul Sight and have no nametag soul count, and bounty and tracker tools cannot track you.
- **Threshold Shield:** for 24 hours after arriving at exactly 0, you cannot be pushed below 0 by a kill. This is the window to make a choice.
- **Crossroads Choice** (a menu at the Altar, available during or after the window):
  1. **Redemption:** receive a Soul Seed (+1 Fragment now, +1 Fragment each day for 4 days, starting a Soul Trial streak) and 6 hours of PvP Ward.
  2. **Descent:** take the Void Brand, enter -1 immediately, and receive 8 Blight and the Descent Shroud (see 6.2).
  3. **Linger:** stay at 0 with Blank Slate. After 24 hours, a death moves you to -1.
- **Drawback:** -2 HP, and you cannot use Soul Vessels while Soulless.

### 4.3 Ascendant Arts

| Art | Min tier | Cost | Cooldown | Effect |
|---|---|---|---|---|
| Soul Pulse | Stable | 30 | 45s | Players within 24 blocks glow for 4s through walls; targets hear a faint chime |
| Aegis Mantra | Stable | 35 | 40s | +6 absorption (3 hearts) for 6s |
| Ember Surge | Fading | 30 | 60s | +20% melee damage and Speed I for 6s |
| Spirit Step | Awakened | 40 | 20s | 6-block dash with 0.25s invulnerability |
| Rally Cry | Awakened | 50 | 75s | Allies within 16 blocks get Speed I and 2 absorption hearts for 8s |
| Dominion Aura | Overlord | 80 | 3 min | 12s, 8-block aura: enemies -15% speed and -30% healing; allies +Regeneration I |
| Edict | Overlord | 60 | 90s | Mark one player for 20s: allies deal +10% damage to them |
| Crown Strike | Overlord | 70 | 2 min | The next hit within 5s deals +30% damage and strips one beneficial potion effect |

**Design check:** Ascendant Arts are about positioning, teamwork and information. Arts that scale with allies reward team play, while a lone Overlord is a high-value target for the hunting mechanics.

---

## 5. Gaining Souls

Souls mostly move through PvP. These are the other sources, all capped to prevent a PvE farming meta.

| Source | Reward | Cap |
|---|---|---|
| Valid PvP kill | Standard or gap-scaled transfer | Pair cooldown (section 8.1) |
| Soul Trials (weekly challenge board, 5 trials) | 1-3 Fragments each, from objectives such as boss kills, long-distance travel, crafting milestones and survival tasks | 3 souls (15 Fragments) per week across all trials |
| Soul Fragments (boss drops) | Warden, Elder Guardian, Wither and Rift bosses drop Fragments (see section 9) | Per-boss caps in the config |
| Vigil | 1 Fragment for every 3 hours of active play, in an afk-checked session | 1 Fragment per day |
| Giant Slayer bonus | +3 Fragments created by the server per qualifying kill | 4 per day |
| Purge Reward (killing a Corrupted player) | +3 Fragments created by the server, plus Karma (see section 7) | 3 per day |
| Server events | Event-specific (section 9) | Per event |

Souls can also be purchased only through Soul Vessels, which means no other route to buy power exists.

---

## 6. The Void Path (Negative Souls)

### 6.1 Philosophy

The Void path is a genuine alternate progression, not a punishment. Ascendants are strong when they have allies and information. Void players are strong when they hunt, disrupt and trade health for damage. The deeper you go, the more dangerous you are and the closer you are to Erasure, with built-in ways back at every step.

### 6.2 Entering the Void

You enter the Void at -1 in one of three ways:

1. You are killed while at 0 souls, after your Threshold Shield has ended.
2. You choose Descent at the Crossroads menu.
3. You die at 0 while lingering.

On arrival at -1 you get the **Void Brand** (red nametag, tab-list prefix, access to the Void Altar and the Blight economy) and the **Descent Shroud**: for 24 hours, you cannot lose a soul from deaths and you gain double Blight. This is the orientation period so that a new Void player is never destroyed in their first hour.

### 6.3 Blight (the Void currency)

| Source | Blight |
|---|---|
| Devour kill | +4 |
| Siphon kill | +1 |
| Killing a Hunted Overlord | +10, plus the bounty |
| Void Trials (weekly, 5 available) | +2 to +6 each |
| Giant Slayer kill | +3 |
| Void events | per event (section 9) |

**Uses:** unlock Void Arts permanently at the Void Altar, pay the Blight Toll (below), fund the Black Market and Dark Binding (section 7), and power the Void ending. Blight is capped at 250 in storage.

**Blight Toll:** when a Corrupted or Damned player dies to a player, they automatically pay 5 + tier level Blight to ignore the soul loss (a toggle in the Altar menu). A Void player with Blight can therefore choose to stay at their depth instead of falling.

### 6.4 Void tiers

| Souls | Tier | Max HP | Healing | Blight Shield cap | Art slots |
|---|---|---|---|---|---|
| -1 | Corrupted I | 18 | -10% | 2 | 1 |
| -2 | Corrupted II | 18 | -15% | 4 | 2 |
| -3 | Corrupted III | 18 | -20% | 6 | 2 |
| -4 | Corrupted IV | 18 | -25% | 8 | 3 |
| -5 | Corrupted V | 18 | -30% | 10 | 3 |
| -6 | Damned VI | 16 | No natural regen | 12 | 3 |
| -7 | Damned VII | 16 | No natural regen | 14 | 4 |
| -8 | Damned VIII | 16 | No natural regen | 16 | 4 |
| -9 | Damned IX | 16 | No natural regen | 18 | 4 |
| -10 | Damned X | 16 | No natural regen | 20 | 4 |
| -11 | Soul Erasure | n/a | n/a | n/a | n/a |

**Blight Shield:** each hit you land adds 1 absorption (half a heart), up to the cap, decaying 1 per second after 5 seconds out of combat. It is the Void answer to low health: you build your own armour by being aggressive.

#### Corrupted passives (-1 to -5)

- **Void Drinker:** +25% Resonance gain, plus +2 Resonance each time you take a hit.
- **Healing Rot:** reduced healing from food and potions, as in the table.
- **Hunter's Sense:** you can see the Soul Beacon pulses of Hunted Overlords anywhere on the map.

#### Damned passives (-6 to -10)

- **Blight Veins:** natural and food regeneration is off, replaced by lifesteal on hit: 12% at -6, rising 2% per level to 20% at -10.
- **Abyssal Hunger:** each kill heals 6 HP.
- **Costlier Death:** the Blight Toll is higher (11 to 15) and a death gives you the Revenant buff (below).

#### Void drawbacks (all Void tiers)

- **Taint Trail:** a faint particle trail shows your path for 20 seconds to anyone using Soul Sight.
- **Shunned:** you cannot enter the spawn Sanctum or use the Hub Market, and villager trades cost 25% more. The Black Market (a hidden NPC) offers an alternative.
- **Void Drift:** you lose 1 Fragment per day, drifting deeper, unless you Siphoned or Devoured a kill or finished a Void Trial in the last 72 hours. Drift never pushes you below -10.

### 6.5 Special Void PvP mechanics

**Siphon or Devour:** when a Corrupted or Damned player kills a player, a 10-second prompt appears (default Siphon).

| Choice | Victim | Killer | Intent |
|---|---|---|---|
| Siphon | -1 soul | +1 soul (climb toward 0) | Recovery |
| Devour | -1 soul | +0 souls, +4 Blight, heal 6 HP | Stay deep and powerful |

Siphon is the guaranteed way back up. Devour is the way to build Void power. Chasing both at once is the central strategic decision of the path.

**Revenant:** after any Corrupted or Damned death to a player, you gain 20 minutes of +25% Resonance gain, +10% speed and +1 Blight per hit landed. Dying is not a death spiral, because you come back angrier.

**Marked Prey:** an Overlord's Beacon pulse is visible to the Void, and killing a Hunted Overlord pays 10 Blight plus the bounty. This is the Void's main high-value target.

### 6.6 Void Arts

All are unlocked with Blight at the Void Altar and need the stated minimum depth.

| Art | Unlock | Blight cost | Cost / CD | Effect | Risk |
|---|---|---|---|---|---|
| Withering Touch | -1 | 10 | 25 / 30s | Next hit applies Wither II for 3s and blocks healing for 8s | Weak if you miss |
| Rift Step | -1 | 15 | 35 / 25s | Blink 10 blocks, leaving a 3s decoy | Lands you in melee range |
| Soul Siphon | -2 | 20 | 45 / 50s | 3s channel on a target within 6 blocks: drains 2 HP/s to you, steals 15 Resonance | Interrupted by any hit |
| Curse of Silence | -3 | 30 | 50 / 60s | Target cannot cast Soul Arts for 6s (counters Overlords) | Short range (8 blocks), visible particles |
| Blight Mine | -3 | 25 | 30 / 20s | Place a hidden trap (max 3): slow, glowing and -30 Resonance | Revealed by Soul Pulse |
| Pact of Pain | -4 | 35 | 0 / 45s | Sacrifice up to 6 HP for +40% damage for 8s | Can leave you one hit from death |
| Veil of Nothing | -4 | 40 | 55 / 90s | Invisible and off Soul Sight for 10s | Breaks when you attack or are damaged |
| Soul Rend | -5 | 50 | 60 / 75s | Next hit strips all positive potion effects and 30 Resonance | 5-second window |
| Hex Field | -6 | 60 | 70 / 2 min | 10s, 6-block field: healing inside is halved and enemy Arts cost +25% | Stationary, you must stay inside |
| Wraith Form | -7 | 70 | 60 / 2 min | 4s: take 70% less damage, move faster, cannot attack | Pure escape, no offence |
| Grave Shades | -8 | 80 | 80 / 3 min | Summon 2 Shades for 20s (14 HP each, no soul kills) | Shades die quickly to Overlord auras |
| Soul Tether | -9 | 90 | 80 / 2 min | 8s link: 30% of damage you take is mirrored to the target | You must keep line of sight |
| Abyssal Pact | -10 | 120 | 100 / 10 min | 20s: +60% damage, 25% lifesteal, immune to Silence. Afterwards, Backlash: 15s of -50% max HP | Backlash can be lethal if you are chased |

### 6.7 Keeping Void players relevant

Negative players are never meant to become permanently useless. The protections are:

- **Soul Gap rule applies:** a 30-soul Overlord killing a -7 Damned has a gap of 37, so only 2 Fragments move. Farming deep Void players is deliberately unprofitable.
- **Descent Shroud** (24 hours of soul-loss immunity on entry), **Blight Toll** (spend Blight to stay where you are) and **Revenant** (a buff after each death).
- **Void Drift floor at -10.** You cannot starve into Erasure by inactivity.
- **Oblivion Ward at -10:** one death that would cause Erasure is absorbed, recharging only after 6 hours and a Siphon, Devour or Purge-kill. Erasure then requires being killed twice in 6 hours without answering.
- **Always-available recovery:** Siphon, Penance Trials, Absolution and the Rite of Redemption (section 7).
- **Weekly Void Trials and the Black Market** give a PvE Blight income, so a Void player who is hunted can still progress.

### 6.8 Counterplay overview

| Threat | Best answers |
|---|---|
| Overlord Dominion Aura | Curse of Silence, Wraith Form, burst from range |
| Overlord Edict / team focus | Veil of Nothing, Blight Mines to split the group |
| Corrupted Veil | Soul Pulse (Stable+), Aura Mark detection |
| Soul Rend | Do not stack buffs before a fight, use Aegis at the last second |
| Abyssal Pact | Kite through Backlash, Crown Strike strips buffs, Dominion Aura heal reduction |

---

## 7. Recovery, Redemption and Revival

### 7.1 Ways back up from the Void

| Method | How it works | Limits |
|---|---|---|
| Siphon | Kill a player and choose Siphon: +1 soul | Pair cooldown (section 8.1) |
| Penance Trials | 3 Void-specific weekly trials, +2 Fragments each | 6 Fragments per week |
| Absolution | A positive player gives a Void player a Soul Vessel | 1 received per 7 days, both need 10h playtime; the giver gains 3 Karma |
| Rite of Redemption | At the Sanctum Altar, at -1 to -5 only: burn 1 Vessel and 25 Blight and complete a Penance Trial | Returns you to 0 as Twice-Born (see below) |

**Twice-Born status:** you keep one Void Art in a weakened form (60% potency) and gain a Twice-Born title. Twice-Born players are the only ones who can attempt the Equilibrium ending (section 10).

### 7.2 Karma (the redemption economy)

Positive players earn Karma by giving Absolution (+3), reviving players (+5) and helping with Rift raids that need both paths. Karma buys cosmetics, a Mercy Charm (cancels one soul loss; 1 per week) and the Equilibrium ending prerequisites. This gives positive players a reason to help the Void instead of only hunting it.

### 7.3 Soul Erasure (-11)

When a Damned player is killed with no Oblivion Ward available:

1. A 10-block Erasure Shockwave damages mobs and non-allied players and announces to the whole server.
2. The player's items drop normally, and a **Soul Remnant** (a soul lantern) drops at the death location. It lasts 7 days.
3. The player is moved to the Veil Realm and cannot affect the main world.
4. The killer receives +2 souls (positive) or +10 Blight (Void) as the Executioner's Prize.

### 7.4 The Veil Realm and Rebirth

The Veil Realm is a separate instance world with no PvP and no communication to the main world.

- **Rebirth Trials:** collect 12 Wisps, survive the three-wave Echo Gauntlet, and spend 2 hours online. After that you can choose to be reborn.
- **Automatic rebirth** happens after 24 hours.
- **Rebirth state:** 0 souls (Soulless), the Scarred status for 7 days (-10% Resonance), respawn at a random location 1000+ blocks from your base.

### 7.5 Revival by others

| Method | Who | Cost | Result |
|---|---|---|---|
| Ritual of Return | Any positive player | The Soul Remnant plus 4 Soul Vessels at the Resurrection Altar | Revived at 5 souls (Fading) with a 6-hour Respawn Ward; reviver gains 5 Karma |
| Dark Binding | Corrupted or Damned player | The Remnant plus 30 Blight at the Void Altar | Revived at -5 and Bound: for 7 days, cannot soul-steal their binder, who receives 10% of their Blight income |

This means an Erased player is neither banned nor stuck: friends can rescue them quickly, enemies can claim them, or they can climb back alone.

---

## 8. Anti-Exploit Rules and Balance

### 8.0 Clarification: killing a Void player

When a positive or Soulless player kills a Corrupted or Damned player, the victim loses souls under the normal Soul Gap rule (or pays the Blight Toll instead), but the killer does not receive the transferred souls. Instead the killer receives the Purge Reward of 3 Fragments created by the server (maximum 3 per day). This stops Void players from becoming a soul farm for Ascendants, and it keeps the Void economy from leaking souls into the positive pool.

### 8.1 Anti-exploit rules

| Exploit | Rule |
|---|---|
| Kill trading between friends or alts | A killer-victim pair can transfer souls at most once per 6 hours and twice per 24 hours (counted across both directions). Extra kills drop loot only. |
| Alt accounts | Accounts that share an IP or device fingerprint cannot transfer souls to each other, cannot use each other's Vessels and cannot give Absolution. Transfers between them are blocked and flagged for staff. |
| Throwaway victims | A victim needs 3 hours of playtime to count (Newcomer Shield). |
| Combat logging | Logging out while tagged kills the player after 30 seconds and credits the last damager. |
| Suicide to escape | Any death within 30 seconds of PvP damage is credited to the attacker. |
| Spawn camping | Respawn Ward (3 minutes, no soul loss) and random-radius respawn if no bed is set. |
| Allied farming | Alliance members (maximum 4) cannot damage each other with soul-changing effects and cannot soul-steal each other. |
| Bounty abuse | Bounties pay only on valid kills; you cannot place a bounty on yourself or claim one from an alt. |
| PvE farming | Weekly trial cap of 3 souls, Vigil cap of 1 Fragment per day, per-boss reward caps. |
| Vessel laundering | 12-hour use delay, 1 withdrawal per 24 hours, a maximum of 8 Vessels carried, imprinted provenance logging, and a block on linked-account transfers. |
| Descent Shroud farming | Available once per 7 days. |
| Hoarding | Crown Upkeep and Void Drift make both extremes require activity. |

All soul changes are written to a **transaction ledger** (who, how much, why, when, with before and after values) so staff can audit and reverse any exploit.

### 8.2 Tuning knobs (defaults)

| Setting | Default | Notes |
|---|---|---|
| Fragments per soul | 5 | Fixed |
| Soul Gap threshold | 10 | Lower makes bullying less profitable |
| Bully transfer | 2 Fragments | |
| Giant Slayer bonus | +3 Fragments, 4 per day | Main created source |
| Pair cooldown | 6 hours | |
| Trial cap | 3 souls per week | |
| Crown Upkeep | 1 Fragment per day | |
| Void Drift | 1 Fragment per day, floor -10 | |
| Blight Toll | 5 + level | |
| Respawn Ward | 3 minutes | |
| Resonance cap | 100 base | Per-tier modifiers |
| Oblivion Ward recharge | 6 hours plus a kill | |

### 8.3 Balance reasoning

- **Snowballing:** the strongest player is Hunted (information disadvantage), pays Upkeep (activity requirement) and gains less per kill against weaker players (Soul Gap). Giant Slayer rewards the right upsets.
- **Void vs Ascendant:** Ascendants get team utility and sustain. Void players get disruption, burst and self-built defence. Counterplay exists in both directions (6.8).
- **First death:** starting at 10 means the first death puts you in Fading, a mild debuff, so early deaths sting without ruining the game.
- **Created souls:** only Giant Slayer and Purge Rewards create souls, both capped daily, and both can be disabled by config.

**Telemetry to watch in the first weeks:** soul distribution by tier, number of Overlords, share of players in the Void, kills per hour, Giant Slayer frequency, pair-cooldown hits, Blight inflation, and average time to climb out of the Void.

**Tuning triggers:**

- More than 20% of players Overlord means raise Upkeep.
- Less than 3% in the Void means increase Blight rewards and Void Trial income.
- Kill trading flagged more than 5 times per day means shorten the pair window.

---

## 9. Server Events

| Event | Frequency | Effect |
|---|---|---|
| Blood Moon | Weekly, 90 minutes | Mobs are stronger. Player kills give +2 Fragments created by the server (cap 6 per day). Resonance gain +25%. |
| Soulstorm | Twice weekly, 45 minutes | A 300-block storm zone: inside it, tier HP modifiers are suspended and Art costs drop 25%. A fair-fight zone. |
| Eclipse | Monthly, 2 hours | Ascendant tier passives are halved, Void healing penalties are removed, Giant Slayer bonus doubled. The balance of power flips. |
| Purge Night | Monthly | Overlord beacons pulse every 3 minutes, Purge Rewards and Blight are doubled. A hunt night. |
| Soul Rift Raid | Weekly | A rift opens at a random location (announced 10 minutes earlier) with the Soul Warden boss. |
| The Reckoning | Final 72 hours | See section 10. |

**Soul Rift Raid detail:** the rift contains Light Pillars and Void Pillars. Ascendants can purify a Light Pillar to give the team a damage and regen aura. Void players can corrupt a Void Pillar to give the team Curses. Either path contributes, so mixed groups can attend. Rewards are Fragments, Rift Shards (crafting for endgame Relics), Karma and cosmetics, with a per-player cap so that raids are not a soul faucet.

---

## 10. Endgame

A season lasts 8 to 10 weeks and moves through four phases.

| Phase | Weeks | What happens |
|---|---|---|
| Awakening | 1-2 | Newcomer Shields and Trials are active; Rift Raids start in week 2 |
| Strife | 3-6 | All events are live, tiers settle, alliances form |
| Ascension | 7-8 | Endgame rituals unlock |
| Reckoning | Final 72 hours, triggered by a completed ritual or by week 10 | Maximum PvP, doubled transfers, final scoring |

### 10.1 Relics

Rift Raids drop Rift Shards, crafted into Light Relics (Ascendant) or Void Relics (Void). Three Relics are required for a path ritual, so players must keep joining Rift Raids to qualify.

### 10.2 The three endings

| Ending | Requirements | Ritual | Reward |
|---|---|---|---|
| Ascension (Sovereign) | 40+ souls, 3 Light Relics | 15 minutes at the Soul Nexus. A server-wide beacon fires; the ritualist must stay within 8 blocks. Killing them interrupts it and the progress resets to the last 25% checkpoint. | Sovereign title, Crown cosmetics, base Legacy score x1.0 |
| Abyssal Ascension (Void Avatar) | -8 or lower, 150 Blight spent, 3 Void Relics | 15 minutes at the hidden Abyss Gate, whose location is revealed to all Void players during the ritual | Void Avatar title, Abyss cosmetics, base Legacy score x1.0 |
| Equilibrium | Twice-Born status, 50 Karma, 50 Blight burned, 1 Light Relic and 1 Void Relic | 20 minutes at the Soul Nexus; both Ascendants and Void players can interrupt it | The hardest ending. Legacy score x1.5 |

The first ritual completed triggers the Reckoning. Further rituals are possible during it, so a second ending can still be completed, which keeps the race alive after the first.

### 10.3 Legacy score

Final standings use a Legacy score to reward more than raw kills: peak soul count (and peak depth), Giant Slayer kills, Rift contribution, Karma, Blight spent, and ritual completions. Titles and cosmetics carry over between seasons while souls and items reset.

---

## 11. Worked Examples

1. **Standard kill.** Alex (12 souls, Stable) kills Bri (11, Stable). Gap = +1, so 5 Fragments move. Alex is at 13 (Stable) and Bri is at 10 (Stable). Both stay in tier, and Bri gets 3 minutes of Respawn Ward.
2. **Bullying.** Cole (28, Overlord II) kills Dee (6, Fading). Gap = +22, so only 2 Fragments move. Cole is at 28.4 and Dee at 5.6. Both stay in tier, and Dee gets a 10-minute ward.
3. **Giant Slayer.** Eli (3, Hollow) kills Fay (22, Overlord I). Gap = -19. Fay loses 5 Fragments (to 21) and Eli gains 5 plus a 3-Fragment bonus, so 8 Fragments = 1.6 souls, ending at 4.6. The server announces the upset.
4. **Entering the Void.** Gus (0, Soulless, Linger chosen) is killed by a player. Gus drops to -1 (Corrupted I), receives the Descent Shroud and the Void Brand, and spends his 8 starting Blight on Rift Step. In the next 24 hours he cannot lose a soul.
5. **Siphon vs Devour.** Gus (-1) kills Hal (10). He can Siphon (Hal 9, Gus 0 and back to Soulless, no Blight) or Devour (Hal 9, Gus stays -1, +4 Blight, +6 HP). He chooses Devour to afford Soul Siphon.
6. **Blight Toll.** Ivy (-3, Corrupted III) is killed by Jax (15, Awakened). Ivy pays 8 Blight, so she stays at -3. Jax gets the 3-Fragment Purge Reward but no transferred soul. Ivy enters Revenant for 20 minutes.
7. **Erasure and revival.** Kai (-10, Damned X) is killed by Lena (+16) while his Oblivion Ward is ready. The ward absorbs it. Six hours and a Siphon later the ward recharges; before then, a second death erases him. At Erasure, Lena gets +2 souls. Kai's friend Max brings the Remnant and 4 Vessels to the Resurrection Altar, and Kai returns at 5 souls (Fading). Alternatively he could have completed Rebirth and returned at 0.
8. **Crown Upkeep.** Nia (31, Overlord II) neither kills a player nor finishes a Trial for 48 hours, so she starts losing 1 Fragment per day. At 22 days idle she would fall out of Overlord. Staying in the top tier requires an active crown.

---

## 12. Implementation Prep (for the coding phase)

This section is design-level preparation only; coding starts once you approve the design.

**Recommended platform:** a Paper (1.21.x) Java plugin, with config in YAML and persistence in SQLite or MySQL. Scripting layers such as Skript are possible but would struggle with the ledger, the cooldown tracking and the Veil Realm world instances.

### Modules

| Module | Responsibility |
|---|---|
| SoulService | Fragment ledger, atomic transfers, audit log |
| TierService | Tier resolution, HP modifiers, passive effects, announcements |
| TransferValidator | Gap rule, pair cooldowns, alt checks, Respawn Ward, Newcomer Shield |
| CombatTagService | 30-second tags, credit rules, combat log handling |
| ResonanceService and ArtService | Resonance bar, Sigil item, cooldowns, Art effects |
| BlightService and VoidAltar | Blight ledger, Art unlock GUI, Toll toggle, Siphon/Devour prompt |
| VesselService | Signed, imprinted Vessel items, provenance |
| RecoveryService | Absolution, Rite of Redemption, Karma, Twice-Born |
| ErasureService | Erasure, Remnants, Veil Realm instance, Rebirth, revival rituals |
| EventScheduler | Blood Moon, Soulstorm, Eclipse, Purge Night, Rift Raid, Reckoning |
| BountyService and Beacon | Hunted status, bounty payouts, Beacon pulses |
| EndgameService | Relics, rituals, interruption checkpoints, Legacy score |
| Admin and Telemetry | Ledger viewer, reversal tools, tuning reload, dashboards |

**Core data model:** a player record (Fragments, Blight, Karma, status flags and timers), a transaction ledger (every change with reason), a pair history (killer, victim, time), Vessel records, unlocked Arts and loadout, and event state.

**Edge cases to handle:** simultaneous kills, projectile and TNT credit, pet kills, crash during a transfer (atomic ledger), disconnects during channels, creative and spectator exclusion, worldborder deaths, and kills during Respawn Ward, Threshold Shield or Descent Shroud.

### Build order

1. Soul ledger, transfer rules, combat tag and scoreboard.
2. Tiers, HP modifiers and passives.
3. Resonance, the Sigil and Ascendant Arts.
4. Void path: Blight, Siphon/Devour, Toll, Void Arts.
5. Recovery, Erasure, Veil Realm and revival.
6. Events and Rift Raids.
7. Endgame, Relics and rituals.
8. Polish: effects, sounds, HUD, admin tools, balance pass with bot testing.

**Test plan:** scripted unit tests for every transfer case (see section 11), a simulated 20-bot server to look at soul distribution after 48 hours, and a closed beta with telemetry before the public season.

---

## 13. Decisions to Confirm Before Coding

1. **Platform:** is a Paper Java plugin acceptable, or must this run on Skript or another stack?
2. **Season length:** 8-10 weeks, or shorter for a faster competitive format?
3. **Veil Realm:** should it be a separate world instance, or a simple spectator-with-tasks mode?
4. **Alliance size:** maximum of 4 members, or larger?
5. **Void access to the Sanctum:** keep Shunned, or allow limited access?
6. **Tuning:** are the default numbers (Soul Gap 10, pair cooldown 6h, trial cap 3 per week) right for your expected player count?

Once you confirm or adjust these, the design is complete and coding can start.
