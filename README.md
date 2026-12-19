# ZenithStream (Fabric 1.20.1)

> 🇪🇸 **Español** más abajo | 🇺🇸 **English** below

---

## 🇪🇸 Español

**ZenithStream** es un mod interactivo de **Streamer vs. Viewers** para **Minecraft Fabric 1.20.1** que combina una **API HTTP compatible con ServerTap**, **Autotótem nativo con tótems apilables hasta 64**, acciones personalizadas editables en vivo sin Skript, y **efectos visuales/caos exclusivos en el cliente**.

### Características principales

#### 1. API HTTP compatible con ServerTap integrada
Conecta tus paneles web, alertas o integraciones de TikTok/Twitch/Kick directamente a un servidor **Fabric puro** (sin servidores híbridos):
- `GET /v1/ping` — Estado del servidor (`"pong"`)
- `GET /v1/server` — Información del servidor, jugadores en línea y TPS
- `POST /v1/server/exec` — Ejecuta comandos en el servidor (`command=...`, acepta form-urlencoded y JSON)
- `POST /v1/chat/broadcast` — Envía un mensaje global a todos los jugadores
- `GET /v1/players` y `GET /v1/players/{uuid}` — Jugadores en línea y sus datos
- `GET /v1/players/{playerUuid}/{worldUuid}/inventory` — Inventario completo con IDs compatibles estilo Bukkit (ej. `TOTEM_OF_UNDYING`)
- `GET /v1/worlds` — Mundos cargados
- `GET /v1/totems` — Conteo directo de tótems por jugador conectado

#### 2. Autotótem nativo y tótems apilables a 64
- **Tótems apilables hasta 64** (configurable en `config/zenithstream.json`).
- **Autotótem automático**: consume un Tótem de la Inmortalidad desde cualquier espacio del inventario o mano secundaria al recibir daño mortal, activa la **animación real del tótem en pantalla, partículas y sonido**, limpia efectos negativos y otorga Regeneración, Absorción y Resistencia al Fuego.

#### 3. Efectos exclusivos en el cliente y HUD de Stream
- **Controles invertidos** (`controles_invertidos`) — Invierte `W↔S` y `A↔D` durante 15 segundos.
- **Sin salto** (`sin_salto`) — Desactiva el salto durante 15 segundos.
- **Cámara boca abajo** (`camara_invertida`) — Gira la cámara 180° durante 15 segundos.
- **Terremoto / Sacudida de cámara** (`temblor`) — Fuerte temblor de pantalla.
- **Congelamiento navideño** (`congelar` / `ventisca`) — Bordes de hielo animados, nieve cayendo en pantalla y lentitud.
- **Susto / Jumpscare** (`susto` / `jumpscare`) — Flash en pantalla completa + sonido + sacudida.
- **Lluvia navideña y fuegos artificiales** (`lluvia_regalos` / `navidad`) — Fuegos artificiales festivos, partículas de nieve y regalos.
- **Invocación inteligente de jefes** (`krampus`, `snow_king`, `gingerbread` o cualquier `modid:entidad`) — Invoca mobs de mods instalados o jefes navideños personalizados.
- **HUD de Stream** — Muestra tu contador de tótems en vivo, banner del último donador y temporizador de efectos activos. Activa/oculta con `/zshud`.

#### 4. Comandos y todas las acciones editables en vivo (`config/zenithstream_actions.json`)
- `/zs <accion> [jugador] [donador]` y `/zsrandom <accion> <donador>` *(con autocompletado TAB; `/ste` y `/sterandom` siguen activos como alias)*
- `/zs invocar <entidad> [jugador] [donador]` — Invoca **cualquier mob vanilla o de cualquier mod instalado** (ej. `/zs invocar mutantmonsters:mutant_snow_golem Argled Juan`) con autocompletado TAB.
- `/zsreload` — Recarga en vivo `config/zenithstream.json` y `config/zenithstream_actions.json` sin reiniciar el servidor.
- `/zslist` — Muestra en el chat todas las acciones cargadas desde `zenithstream_actions.json`.
- `/zseffect <jugador> <efecto> <segundos> [donador]` — Dispara cualquier efecto de cliente con duración personalizada.
- Plantillas listas: `/zs_likes`, `/zs_siguio`, `/zs_compartio`, `/zs_superfans`, `/zs_sub`, `/zs_miembro`, `/zs_kicks`, `/zs_bits`, `/zs_regalo`, `/zs_regalo_capibara`, `/zs_regalo_rosa` (y sus versiones `*_random`).
- **Todas las acciones vienen expuestas y editables en `config/zenithstream_actions.json`** (incluyendo `aliases`, `subtitle`, `sound`, `effect`, `effectSeconds`, `commands`).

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

---

## 🇺🇸 English

**ZenithStream** is an interactive **Streamer vs. Viewers** mod for **Minecraft Fabric 1.20.1** that combines an embedded **ServerTap-compatible HTTP API**, native **AutoTotem with stackable totems (up to 64)**, live-editable custom stream actions without Skript, and **client-side chaos & holiday effects**.

### Features

#### 1. Embedded ServerTap-Compatible HTTP API
Connect your existing stream overlays, TikFinity setups, or web dashboards directly to a pure Fabric server without needing hybrid server jars:
- `GET /v1/ping` — Health check (`"pong"`)
- `GET /v1/server` — Server metadata, player count, and TPS
- `POST /v1/server/exec` — Execute server commands (`command=...`, supports both form-urlencoded and JSON)
- `POST /v1/chat/broadcast` — Broadcast messages to all players
- `GET /v1/players` & `GET /v1/players/{uuid}` — Online player list and details
- `GET /v1/players/{playerUuid}/{worldUuid}/inventory` — Full player inventory (with Bukkit-style uppercase material IDs such as `TOTEM_OF_UNDYING`)
- `GET /v1/worlds` — Loaded worlds metadata
- `GET /v1/totems` — Quick total totem count per online player

#### 2. Native AutoTotem & Stackable Totems
- **Totems stack up to 64** (configurable in `config/zenithstream.json`).
- **AutoTotem**: Automatically consumes a Totem of Undying from anywhere in your inventory or offhand upon lethal damage, triggers the **vanilla Totem resurrection animation, particles, and sound**, clears negative status effects, and applies Regeneration, Absorption, and Fire Resistance.

#### 3. Client-Side Chaos Effects & Stream HUD
- **Inverted Controls** (`controles_invertidos`) — Flips movement keys (`W↔S`, `A↔D`) for 15 seconds.
- **No Jump** (`sin_salto`) — Disables jumping for 15 seconds.
- **Upside-Down Camera** (`camara_invertida`) — Rotates camera 180° for 15 seconds.
- **Earthquake / Camera Shake** (`temblor`) — Intense camera shaking effect.
- **Winter Frost Overlay** (`congelar` / `ventisca`) — Animated icy screen border + falling snow particles + slowness.
- **Jumpscare** (`susto` / `jumpscare`) — Full-screen scare flash + sound + shake.
- **Christmas Fireworks & Gifts** (`lluvia_regalos` / `navidad`) — Festive fireworks, snow burst, and gift items.
- **Smart Boss Spawning** (`krampus`, `snow_king`, `gingerbread`, or any `modid:entity_id`) — Spawns modded bosses when installed, or falls back to custom-equipped holiday bosses.
- **Stream HUD** — Displays live totem count, donor toast banners, and active chaos timers. Toggle anytime on the client with `/zshud`.

#### 4. Live Custom Actions (`config/zenithstream_actions.json`) & Commands
- `/zs <action> [player] [donor]` & `/zsrandom <action> <donor>` *(with TAB completion; `/ste` and `/sterandom` remain supported as aliases)*
- `/zs invocar <entity> [player] [donor]` — Summons **any vanilla or modded entity** (with TAB completion across all installed mods).
- `/zsreload` — Live-reloads `config/zenithstream.json` and `config/zenithstream_actions.json` without restarting.
- `/zslist` — Lists all active actions loaded from `zenithstream_actions.json`.
- `/zseffect <player> <effect> <seconds> [donor]` — Triggers any client effect directly (`INVERT_CONTROLS`, `NO_JUMP`, `UPSIDE_DOWN`, `CAMERA_SHAKE`, `FROST_OVERLAY`, `JUMPSCARE`).
- **Every default action is generated in `config/zenithstream_actions.json`** so streamers can inspect, customize, add, or remove any action using `%player%`, `%donor%`, `%x%`, `%y%`, `%z%`, `%world%`.

### Configuration (`config/zenithstream.json`)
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
> **Security Note / Nota de seguridad:** Always change `key` before setting `httpHost` to `"0.0.0.0"`.

### Requirements / Requisitos
- **Minecraft:** 1.20.1
- **Mod Loader:** Fabric Loader (`>=0.15.0`)
- **Required Dependency:** [Fabric API](https://modrinth.com/mod/fabric-api)
- **Java:** 17+

### License
MIT License — see [LICENSE](LICENSE).
