# BlissWisps — Step 1 Research Report

Author: JackXtop
Date: 2026-12-05
Status: complete for technical research; reference-footage portion incomplete (see §7)
Scope: read-only research for a wisp visual rework addon for Paper/Purpur 1.21.11, Java 21.

---

## 1. Target runtime

| Item | Value |
|---|---|
| Server | Paper / Purpur 1.21.11 |
| Java | 21 (`/usr/lib/jvm/java-21-openjdk-amd64`) |
| Build | Gradle wrapper 9.6, `compileJava` release 21 |
| Paper API | `io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT` (metadata build 91, published 2026-05-11) |
| Plugin API version | `api-version: '1.21'` |

The API artifact is available on `repo.papermc.io`. The local repo already contains the 1.21.11 Paper server jar for runtime smoke tests.

---

## 2. BlissGems versions examined

| Source | Version | Use |
|---|---|---|
| Modrinth release | 5.2.6 (2026-12-04) | Primary behavioural reference; decompiled read-only |
| Local jar | 5.2.4 | Fallback comparison |
| GitHub `ItzJustNett/blissgems` main | behind released jar | Source is older and does not contain current wisp code |
| BlissGems Expansion | 3.4.0 | Checked for addon precedent; unrelated to wisps |

No BlissGems source was copied. The decompiled jar was inspected only to understand the public contract and the current wisp behaviour.

---

## 3. Current wisp system in BlissGems 5.2.6

Class: `dev.xoperr.blissgems.lore.Wisps`

### 3.1 Activation and lifecycle

- Command: `/bliss wisp <prophet|manifestation|balance|off>`.
- On morph:
  - The player is hidden from every other online player (`viewer.hidePlayer(...)`).
  - A `TextDisplay` label is spawned 2.2 blocks above the player, centred billboard, see-through, non-persistent.
  - A beacon-activate sound plays.
  - The player is told that everything they say is spoken as the wisp.
- On join, already-morphed players are hidden from the joining player.
- On quit, the morph and its label are removed.
- On plugin shutdown, all morphs are removed.
- A speech listener cancels `AsyncChatEvent` for morphed players and relays the message through the action bar (and through `EnergyOrb.relay`).

Important consequence: a morphed player is **invisible** to others. Any external rework must supply both the wisp visuals and an equivalent label, or coexist with the hidden-player model.

### 3.2 Render loop

- `runTaskTimer(plugin, this::tick, 10L, 2L)` — starts after 10 ticks, runs every **2 ticks**.
- `t = Bukkit.getCurrentTick() * 0.08`.
- `age += 2`, `still += 2` per run.
- Anchor: `player.getLocation().add(0, 3.0, 0)`.
- All particles are spawned server-side with `World.spawnParticle`.
- The animation plane uses `face = radians(-yaw)` and maps local `(x, y)` to `(cos(face) * x, y, sin(face) * x)`. This is a vertical billboard fixed to the **wisp player's yaw**, not to each viewer.

### 3.3 Constants and timing

| Constant | Value | Meaning |
|---|---|---|
| `PROPHET_FORMING` | 140 ticks | Prophet entry length (out of scope) |
| `BALANCE_ENTRY` | 60 ticks | Balance entry length |
| `IDLE_TICKS` | 40 ticks | Stationary time before Balance soul overlay |
| `SIZE` | 2.2 | General scale |
| Render period | 2 ticks | Visible stepping source |

### 3.4 Balance (current)

- Entry (`age < 60`):
  - `age < 20`: a single `END_ROD` spark falls from `y + 12` with `f = 1 - age/20`, `y = f² * 12`.
  - `age >= 20`, every 4 ticks: 6 arms × 8 points are interpolated from a low, narrow start into a 6-petal rose using smoothstep.
- Idle (`age >= 60`):
  - `flower()` every 5 runs (every 10 ticks): 90 `END_ROD` points on `r = 1.76 * |sin(3θ)|`, plus 56 points on a 2.2-radius outer ring.
  - Rotates with `turn = t * 0.04` (one revolution every ~98 s).
  - If `still >= 40`, `soulSwirl()` adds 6 arms × 2 `SCULK_SOUL` particles every 2 ticks.
- Look: white sparks, 6-petal rose, slow rotation, teal soul particles while stationary.
- Because everything is emitted in bursts every 4–10 ticks, the current implementation visibly steps.

### 3.5 Manifestation (current)

- Always active after morph; no entry state.
- Every 2 runs (every 4 ticks):
  - 8 arms × 10 points, `d = 0.2 + i * 0.15`, spiral angle `spin + arm * π/4 + d * 1.4`.
  - `DUST` with dark colour `(12, 26, 34)`, size `1.7 - i * 0.07`.
  - 14 coloured motes at radius 2.42, palette `(150,60,220)`, `(170,150,220)`, `(90,130,210)`, `(200,50,40)`, `(200,40,130)`.
- Every 2 ticks: 3 random `SCULK_SOUL` particles between radius 0.6 and 2.2.
- Rotation: `spin = t * 0.2` ≈ one revolution every 39 s; motes counter-rotate ≈ every 16 s.
- Look: dark 8-arm pinwheel in a vertical plane, teal soul sparks, outer coloured mote ring.
- Again, emission is bursty and the whole plane snaps to the owner's yaw.

### 3.6 Speech (current)

- Chat is cancelled and converted to an action-bar message (`Player#sendActionBar`).
- Audience: same world and within `wisps.speech-radius` (default 32; `<= 0` means everyone).
- Typewriter: one character per tick, then holds 40 ticks; blinks every 20 ticks while holding.
- A per-player speech id prevents an older speech from overwriting a newer one.
- The message never goes to chat. This already matches the requested behaviour.
- `EnergyOrb.relay` also receives the chat text, so external plugins may observe it.

---

## 4. Public addon API audit

`BlissGemsAPI` is registered through Bukkit `ServicesManager`. Its full surface:

```java
GemRegistry getGemRegistry();
AbilityManager getAbilityManager();
EnergyManager getEnergyManager();
ConfigManager getConfigManager();
GemManager getGemManager();
TrustedPlayersManager getTrustedPlayersManager();
boolean playerHasGem(Player player, String gemId);
boolean isEmpActive();
```

`GemRegistry` supports registering gems, abilities and passives. `core/api/particle/ParticleAPI` is for display-entity based custom particles used by abilities; it is not a wisp renderer.

### What does not exist

- No wisp registry.
- No wisp animation hook.
- No morph/unmorph event.
- No public `Wisps` getter.
- No way to replace or suppress the `TextDisplay` label.
- No configuration option to disable BlissGems wisps.
- No event when a wisp speaks.

**Conclusion:** the wisp visuals cannot be overridden or extended through the public API. The addon must render its own wisps and avoid running BlissGems' `/bliss wisp` at the same time.

---

## 5. Configuration audit

The only wisp-related key in BlissGems 5.2.6 `config.yml` is:

```yaml
wisps:
  speech-radius: 32
```

There is **no** `wisps.enabled` or equivalent toggle. The plugin cannot disable the built-in wisp renderer without editing BlissGems, which is out of bounds.

---

## 6. Conflict and integration strategy

Recommended architecture:

1. **Independent wisp system.** BlissWisps owns `/bwisp <balance|manifestation|off>` and its own permissions. It renders its own particles and its own floating name label. It does not call `/bliss wisp`.
2. **Load dependency.** `plugin.yml` uses `depend: [BlissGems]` so load order is deterministic and the addon can read gem state later if needed. The wisp renderer itself needs no BlissGems internals.
3. **No takeover of BlissGems morphs.** Since there is no API and no config toggle:
   - Document clearly that operators must use `/bliss wisp off` before `/bwisp`.
   - Optionally detect a BlissGems morph (player hidden + `TextDisplay` named `Balance`/`Manifestation`/`The Prophet` within 3 blocks) and refuse to start a duplicate wisp, logging a clear warning.
   - Do not remove or mutate BlissGems entities.
4. **Speech ownership.** BlissWisps intercepts chat only for players in a BlissWisps form. BlissGems keeps owning speech for `/bliss wisp` forms. This avoids double action-bar messages.
5. **Cleanup.** Cancel every scheduler task and clear all form state on disable, quit and `/bwisp off`. No persistent world entities except the label, which is removed explicitly.

This satisfies the "separate plugin with its own wisps" fallback and avoids editing or redistributing BlissGems.

---

## 7. Reference-footage audit (incomplete)

The planning conversation referenced Dregn's clips and screenshots, but none were available in this session. Two public YouTube videos were downloaded as stand-ins:

| File | Source | Finding |
|---|---|---|
| `ref/clips/binding_vow.webm` | "Quakitus creates a new Binding Vow \| Bliss Smp" — ThisisBlank, 132 s | A Binding Vow / EMP mythic showcase. OCR finds "BINDING VOW", "Elder Guardian curses", "EMP blast". No wisp geometry or wisp speech was confirmed. **Not a usable Balance reference.** |
| `ref/clips/manifestation_source.webm` | "I Broke Minecraft's Greatest Curse" — sososhaun, 40:23, section 1:40–2:15 | OCR finds a wisp-style speech line near the end of the section: "you wish to reject the power I have given you". The wisp itself could not be reliably localised. The local vision model produced inconsistent/hallucinated descriptions ("KEEP CALM", magenta rose), so those observations are **not** treated as evidence. |

Consequences:

- The current animation values in §3 are facts from the jar, not guesses.
- The Step 1.5 spec is a **provisional** design derived from those values plus the written requirements.
- Exact petal count, palette, scale, entry length and motion character for the **original** Balance/Manifestation still need confirmation from Dregn's clips or from JackXtop.

### Minimum reference set needed before locking the spec

1. Balance entry (full transition, ~3–5 s).
2. Balance idle, stationary, at least 5 s.
3. Balance moving, at least 5 s, with the player walking in a straight line.
4. Manifestation idle, at least 5 s, ideally from two camera angles.
5. One clip showing the action-bar speech so colour/typography can be matched.

Ideal format: direct screen capture, 60 fps, no HUD, no shaders, default resource pack. Timestamps into the source videos are also acceptable.

---

## 8. Licensing and clean-room note

BlissGems is All Rights Reserved. This project:

- does not copy BlissGems source, classes, comments or assets;
- does not bundle or patch the BlissGems jar;
- reimplements the described visual behaviour from observed output and the written requirements;
- credits BlissGems as an independent third-party plugin in the README.

Functional constants discovered during interoperability research (for example "Balance entry is currently 60 ticks") are used only to understand behaviour. The new implementation uses its own architecture, names and math.

---

## 9. Recommendations

1. Proceed with a standalone renderer and `/bwisp` command; do not attempt to hook BlissGems morphs.
2. Use `depend: [BlissGems]` for load order, but keep all rendering internal.
3. Render every tick with continuous phase functions and a hard per-tick particle budget; never burst every 4–10 ticks.
4. Target the nearest viewer for billboarding, with smooth facing interpolation, instead of snapping to the owner's yaw.
5. Keep the action-bar speech system, but make radius, enabled state, style and colours configurable.
6. Treat Step 1.5 as provisional until the reference set in §7 is supplied.

---

## 10. Open questions for approval

1. Should BlissWisps **require** BlissGems (`depend`) or run standalone (`softdepend`)?
2. Should `/bwisp` be operator-only, or a permission granted to players?
3. Do we keep the hidden-player + floating-name model, or render a purely particle-based wisp with the player still visible?
4. Which wisp forms are in scope for v1: Balance + Manifestation only, or also Prophet?
5. Can Dregn provide the five reference clips listed in §7, or should we lock the provisional spec and tune later in-game?
