package pe.net.zenith.streammod;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.*;

public class StreamEvents {
    private static final Random RANDOM = new Random();
    private static final int MAX_REPEAT = 100;

    public static boolean isAllowedWorld(ServerPlayerEntity player) {
        ZenithStreamConfig cfg = ZenithStreamConfig.get();
        if (cfg.allowAllWorlds || cfg.allowedWorlds.isEmpty()) {
            return true;
        }
        String worldName = player.getServerWorld().getRegistryKey().getValue().getPath();
        for (String allowed : cfg.allowedWorlds) {
            if (allowed.equalsIgnoreCase(worldName)) {
                return true;
            }
        }
        return false;
    }

    public static ServerPlayerEntity pickRandomPlayer(MinecraftServer server) {
        List<ServerPlayerEntity> valid = new ArrayList<>();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (isAllowedWorld(p)) {
                valid.add(p);
            }
        }
        if (valid.isEmpty()) return null;
        return valid.get(RANDOM.nextInt(valid.size()));
    }

    public static void showDonorTitle(ServerPlayerEntity player, String donor, String subtitle) {
        player.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 50, 15));
        player.networkHandler.sendPacket(new TitleS2CPacket(Text.literal("§6§l" + donor)));
        player.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal("§f" + subtitle)));
        StreamNetworking.sendDonorBanner(player, donor, subtitle);
    }

    public static void playSound(ServerPlayerEntity player, SoundEvent sound, float volume, float pitch) {
        player.getServerWorld().playSound(null, player.getBlockPos(), sound, SoundCategory.PLAYERS, volume, pitch);
    }

    public static void playSoundById(ServerPlayerEntity player, String soundId, float volume, float pitch) {
        if (soundId == null || soundId.isBlank()) return;
        Identifier id = Identifier.tryParse(soundId);
        if (id == null) return;
        Registries.SOUND_EVENT.getOrEmpty(id).ifPresent(ev -> playSound(player, ev, volume, pitch));
    }

    public static boolean dispatch(String rawAction, ServerPlayerEntity player, String donor, Integer amountOverride) {
        if (player == null || !isAllowedWorld(player)) return false;
        String key = rawAction.toLowerCase(Locale.ROOT).trim();
        String safeDonor = (donor == null || donor.isBlank()) ? "Viewer" : donor;

        // 100% priority to zenithstream_actions.json
        CustomActionsConfig.ActionDef action = CustomActionsConfig.find(key);
        if (action == null) {
            return false;
        }

        int amount = (amountOverride != null && amountOverride > 0)
                ? amountOverride
                : (action.defaultAmount != null && action.defaultAmount > 0 ? action.defaultAmount : 1);

        runActionDef(action, player, safeDonor, amount);
        return true;
    }

    private static void runActionDef(CustomActionsConfig.ActionDef action, ServerPlayerEntity player, String donor, int amount) {
        String rawSub = (action.subtitle != null && !action.subtitle.isBlank()) ? action.subtitle : "Envió un evento";
        String parsedSub = rawSub
                .replace("%donor%", donor)
                .replace("%player%", player.getEntityName())
                .replace("%amount%", String.valueOf(amount));

        boolean builtinHandlesTitle = "quitar_item_aleatorio".equalsIgnoreCase(action.builtin)
                || "quitar_armadura_aleatoria".equalsIgnoreCase(action.builtin);
        if (!builtinHandlesTitle) {
            showDonorTitle(player, donor, parsedSub);
        }

        if (action.sound != null && !action.sound.isBlank()) {
            float vol = (action.soundVolume != null && action.soundVolume > 0) ? action.soundVolume : 1.0f;
            float pitch = (action.soundPitch != null && action.soundPitch > 0) ? action.soundPitch : 1.0f;
            playSoundById(player, action.sound, vol, pitch);
        }

        if (action.effect != null && !action.effect.isBlank()) {
            int secs = Math.min(amount, 300);
            int ticks = Math.max(1, secs) * 20;
            String label = (action.effectLabel != null && !action.effectLabel.isBlank()) ? action.effectLabel : action.effect;
            String effectId = action.effect.toUpperCase(Locale.ROOT).trim();
            StreamNetworking.sendClientEffect(player, effectId, ticks, donor, label);
            if ("JUMPSCARE".equals(effectId)) {
                playSound(player, SoundEvents.ENTITY_WARDEN_ROAR, 1.0f, 1.1f);
                StreamNetworking.sendClientEffect(player, "CAMERA_SHAKE", Math.min(ticks, 50), donor, label);
            }
        }

        boolean repeat = Boolean.TRUE.equals(action.repeatByAmount);
        int iterations = repeat ? Math.min(amount, MAX_REPEAT) : 1;

        if (action.builtin != null && !action.builtin.isBlank()) {
            for (int i = 0; i < iterations; i++) {
                runBuiltin(action.builtin.toLowerCase(Locale.ROOT).trim(), player, donor);
            }
        }

        MinecraftServer server = player.getServer();
        if (server != null && action.commands != null && !action.commands.isEmpty()) {
            int baseX = (int) Math.floor(player.getX());
            int baseY = (int) Math.floor(player.getY());
            int baseZ = (int) Math.floor(player.getZ());
            String worldName = player.getServerWorld().getRegistryKey().getValue().toString();
            String safeCmdDonor = donor.replace("\\", "").replace("\"", "").replace("'", "");

            for (int i = 0; i < iterations; i++) {
                int rx = baseX + RANDOM.nextInt(7) - 3;
                int rz = baseZ + RANDOM.nextInt(7) - 3;
                for (String rawCmd : action.commands) {
                    if (rawCmd == null || rawCmd.isBlank()) continue;
                    String cmd = rawCmd
                            .replace("%player%", player.getEntityName())
                            .replace("%donor%", safeCmdDonor)
                            .replace("%amount%", String.valueOf(amount))
                            .replace("%x%", String.valueOf(baseX))
                            .replace("%y%", String.valueOf(baseY))
                            .replace("%z%", String.valueOf(baseZ))
                            .replace("%rx%", String.valueOf(rx))
                            .replace("%rz%", String.valueOf(rz))
                            .replace("%world%", worldName);
                    if (cmd.startsWith("/")) {
                        cmd = cmd.substring(1);
                    }
                    server.getCommandManager().executeWithPrefix(server.getCommandSource().withSilent(), cmd);
                }
            }
        }
    }

    private static void runBuiltin(String builtin, ServerPlayerEntity player, String donor) {
        switch (builtin) {
            case "quitar_item_aleatorio" -> removeRandomInventoryItem(player, donor);
            case "quitar_armadura_aleatoria" -> removeRandomArmorPiece(player, donor);
            default -> ZenithStreamMod.LOGGER.warn("Unknown builtin in zenithstream_actions.json: {}", builtin);
        }
    }

    private static void removeRandomInventoryItem(ServerPlayerEntity player, String donor) {
        PlayerInventory inv = player.getInventory();
        List<ItemStack> candidates = new ArrayList<>();
        for (ItemStack s : inv.main) {
            if (!s.isEmpty()) candidates.add(s);
        }
        for (ItemStack s : inv.offHand) {
            if (!s.isEmpty()) candidates.add(s);
        }
        if (candidates.isEmpty()) {
            showDonorTitle(player, donor, "Intentó quitarte un ítem");
            return;
        }
        ItemStack chosen = candidates.get(RANDOM.nextInt(candidates.size()));
        String itemName = chosen.getName().getString();
        chosen.setCount(0);
        inv.markDirty();
        playSound(player, SoundEvents.ENTITY_ITEM_BREAK, 1.0f, 1.0f);
        showDonorTitle(player, donor, "Te quitó: " + itemName);
    }

    private static void removeRandomArmorPiece(ServerPlayerEntity player, String donor) {
        PlayerInventory inv = player.getInventory();
        List<ItemStack> candidates = new ArrayList<>();
        for (ItemStack s : inv.armor) {
            if (!s.isEmpty()) candidates.add(s);
        }
        if (candidates.isEmpty()) {
            showDonorTitle(player, donor, "No tienes armadura equipada");
            return;
        }
        ItemStack chosen = candidates.get(RANDOM.nextInt(candidates.size()));
        String itemName = chosen.getName().getString();
        chosen.setCount(0);
        inv.markDirty();
        playSound(player, SoundEvents.ENTITY_ITEM_BREAK, 1.0f, 0.8f);
        showDonorTitle(player, donor, "Te quitó armadura: " + itemName);
    }
}
