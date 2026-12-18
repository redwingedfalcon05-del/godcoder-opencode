# BlissWisps — Step 1.5 Numeric Animation Specification

Author: JackXtop
Date: 2026-12-05
Status: **provisional** — see `STEP-1-RESEARCH.md` §7. The reference clips needed to lock the look were not available in this session. Every value below is a config default and can be tuned after the first in-game comparison.

Scope: Balance and Manifestation only. Prophet is out of scope for v1.

---

## 1. Global rendering rules

### 1.1 Clock

- One global scheduler task runs **every tick** (`runTaskTimer(plugin, task, 1L, 1L)`).
- Each wisp form stores an integer `age`, incremented once per task run.
- `t = age / 20.0` (seconds).
- Never emit in bursts tied to `age % 4` or `age % 10`. Emit a steady subset each tick so the eye sees continuous motion.
- All positions are continuous functions of `age`, so there is no interpolation snap.

### 1.2 Anchor and local basis

```
A     = player.getLocation().add(0, anchor-height, 0)
face  = smoothed yaw from A toward the billboard target
u     = ( cos(face), 0,  sin(face) )   // horizontal, in the billboard plane
v     = ( 0,        1,  0        )   // world up
w     = (-sin(face), 0,  cos(face) )   // depth, toward the target
P_rel(x,y,z) = u*x + v*y + w*z
P(x,y,z)     = A + P_rel(x,y,z)
```

- `billboard-target`:
  - `NEAREST_VIEWER` (default): nearest player within `view-radius`, excluding the wisp owner if another viewer is closer.
  - `OWNER`: the wisp player, matching current behaviour.
  - `FIXED`: world yaw from config.
- Recompute the target every 5 ticks. Interpolate `face` toward the target at most `12°` per tick on the shortest arc. This prevents a 180° snap when a viewer crosses behind the wisp.
- `anchor-height` default `2.9`.

### 1.3 Particle budget

Each wisp has a per-tick budget. Optional layers are skipped in this order when the budget would be exceeded:

1. outer motes
2. soul veil / soul overlay
3. trail
4. petal fill density

Mandatory layers (core silhouette) are never skipped.

| Setting | Default |
|---|---|
| `max-particles-per-tick` per wisp | 72 |
| `global-max-particles-per-tick` | 600 |
| `view-radius` (blocks) | 48 |
| viewer-list refresh | every 10 ticks |

If the global budget is exceeded, scale optional layers down proportionally across all wisps; never stop the core silhouette of one wisp entirely.

### 1.4 Audience

- Build a viewer list of players in the same world within `view-radius` of `A`.
- Use the `World#spawnParticle(..., List<Player>)` overload so particles are never sent to the whole server.
- Re-check the list at most every 10 ticks; remove players who move out of range.
- No particles are ever spawned for a player in another world.

### 1.5 Cleanup

- `/bwisp off`, quit and plugin disable remove the form, label entity and any queued speech.
- Cancel all tasks in `onDisable`.
- A disabled plugin must leave zero TextDisplay entities and zero scheduled tasks.

---

## 2. Balance

### 2.1 State machine

| State | Enter condition | Exit condition |
|---|---|---|
| `ENTER` | form created, `age = 0` | `age >= entry-ticks` (default 60) |
| `IDLE` | entry complete and speed below threshold | speed above threshold for 4 ticks |
| `MOVE` | horizontal speed > `0.075` blocks/tick | speed < `0.020` blocks/tick for 6 consecutive ticks |

Speed is measured from a 10-tick ring buffer of the player's position:

```
speed = horizontalDistance(position[age-10], position[age]) / 10.0
```

Use hysteresis so walking does not flicker between IDLE and MOVE.

### 2.2 Shared shape

6-petal rose:

```
R          = 1.76
theta_i    = 2*pi*i/N + turn
r(theta)   = R * abs(sin(3*theta))
local      = ( r*cos(theta), r*sin(theta), depth )
```

- `N = 90` samples.
- `turn` advances by `omega` per tick.
- `depth = 0.05 * sin(3*theta + age*0.07)` — a few centimetres of thickness so the rose is not a flat cut-out.
- `bob = 0.04 * sin(2*pi*age/60)` added to `y` (3-second breathing cycle).
- Petal tips sit at `theta = pi/6 + k*pi/3 + turn`, `r = R`, for `k = 0..5`.

### 2.3 ENTER — 60 ticks (3.0 s)

**Phase A, ticks 0–19: fall**

```
q      = age / 19.0
yFall  = 12.0 * (1 - q)^2
```

- Spawn 1 `END_ROD` at `P(0, yFall, 0)`.
- Spawn 2 trail `END_ROD` at `yFall + 0.18` and `yFall + 0.38` with 60% probability each.
- Spawn 3 `SCULK_SOUL` at radius `0.28`, angles `age*0.35 + k*2*pi/3`, `y = -0.10`.
- Tick 20: `BLOCK_BEACON_AMBIENT`, volume 3.0, pitch 0.6.

**Phase B, ticks 20–59: unfurl**

```
p      = smoothstep((age - 20) / 39.0)
turn   = age * 0.010
startX = 0.12 * cos(theta)
startY = -2.60 + 0.35 * sin(3*theta)
target = ( r*cos(theta), r*sin(theta) )
pos    = start + (target - start) * p
```

- Draw 30 of the 90 samples per tick: only indices where `i % 3 == age % 3`. Over three ticks the full curve is visible while the per-tick count stays low.
- Every 4th drawn point uses `DUST` white `(245,245,245)` size `0.9`; the rest use `END_ROD`.
- In the last 10 ticks (`p > 0.75`), draw the 6 petal tips with `END_ROD`.
- Tick 56: `BLOCK_AMETHYST_BLOCK_CHIME`, volume 2.0, pitch 0.8.
- Tick 59: pulse — 30 `END_ROD` at radius 0.35 plus 10 `SCULK_SOUL` at radius 0.5. This is the only intentional burst in the animation.

**Entry budget:** ≤ 36 particles/tick (30 fill + 6 tips during the last 10 ticks).

### 2.4 IDLE

```
spin-seconds  = 16            // one revolution
omega         = 2*pi / (20*spin-seconds) = 0.019635 rad/tick
```

- Draw 45 of 90 samples per tick (`i % 2 == age % 2`).
- Point position:

```
theta = 2*pi*i/90 + age*omega
r     = 1.76 * abs(sin(3*theta))
x     = r*cos(theta)
y     = r*sin(theta) + bob
z     = 0.05 * sin(3*theta + age*0.07)
```

- Material:
  - `i % 4 == 0` → `DUST` white `(245,245,245)`, size `0.9`.
  - otherwise → `END_ROD`.
- 6 petal tips: `END_ROD` at `r = 1.76`, `theta = pi/6 + k*pi/3 + age*omega`.
- 1 `SCULK_SOUL` at the centre every tick, `y = bob`.

**Soul overlay while stationary** (requirement: soul-type particles in idle):

- Active when `still-ticks >= 40`.
- 12 `SCULK_SOUL` per tick:

```
for k in 0..5, n in 0..1:
    s     = (age*0.020 + k*0.17 + n*0.50) % 1.0
    theta = k*pi/3 + s*pi/3 + age*omega
    r     = 1.76 * abs(sin(3*theta))
    y     = -1.20 + 2.40*s + bob
```

  Souls slide up through the petals, giving the "stationary soul" read from the original.
- 1 extra `SOUL` at the centre every 5 ticks (`age % 5 == 0`).

**Idle budget:** 45 + 6 + 1 + 12 ≈ 64 particles/tick.

### 2.5 MOVE

- `dir` = normalized horizontal velocity.
- Tilt the whole rose backwards by up to 28° around the horizontal axis perpendicular to `dir`:

```
tilt = min(28°, speed * 140°)
```

- Spin faster: `spin-seconds = 8`, `omega = 2*pi/(20*8) = 0.03927 rad/tick`.
- Draw 36 of 90 samples per tick (`(i + age) % 5 < 2` gives an even spread without two-tick banding).
- Trail: 12 points behind the anchor:

```
back   = 0.12 + k*0.09
x      = 0.12 * sin(age*0.35 - k*0.90)
y      = 0.10 * sin(age*0.20 - k*0.50)
z      = 0
pos    = A - dir*back + P_rel(x, y, z)
DUST white, size = 1.2*(1 - k/12) + 0.30
```

- Spawn all 12 trail points every tick so the ribbon does not step.
- Soul overlay fades out over 6 ticks after leaving IDLE; no soul particles while MOVE is stable.

**Move budget:** 36 + 6 + 12 = 54 particles/tick.

### 2.6 Balance particle table

| Layer | Particle | Count/tick | Size / colour |
|---|---|---|---|
| Petal fill | `END_ROD` | 34–45 | — |
| Petal body | `DUST` | 11 | white `#F5F5F5`, 0.9 |
| Tips | `END_ROD` | 6 | — |
| Idle centre | `SCULK_SOUL` | 1 | — |
| Idle soul overlay | `SCULK_SOUL` | 12 | — |
| Idle extra soul | `SOUL` | 0.2 avg | — |
| Move trail | `DUST` | 12 | white, 1.2 → 0.5 |
| Entry sparks | `END_ROD` | 1–3 | — |

---

## 3. Manifestation

### 3.1 Concept

A dark eight-armed crown seen edge-on as a spiral, with teal soul matter rising through it and a slow counter-rotating ring of coloured motes. Keep the current palette because it is the only confirmed visual identity from the jar; smooth the cadence and add depth.

### 3.2 ENTER — 40 ticks (2.0 s)

```
p     = smoothstep(age / 39.0)
spin  = age * 0.012
```

- 8 arms × 10 samples, 40 drawn per tick (`(i*10+j) % 2 == age % 2`).
- Arm radius implodes from `2.60` to `1.50`:

```
q     = j / 9.0
d     = (2.60 - 1.10*p) + 0.15*q
theta = spin + i*pi/4 + d*1.35
x     = cos(theta)*d
y     = sin(theta)*d
z     = 0.16 * sin(3*theta + age*0.05) * p
size  = 0.50 + 1.25*p
```

- `DUST` dark `(12,26,34)`.
- 2 `SCULK_SOUL` per tick at radius `0.25 + 0.08*sin(age*0.3 + k*pi)`.
- Tick 39: pulse — 40 `END_ROD` at radius 0.4, 16 `SCULK_SOUL` at radius 0.7, `BLOCK_BEACON_POWER_SELECT` volume 3.0 pitch 0.7, `BLOCK_AMETHYST_BLOCK_RESONATE` volume 3.0 pitch 0.5.

**Entry budget:** ≤ 42 particles/tick.

### 3.3 LOOP

```
spin-seconds = 22
omega        = 2*pi / (20*spin-seconds) = 0.014281 rad/tick
spin         = age * omega
breath       = 1 + 0.03 * sin(2*pi*age/80)
```

- 8 arms × 10 samples, 40 drawn per tick (`(i*10+j) % 2 == age % 2`).

```
q     = j / 9.0
d     = (0.22 + 1.38 * q^1.15) * breath
theta = spin + i*pi/4 + d*1.35 + 0.07*sin(age*0.11 + i*0.80 + q*2.60)
x     = cos(theta)*d
y     = sin(theta)*d + 0.06*sin(age*0.09 + i)
z     = 0.16 * sin(3*theta + age*0.05)
size  = 1.75 - 0.08*j
```

- `DUST` dark `(12,26,34)`.

**Soul veil** (12/tick, 3D cylinder, counter-rotating):

```
for k in 0..11:
    rise  = (age*0.008 + k/12.0) % 1.0
    r     = 0.25 + 0.45*rise
    theta = -spin*1.7 + k*pi/6
    x     = cos(theta)*r
    y     = -0.60 + 1.60*rise
    z     = sin(theta)*r
    spawn SCULK_SOUL
```

**Outer motes** (12/tick):

```
r     = 2.35
theta = -age*0.030 + k*pi/6
x     = cos(theta)*r
y     = 0.25*sin(age*0.05 + k*0.70)
z     = 0.20*cos(age*0.04 + k*0.90)
colour = palette[(k + age/23) % 5]
size  = 1.25
```

Palette (from the current jar):

```
#963CDD  (150, 60, 220)
#AA96DC  (170,150, 220)
#5A82D2  ( 90,130, 210)
#C83228  (200, 50,  40)
#C82882  (200, 40, 130)
```

- 1 `SOUL` at the centre every 4 ticks (`age % 4 == 0`), `y = 0.15*sin(age*0.08)`.

**Loop budget:** 40 + 12 + 12 ≈ 64 particles/tick.

### 3.4 Manifestation particle table

| Layer | Particle | Count/tick | Size / colour |
|---|---|---|---|
| Arms | `DUST` | 40 | dark `#0C1A22`, 1.75 → 0.95 |
| Soul veil | `SCULK_SOUL` | 12 | — |
| Outer motes | `DUST` | 12 | palette above, 1.25 |
| Centre | `SOUL` | 0.25 avg | — |

---

## 4. Wisp speech

### 4.1 Transport

- Use Paper `AsyncChatEvent` to intercept chat from a player in a BlissWisps form.
- Cancel the event and schedule the UI update on the main thread. Never call Adventure/Bukkit UI APIs from the async event thread.
- Delivery is **only** `Player#sendActionBar(Component)`. No chat, title, subtitle, boss bar or scoreboard.
- Action bar is rendered by the client at the bottom centre, immediately above the hotbar/health bar. No coordinate control is needed.

### 4.2 Audience

- Same world as the speaker.
- Distance ≤ `speech.radius` (default `32`, matching BlissGems).
- `speech.radius <= 0` means all players in the world.
- Include the speaker only if `speech.include-owner: true` (default `true`).

### 4.3 Styles

`speech.style` accepts:

| Style | Behaviour |
|---|---|
| `typewriter` (default) | Reveal `speech.chars-per-tick` characters per tick (default 1), then hold, then blink, then clear. |
| `solid` | Show the full text immediately, hold, then clear. |
| `gradient` | Show the full text immediately with a per-character colour gradient from `gradient-from` to `gradient-to`, hold, then clear. |

Common settings:

```yaml
speech:
  enabled: true
  radius: 32
  style: typewriter
  color: "#D9D9D9"
  gradient-from: "#8FD8D2"
  gradient-to: "#FFFFFF"
  prefix: ""
  chars-per-tick: 1
  hold-ticks: 40
  blink-period-ticks: 20
  min-interval-ticks: 10
  max-length: 256
  include-owner: true
```

Behaviour:

- If `speech.enabled: false`, chat is **not** intercepted; wisp players use normal chat.
- `max-length` truncates with `…` before rendering.
- `min-interval-ticks` prevents two speeches from the same wisp from overlapping; the newest message replaces the older one.
- A monotonically increasing `speechId` is stored per listener. A delayed clear only fires if the listener's current id still matches, so an older speech cannot blank a newer one.
- After the hold and blink phase, send `Component.empty()` once.
- A speech task is cancelled on quit and on plugin disable.

### 4.4 Typography

- Default font, no bold, no italics.
- Optional `prefix` is rendered in `color` before the message.
- Use `TextColor.fromHexString`; fall back to white on invalid values.
- Never insert newlines; the action bar is a single line.

---

## 5. Configuration schema (draft)

```yaml
enabled: true
view-radius: 48
anchor-height: 2.9
billboard-target: NEAREST_VIEWER   # NEAREST_VIEWER | OWNER | FIXED
fixed-yaw: 0.0
max-particles-per-tick: 72
global-max-particles-per-tick: 600

balance:
  enabled: true
  entry-ticks: 60
  petals: 6
  radius: 1.76
  idle-spin-seconds: 16
  move-spin-seconds: 8
  still-ticks-for-soul: 40
  color-dust: "#F5F5F5"
  color-soul: "#8FD8D2"

manifestation:
  enabled: true
  entry-ticks: 40
  arms: 8
  radius: 1.55
  spin-seconds: 22
  color-dark: "#0C1A22"
  mote-palette:
    - "#963CDD"
    - "#AA96DC"
    - "#5A82D2"
    - "#C83228"
    - "#C82882"

speech:
  enabled: true
  radius: 32
  style: typewriter
  color: "#D9D9D9"
  gradient-from: "#8FD8D2"
  gradient-to: "#FFFFFF"
  prefix: ""
  chars-per-tick: 1
  hold-ticks: 40
  blink-period-ticks: 20
  min-interval-ticks: 10
  max-length: 256
  include-owner: true
```

---

## 6. Acceptance tests

### 6.1 Visual

- [ ] At 20 TPS and 60 fps capture, the rose advances by ≤ 0.02 rad per tick; no frame shows a two-tick jump.
- [ ] Balance entry: one spark falls, the rose unfurls from below, one pulse at 3 s, then settles into idle with no pop.
- [ ] Balance idle: 6 petals, slow rotation, visible soul particles rising only after 2 s stationary.
- [ ] Balance move: rose tilts into travel, trail appears behind, soul overlay fades within 0.3 s.
- [ ] Balance stop: returns to idle within 0.5 s and soul overlay resumes after 2 s.
- [ ] Manifestation: eight distinct dark arms, teal soul veil, coloured mote ring; breathing scale visible but subtle.
- [ ] Circling a wisp at close range does not make the shape collapse edge-on; facing interpolates smoothly.
- [ ] No particle appears through walls farther than `view-radius`.

### 6.2 Speech

- [ ] Speech appears in the action bar, bottom centre above the health bar.
- [ ] Nothing is written to chat.
- [ ] Only players within `speech.radius` see it.
- [ ] A player outside the radius, or in another world, sees nothing.
- [ ] `speech.enabled: false` leaves normal chat working.
- [ ] Two rapid speeches do not flicker or leave stale text.
- [ ] `typewriter`, `solid` and `gradient` all render and clear correctly.

### 6.3 Lifecycle and performance

- [ ] `/bwisp off` removes the wisp, label and pending speech immediately.
- [ ] Quit removes all state; rejoin starts clean.
- [ ] Plugin disable leaves no TextDisplay entities and no running tasks.
- [ ] 10 simultaneous wisps stay under `global-max-particles-per-tick` and do not drop TPS.
- [ ] Spark profile: ≤ 0.2 ms/tick for the wisp task with 10 wisps on the test server.
- [ ] No exceptions in console during a 10-minute soak with players moving between worlds.

### 6.4 Coexistence

- [ ] Starting `/bliss wisp` and `/bwisp` for the same player is prevented with a clear message (or documented as unsupported).
- [ ] `/bliss wisp` alone still behaves exactly as before; BlissWisps does not touch it.
- [ ] BlissWisps does not modify, remove or cancel any BlissGems entity, task or event.

---

## 7. Parameters that still need sign-off

1. Balance: petal count `6`, radius `1.76`, idle spin `16 s`, move spin `8 s`.
2. Balance entry: `60 ticks`, fall from `12` blocks.
3. Manifestation: `8` arms, radius `1.55`, spin `22 s`, dark palette, mote ring `2.35`.
4. Anchor height `2.9`.
5. Billboard target `NEAREST_VIEWER`.
6. Hidden player + floating label, or visible player with particles only.
7. Whether `Prophet` is added after v1.
