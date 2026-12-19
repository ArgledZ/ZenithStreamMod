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
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path ACTIONS_PATH = FabricLoader.getInstance().getConfigDir().resolve("zenithstream_actions.json");
    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, ActionDef>>() {}.getType();

    private static Map<String, ActionDef> ACTIONS = new LinkedHashMap<>();

    public static class ActionDef {
        public String subtitle = "Envio un regalo";
        public String effect = "";
        public int effectSeconds = 15;
        public String effectLabel = "";
        public List<String> commands = new ArrayList<>();
    }

    public static void load() {
        if (Files.exists(ACTIONS_PATH)) {
            try (Reader reader = Files.newBufferedReader(ACTIONS_PATH)) {
                Map<String, ActionDef> loaded = GSON.fromJson(reader, MAP_TYPE);
                if (loaded != null) {
                    Map<String, ActionDef> normalized = new LinkedHashMap<>();
                    for (Map.Entry<String, ActionDef> entry : loaded.entrySet()) {
                        if (entry.getKey() != null && entry.getValue() != null) {
                            normalized.put(entry.getKey().toLowerCase(Locale.ROOT).trim(), entry.getValue());
                        }
                    }
                    ACTIONS = normalized;
                    ZenithStreamMod.LOGGER.info("Loaded {} custom actions from zenithstream_actions.json", ACTIONS.size());
                    return;
                }
            } catch (Exception e) {
                ZenithStreamMod.LOGGER.error("Failed to read zenithstream_actions.json", e);
            }
        }
        ACTIONS = createDefaults();
        save();
    }

    private static Map<String, ActionDef> createDefaults() {
        Map<String, ActionDef> defaults = new LinkedHashMap<>();

        ActionDef navidad = new ActionDef();
        navidad.subtitle = "¡Regalo Navideño Custom!";
        navidad.effect = "FROST_OVERLAY";
        navidad.effectSeconds = 10;
        navidad.effectLabel = "Brisa Navideña";
        navidad.commands = Arrays.asList(
                "give %player% minecraft:totem_of_undying 2",
                "give %player% minecraft:cookie 8",
                "summon minecraft:snow_golem %x% %y% %z% {CustomName:'\"§b%donor%\"',CustomNameVisible:1b}"
        );
        defaults.put("ejemplo_navidad", navidad);

        ActionDef troll = new ActionDef();
        troll.subtitle = "¡Caos Personalizado!";
        troll.effect = "INVERT_CONTROLS";
        troll.effectSeconds = 12;
        troll.effectLabel = "Controles Locos";
        troll.commands = Arrays.asList(
                "summon minecraft:creeper %x% %y% %z% {CustomName:'\"§a%donor%\"',CustomNameVisible:1b}",
                "effect give %player% minecraft:glowing 15 0"
        );
        defaults.put("ejemplo_troll", troll);

        return defaults;
    }

    public static void save() {
        try {
            Files.createDirectories(ACTIONS_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(ACTIONS_PATH)) {
                GSON.toJson(ACTIONS, MAP_TYPE, writer);
            }
        } catch (IOException e) {
            ZenithStreamMod.LOGGER.error("Failed to save zenithstream_actions.json", e);
        }
    }

    public static ActionDef find(String actionName) {
        if (actionName == null) return null;
        return ACTIONS.get(actionName.toLowerCase(Locale.ROOT).trim());
    }

    public static int size() {
        return ACTIONS.size();
    }
}
