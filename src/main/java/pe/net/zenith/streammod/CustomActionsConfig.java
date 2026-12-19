package pe.net.zenith.streammod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class CustomActionsConfig {
    // Null fields are omitted automatically so generated JSON stays clean and compact
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path ACTIONS_PATH = FabricLoader.getInstance().getConfigDir().resolve("zenithstream_actions.json");
    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, ActionDef>>() {}.getType();

    private static Map<String, ActionDef> PRIMARY_ACTIONS = new LinkedHashMap<>();
    private static Map<String, ActionDef> LOOKUP_MAP = new LinkedHashMap<>();

    public static class ActionDef {
        public List<String> aliases;
        public String subtitle;
        public Integer defaultAmount;
        public Boolean repeatByAmount;
        public String sound;
        public Float soundVolume;
        public Float soundPitch;
        public String effect;
        public String effectLabel;
        public String builtin;
        public List<String> commands;

        public ActionDef() {}

        public static ActionDef create(String subtitle) {
            ActionDef a = new ActionDef();
            a.subtitle = subtitle;
            return a;
        }

        public ActionDef aliases(String... list) {
            this.aliases = new ArrayList<>(Arrays.asList(list));
            return this;
        }

        public ActionDef defaultAmount(int amount) {
            this.defaultAmount = amount;
            return this;
        }

        public ActionDef repeatByAmount(boolean repeat) {
            this.repeatByAmount = repeat;
            return this;
        }

        public ActionDef sound(String id, float vol, float pitch) {
            this.sound = id;
            this.soundVolume = vol;
            this.soundPitch = pitch;
            return this;
        }

        public ActionDef effect(String id, String label) {
            this.effect = id;
            this.effectLabel = label;
            return this;
        }

        public ActionDef builtin(String builtinKey) {
            this.builtin = builtinKey;
            return this;
        }

        public ActionDef commands(String... cmds) {
            this.commands = new ArrayList<>(Arrays.asList(cmds));
            return this;
        }
    }

    public static void load() {
        if (Files.exists(ACTIONS_PATH)) {
            try (Reader reader = Files.newBufferedReader(ACTIONS_PATH)) {
                Map<String, ActionDef> loaded = GSON.fromJson(reader, MAP_TYPE);
                if (loaded != null && !loaded.isEmpty()) {
                    rebuildMaps(loaded);
                    ZenithStreamMod.LOGGER.info("Loaded {} editable actions ({} keys/aliases) from zenithstream_actions.json",
                            PRIMARY_ACTIONS.size(), LOOKUP_MAP.size());
                    return;
                }
            } catch (Exception e) {
                ZenithStreamMod.LOGGER.error("Failed to read zenithstream_actions.json", e);
            }
        }
        rebuildMaps(createDefaultVanillaActions());
        save();
        ZenithStreamMod.LOGGER.info("Generated default vanilla zenithstream_actions.json with {} editable actions", PRIMARY_ACTIONS.size());
    }

    private static void rebuildMaps(Map<String, ActionDef> source) {
        Map<String, ActionDef> primary = new LinkedHashMap<>();
        Map<String, ActionDef> lookup = new LinkedHashMap<>();
        for (Map.Entry<String, ActionDef> entry : source.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            String key = entry.getKey().toLowerCase(Locale.ROOT).trim();
            ActionDef def = entry.getValue();
            primary.put(key, def);
            lookup.put(key, def);
            if (def.aliases != null) {
                for (String alias : def.aliases) {
                    if (alias != null && !alias.isBlank()) {
                        lookup.put(alias.toLowerCase(Locale.ROOT).trim(), def);
                    }
                }
            }
        }
        PRIMARY_ACTIONS = primary;
        LOOKUP_MAP = lookup;
    }

    public static Map<String, ActionDef> createDefaultVanillaActions() {
        Map<String, ActionDef> m = new LinkedHashMap<>();

        // ======================================================================
        // 1. EQUIPAR POR RAREZA (comandos completos editables)
        // ======================================================================
        m.put("equipar_cuero", ActionDef.create("Equipó Armadura de Cuero")
                .aliases("equipar_leather")
                .sound("minecraft:item.armor.equip_leather", 1.0f, 1.0f)
                .commands(
                        "item replace entity %player% armor.head with minecraft:leather_helmet{Enchantments:[{id:\"minecraft:protection\",lvl:1s},{id:\"minecraft:unbreaking\",lvl:1s}]}",
                        "item replace entity %player% armor.chest with minecraft:leather_chestplate{Enchantments:[{id:\"minecraft:protection\",lvl:1s},{id:\"minecraft:unbreaking\",lvl:1s}]}",
                        "item replace entity %player% armor.legs with minecraft:leather_leggings{Enchantments:[{id:\"minecraft:protection\",lvl:1s},{id:\"minecraft:unbreaking\",lvl:1s}]}",
                        "item replace entity %player% armor.feet with minecraft:leather_boots{Enchantments:[{id:\"minecraft:protection\",lvl:1s},{id:\"minecraft:unbreaking\",lvl:1s}]}",
                        "give %player% minecraft:wooden_sword{Enchantments:[{id:\"minecraft:sharpness\",lvl:1s}]} %amount%"
                ));

        m.put("equipar_malla", ActionDef.create("Equipó Armadura de Malla")
                .aliases("equipar_chainmail")
                .sound("minecraft:item.armor.equip_chain", 1.0f, 1.0f)
                .commands(
                        "item replace entity %player% armor.head with minecraft:chainmail_helmet{Enchantments:[{id:\"minecraft:protection\",lvl:2s},{id:\"minecraft:unbreaking\",lvl:2s}]}",
                        "item replace entity %player% armor.chest with minecraft:chainmail_chestplate{Enchantments:[{id:\"minecraft:protection\",lvl:2s},{id:\"minecraft:unbreaking\",lvl:2s}]}",
                        "item replace entity %player% armor.legs with minecraft:chainmail_leggings{Enchantments:[{id:\"minecraft:protection\",lvl:2s},{id:\"minecraft:unbreaking\",lvl:2s}]}",
                        "item replace entity %player% armor.feet with minecraft:chainmail_boots{Enchantments:[{id:\"minecraft:protection\",lvl:2s},{id:\"minecraft:unbreaking\",lvl:2s}]}",
                        "give %player% minecraft:stone_sword{Enchantments:[{id:\"minecraft:sharpness\",lvl:2s}]} %amount%"
                ));

        m.put("equipar_hierro", ActionDef.create("Equipó Armadura de Hierro")
                .aliases("equipar_iron")
                .sound("minecraft:item.armor.equip_iron", 1.0f, 1.0f)
                .commands(
                        "item replace entity %player% armor.head with minecraft:iron_helmet{Enchantments:[{id:\"minecraft:protection\",lvl:2s},{id:\"minecraft:unbreaking\",lvl:2s}]}",
                        "item replace entity %player% armor.chest with minecraft:iron_chestplate{Enchantments:[{id:\"minecraft:protection\",lvl:2s},{id:\"minecraft:unbreaking\",lvl:2s}]}",
                        "item replace entity %player% armor.legs with minecraft:iron_leggings{Enchantments:[{id:\"minecraft:protection\",lvl:2s},{id:\"minecraft:unbreaking\",lvl:2s}]}",
                        "item replace entity %player% armor.feet with minecraft:iron_boots{Enchantments:[{id:\"minecraft:protection\",lvl:2s},{id:\"minecraft:unbreaking\",lvl:2s}]}",
                        "give %player% minecraft:iron_sword{Enchantments:[{id:\"minecraft:sharpness\",lvl:3s},{id:\"minecraft:unbreaking\",lvl:2s}]} %amount%",
                        "give %player% minecraft:shield 1"
                ));

        m.put("equipar_oro", ActionDef.create("Equipó Armadura de Oro")
                .aliases("equipar_gold")
                .sound("minecraft:item.armor.equip_gold", 1.0f, 1.0f)
                .commands(
                        "item replace entity %player% armor.head with minecraft:golden_helmet{Enchantments:[{id:\"minecraft:protection\",lvl:3s},{id:\"minecraft:unbreaking\",lvl:3s}]}",
                        "item replace entity %player% armor.chest with minecraft:golden_chestplate{Enchantments:[{id:\"minecraft:protection\",lvl:3s},{id:\"minecraft:unbreaking\",lvl:3s}]}",
                        "item replace entity %player% armor.legs with minecraft:golden_leggings{Enchantments:[{id:\"minecraft:protection\",lvl:3s},{id:\"minecraft:unbreaking\",lvl:3s}]}",
                        "item replace entity %player% armor.feet with minecraft:golden_boots{Enchantments:[{id:\"minecraft:protection\",lvl:3s},{id:\"minecraft:unbreaking\",lvl:3s}]}",
                        "give %player% minecraft:golden_sword{Enchantments:[{id:\"minecraft:sharpness\",lvl:4s},{id:\"minecraft:unbreaking\",lvl:3s}]} %amount%",
                        "give %player% minecraft:golden_apple 2"
                ));

        m.put("equipar_diamante", ActionDef.create("Equipó Armadura de Diamante")
                .aliases("equipar_diamond")
                .sound("minecraft:item.armor.equip_diamond", 1.0f, 1.0f)
                .commands(
                        "item replace entity %player% armor.head with minecraft:diamond_helmet{Enchantments:[{id:\"minecraft:protection\",lvl:4s},{id:\"minecraft:unbreaking\",lvl:3s}]}",
                        "item replace entity %player% armor.chest with minecraft:diamond_chestplate{Enchantments:[{id:\"minecraft:protection\",lvl:4s},{id:\"minecraft:unbreaking\",lvl:3s}]}",
                        "item replace entity %player% armor.legs with minecraft:diamond_leggings{Enchantments:[{id:\"minecraft:protection\",lvl:4s},{id:\"minecraft:unbreaking\",lvl:3s}]}",
                        "item replace entity %player% armor.feet with minecraft:diamond_boots{Enchantments:[{id:\"minecraft:protection\",lvl:4s},{id:\"minecraft:unbreaking\",lvl:3s}]}",
                        "give %player% minecraft:diamond_sword{Enchantments:[{id:\"minecraft:sharpness\",lvl:5s},{id:\"minecraft:unbreaking\",lvl:3s}]} %amount%",
                        "give %player% minecraft:shield{Enchantments:[{id:\"minecraft:unbreaking\",lvl:3s}]} 1",
                        "give %player% minecraft:cooked_beef 16"
                ));

        m.put("equipar_netherita", ActionDef.create("Equipó Armadura de Netherita")
                .aliases("equipar_netherite")
                .sound("minecraft:item.armor.equip_netherite", 1.0f, 1.0f)
                .commands(
                        "item replace entity %player% armor.head with minecraft:netherite_helmet{Enchantments:[{id:\"minecraft:protection\",lvl:4s},{id:\"minecraft:unbreaking\",lvl:3s},{id:\"minecraft:mending\",lvl:1s}]}",
                        "item replace entity %player% armor.chest with minecraft:netherite_chestplate{Enchantments:[{id:\"minecraft:protection\",lvl:4s},{id:\"minecraft:unbreaking\",lvl:3s},{id:\"minecraft:mending\",lvl:1s}]}",
                        "item replace entity %player% armor.legs with minecraft:netherite_leggings{Enchantments:[{id:\"minecraft:protection\",lvl:4s},{id:\"minecraft:unbreaking\",lvl:3s},{id:\"minecraft:mending\",lvl:1s}]}",
                        "item replace entity %player% armor.feet with minecraft:netherite_boots{Enchantments:[{id:\"minecraft:protection\",lvl:4s},{id:\"minecraft:unbreaking\",lvl:3s},{id:\"minecraft:mending\",lvl:1s}]}",
                        "give %player% minecraft:netherite_sword{Enchantments:[{id:\"minecraft:sharpness\",lvl:5s},{id:\"minecraft:unbreaking\",lvl:3s},{id:\"minecraft:mending\",lvl:1s}]} %amount%",
                        "give %player% minecraft:bow{Enchantments:[{id:\"minecraft:power\",lvl:5s},{id:\"minecraft:infinity\",lvl:1s},{id:\"minecraft:unbreaking\",lvl:3s}]} 1",
                        "give %player% minecraft:arrow 16",
                        "give %player% minecraft:cooked_beef 20"
                ));

        // ======================================================================
        // 2. EVENTOS TROLL (rayos, TNT, trampas, inventario y efectos de cliente)
        // ======================================================================
        m.put("troll_rayo", ActionDef.create("Envió Rayo x%amount%")
                .defaultAmount(1)
                .repeatByAmount(true)
                .commands("execute at %player% run summon minecraft:lightning_bolt ~ ~ ~"));

        m.put("troll_tormenta", ActionDef.create("Invocó una Tormenta")
                .defaultAmount(3)
                .repeatByAmount(true)
                .commands(
                        "weather thunder 300",
                        "execute at %player% run summon minecraft:lightning_bolt %rx% %y% %rz%"
                ));

        m.put("troll_tnt", ActionDef.create("Envió TNT x%amount%")
                .defaultAmount(1)
                .repeatByAmount(true)
                .sound("minecraft:entity.tnt.primed", 1.2f, 1.0f)
                .commands("execute at %player% run summon minecraft:tnt ~ ~1 ~ {Fuse:45}"));

        m.put("troll_piso_tnt", ActionDef.create("Envió Piso de TNT")
                .defaultAmount(1)
                .sound("minecraft:entity.tnt.primed", 1.2f, 0.9f)
                .commands(
                        "execute at %player% run fill ~-1 ~-1 ~-1 ~1 ~-1 ~1 minecraft:tnt replace",
                        "execute at %player% run summon minecraft:tnt ~ ~1 ~ {Fuse:50}"
                ));

        m.put("troll_jaula_tnt", ActionDef.create("Envió Jaula de TNT")
                .defaultAmount(1)
                .sound("minecraft:entity.tnt.primed", 1.2f, 0.8f)
                .commands(
                        "execute at %player% run fill ~-2 ~-1 ~-2 ~2 ~3 ~2 minecraft:iron_bars hollow",
                        "execute at %player% run fill ~-2 ~-1 ~-2 ~2 ~-1 ~2 minecraft:obsidian",
                        "execute at %player% run fill ~-2 ~3 ~-2 ~2 ~3 ~2 minecraft:obsidian",
                        "execute at %player% run summon minecraft:tnt ~ ~1 ~ {Fuse:60}",
                        "execute at %player% run summon minecraft:tnt ~ ~1 ~ {Fuse:60}"
                ));

        m.put("troll_caer_al_vacio", ActionDef.create("Te mandó al Vacío")
                .defaultAmount(1)
                .sound("minecraft:entity.wither.break_block", 1.0f, 0.7f)
                .commands("execute at %player% run fill ~-1 -64 ~-1 ~1 ~-1 ~1 minecraft:air"));

        m.put("troll_vaciar_inventario", ActionDef.create("Vació tu inventario")
                .aliases("troll_vaciar")
                .defaultAmount(1)
                .sound("minecraft:entity.item.break", 1.0f, 0.8f)
                .commands("clear %player%"));

        m.put("troll_quitar_item_aleatorio", ActionDef.create("Te quitó un ítem aleatorio")
                .defaultAmount(1)
                .repeatByAmount(true)
                .builtin("quitar_item_aleatorio"));

        m.put("troll_quitar_armadura_aleatoria", ActionDef.create("Te quitó una pieza de armadura")
                .aliases("troll_quitar_pieza_armadura")
                .defaultAmount(1)
                .repeatByAmount(true)
                .builtin("quitar_armadura_aleatoria"));

        m.put("troll_fuego", ActionDef.create("Te prendió fuego")
                .defaultAmount(1)
                .sound("minecraft:item.flintandsteel.use", 1.0f, 1.0f)
                .commands("execute at %player% run setblock ~ ~ ~ minecraft:fire keep"));

        m.put("troll_ceguera", ActionDef.create("Ceguera (%amount%s)")
                .defaultAmount(15)
                .commands("effect give %player% minecraft:blindness %amount% 0"));

        m.put("troll_levitacion", ActionDef.create("Levitación (%amount%s)")
                .defaultAmount(10)
                .commands("effect give %player% minecraft:levitation %amount% 1"));

        m.put("troll_veneno", ActionDef.create("Veneno (%amount%s)")
                .defaultAmount(15)
                .commands("effect give %player% minecraft:poison %amount% 1"));

        m.put("troll_controles_invertidos", ActionDef.create("¡Controles Invertidos (%amount%s)!")
                .defaultAmount(15)
                .sound("minecraft:entity.witch.celebrate", 1.0f, 0.8f)
                .effect("INVERT_CONTROLS", "Controles Invertidos"));

        m.put("troll_sin_salto", ActionDef.create("¡Sin Saltar (%amount%s)!")
                .defaultAmount(15)
                .sound("minecraft:block.anvil.land", 0.8f, 0.7f)
                .effect("NO_JUMP", "Sin Salto"));

        m.put("troll_camara_invertida", ActionDef.create("¡Cámara Boca Abajo (%amount%s)!")
                .defaultAmount(15)
                .sound("minecraft:entity.enderman.teleport", 1.0f, 0.6f)
                .effect("UPSIDE_DOWN", "Cámara Invertida"));

        m.put("troll_temblor", ActionDef.create("¡Terremoto (%amount%s)!")
                .defaultAmount(8)
                .sound("minecraft:entity.generic.explode", 1.2f, 0.5f)
                .effect("CAMERA_SHAKE", "Terremoto"));

        m.put("troll_congelar", ActionDef.create("¡Congelado (%amount%s)!")
                .defaultAmount(15)
                .sound("minecraft:block.powder_snow.place", 1.2f, 0.8f)
                .effect("FROST_OVERLAY", "Congelado")
                .commands(
                        "effect give %player% minecraft:slowness %amount% 1",
                        "execute at %player% run particle minecraft:snowflake ~ ~1.5 ~ 2 1.5 2 0.05 80"
                ));

        m.put("troll_susto", ActionDef.create("¡SUSTO!")
                .defaultAmount(3)
                .sound("minecraft:entity.elder_guardian.curse", 1.3f, 0.7f)
                .effect("JUMPSCARE", "¡SUSTO!"));

        // ======================================================================
        // 3. INVOCAR TODAS LAS ENTIDADES VANILLA (invocar_<entidad>)
        // ======================================================================
        List<Identifier> vanillaEntities = getVanillaLivingEntities();
        for (Identifier id : vanillaEntities) {
            String path = id.getPath();
            String pretty = formatName(path);
            m.put("invocar_" + path, ActionDef.create("Invocó " + pretty + " x%amount%")
                    .defaultAmount(1)
                    .repeatByAmount(true)
                    .commands("execute at %player% run summon minecraft:" + path + " %rx% %y% %rz% {CustomName:'\"§e%donor%\"',CustomNameVisible:1b}"));
        }
        // Special vanilla variant: Charged Creeper
        m.put("invocar_creeper_cargado", ActionDef.create("Invocó Creeper Cargado x%amount%")
                .defaultAmount(1)
                .repeatByAmount(true)
                .commands("execute at %player% run summon minecraft:creeper %rx% %y% %rz% {powered:1b,CustomName:'\"§b%donor%\"',CustomNameVisible:1b}"));

        // ======================================================================
        // 4. INVASIÓN DE TODAS LAS ENTIDADES VANILLA (invasion_<entidad>)
        // ======================================================================
        for (Identifier id : vanillaEntities) {
            String path = id.getPath();
            String pretty = formatName(path);
            m.put("invasion_" + path, ActionDef.create("¡Invasión de " + pretty + " x%amount%!")
                    .defaultAmount(10)
                    .repeatByAmount(true)
                    .commands("execute at %player% run summon minecraft:" + path + " %rx% %y% %rz% {CustomName:'\"§c%donor%\"',CustomNameVisible:1b}"));
        }
        m.put("invasion_creeper_cargado", ActionDef.create("¡Invasión de Creeper Cargado x%amount%!")
                .defaultAmount(5)
                .repeatByAmount(true)
                .commands("execute at %player% run summon minecraft:creeper %rx% %y% %rz% {powered:1b,CustomName:'\"§b%donor%\"',CustomNameVisible:1b}"));

        // ======================================================================
        // 5. OTORGAR TODOS LOS MATERIALES / ÍTEMS VANILLA (otorgar_<material>)
        // ======================================================================
        List<Identifier> vanillaItems = new ArrayList<>();
        for (Identifier id : Registries.ITEM.getIds()) {
            if ("minecraft".equals(id.getNamespace()) && !"air".equals(id.getPath())) {
                vanillaItems.add(id);
            }
        }
        vanillaItems.sort(Comparator.comparing(Identifier::getPath));
        for (Identifier id : vanillaItems) {
            String path = id.getPath();
            String pretty = formatName(path);
            m.put("otorgar_" + path, ActionDef.create("Otorgó " + pretty + " x%amount%")
                    .defaultAmount(1)
                    .commands("give %player% minecraft:" + path + " %amount%"));
        }

        return m;
    }

    private static List<Identifier> getVanillaLivingEntities() {
        List<Identifier> list = new ArrayList<>();
        for (Identifier id : Registries.ENTITY_TYPE.getIds()) {
            if (!"minecraft".equals(id.getNamespace())) continue;
            EntityType<?> type = Registries.ENTITY_TYPE.get(id);
            if (type == EntityType.PLAYER) continue;
            SpawnGroup group = type.getSpawnGroup();
            boolean isLivingMisc = type == EntityType.IRON_GOLEM
                    || type == EntityType.SNOW_GOLEM
                    || type == EntityType.VILLAGER
                    || type == EntityType.WANDERING_TRADER
                    || type == EntityType.ENDER_DRAGON
                    || type == EntityType.WITHER
                    || type == EntityType.GIANT
                    || type == EntityType.ILLUSIONER;
            if (group != SpawnGroup.MISC || isLivingMisc) {
                list.add(id);
            }
        }
        list.sort(Comparator.comparing(Identifier::getPath));
        return list;
    }

    private static String formatName(String path) {
        String[] words = path.replace('_', ' ').split(" ");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }

    public static void save() {
        try {
            Files.createDirectories(ACTIONS_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(ACTIONS_PATH)) {
                GSON.toJson(PRIMARY_ACTIONS, MAP_TYPE, writer);
            }
        } catch (IOException e) {
            ZenithStreamMod.LOGGER.error("Failed to save zenithstream_actions.json", e);
        }
    }

    public static ActionDef find(String actionName) {
        if (actionName == null) return null;
        return LOOKUP_MAP.get(actionName.toLowerCase(Locale.ROOT).trim());
    }

    public static Set<String> getAllActionNames() {
        return Collections.unmodifiableSet(PRIMARY_ACTIONS.keySet());
    }

    public static int size() {
        return PRIMARY_ACTIONS.size();
    }
}
