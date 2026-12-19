package pe.net.zenith.streammod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.Registries;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class StreamCommands {
    private static final List<String> CLIENT_EFFECTS = Arrays.asList(
            "INVERT_CONTROLS", "NO_JUMP", "UPSIDE_DOWN", "CAMERA_SHAKE", "FROST_OVERLAY", "JUMPSCARE"
    );

    private static final SuggestionProvider<ServerCommandSource> ACTION_SUGGESTIONS =
            (ctx, builder) -> CommandSource.suggestMatching(CustomActionsConfig.getAllActionNames(), builder);

    private static final SuggestionProvider<ServerCommandSource> ENTITY_SUGGESTIONS =
            (ctx, builder) -> CommandSource.suggestMatching(
                    Registries.ENTITY_TYPE.getIds().stream().map(Identifier::toString),
                    builder
            );

    private static final SuggestionProvider<ServerCommandSource> EFFECT_SUGGESTIONS =
            (ctx, builder) -> CommandSource.suggestMatching(CLIENT_EFFECTS, builder);

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            // Primary command: /zs (and backwards-compatible alias /ste)
            registerActionDispatcherCommand(dispatcher, "zs");
            registerActionDispatcherCommand(dispatcher, "ste");

            // Random player commands: /zsrandom and /sterandom
            registerRandomActionCommand(dispatcher, "zsrandom");
            registerRandomActionCommand(dispatcher, "sterandom");

            // Management & utility commands
            registerUtilityCommands(dispatcher);

            // Stream platform template commands (/zs_likes, /zs_regalo, etc.)
            registerZsCommand(dispatcher, "zs_likes", "Ha enviado likes", p -> {
                StreamEvents.playSound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 60, 0));
            });
            registerZsCommand(dispatcher, "zs_siguio", "Siguio al Creador", p ->
                    StreamEvents.playSound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.4f));
            registerZsCommand(dispatcher, "zs_follow", "Siguio al Creador", p ->
                    StreamEvents.playSound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.4f));
            registerZsCommand(dispatcher, "zs_compartio", "Compartio el live", p ->
                    StreamEvents.playSound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f));
            registerZsCommand(dispatcher, "zs_share", "Compartio el live", p ->
                    StreamEvents.playSound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f));
            registerZsCommand(dispatcher, "zs_superfans", "Se unio al super de Fans", p -> {
                StreamEvents.playSound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 600, 0));
            });
            registerZsCommand(dispatcher, "zs_super_fans", "Se unio al super de Fans", p -> {
                StreamEvents.playSound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 600, 0));
            });
            registerZsCommand(dispatcher, "zs_sub", "Acaba de Suscribirse", p ->
                    StreamEvents.playSound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f));
            registerZsCommand(dispatcher, "zs_suscribirse", "Acaba de Suscribirse", p ->
                    StreamEvents.playSound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f));
            registerZsCommand(dispatcher, "zs_miembro", "Se volvio Miembro", p -> {
                StreamEvents.playSound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 1200, 1));
            });
            registerZsCommand(dispatcher, "zs_kicks", "Envio Kicks", p ->
                    StreamEvents.playSound(p, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.0f));
            registerZsCommand(dispatcher, "zs_bits", "Envio Bits", p ->
                    StreamEvents.playSound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f));
            registerZsCommand(dispatcher, "zs_regalo", "Envio un regalo", null);
            registerZsCommand(dispatcher, "zs_regalo_capibara", "Envio un Capibara", null);
            registerZsCommand(dispatcher, "zs_regalo_rosa", "Envio Rosa", null);
        });
    }

    private static void registerActionDispatcherCommand(CommandDispatcher<ServerCommandSource> dispatcher, String rootName) {
        // /zs invocar <entidad> [jugador] [donador] -> summons ANY vanilla or modded mob!
        // /zs <accion> [jugador] [donador] -> runs any action from config/zenithstream_actions.json!
        dispatcher.register(CommandManager.literal(rootName)
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.literal("invocar")
                        .then(CommandManager.argument("entidad", IdentifierArgumentType.identifier())
                                .suggests(ENTITY_SUGGESTIONS)
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                                    if (player == null) {
                                        ctx.getSource().sendError(Text.literal("Usa: /" + rootName + " invocar <entidad> <jugador> [donador]"));
                                        return 0;
                                    }
                                    String ent = IdentifierArgumentType.getIdentifier(ctx, "entidad").toString();
                                    if (!StreamEvents.summonAnyEntity(ent, player, "TikTok")) {
                                        ctx.getSource().sendError(Text.literal("Entidad no encontrada: " + ent));
                                        return 0;
                                    }
                                    return 1;
                                })
                                .then(CommandManager.argument("jugador", EntityArgumentType.player())
                                        .executes(ctx -> {
                                            String ent = IdentifierArgumentType.getIdentifier(ctx, "entidad").toString();
                                            ServerPlayerEntity player = EntityArgumentType.getPlayer(ctx, "jugador");
                                            if (!StreamEvents.summonAnyEntity(ent, player, "TikTok")) {
                                                ctx.getSource().sendError(Text.literal("Entidad no encontrada: " + ent));
                                                return 0;
                                            }
                                            return 1;
                                        })
                                        .then(CommandManager.argument("donador", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    String ent = IdentifierArgumentType.getIdentifier(ctx, "entidad").toString();
                                                    ServerPlayerEntity player = EntityArgumentType.getPlayer(ctx, "jugador");
                                                    String donor = StringArgumentType.getString(ctx, "donador");
                                                    if (!StreamEvents.summonAnyEntity(ent, player, donor)) {
                                                        ctx.getSource().sendError(Text.literal("Entidad no encontrada: " + ent));
                                                        return 0;
                                                    }
                                                    return 1;
                                                })))))
                .then(CommandManager.argument("accion", StringArgumentType.word())
                        .suggests(ACTION_SUGGESTIONS)
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            if (player == null) {
                                ctx.getSource().sendError(Text.literal("Debes especificar un jugador: /" + rootName + " <accion> <jugador> [donador]"));
                                return 0;
                            }
                            StreamEvents.dispatch(StringArgumentType.getString(ctx, "accion"), player, "TikTok");
                            return 1;
                        })
                        .then(CommandManager.argument("jugador", EntityArgumentType.player())
                                .executes(ctx -> {
                                    String action = StringArgumentType.getString(ctx, "accion");
                                    ServerPlayerEntity player = EntityArgumentType.getPlayer(ctx, "jugador");
                                    StreamEvents.dispatch(action, player, "TikTok");
                                    return 1;
                                })
                                .then(CommandManager.argument("donador", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            String action = StringArgumentType.getString(ctx, "accion");
                                            ServerPlayerEntity player = EntityArgumentType.getPlayer(ctx, "jugador");
                                            String donor = StringArgumentType.getString(ctx, "donador");
                                            StreamEvents.dispatch(action, player, donor);
                                            return 1;
                                        })))));
    }

    private static void registerRandomActionCommand(CommandDispatcher<ServerCommandSource> dispatcher, String rootName) {
        dispatcher.register(CommandManager.literal(rootName)
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("accion", StringArgumentType.word())
                        .suggests(ACTION_SUGGESTIONS)
                        .then(CommandManager.argument("donador", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    ServerPlayerEntity target = StreamEvents.pickRandomPlayer(ctx.getSource().getServer());
                                    if (target == null) return 0;
                                    StreamEvents.dispatch(
                                            StringArgumentType.getString(ctx, "accion"),
                                            target,
                                            StringArgumentType.getString(ctx, "donador")
                                    );
                                    return 1;
                                }))));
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

        // /zslist
        dispatcher.register(CommandManager.literal("zslist")
                .requires(src -> src.hasPermissionLevel(2))
                .executes(ctx -> {
                    String joined = String.join(", ", CustomActionsConfig.getAllActionNames());
                    ctx.getSource().sendFeedback(() -> Text.literal(
                            "§b[ZenithStream] Acciones (" + CustomActionsConfig.size() + "): §f" + joined
                    ), false);
                    return 1;
                }));

        // /zseffect <jugador> <efecto> <segundos> [donador]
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
                                            StreamNetworking.sendClientEffect(p, eff, secs * 20, "TikTok", eff);
                                            return 1;
                                        })
                                        .then(CommandManager.argument("donador", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "jugador");
                                                    String eff = StringArgumentType.getString(ctx, "efecto").toUpperCase(Locale.ROOT);
                                                    int secs = IntegerArgumentType.getInteger(ctx, "segundos");
                                                    String donor = StringArgumentType.getString(ctx, "donador");
                                                    StreamNetworking.sendClientEffect(p, eff, secs * 20, donor, eff);
                                                    return 1;
                                                }))))));

        // /quitar_item_aleatorio [jugador] [donador]
        dispatcher.register(CommandManager.literal("quitar_item_aleatorio")
                .requires(src -> src.hasPermissionLevel(2))
                .executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayer();
                    if (p == null) return 0;
                    StreamEvents.removeRandomItem(p, "TikTok");
                    return 1;
                })
                .then(CommandManager.argument("jugador", EntityArgumentType.player())
                        .executes(ctx -> {
                            StreamEvents.removeRandomItem(EntityArgumentType.getPlayer(ctx, "jugador"), "TikTok");
                            return 1;
                        })
                        .then(CommandManager.argument("donador", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    StreamEvents.removeRandomItem(
                                            EntityArgumentType.getPlayer(ctx, "jugador"),
                                            StringArgumentType.getString(ctx, "donador")
                                    );
                                    return 1;
                                }))));
    }

    private static void registerZsCommand(CommandDispatcher<ServerCommandSource> dispatcher,
                                          String baseName,
                                          String subtitle,
                                          Consumer<ServerPlayerEntity> preEffect) {
        dispatcher.register(CommandManager.literal(baseName)
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("accion", StringArgumentType.word())
                        .suggests(ACTION_SUGGESTIONS)
                        .then(CommandManager.argument("jugador", EntityArgumentType.player())
                                .then(CommandManager.argument("donador", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "jugador");
                                            if (preEffect != null) preEffect.accept(p);
                                            StreamEvents.executeWithSubtitle(
                                                    StringArgumentType.getString(ctx, "accion"),
                                                    p,
                                                    StringArgumentType.getString(ctx, "donador"),
                                                    subtitle
                                            );
                                            return 1;
                                        })))));

        dispatcher.register(CommandManager.literal(baseName + "_random")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("accion", StringArgumentType.word())
                        .suggests(ACTION_SUGGESTIONS)
                        .then(CommandManager.argument("donador", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    ServerPlayerEntity p = StreamEvents.pickRandomPlayer(ctx.getSource().getServer());
                                    if (p == null) return 0;
                                    if (preEffect != null) preEffect.accept(p);
                                    StreamEvents.executeWithSubtitle(
                                            StringArgumentType.getString(ctx, "accion"),
                                            p,
                                            StringArgumentType.getString(ctx, "donador"),
                                            subtitle
                                    );
                                    return 1;
                                }))));
    }
}
