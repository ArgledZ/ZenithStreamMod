package pe.net.zenith.streammod;

import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.*;

public class StreamEvents {
    private static final Random RANDOM = new Random();
    private static final Map<UUID, String> CUSTOM_SUBTITLES = new HashMap<>();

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

    public static void executeWithSubtitle(String action, ServerPlayerEntity player, String donor, String subtitle) {
        if (player == null || !isAllowedWorld(player)) return;
        CUSTOM_SUBTITLES.put(player.getUuid(), subtitle);
        try {
            dispatch(action, player, donor);
        } finally {
            CUSTOM_SUBTITLES.remove(player.getUuid());
        }
    }

    public static void showDonorTitle(ServerPlayerEntity player, String donor, String defaultAction) {
        String sub = CUSTOM_SUBTITLES.remove(player.getUuid());
        if (sub == null) {
            sub = defaultAction;
        }
        player.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 50, 15));
        player.networkHandler.sendPacket(new TitleS2CPacket(Text.literal("§6§l" + donor)));
        player.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal("§f" + sub)));
        StreamNetworking.sendDonorBanner(player, donor, sub);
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

    public static void dispatch(String rawType, ServerPlayerEntity player, String donor) {
        if (player == null || !isAllowedWorld(player)) return;
        String tipo = rawType.toLowerCase(Locale.ROOT).trim();
        String safeDonor = (donor == null || donor.isBlank()) ? "TikTok" : donor;

        // 1. All actions live in config/zenithstream_actions.json (editable + /zsreload)
        CustomActionsConfig.ActionDef action = CustomActionsConfig.find(tipo);
        if (action != null) {
            runActionDef(action, player, safeDonor);
            return;
        }

        // 2. Dynamic fallback: allow summoning ANY vanilla or modded mob by ID or "invocar_<mob>"
        String mobQuery = tipo.startsWith("invocar_") ? tipo.substring("invocar_".length()) : tipo;
        if (summonAnyEntity(mobQuery, player, safeDonor)) {
            return;
        }

        showDonorTitle(player, safeDonor, "Envio un regalo (" + rawType + ")");
    }

    public static boolean summonAnyEntity(String entityQuery, ServerPlayerEntity player, String donor) {
        if (player == null || !isAllowedWorld(player) || entityQuery == null || entityQuery.isBlank()) {
            return false;
        }
        String safeDonor = (donor == null || donor.isBlank()) ? "TikTok" : donor;
        EntityType<?> resolved = resolveEntityType(entityQuery);
        if (resolved == null) {
            return false;
        }
        Identifier id = Registries.ENTITY_TYPE.getId(resolved);
        String prettyName = formatEntityName(id.getPath());
        showDonorTitle(player, safeDonor, "Invoco " + prettyName);
        spawnMob(player, resolved, "§e§l" + safeDonor, 1, false);
        return true;
    }

    private static EntityType<?> resolveEntityType(String query) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        // Exact identifier (e.g. "minecraft:zombie" or "mutantmonsters:mutant_snow_golem")
        Identifier direct = Identifier.tryParse(q);
        if (direct != null) {
            Optional<EntityType<?>> opt = Registries.ENTITY_TYPE.getOrEmpty(direct);
            if (opt.isPresent()) return opt.get();
        }
        // Fallback: match by path across ALL installed mods (handles both "mutant_snow_golem" and "minecraft:mutant_snow_golem")
        String pathOnly = direct != null ? direct.getPath() : q;
        for (Identifier id : Registries.ENTITY_TYPE.getIds()) {
            if (id.getPath().equalsIgnoreCase(pathOnly)) {
                return Registries.ENTITY_TYPE.get(id);
            }
        }
        return null;
    }

    private static String formatEntityName(String path) {
        String[] words = path.replace('_', ' ').split(" ");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }

    private static void runActionDef(CustomActionsConfig.ActionDef action, ServerPlayerEntity player, String donor) {
        String sub = (action.subtitle != null && !action.subtitle.isBlank()) ? action.subtitle : "Envio un regalo";
        String parsedSub = sub.replace("%donor%", donor).replace("%player%", player.getEntityName());

        // Avoid double-title for quitar_item_aleatorio which sets its own dynamic item-name title
        boolean builtinHandlesTitle = "quitar_item_aleatorio".equalsIgnoreCase(action.builtin);
        if (!builtinHandlesTitle) {
            showDonorTitle(player, donor, parsedSub);
        }

        if (action.sound != null && !action.sound.isBlank()) {
            playSoundById(player, action.sound, action.soundVolume > 0 ? action.soundVolume : 1.0f,
                    action.soundPitch > 0 ? action.soundPitch : 1.0f);
        }

        if (action.effect != null && !action.effect.isBlank()) {
            int ticks = Math.max(1, action.effectSeconds) * 20;
            String label = (action.effectLabel != null && !action.effectLabel.isBlank()) ? action.effectLabel : action.effect;
            String effectId = action.effect.toUpperCase(Locale.ROOT).trim();
            StreamNetworking.sendClientEffect(player, effectId, ticks, donor, label);
            if ("JUMPSCARE".equals(effectId)) {
                playSound(player, SoundEvents.ENTITY_WARDEN_ROAR, 1.0f, 1.1f);
                StreamNetworking.sendClientEffect(player, "CAMERA_SHAKE", Math.min(ticks, 50), donor, label);
            }
        }

        if (action.builtin != null && !action.builtin.isBlank()) {
            runBuiltin(action.builtin.toLowerCase(Locale.ROOT).trim(), player, donor);
        }

        MinecraftServer server = player.getServer();
        if (server != null && action.commands != null) {
            String px = String.valueOf((int) Math.floor(player.getX()));
            String py = String.valueOf((int) Math.floor(player.getY()));
            String pz = String.valueOf((int) Math.floor(player.getZ()));
            String worldName = player.getServerWorld().getRegistryKey().getValue().toString();
            for (String rawCmd : action.commands) {
                if (rawCmd == null || rawCmd.isBlank()) continue;
                String cmd = rawCmd
                        .replace("%player%", player.getEntityName())
                        .replace("%donor%", donor)
                        .replace("%x%", px)
                        .replace("%y%", py)
                        .replace("%z%", pz)
                        .replace("%world%", worldName);
                if (cmd.startsWith("/")) {
                    cmd = cmd.substring(1);
                }
                server.getCommandManager().executeWithPrefix(server.getCommandSource().withSilent(), cmd);
            }
        }
    }

    private static void runBuiltin(String builtin, ServerPlayerEntity player, String donor) {
        switch (builtin) {
            case "rayo_visual" -> strikeLightning(player, true);
            case "piso_tnt" -> floorTnt(player);
            case "jaula_tnt" -> cageTnt(player);
            case "caer_al_vacio" -> dropToVoid(player);
            case "quitar_item_aleatorio" -> removeRandomItem(player, donor);
            case "expulsar" -> {
                player.addVelocity(0, 2.2, 0);
                player.velocityModified = true;
                playSound(player, SoundEvents.ENTITY_ENDER_DRAGON_FLAP, 1.2f, 0.8f);
            }
            case "reinicio" -> {
                player.setHealth(player.getMaxHealth());
                player.getHungerManager().setFoodLevel(20);
                player.clearStatusEffects();
            }
            case "equipo" -> giveGear(player);
            case "equipo_avanzado" -> giveAdvancedGear(player);
            case "invasion_zombies" -> spawnMob(player, EntityType.ZOMBIE, donor, 10, false);
            case "invasion_esqueletos" -> spawnMob(player, EntityType.SKELETON, donor, 10, false);
            case "invasion_piglins" -> spawnMob(player, EntityType.PIGLIN, donor, 8, false);
            case "invasion_ghast" -> spawnMob(player, EntityType.GHAST, donor, 4, false);
            case "invasion_blaze" -> spawnMob(player, EntityType.BLAZE, donor, 6, false);
            case "invasion_warden" -> spawnMob(player, EntityType.WARDEN, donor, 2, false);
            case "nieve" -> spawnSnowBurst(player, 90);
            case "fuegos_navidad" -> {
                spawnChristmasFireworks(player, 4);
                spawnSnowBurst(player, 100);
            }
            case "krampus" -> {
                if (!trySpawnModdedEntity(player, donor, "christmas_bosses:krampus", "krampus:krampus", "bosses_of_mass_destruction:lich")) {
                    spawnCustomChristmasBoss(player, "§4§l☠ KRAMPUS §7(" + donor + ")", EntityType.WITHER_SKELETON, Items.NETHERITE_AXE);
                }
            }
            case "snow_king" -> {
                spawnSnowBurst(player, 120);
                if (!trySpawnModdedEntity(player, donor, "christmas_bosses:snow_king", "mutantmonsters:mutant_snow_golem", "mowziesmobs:frostmaw")) {
                    spawnCustomChristmasBoss(player, "§b§l❄ REY DE HIELO §7(" + donor + ")", EntityType.STRAY, Items.DIAMOND_SWORD);
                }
            }
            case "gingerbread" -> {
                spawnChristmasFireworks(player, 2);
                if (!trySpawnModdedEntity(player, donor, "christmas_bosses:gingerbread_giant", "christmas_bosses:jack_frost", "mutantmonsters:mutant_creeper")) {
                    spawnCustomChristmasBoss(player, "§6§l☃ MONSTRUO NAVIDEÑO §7(" + donor + ")", EntityType.RAVAGER, Items.AIR);
                }
            }
            case "gigante" -> {
                if (!tryPehkuiScale(player, "2.5")) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 20, 1));
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 20 * 20, 1));
                }
            }
            case "enano" -> {
                if (!tryPehkuiScale(player, "0.4")) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 20, 2));
                }
            }
            case "tamano_normal" -> tryPehkuiScale(player, "1");
            default -> ZenithStreamMod.LOGGER.warn("Unknown builtin helper in zenithstream_actions.json: {}", builtin);
        }
    }

    private static void spawnMob(ServerPlayerEntity player, EntityType<?> type, String customName, int count, boolean chargedCreeper) {
        ServerWorld world = player.getServerWorld();
        for (int i = 0; i < count; i++) {
            Entity entity = type.create(world);
            if (entity == null) continue;
            double ox = RANDOM.nextInt(5) - 2;
            double oz = RANDOM.nextInt(5) - 2;
            entity.refreshPositionAndAngles(player.getX() + ox, player.getY(), player.getZ() + oz, RANDOM.nextFloat() * 360f, 0f);
            if (entity instanceof MobEntity mob) {
                mob.initialize(world, world.getLocalDifficulty(mob.getBlockPos()), SpawnReason.COMMAND, null, null);
            }
            if (chargedCreeper && entity instanceof CreeperEntity creeper) {
                NbtCompound nbt = new NbtCompound();
                nbt.putBoolean("powered", true);
                creeper.readCustomDataFromNbt(nbt);
            }
            if (customName != null && !customName.isBlank()) {
                entity.setCustomName(Text.literal(customName));
                entity.setCustomNameVisible(true);
            }
            world.spawnEntity(entity);
        }
    }

    private static boolean trySpawnModdedEntity(ServerPlayerEntity player, String donor, String... entityIds) {
        for (String rawId : entityIds) {
            Identifier id = Identifier.tryParse(rawId);
            if (id == null) continue;
            Optional<EntityType<?>> opt = Registries.ENTITY_TYPE.getOrEmpty(id);
            if (opt.isPresent()) {
                spawnMob(player, opt.get(), "§e§l" + donor, 1, false);
                return true;
            }
        }
        return false;
    }

    private static void spawnCustomChristmasBoss(ServerPlayerEntity player, String name, EntityType<?> type, Item weapon) {
        ServerWorld world = player.getServerWorld();
        Entity entity = type.create(world);
        if (entity == null) return;
        entity.refreshPositionAndAngles(player.getX() + 2, player.getY(), player.getZ() + 2, 0f, 0f);
        if (entity instanceof MobEntity mob) {
            mob.initialize(world, world.getLocalDifficulty(mob.getBlockPos()), SpawnReason.COMMAND, null, null);
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 2400, 1));
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 2400, 1));
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 2400, 0));
            if (weapon != Items.AIR) {
                ItemStack stack = new ItemStack(weapon);
                stack.addEnchantment(Enchantments.SHARPNESS, 3);
                mob.equipStack(EquipmentSlot.MAINHAND, stack);
            }
        }
        entity.setCustomName(Text.literal(name));
        entity.setCustomNameVisible(true);
        world.spawnEntity(entity);
    }

    private static boolean tryPehkuiScale(ServerPlayerEntity player, String scaleValue) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        if (server.getCommandManager().getDispatcher().getRoot().getChild("scale") == null) {
            return false;
        }
        server.getCommandManager().executeWithPrefix(
                server.getCommandSource().withSilent(),
                "scale set " + scaleValue + " " + player.getEntityName()
        );
        return true;
    }

    private static void strikeLightning(ServerPlayerEntity player, boolean visualOnly) {
        ServerWorld world = player.getServerWorld();
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(player.getX(), player.getY(), player.getZ());
            bolt.setCosmetic(visualOnly);
            world.spawnEntity(bolt);
        }
        playSound(player, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.0f);
    }

    private static void spawnTnt(ServerPlayerEntity player, int count, int fuse) {
        ServerWorld world = player.getServerWorld();
        for (int i = 0; i < count; i++) {
            TntEntity tnt = new TntEntity(world, player.getX(), player.getY() + 1, player.getZ(), null);
            tnt.setFuse(fuse);
            world.spawnEntity(tnt);
        }
        playSound(player, SoundEvents.ENTITY_TNT_PRIMED, 1.2f, 1.0f);
    }

    private static void floorTnt(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        BlockPos base = player.getBlockPos().down();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos pos = base.add(dx, 0, dz);
                if (!world.getBlockState(pos).isOf(Blocks.BEDROCK)) {
                    world.setBlockState(pos, Blocks.TNT.getDefaultState());
                }
            }
        }
        spawnTnt(player, 1, 50);
    }

    private static void cageTnt(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        BlockPos center = player.getBlockPos();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean border = Math.abs(dx) == 2 || Math.abs(dz) == 2 || dy == -1 || dy == 3;
                    if (border) {
                        BlockPos pos = center.add(dx, dy, dz);
                        if (!world.getBlockState(pos).isOf(Blocks.BEDROCK)) {
                            world.setBlockState(pos, (dy == -1 || dy == 3) ? Blocks.OBSIDIAN.getDefaultState() : Blocks.IRON_BARS.getDefaultState());
                        }
                    }
                }
            }
        }
        spawnTnt(player, 2, 60);
    }

    private static void dropToVoid(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        BlockPos base = player.getBlockPos();
        int minY = world.getBottomY();
        for (int y = base.getY() - 1; y >= minY; y--) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    world.setBlockState(new BlockPos(base.getX() + dx, y, base.getZ() + dz), Blocks.AIR.getDefaultState());
                }
            }
        }
        playSound(player, SoundEvents.ENTITY_WITHER_BREAK_BLOCK, 1.0f, 0.7f);
    }

    public static void removeRandomItem(ServerPlayerEntity player, String donor) {
        PlayerInventory inv = player.getInventory();
        List<ItemStack> candidates = new ArrayList<>();
        for (ItemStack s : inv.armor) {
            if (!s.isEmpty()) candidates.add(s);
        }
        for (ItemStack s : inv.offHand) {
            if (!s.isEmpty()) candidates.add(s);
        }
        for (int i = 0; i < 9; i++) {
            ItemStack s = inv.main.get(i);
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

    private static void giveGear(ServerPlayerEntity player) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 5);
        sword.addEnchantment(Enchantments.UNBREAKING, 3);
        giveItem(player, sword);
        giveItem(player, new ItemStack(Items.SHIELD));
        giveItem(player, new ItemStack(Items.COOKED_BEEF, 16));
        equipIfEmpty(player, EquipmentSlot.HEAD, Items.DIAMOND_HELMET, 3);
        equipIfEmpty(player, EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE, 3);
        equipIfEmpty(player, EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS, 3);
        equipIfEmpty(player, EquipmentSlot.FEET, Items.DIAMOND_BOOTS, 3);
    }

    private static void giveAdvancedGear(ServerPlayerEntity player) {
        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 5);
        sword.addEnchantment(Enchantments.UNBREAKING, 5);
        sword.addEnchantment(Enchantments.MENDING, 1);
        giveItem(player, sword);

        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchantments.POWER, 5);
        bow.addEnchantment(Enchantments.UNBREAKING, 5);
        bow.addEnchantment(Enchantments.INFINITY, 1);
        bow.addEnchantment(Enchantments.MENDING, 1);
        giveItem(player, bow);

        giveItem(player, new ItemStack(Items.ARROW, 16));
        giveItem(player, new ItemStack(Items.COOKED_BEEF, 20));
        equipIfEmpty(player, EquipmentSlot.HEAD, Items.NETHERITE_HELMET, 4);
        equipIfEmpty(player, EquipmentSlot.CHEST, Items.NETHERITE_CHESTPLATE, 4);
        equipIfEmpty(player, EquipmentSlot.LEGS, Items.NETHERITE_LEGGINGS, 4);
        equipIfEmpty(player, EquipmentSlot.FEET, Items.NETHERITE_BOOTS, 4);
    }

    private static void equipIfEmpty(ServerPlayerEntity player, EquipmentSlot slot, Item item, int protLevel) {
        ItemStack stack = new ItemStack(item);
        stack.addEnchantment(Enchantments.PROTECTION, protLevel);
        stack.addEnchantment(Enchantments.UNBREAKING, 3);
        if (player.getEquippedStack(slot).isEmpty()) {
            player.equipStack(slot, stack);
        } else {
            giveItem(player, stack);
        }
    }

    private static void giveItem(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    private static void spawnSnowBurst(ServerPlayerEntity player, int count) {
        player.getServerWorld().spawnParticles(
                ParticleTypes.SNOWFLAKE,
                player.getX(), player.getY() + 1.5, player.getZ(),
                count, 2.5, 1.5, 2.5, 0.05
        );
    }

    private static void spawnChristmasFireworks(ServerPlayerEntity player, int count) {
        ServerWorld world = player.getServerWorld();
        int[] colors = {0xFF2222, 0x22DD44, 0xFFDD22, 0xFFFFFF};
        for (int i = 0; i < count; i++) {
            ItemStack fw = new ItemStack(Items.FIREWORK_ROCKET);
            NbtCompound fwTag = fw.getOrCreateSubNbt("Fireworks");
            fwTag.putByte("Flight", (byte) 1);
            NbtList explosions = new NbtList();
            NbtCompound exp = new NbtCompound();
            exp.putByte("Type", (byte) (i % 2 == 0 ? 1 : 2));
            exp.putIntArray("Colors", colors);
            exp.putBoolean("Flicker", true);
            exp.putBoolean("Trail", true);
            explosions.add(exp);
            fwTag.put("Explosions", explosions);

            double ox = (RANDOM.nextDouble() - 0.5) * 4.0;
            double oz = (RANDOM.nextDouble() - 0.5) * 4.0;
            FireworkRocketEntity rocket = new FireworkRocketEntity(world, player.getX() + ox, player.getY() + 1.0, player.getZ() + oz, fw);
            world.spawnEntity(rocket);
        }
    }
}
