package pe.net.zenith.streammod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class CustomActionsConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path ACTIONS_PATH = FabricLoader.getInstance().getConfigDir().resolve("zenithstream_actions.json");
    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, ActionDef>>() {}.getType();

    private static Map<String, ActionDef> PRIMARY_ACTIONS = new LinkedHashMap<>();
    private static Map<String, ActionDef> LOOKUP_MAP = new LinkedHashMap<>();

    public static class ActionDef {
        public List<String> aliases = new ArrayList<>();
        public String subtitle = "Envio un regalo";
        public String sound = "";
        public float soundVolume = 1.0f;
        public float soundPitch = 1.0f;
        public String effect = "";
        public int effectSeconds = 15;
        public String effectLabel = "";
        public String builtin = "";
        public List<String> commands = new ArrayList<>();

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

        public ActionDef sound(String id, float vol, float pitch) {
            this.sound = id;
            this.soundVolume = vol;
            this.soundPitch = pitch;
            return this;
        }

        public ActionDef effect(String id, int seconds, String label) {
            this.effect = id;
            this.effectSeconds = seconds;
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
                    ZenithStreamMod.LOGGER.info("Loaded {} actions ({} total keys/aliases) from zenithstream_actions.json",
                            PRIMARY_ACTIONS.size(), LOOKUP_MAP.size());
                    return;
                }
            } catch (Exception e) {
                ZenithStreamMod.LOGGER.error("Failed to read zenithstream_actions.json", e);
            }
        }
        rebuildMaps(createDefaultActions());
        save();
        ZenithStreamMod.LOGGER.info("Generated default zenithstream_actions.json with {} editable actions", PRIMARY_ACTIONS.size());
    }

    private static void rebuildMaps(Map<String, ActionDef> source) {
        Map<String, ActionDef> primary = new LinkedHashMap<>();
        Map<String, ActionDef> lookup = new LinkedHashMap<>();
        for (Map.Entry<String, ActionDef> entry : source.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            String key = entry.getKey().toLowerCase(Locale.ROOT).trim();
            ActionDef def = entry.getValue();
            if (def.aliases == null) def.aliases = new ArrayList<>();
            if (def.commands == null) def.commands = new ArrayList<>();
            primary.put(key, def);
            lookup.put(key, def);
            for (String alias : def.aliases) {
                if (alias != null && !alias.isBlank()) {
                    lookup.put(alias.toLowerCase(Locale.ROOT).trim(), def);
                }
            }
        }
        PRIMARY_ACTIONS = primary;
        LOOKUP_MAP = lookup;
    }

    public static Map<String, ActionDef> createDefaultActions() {
        Map<String, ActionDef> m = new LinkedHashMap<>();

        // --- EVENTOS INTERACTIVOS DE STREAM ---
        m.put("likes", ActionDef.create("Ha enviado likes")
                .sound("minecraft:entity.experience_orb.pickup", 1.0f, 1.2f)
                .commands("effect give %player% minecraft:regeneration 3 0"));

        m.put("capibara", ActionDef.create("Envio un Capibara")
                .commands("summon minecraft:piglin %x% %y% %z% {CustomName:'\"§6%donor%\"',CustomNameVisible:1b}"));

        m.put("rosa", ActionDef.create("Envio Rosa")
                .aliases("rosa_blanca", "rosa blanca")
                .commands("give %player% minecraft:totem_of_undying 1"));

        m.put("siguio", ActionDef.create("Siguio al Creador")
                .aliases("follow")
                .sound("minecraft:ui.toast.challenge_complete", 1.0f, 1.4f)
                .commands("give %player% minecraft:golden_apple 1"));

        m.put("compartio", ActionDef.create("Compartio el live")
                .aliases("share")
                .sound("minecraft:entity.player.levelup", 0.8f, 1.5f)
                .commands("give %player% minecraft:oak_planks 16"));

        m.put("super_fans", ActionDef.create("Se unio al super de Fans")
                .aliases("superfans")
                .sound("minecraft:ui.toast.challenge_complete", 1.0f, 1.0f)
                .commands(
                        "give %player% minecraft:enchanted_golden_apple 2",
                        "effect give %player% minecraft:speed 30 0"
                ));

        m.put("sub", ActionDef.create("Acaba de Suscribirse")
                .aliases("suscribirse")
                .sound("minecraft:ui.toast.challenge_complete", 1.0f, 1.2f)
                .builtin("equipo_avanzado"));

        m.put("miembro", ActionDef.create("Se volvio Miembro")
                .sound("minecraft:ui.toast.challenge_complete", 1.0f, 1.0f)
                .commands(
                        "effect give %player% minecraft:resistance 60 1",
                        "give %player% minecraft:enchanted_golden_apple 3"
                ));

        m.put("kicks", ActionDef.create("Envio Kicks")
                .builtin("rayo_visual"));

        m.put("bits", ActionDef.create("Envio Bits")
                .sound("minecraft:entity.player.levelup", 1.0f, 1.0f)
                .commands("give %player% minecraft:diamond 5"));

        // --- RECURSOS Y EQUIPAMIENTO ---
        m.put("tablones", ActionDef.create("Envio Tablones")
                .commands("give %player% minecraft:oak_planks 64"));

        m.put("totems", ActionDef.create("Envio un Totem")
                .commands("give %player% minecraft:totem_of_undying 1"));

        m.put("inicio", ActionDef.create("Kit de Inicio (64 Totems)")
                .commands("give %player% minecraft:totem_of_undying 64"));

        m.put("manzanas", ActionDef.create("Envio Manzanas Doradas")
                .commands("give %player% minecraft:enchanted_golden_apple 2"));

        m.put("equipo", ActionDef.create("Envio Equipo de Diamante")
                .aliases("eres_increible", "eres increíble")
                .builtin("equipo"));

        m.put("equipo_avanzado", ActionDef.create("Envio Equipo Avanzado")
                .aliases("corazon_coreano", "corazón coreano")
                .builtin("equipo_avanzado"));

        // --- INVOCACIONES INDIVIDUALES ---
        addMobAction(m, "invocar_zombie", "Invoco un Zombie", "minecraft:zombie", "zombie");
        addMobAction(m, "invocar_piglin", "Invoco un Piglin", "minecraft:piglin", "piglin");
        addMobAction(m, "invocar_esqueleto", "Invoco un Esqueleto", "minecraft:skeleton", "esqueleto", "skeleton");
        addMobAction(m, "invocar_creeper", "Invoco un Creeper", "minecraft:creeper", "creeper");
        addMobAction(m, "invocar_warden", "Invoco un Warden", "minecraft:warden", "warden");
        addMobAction(m, "invocar_wither", "Invoco un Wither", "minecraft:wither", "wither");
        addMobAction(m, "invocar_wither_esqueleto", "Invoco un Wither Esqueleto", "minecraft:wither_skeleton", "wither_esqueleto");
        addMobAction(m, "invocar_aldeano", "Invoco un Aldeano", "minecraft:villager", "aldeano", "villager");
        addMobAction(m, "invocar_oveja", "Invoco una Oveja", "minecraft:sheep", "oveja", "sheep");
        addMobAction(m, "invocar_ahogado", "Invoco un Ahogado", "minecraft:drowned", "ahogado", "drowned");
        addMobAction(m, "invocar_vindicador", "Invoco un Vindicador", "minecraft:vindicator", "vindicador", "vindicator");
        addMobAction(m, "invocar_bruja", "Invoco una Bruja", "minecraft:witch", "bruja", "witch");
        addMobAction(m, "invocar_piglin_bruto", "Invoco un Piglin Bruto", "minecraft:piglin_brute", "piglin_bruto");
        addMobAction(m, "invocar_blaze", "Invoco un Blaze", "minecraft:blaze", "blaze");
        addMobAction(m, "invocar_ghast", "Invoco un Ghast", "minecraft:ghast", "ghast");
        addMobAction(m, "invocar_enderman", "Invoco un Enderman", "minecraft:enderman", "enderman");

        m.put("invocar_creeper_cargado", ActionDef.create("Invoco un Creeper Cargado")
                .aliases("creeper_cargado")
                .commands("summon minecraft:creeper %x% %y% %z% {powered:1b,CustomName:'\"§b%donor%\"',CustomNameVisible:1b}"));

        m.put("invocar_rayo", ActionDef.create("Envio un Rayo")
                .aliases("rayo")
                .commands("summon minecraft:lightning_bolt %x% %y% %z%"));

        m.put("invocar_tormenta", ActionDef.create("Invoco una Tormenta")
                .aliases("tormenta")
                .commands(
                        "weather thunder 300",
                        "summon minecraft:lightning_bolt %x% %y% %z%"
                ));

        // --- CAOS Y TRAMPAS ---
        m.put("tnt", ActionDef.create("Envio una TNT")
                .aliases("pop")
                .sound("minecraft:entity.tnt.primed", 1.2f, 1.0f)
                .commands("summon minecraft:tnt %x% %y% %z% {Fuse:45}"));

        m.put("piso_tnt", ActionDef.create("Envio Piso de TNT")
                .aliases("globos")
                .builtin("piso_tnt"));

        m.put("jaula_tnt", ActionDef.create("Envio Jaula de TNT")
                .aliases("corazon_con_las_manos", "corazón con las manos")
                .builtin("jaula_tnt"));

        m.put("caer_al_vacio", ActionDef.create("Te mando al Vacio")
                .aliases("vacio")
                .builtin("caer_al_vacio"));

        m.put("vaciar", ActionDef.create("Vacio tu inventario")
                .commands("clear %player%"));

        m.put("quitar_item_aleatorio", ActionDef.create("Te quito un item")
                .aliases("quitar_item", "quitar_armadura_aleatoria")
                .builtin("quitar_item_aleatorio"));

        m.put("expulsar", ActionDef.create("Te lanzo por los aires")
                .builtin("expulsar"));

        m.put("reinicio", ActionDef.create("Reinicio activado")
                .aliases("reset", "reiniciar")
                .builtin("reinicio"));

        // --- INVASIONES MASIVAS ---
        m.put("invasion_zombies", ActionDef.create("Invasion de Zombies")
                .aliases("invasion", "collar_de_amistad", "collar de amistad")
                .builtin("invasion_zombies"));

        m.put("invasion_esqueletos", ActionDef.create("Invasion de Esqueletos")
                .aliases("perfume")
                .builtin("invasion_esqueletos"));

        m.put("invasion_piglins", ActionDef.create("Invasion de Piglins")
                .builtin("invasion_piglins"));

        m.put("invasion_ghast", ActionDef.create("Invasion de Ghasts")
                .aliases("corazones")
                .builtin("invasion_ghast"));

        m.put("invasion_blaze", ActionDef.create("Invasion de Blazes")
                .aliases("gorra")
                .builtin("invasion_blaze"));

        m.put("invasion_warden", ActionDef.create("Invasion de Wardens")
                .aliases("corgi")
                .builtin("invasion_warden"));

        // --- ALIADOS ---
        m.put("npc_ayuda", ActionDef.create("Envio un Guardian Aliado")
                .commands("summon minecraft:iron_golem %x% %y% %z% {CustomName:'\"§aGuardian de %donor%\"',CustomNameVisible:1b}"));

        m.put("npc_ayudita", ActionDef.create("Envio un Golem de Nieve")
                .aliases("quiereme", "quiéreme")
                .commands(
                        "summon minecraft:snow_golem %x% %y% %z% {CustomName:'\"§bAyudante de %donor%\"',CustomNameVisible:1b}",
                        "summon minecraft:snow_golem %x% %y% %z% {CustomName:'\"§bAyudante de %donor%\"',CustomNameVisible:1b}"
                ));

        // --- EFECTOS EXCLUSIVOS DE CLIENTE (MOD) ---
        m.put("controles_invertidos", ActionDef.create("¡Controles Invertidos (15s)!")
                .aliases("invertir_controles", "troll_controles")
                .sound("minecraft:entity.witch.celebrate", 1.0f, 0.8f)
                .effect("INVERT_CONTROLS", 15, "Controles Invertidos"));

        m.put("sin_salto", ActionDef.create("¡Sin Saltar (15s)!")
                .aliases("no_saltar", "sin_saltar")
                .sound("minecraft:block.anvil.land", 0.8f, 0.7f)
                .effect("NO_JUMP", 15, "Sin Salto"));

        m.put("camara_invertida", ActionDef.create("¡Cámara Boca Abajo (15s)!")
                .aliases("camara_al_reves", "boca_abajo")
                .sound("minecraft:entity.enderman.teleport", 1.0f, 0.6f)
                .effect("UPSIDE_DOWN", 15, "Cámara Invertida"));

        m.put("temblor", ActionDef.create("¡TERREMOTO!")
                .aliases("terremoto", "shake")
                .sound("minecraft:entity.generic.explode", 1.2f, 0.5f)
                .effect("CAMERA_SHAKE", 8, "Terremoto"));

        m.put("congelar", ActionDef.create("¡Congelamiento Navideño (15s)!")
                .aliases("escarcha", "hielo_navidad", "ventisca")
                .sound("minecraft:block.powder_snow.place", 1.2f, 0.8f)
                .effect("FROST_OVERLAY", 15, "Tormenta de Hielo")
                .builtin("nieve")
                .commands("effect give %player% minecraft:slowness 15 1"));

        m.put("susto", ActionDef.create("¡BUUUU!")
                .aliases("jumpscare")
                .sound("minecraft:entity.elder_guardian.curse", 1.3f, 0.7f)
                .effect("JUMPSCARE", 3, "¡SUSTO!"));

        // --- ESPECIAL NAVIDAD Y MODS ---
        m.put("lluvia_regalos", ActionDef.create("¡Lluvia Navideña de Regalos!")
                .aliases("regalos_navidad", "navidad", "fuegos_artificiales")
                .builtin("fuegos_navidad")
                .commands(
                        "give %player% minecraft:totem_of_undying 2",
                        "give %player% minecraft:golden_apple 2",
                        "give %player% minecraft:cookie 8"
                ));

        m.put("invocar_krampus", ActionDef.create("¡INVOCÓ A KRAMPUS!")
                .aliases("krampus", "boss_navidad", "navidad_boss")
                .sound("minecraft:entity.wither.spawn", 0.9f, 0.7f)
                .effect("CAMERA_SHAKE", 3, "¡Krampus!")
                .builtin("krampus"));

        m.put("invocar_rey_hielo", ActionDef.create("¡INVOCÓ AL REY DE HIELO!")
                .aliases("snow_king", "rey_hielo", "frostmaw")
                .sound("minecraft:entity.wither.spawn", 0.9f, 1.2f)
                .effect("FROST_OVERLAY", 10, "Rey de Hielo")
                .builtin("snow_king"));

        m.put("invocar_jengibre", ActionDef.create("¡Jefe Navideño Invocado!")
                .aliases("gingerbread", "jengibre", "grinch")
                .builtin("gingerbread"));

        m.put("gigante", ActionDef.create("¡Modo Gigante (20s)!")
                .builtin("gigante"));

        m.put("enano", ActionDef.create("¡Modo Diminuto (20s)!")
                .aliases("pequeno", "chiquito")
                .builtin("enano"));

        m.put("tamano_normal", ActionDef.create("Tamaño Normal")
                .aliases("normal")
                .builtin("tamano_normal"));

        return m;
    }

    private static void addMobAction(Map<String, ActionDef> map, String key, String subtitle, String entityId, String... aliases) {
        map.put(key, ActionDef.create(subtitle)
                .aliases(aliases)
                .commands("summon " + entityId + " %x% %y% %z% {CustomName:'\"§e%donor%\"',CustomNameVisible:1b}"));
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

    public static Set<String> getAllLookupKeys() {
        return Collections.unmodifiableSet(LOOKUP_MAP.keySet());
    }

    public static int size() {
        return PRIMARY_ACTIONS.size();
    }
}
