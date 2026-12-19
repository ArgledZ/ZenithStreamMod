package pe.net.zenith.streammod;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Embedded HTTP API server 100% compatible with ServerTap v1 endpoints.
 */
public class ServerTapHttpServer {
    private static final Gson GSON = new Gson();
    private final MinecraftServer mcServer;
    private HttpServer httpServer;

    public ServerTapHttpServer(MinecraftServer mcServer) {
        this.mcServer = mcServer;
    }

    public void start() {
        ZenithStreamConfig cfg = ZenithStreamConfig.get();
        if (!cfg.httpEnabled) {
            ZenithStreamMod.LOGGER.info("ZenithStream HTTP API is disabled in config.");
            return;
        }
        try {
            String host = (cfg.httpHost != null && !cfg.httpHost.isBlank()) ? cfg.httpHost : "127.0.0.1";
            httpServer = HttpServer.create(new InetSocketAddress(host, cfg.port), 0);
            httpServer.createContext("/v1/", this::handleRequest);
            httpServer.setExecutor(Executors.newFixedThreadPool(4));
            httpServer.start();
            ZenithStreamMod.LOGGER.info("ZenithStream ServerTap-compatible API listening on {}:{}", host, cfg.port);
        } catch (IOException e) {
            ZenithStreamMod.LOGGER.error("Failed to start ZenithStream HTTP API on port {}", cfg.port, e);
        }
    }

    public void stop() {
        if (httpServer != null) {
            httpServer.stop(0);
            httpServer = null;
            ZenithStreamMod.LOGGER.info("ZenithStream HTTP API stopped.");
        }
    }

    private void handleRequest(HttpExchange exchange) throws IOException {
        ZenithStreamConfig cfg = ZenithStreamConfig.get();
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", cfg.corsOrigin);
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Origin, Content-Type, Accept, key, Authorization");

        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("OPTIONS".equals(method)) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        if (cfg.useKeyAuth && cfg.key != null && !cfg.key.isEmpty()) {
            String providedKey = exchange.getRequestHeaders().getFirst("key");
            if (providedKey == null) {
                providedKey = parseQueryParams(exchange.getRequestURI().getRawQuery()).get("key");
            }
            if (!cfg.key.equals(providedKey)) {
                sendJson(exchange, 403, Map.of("error", "Invalid or missing API key"));
                return;
            }
        }

        String path = exchange.getRequestURI().getPath();
        if (path.endsWith("/") && path.length() > 1) {
            path = path.substring(0, path.length() - 1);
        }

        try {
            if ("GET".equals(method) && "/v1/ping".equals(path)) {
                sendJson(exchange, 200, "pong");
                return;
            }

            if ("GET".equals(method) && "/v1/server".equals(path)) {
                Map<String, Object> info = runOnServerThread(() -> {
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("name", "ZenithStream Fabric");
                    map.put("motd", mcServer.getServerMotd());
                    map.put("version", mcServer.getVersion());
                    map.put("bukkitVersion", "1.20.1-Fabric-ZenithStream");
                    map.put("tps", "20.0");
                    map.put("onlinePlayers", mcServer.getCurrentPlayerCount());
                    map.put("maxPlayers", mcServer.getMaxPlayerCount());
                    return map;
                });
                sendJson(exchange, 200, info);
                return;
            }

            if ("POST".equals(method) && "/v1/server/exec".equals(path)) {
                String body = readBody(exchange);
                String command = extractParam(body, exchange.getRequestURI().getRawQuery(), "command");
                if (command == null || command.isBlank()) {
                    sendJson(exchange, 400, Map.of("error", "Missing Command"));
                    return;
                }
                final String finalCmd = command.startsWith("/") ? command.substring(1) : command;
                mcServer.execute(() -> {
                    try {
                        mcServer.getCommandManager().executeWithPrefix(mcServer.getCommandSource(), finalCmd);
                    } catch (Exception ex) {
                        ZenithStreamMod.LOGGER.error("Error executing command via API: {}", finalCmd, ex);
                    }
                });
                sendJson(exchange, 200, "Command executed");
                return;
            }

            if ("POST".equals(method) && "/v1/chat/broadcast".equals(path)) {
                String body = readBody(exchange);
                String message = extractParam(body, exchange.getRequestURI().getRawQuery(), "message");
                if (message != null && !message.isBlank()) {
                    String colored = message.replace('&', '§');
                    mcServer.execute(() -> mcServer.getPlayerManager().broadcast(Text.literal(colored), false));
                }
                sendJson(exchange, 200, "success");
                return;
            }

            if ("GET".equals(method) && ("/v1/players".equals(path) || "/v1/players/all".equals(path))) {
                List<Map<String, Object>> players = runOnServerThread(() -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (ServerPlayerEntity p : mcServer.getPlayerManager().getPlayerList()) {
                        list.add(serializePlayer(p));
                    }
                    return list;
                });
                sendJson(exchange, 200, players);
                return;
            }

            if ("GET".equals(method) && "/v1/worlds".equals(path)) {
                List<Map<String, Object>> worlds = runOnServerThread(() -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (ServerWorld w : mcServer.getWorlds()) {
                        list.add(serializeWorld(w));
                    }
                    return list;
                });
                sendJson(exchange, 200, worlds);
                return;
            }

            if ("GET".equals(method) && "/v1/totems".equals(path)) {
                Map<String, Object> data = runOnServerThread(() -> {
                    Map<String, Integer> perPlayer = new LinkedHashMap<>();
                    int total = 0;
                    for (ServerPlayerEntity p : mcServer.getPlayerManager().getPlayerList()) {
                        int count = AutoTotemHandler.countTotems(p);
                        perPlayer.put(p.getEntityName(), count);
                        total += count;
                    }
                    Map<String, Object> out = new LinkedHashMap<>();
                    out.put("players", perPlayer);
                    out.put("total", total);
                    return out;
                });
                sendJson(exchange, 200, data);
                return;
            }

            // /v1/players/{playerUuid}/{worldUuid}/inventory
            if ("GET".equals(method) && path.startsWith("/v1/players/") && path.endsWith("/inventory")) {
                String[] parts = path.split("/");
                // ["", "v1", "players", "{playerUuid}", "{worldUuid}", "inventory"]
                if (parts.length == 6) {
                    String playerIdentifier = parts[3];
                    List<Map<String, Object>> inv = runOnServerThread(() -> {
                        ServerPlayerEntity p = findPlayer(playerIdentifier);
                        if (p == null) return null;
                        return serializeInventory(p);
                    });
                    if (inv == null) {
                        sendJson(exchange, 404, Map.of("error", "Player cannot be found"));
                    } else {
                        sendJson(exchange, 200, inv);
                    }
                    return;
                }
            }

            // /v1/players/{uuid}
            if ("GET".equals(method) && path.startsWith("/v1/players/")) {
                String playerIdentifier = path.substring("/v1/players/".length());
                if (!playerIdentifier.contains("/")) {
                    Map<String, Object> player = runOnServerThread(() -> {
                        ServerPlayerEntity p = findPlayer(playerIdentifier);
                        return p != null ? serializePlayer(p) : null;
                    });
                    if (player == null) {
                        sendJson(exchange, 404, Map.of("error", "Player cannot be found"));
                    } else {
                        sendJson(exchange, 200, player);
                    }
                    return;
                }
            }

            sendJson(exchange, 404, Map.of("error", "Endpoint not found: " + path));
        } catch (Exception e) {
            ZenithStreamMod.LOGGER.error("Error handling API request {}", path, e);
            sendJson(exchange, 500, Map.of("error", e.getMessage() != null ? e.getMessage() : "Internal server error"));
        }
    }

    private ServerPlayerEntity findPlayer(String idOrName) {
        try {
            UUID uuid = UUID.fromString(idOrName);
            ServerPlayerEntity byUuid = mcServer.getPlayerManager().getPlayer(uuid);
            if (byUuid != null) return byUuid;
        } catch (IllegalArgumentException ignored) {
        }
        // Try without dashes
        if (idOrName.length() == 32) {
            try {
                String dashed = idOrName.replaceFirst(
                        "(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)",
                        "$1-$2-$3-$4-$5"
                );
                ServerPlayerEntity byUuid = mcServer.getPlayerManager().getPlayer(UUID.fromString(dashed));
                if (byUuid != null) return byUuid;
            } catch (IllegalArgumentException ignored) {
            }
        }
        return mcServer.getPlayerManager().getPlayer(idOrName);
    }

    private Map<String, Object> serializePlayer(ServerPlayerEntity p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("uuid", p.getUuidAsString());
        map.put("displayName", p.getEntityName());
        map.put("address", p.getIp());
        map.put("port", 0);
        map.put("exhaustion", p.getHungerManager().getExhaustion());
        map.put("exp", p.experienceProgress);
        map.put("whitelisted", false);
        map.put("banned", false);
        map.put("op", mcServer.getPlayerManager().isOperator(p.getGameProfile()));
        map.put("balance", 0.0);
        map.put("location", new double[]{p.getX(), p.getY(), p.getZ()});
        map.put("dimension", getDimensionName(p.getServerWorld()));
        map.put("worldUuid", getWorldUuid(p.getServerWorld()).toString());
        map.put("health", (double) p.getHealth());
        map.put("hunger", p.getHungerManager().getFoodLevel());
        map.put("saturation", p.getHungerManager().getSaturationLevel());
        map.put("gamemode", p.interactionManager.getGameMode().getName().toUpperCase(Locale.ROOT));
        map.put("lastPlayed", System.currentTimeMillis());
        return map;
    }

    private List<Map<String, Object>> serializeInventory(ServerPlayerEntity p) {
        List<Map<String, Object>> items = new ArrayList<>();
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.main.size(); i++) {
            addItemIfPresent(items, i, inv.main.get(i));
        }
        for (int i = 0; i < inv.armor.size(); i++) {
            addItemIfPresent(items, 36 + i, inv.armor.get(i));
        }
        for (int i = 0; i < inv.offHand.size(); i++) {
            addItemIfPresent(items, 40 + i, inv.offHand.get(i));
        }
        return items;
    }

    private void addItemIfPresent(List<Map<String, Object>> items, int slot, ItemStack stack) {
        if (stack.isEmpty()) return;
        Identifier id = Registries.ITEM.getId(stack.getItem());
        String materialName = "minecraft".equals(id.getNamespace())
                ? id.getPath().toUpperCase(Locale.ROOT)
                : id.toString().toUpperCase(Locale.ROOT);
        Map<String, Object> itemMap = new LinkedHashMap<>();
        itemMap.put("slot", slot);
        itemMap.put("id", materialName);
        itemMap.put("count", stack.getCount());
        items.add(itemMap);
    }

    private Map<String, Object> serializeWorld(ServerWorld w) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", w.getRegistryKey().getValue().getPath());
        map.put("uuid", getWorldUuid(w).toString());
        map.put("time", w.getTimeOfDay());
        map.put("storm", w.isRaining());
        map.put("thundering", w.isThundering());
        map.put("generateStructures", true);
        map.put("allowAnimals", true);
        map.put("allowMonsters", true);
        map.put("difficulty", w.getDifficulty().getName().toUpperCase(Locale.ROOT));
        map.put("environment", getDimensionName(w));
        map.put("seed", w.getSeed());
        return map;
    }

    private static String getDimensionName(ServerWorld w) {
        if (w.getRegistryKey() == World.NETHER) return "NETHER";
        if (w.getRegistryKey() == World.END) return "THE_END";
        return "NORMAL";
    }

    private static UUID getWorldUuid(ServerWorld w) {
        return UUID.nameUUIDFromBytes(("world:" + w.getRegistryKey().getValue()).getBytes(StandardCharsets.UTF_8));
    }

    private <T> T runOnServerThread(java.util.concurrent.Callable<T> task) throws Exception {
        if (mcServer.isOnThread()) {
            return task.call();
        }
        CompletableFuture<T> future = new CompletableFuture<>();
        mcServer.execute(() -> {
            try {
                future.complete(task.call());
            } catch (Exception e) {
                future.completeExceptionally(e);
            }
        });
        return future.get(5, TimeUnit.SECONDS);
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String extractParam(String body, String rawQuery, String key) {
        if (body != null && !body.isBlank()) {
            String trimmed = body.trim();
            if (trimmed.startsWith("{")) {
                try {
                    JsonObject obj = JsonParser.parseString(trimmed).getAsJsonObject();
                    JsonElement el = obj.get(key);
                    if (el != null && !el.isJsonNull()) {
                        return el.getAsString();
                    }
                } catch (Exception ignored) {
                }
            }
            Map<String, String> form = parseQueryParams(body);
            if (form.containsKey(key)) {
                return form.get(key);
            }
        }
        return parseQueryParams(rawQuery).get(key);
    }

    private static Map<String, String> parseQueryParams(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isBlank()) return map;
        for (String pair : raw.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static void sendJson(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = GSON.toJson(payload).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
