# ZenithStream (Fabric 1.20.1)

**ZenithStream** is an interactive **Streamer vs. Viewers** mod for **Minecraft Fabric 1.20.1** that combines an embedded **ServerTap-compatible HTTP API**, native **AutoTotem with stackable totems (up to 64)**, customizable stream events, and **client-side chaos & holiday effects**.

## Features

### 1. Embedded ServerTap-Compatible HTTP API
Connect your existing stream overlays, TikFinity setups, or web dashboards directly to a pure Fabric server without needing hybrid server jars:
- `GET /v1/ping` — Health check (`"pong"`)
- `GET /v1/server` — Server metadata, player count, and TPS
- `POST /v1/server/exec` — Execute server commands (`command=...`, supports both form-urlencoded and JSON)
- `POST /v1/chat/broadcast` — Broadcast messages to all players
- `GET /v1/players` & `GET /v1/players/{uuid}` — Online player list and details
- `GET /v1/players/{playerUuid}/{worldUuid}/inventory` — Full player inventory (with Bukkit-style uppercase material IDs such as `TOTEM_OF_UNDYING`)
- `GET /v1/worlds` — Loaded worlds metadata
- `GET /v1/totems` — Quick total totem count per online player

### 2. Native AutoTotem & Stackable Totems
- **Totems stack up to 64** (configurable in `config/zenithstream.json`).
- **AutoTotem**: Automatically consumes a Totem of Undying from anywhere in your inventory or offhand upon lethal damage, triggers the **vanilla Totem resurrection animation, particles, and sound**, clears negative status effects, and applies Regeneration, Absorption, and Fire Resistance.

### 3. Client-Side Chaos Effects & Stream HUD
Built-in custom networking (`S2C`) enables visual and gameplay effects impossible with server-only plugins:
- **Inverted Controls** (`controles_invertidos`) — Flips movement keys (`W↔S`, `A↔D`) for 15 seconds.
- **No Jump** (`sin_salto`) — Disables jumping for 15 seconds.
- **Upside-Down Camera** (`camara_invertida`) — Rotates camera 180° for 15 seconds.
- **Earthquake / Camera Shake** (`temblor`) — Intense camera shaking effect.
- **Winter Frost Overlay** (`congelar` / `ventisca`) — Animated icy screen border + falling snow particles + slowness.
- **Jumpscare** (`susto` / `jumpscare`) — Full-screen scare flash + sound + shake.
- **Christmas Fireworks & Gifts** (`lluvia_regalos` / `navidad`) — Festive fireworks, snow burst, and gift items.
- **Smart Boss Spawning** (`krampus`, `snow_king`, `gingerbread`, or any `modid:entity_id`) — Spawns modded bosses when installed, or falls back to custom-equipped holiday bosses.
- **Stream HUD** — Displays live totem count, donor toast banners, and active chaos timers. Toggle anytime on the client with `/zshud`.

### 4. Built-in Stream Commands & Live Custom Actions (No Skript Required!)
- `/ste <action> [player] [donor]`
- `/sterandom <action> <donor>`
- `/zsreload` — Live-reloads `config/zenithstream.json` and `config/zenithstream_actions.json` without restarting the server
- `/zseffect <player> <effect> <seconds> [donor]` — Directly triggers any client effect (`INVERT_CONTROLS`, `NO_JUMP`, `UPSIDE_DOWN`, `CAMERA_SHAKE`, `FROST_OVERLAY`, `JUMPSCARE`)
- `/quitar_item_aleatorio [player] [donor]`
- Template commands: `/zs_likes`, `/zs_siguio` (`/zs_follow`), `/zs_compartio` (`/zs_share`), `/zs_superfans`, `/zs_sub`, `/zs_miembro`, `/zs_kicks`, `/zs_bits`, `/zs_regalo`, `/zs_regalo_capibara`, `/zs_regalo_rosa` (plus `*_random` variants).

### 5. Editable Custom Actions (`config/zenithstream_actions.json`)
Create new actions or override built-in actions anytime using standard Minecraft/mod commands and placeholders (`%player%`, `%donor%`, `%x%`, `%y%`, `%z%`, `%world%`), then run `/zsreload`:
```json
{
  "ejemplo_navidad": {
    "subtitle": "¡Regalo Navideño Custom!",
    "effect": "FROST_OVERLAY",
    "effectSeconds": 10,
    "effectLabel": "Brisa Navideña",
    "commands": [
      "give %player% minecraft:totem_of_undying 2",
      "give %player% minecraft:cookie 8",
      "summon minecraft:snow_golem %x% %y% %z% {CustomName:'\"§b%donor%\"',CustomNameVisible:1b}"
    ]
  }
}
```

## Configuration (`config/zenithstream.json`)
```json
{
  "httpEnabled": true,
  "httpHost": "127.0.0.1",
  "port": 3456,
  "useKeyAuth": true,
  "key": "change-this-secret-key",
  "corsOrigin": "*",
  "autoTotemEnabled": true,
  "totemMaxStackSize": 64,
  "allowAllWorlds": true,
  "allowedWorlds": []
}
```
> **Security Note:** Always change `key` from the default value before exposing the HTTP port outside localhost (`httpHost: "0.0.0.0"`).

## Requirements
- **Minecraft:** 1.20.1
- **Mod Loader:** Fabric Loader (`>=0.15.0`)
- **Required Dependency:** [Fabric API](https://modrinth.com/mod/fabric-api)
- **Java:** 17+

## Building from Source
```bash
./gradlew build
```
The compiled JAR will be in `build/libs/zenithstream-1.0.0.jar`.

## License
MIT License — see [LICENSE](LICENSE).
