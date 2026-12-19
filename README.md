# ZenithStream (Fabric 1.20.1)

> 🇪🇸 **Español** más abajo | 🇺🇸 **English** below

---

## 🇪🇸 Español

**ZenithStream** es un mod interactivo de **Streamer vs. Viewers** para **Minecraft Fabric 1.20.1** con una **API HTTP compatible con ServerTap**, **Autotótem nativo (apilable a 64)**, **efectos visuales/troll exclusivos en el cliente** y un sistema de acciones 100% **vanilla y editable** en `config/zenithstream_actions.json`.

### Comandos principales
Todos los comandos se ejecutan con **`/zs`** (o `/zsrandom` para jugador aleatorio) y soportan **autocompletado TAB** y **cantidad opcional**:

- `/zs invocar_<entidad> <jugador> [nombre] [cantidad]` — Todas las entidades vanilla (`invocar_zombie`, `invocar_warden`, `invocar_creeper_cargado`, etc.).
- `/zs otorgar_<material> <jugador> [nombre] [cantidad]` — Todos los ítems y materiales vanilla (`otorgar_diamond`, `otorgar_totem_of_undying`, `otorgar_golden_apple`, etc.).
- `/zs equipar_<rareza> <jugador> [nombre] [cantidad]` — Equipamiento completo editable (`equipar_cuero`, `equipar_malla`, `equipar_hierro`, `equipar_oro`, `equipar_diamante`, `equipar_netherita`).
- `/zs troll_<evento> <jugador> [nombre] [cantidad]` — Eventos troll vanilla y de cliente:
  - `troll_rayo`, `troll_tormenta`, `troll_tnt`, `troll_piso_tnt`, `troll_jaula_tnt`, `troll_caer_al_vacio`, `troll_vaciar_inventario`, `troll_quitar_item_aleatorio`, `troll_quitar_armadura_aleatoria`, `troll_fuego`, `troll_ceguera`, `troll_levitacion`, `troll_veneno`
  - Efectos de cliente: `troll_controles_invertidos`, `troll_sin_salto`, `troll_camara_invertida`, `troll_temblor`, `troll_congelar`, `troll_susto` *(en estos, `[cantidad]` define la duración en segundos)*.
- `/zs invasion_<entidad> <jugador> [nombre] [cantidad]` — Invasiones masivas de cualquier entidad vanilla (`invasion_zombie`, `invasion_creeper`, `invasion_warden`, etc.).
- `/zsreload` — Recarga en vivo `config/zenithstream.json` y `config/zenithstream_actions.json` sin reiniciar el servidor.
- `/zslist [filtro]` — Lista acciones disponibles (ej. `/zslist troll_`, `/zslist equipar_`).
- `/zseffect <jugador> <efecto> <segundos> [nombre]` — Dispara directamente un efecto de cliente.
- `/zshud` *(cliente)* — Activa u oculta el HUD de tótems y alertas.

> **100% editable con prioridad total:** Todas las acciones se generan automáticamente en `config/zenithstream_actions.json` con sus comandos completos (`%player%`, `%donor%`, `%amount%`, `%x%`, `%y%`, `%z%`, `%rx%`, `%rz%`, `%world%`). Cualquier cambio que hagas en ese archivo tiene prioridad absoluta al ejecutar `/zsreload`.

### API HTTP compatible con ServerTap
- `GET /v1/ping` | `GET /v1/server` | `GET /v1/worlds` | `GET /v1/totems`
- `POST /v1/server/exec` (`command=...`) | `POST /v1/chat/broadcast`
- `GET /v1/players` | `GET /v1/players/{uuid}` | `GET /v1/players/{playerUuid}/{worldUuid}/inventory`

---

## 🇺🇸 English

**ZenithStream** is an interactive **Streamer vs. Viewers** mod for **Minecraft Fabric 1.20.1** featuring an embedded **ServerTap-compatible HTTP API**, native **AutoTotem (stackable up to 64)**, **client-side troll/visual effects**, and a 100% **vanilla, live-editable** actions system in `config/zenithstream_actions.json`.

### Core Commands
All actions run via **`/zs`** (or `/zsrandom` for a random player) with **TAB completion** and an **optional amount**:

- `/zs invocar_<entity> <player> [name] [amount]` — All vanilla entities (`invocar_zombie`, `invocar_warden`, `invocar_creeper_cargado`, etc.).
- `/zs otorgar_<material> <player> [name] [amount]` — All vanilla items & materials (`otorgar_diamond`, `otorgar_totem_of_undying`, etc.).
- `/zs equipar_<tier> <player> [name] [amount]` — Full editable gear kits (`equipar_cuero`, `equipar_malla`, `equipar_hierro`, `equipar_oro`, `equipar_diamante`, `equipar_netherita`).
- `/zs troll_<event> <player> [name] [amount]` — Vanilla & client-side troll events (`troll_rayo`, `troll_tormenta`, `troll_tnt`, `troll_piso_tnt`, `troll_jaula_tnt`, `troll_caer_al_vacio`, `troll_vaciar_inventario`, `troll_quitar_item_aleatorio`, `troll_quitar_armadura_aleatoria`, `troll_controles_invertidos`, `troll_sin_salto`, `troll_camara_invertida`, `troll_temblor`, `troll_congelar`, `troll_susto`, etc.).
- `/zs invasion_<entity> <player> [name] [amount]` — Mass entity invasions for all vanilla mobs.
- `/zsreload` — Live-reloads `config/zenithstream.json` and `config/zenithstream_actions.json`.
- `/zslist [filter]` — Lists loaded actions.
- `/zseffect <player> <effect> <seconds> [name]` — Directly triggers client effects (`INVERT_CONTROLS`, `NO_JUMP`, `UPSIDE_DOWN`, `CAMERA_SHAKE`, `FROST_OVERLAY`, `JUMPSCARE`).
- `/zshud` *(client)* — Toggles the Stream HUD (totem counter, donor banner, active timers).

> **100% Data-Driven:** Every action is generated inside `config/zenithstream_actions.json` with full commands. Any customization you make in `zenithstream_actions.json` always takes priority after `/zsreload`.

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
> **Security Note:** Always change `key` before setting `httpHost` to `"0.0.0.0"`.

### Requirements
- **Minecraft:** 1.20.1
- **Mod Loader:** Fabric Loader (`>=0.15.0`)
- **Required Dependency:** [Fabric API](https://modrinth.com/mod/fabric-api)
- **Java:** 17+

### License
MIT License — see [LICENSE](LICENSE).
