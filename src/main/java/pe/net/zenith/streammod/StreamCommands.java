package pe.net.zenith.streammod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class StreamCommands {
    private static final List<String> CLIENT_EFFECTS = Arrays.asList(
            "INVERT_CONTROLS", "NO_JUMP", "UPSIDE_DOWN", "CAMERA_SHAKE", "FROST_OVERLAY", "JUMPSCARE"
    );

    private static final SuggestionProvider<ServerCommandSource> ACTION_SUGGESTIONS =
            (ctx, builder) -> CommandSource.suggestMatching(CustomActionsConfig.getAllActionNames(), builder);

    private static final SuggestionProvider<ServerCommandSource> EFFECT_SUGGESTIONS =
            (ctx, builder) -> CommandSource.suggestMatching(CLIENT_EFFECTS, builder);

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            registerZsCommand(dispatcher);
            registerZsRandomCommand(dispatcher);
            registerUtilityCommands(dispatcher);
        });
    }

    private static void registerZsCommand(CommandDispatcher<ServerCommandSource> dispatcher) {
        // /zs <accion> <jugador> [nombre con emojis/espacios] [cantidad opcional al final]
        dispatcher.register(CommandManager.literal("zs")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("accion", StringArgumentType.word())
                        .suggests(ACTION_SUGGESTIONS)
                        .executes(ctx -> {
                            ServerPlayerEntity self = ctx.getSource().getPlayer();
                            if (self == null) {
                                ctx.getSource().sendError(Text.literal("Uso: /zs <accion> <jugador> [nombre] [cantidad]"));
                                return 0;
                            }
                            return executeAction(ctx.getSource(), StringArgumentType.getString(ctx, "accion"), self, "Viewer", null);
                        })
                        .then(CommandManager.argument("jugador", EntityArgumentType.player())
                                .executes(ctx -> executeAction(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "accion"),
                                        EntityArgumentType.getPlayer(ctx, "jugador"),
                                        "Viewer",
                                        null
                                ))
                                .then(CommandManager.argument("nombre_y_cantidad", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            ParsedTail tail = parseDonorAndAmount(StringArgumentType.getString(ctx, "nombre_y_cantidad"));
                                            return executeAction(
                                                    ctx.getSource(),
                                                    StringArgumentType.getString(ctx, "accion"),
                                                    EntityArgumentType.getPlayer(ctx, "jugador"),
                                                    tail.donor,
                                                    tail.amount
                                            );
                                        })))));
    }

    private static void registerZsRandomCommand(CommandDispatcher<ServerCommandSource> dispatcher) {
        // /zsrandom <accion> [nombre con emojis/espacios] [cantidad opcional al final]
        dispatcher.register(CommandManager.literal("zsrandom")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("accion", StringArgumentType.word())
                        .suggests(ACTION_SUGGESTIONS)
                        .executes(ctx -> executeRandom(ctx.getSource(), StringArgumentType.getString(ctx, "accion"), "Viewer", null))
                        .then(CommandManager.argument("nombre_y_cantidad", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    ParsedTail tail = parseDonorAndAmount(StringArgumentType.getString(ctx, "nombre_y_cantidad"));
                                    return executeRandom(
                                            ctx.getSource(),
                                            StringArgumentType.getString(ctx, "accion"),
                                            tail.donor,
                                            tail.amount
                                    );
                                }))));
    }

    private record ParsedTail(String donor, Integer amount) {}

    /**
     * Parses greedy trailing input supporting emojis, spaces, symbols, and an optional trailing integer amount.
     * Examples:
     *  - "Juan"                  -> donor="Juan", amount=null
     *  - "Juan 5"                -> donor="Juan", amount=5
     *  - "🎁 ZenithTester 🎁"     -> donor="🎁 ZenithTester 🎁", amount=null
     *  - "🎁 ZenithTester 🎁 3"   -> donor="🎁 ZenithTester 🎁", amount=3
     *  - "5"                     -> donor="Viewer", amount=5
     */
    private static ParsedTail parseDonorAndAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            return new ParsedTail("Viewer", null);
        }
        String trimmed = raw.trim();
        // Pure positive integer -> treat as amount with default donor
        Integer wholeAmount = tryParsePositiveAmount(trimmed);
        if (wholeAmount != null) {
            return new ParsedTail("Viewer", wholeAmount);
        }
        int lastSpace = trimmed.lastIndexOf(' ');
        if (lastSpace > 0) {
            String possibleAmount = trimmed.substring(lastSpace + 1).trim();
            Integer parsed = tryParsePositiveAmount(possibleAmount);
            if (parsed != null) {
                String donorPart = trimmed.substring(0, lastSpace).trim();
                return new ParsedTail(donorPart.isEmpty() ? "Viewer" : donorPart, parsed);
            }
        }
        return new ParsedTail(trimmed, null);
    }

    private static Integer tryParsePositiveAmount(String token) {
        if (token.isEmpty() || token.length() > 4) return null;
        for (int i = 0; i < token.length(); i++) {
            if (!Character.isDigit(token.charAt(i))) return null;
        }
        try {
            int val = Integer.parseInt(token);
            return (val >= 1 && val <= 500) ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int executeAction(ServerCommandSource source, String action, ServerPlayerEntity player, String donor, Integer amount) {
        if (!StreamEvents.dispatch(action, player, donor, amount)) {
            source.sendError(Text.literal("Acción no encontrada en zenithstream_actions.json: " + action));
            return 0;
        }
        return 1;
    }

    private static int executeRandom(ServerCommandSource source, String action, String donor, Integer amount) {
        ServerPlayerEntity target = StreamEvents.pickRandomPlayer(source.getServer());
        if (target == null) {
            source.sendError(Text.literal("No hay jugadores conectados en mundos permitidos."));
            return 0;
        }
        return executeAction(source, action, target, donor, amount);
    }

    private static void registerUtilityCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        // /zsreload
        dispatcher.register(CommandManager.literal("zsreload")
                .requires(src -> src.hasPermissionLevel(2))
                .executes(ctx -> {
                    ZenithStreamConfig.load();
                    CustomActionsConfig.load();
                    ctx.getSource().sendFeedback(() -> Text.literal(
                            "§a[ZenithStream] Recargado: " + CustomActionsConfig.size() + " acciones editables en config/zenithstream_actions.json."
                    ), true);
                    return 1;
                }));

        // /zslist [filtro]
        dispatcher.register(CommandManager.literal("zslist")
                .requires(src -> src.hasPermissionLevel(2))
                .executes(ctx -> showActionList(ctx.getSource(), ""))
                .then(CommandManager.argument("filtro", StringArgumentType.word())
                        .executes(ctx -> showActionList(ctx.getSource(), StringArgumentType.getString(ctx, "filtro")))));

        // /zseffect <jugador> <efecto> <segundos> [nombre]
        dispatcher.register(CommandManager.literal("zseffect")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("jugador", EntityArgumentType.player())
                        .then(CommandManager.argument("efecto", StringArgumentType.word())
                                .suggests(EFFECT_SUGGESTIONS)
                                .then(CommandManager.argument("segundos", IntegerArgumentType.integer(1, 300))
                                        .executes(ctx -> {
                                            ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "jugador");
                                            String eff = StringArgumentType.getString(ctx, "efecto").toUpperCase(Locale.ROOT);
                                            int secs = IntegerArgumentType.getInteger(ctx, "segundos");
                                            StreamNetworking.sendClientEffect(p, eff, secs * 20, "Viewer", eff);
                                            return 1;
                                        })
                                        .then(CommandManager.argument("nombre", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "jugador");
                                                    String eff = StringArgumentType.getString(ctx, "efecto").toUpperCase(Locale.ROOT);
                                                    int secs = IntegerArgumentType.getInteger(ctx, "segundos");
                                                    String donor = StringArgumentType.getString(ctx, "nombre");
                                                    StreamNetworking.sendClientEffect(p, eff, secs * 20, donor, eff);
                                                    return 1;
                                                }))))));
    }

    private static int showActionList(ServerCommandSource source, String filter) {
        String f = filter.toLowerCase(Locale.ROOT).trim();
        List<String> matches = CustomActionsConfig.getAllActionNames().stream()
                .filter(name -> f.isEmpty() || name.contains(f))
                .collect(Collectors.toList());
        int limit = 40;
        String preview = matches.stream().limit(limit).collect(Collectors.joining(", "));
        String suffix = matches.size() > limit ? " §7... (+" + (matches.size() - limit) + " más, usa /zslist <filtro>)" : "";
        source.sendFeedback(() -> Text.literal(
                "§b[ZenithStream] Acciones (" + matches.size() + "): §f" + preview + suffix
        ), false);
        return 1;
    }
}
