package pe.net.zenith.streammod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ZenithStreamConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("zenithstream.json");
    private static ZenithStreamConfig INSTANCE;

    public boolean httpEnabled = true;
    public String httpHost = "127.0.0.1";
    public int port = 3456;
    public boolean useKeyAuth = true;
    public String key = "change-this-secret-key";
    public String corsOrigin = "*";
    public boolean autoTotemEnabled = true;
    public int totemMaxStackSize = 64;
    public boolean allowAllWorlds = true;
    public List<String> allowedWorlds = new ArrayList<>();

    public static ZenithStreamConfig get() {
        if (INSTANCE == null) {
            load();
        }
        return INSTANCE;
    }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                ZenithStreamConfig loaded = GSON.fromJson(reader, ZenithStreamConfig.class);
                if (loaded != null) {
                    INSTANCE = loaded;
                    if (INSTANCE.allowedWorlds == null) {
                        INSTANCE.allowedWorlds = new ArrayList<>();
                    }
                    return;
                }
            } catch (Exception e) {
                ZenithStreamMod.LOGGER.error("Failed to read zenithstream.json, using defaults", e);
            }
        }
        INSTANCE = new ZenithStreamConfig();
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (IOException e) {
            ZenithStreamMod.LOGGER.error("Failed to save zenithstream.json", e);
        }
    }
}
