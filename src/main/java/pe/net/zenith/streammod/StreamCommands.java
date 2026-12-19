package pe.net.zenith.streammod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.Locale;
import java.util.function.Consumer;

public class StreamCommands {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            registerCoreCommands(dispatcher);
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

    private static void registerCoreCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        // /ste <accion> [jugador] [donador]
        dispatcher.register(CommandManager.literal("ste")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("accion", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            if (player == null) {
                                ctx.getSource().sendError(Text.literal("Debes especificar un jugador: /ste <accion> <jugador> [donador]"));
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

        // /sterandom <accion> <donador>
        dispatcher.register(CommandManager.literal("sterandom")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("accion", StringArgumentType.word())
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

        // /zsreload - Reloads config/zenithstream.json and config/zenithstream_actions.json live (like /sk reload)
        dispatcher.register(CommandManager.literal("zsreload")
                .requires(src -> src.hasPermissionLevel(2))
                .executes(ctx -> {
                    ZenithStreamConfig.load();
                    CustomActionsConfig.load();
                    ctx.getSource().sendFeedback(() -> Text.literal(
                            "§a[ZenithStream] Configuración recargada (" + CustomActionsConfig.size() + " acciones personalizadas en zenithstream_actions.json)."
                    ), true);
                    return 1;
                }));

        // /zseffect <jugador> <efecto> <segundos> [donador]
        dispatcher.register(CommandManager.literal("zseffect")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("jugador", EntityArgumentType.player())
                        .then(CommandManager.argument("efecto", StringArgumentType.word())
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
        // /zs_xxx <accion> <jugador> <donador>
        dispatcher.register(CommandManager.literal(baseName)
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("accion", StringArgumentType.word())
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

        // /zs_xxx_random <accion> <donador>
        dispatcher.register(CommandManager.literal(baseName + "_random")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("accion", StringArgumentType.word())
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
