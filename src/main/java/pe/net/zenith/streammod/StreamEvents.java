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

    public static void dispatch(String rawType, ServerPlayerEntity player, String donor) {
        if (player == null || !isAllowedWorld(player)) return;
        String tipo = rawType.toLowerCase(Locale.ROOT).trim();
        String safeDonor = (donor == null || donor.isBlank()) ? "TikTok" : donor;

        // Check user-editable config/zenithstream_actions.json first (allows creating or overriding any action!)
        CustomActionsConfig.ActionDef custom = CustomActionsConfig.find(tipo);
        if (custom != null) {
            runCustomAction(custom, player, safeDonor);
            return;
        }

        switch (tipo) {
            // --- EVENTOS INTERACTIVOS ---
            case "likes" -> {
                showDonorTitle(player, safeDonor, "Ha enviado likes");
                playSound(player, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 60, 0));
            }
            case "capibara" -> {
                showDonorTitle(player, safeDonor, "Envio un Capibara");
                spawnMob(player, EntityType.PIGLIN, safeDonor, 1, false);
            }
            case "rosa", "rosa_blanca", "rosa blanca" -> {
                showDonorTitle(player, safeDonor, "Envio Rosa");
                giveTotem(player, safeDonor, 1);
            }
            case "siguio", "follow" -> {
                showDonorTitle(player, safeDonor, "Siguio al Creador");
                playSound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.4f);
                giveItem(player, new ItemStack(Items.GOLDEN_APPLE, 1));
            }
            case "compartio", "share" -> {
                showDonorTitle(player, safeDonor, "Compartio el live");
                playSound(player, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f);
                giveItem(player, new ItemStack(Items.OAK_PLANKS, 16));
            }
            case "super_fans", "superfans" -> {
                showDonorTitle(player, safeDonor, "Se unio al super de Fans");
                playSound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
                giveItem(player, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 2));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 600, 0));
            }
            case "sub", "suscribirse" -> {
                showDonorTitle(player, safeDonor, "Acaba de Suscribirse");
                playSound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f);
                giveAdvancedGear(player, safeDonor);
            }
            case "miembro" -> {
                showDonorTitle(player, safeDonor, "Se volvio Miembro");
                playSound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 1200, 1));
                giveItem(player, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 3));
            }
            case "kicks" -> {
                showDonorTitle(player, safeDonor, "Envio Kicks");
                strikeLightning(player, true);
            }
            case "bits" -> {
                showDonorTitle(player, safeDonor, "Envio Bits");
                playSound(player, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
                giveItem(player, new ItemStack(Items.DIAMOND, 5));
            }

            // --- RECURSOS Y EQUIPAMIENTO ---
            case "tablones" -> {
                giveItem(player, new ItemStack(Items.OAK_PLANKS, 64));
                showDonorTitle(player, safeDonor, "Envio Tablones");
            }
            case "totems" -> {
                giveTotem(player, safeDonor, 1);
                showDonorTitle(player, safeDonor, "Envio un Totem");
            }
            case "inicio" -> {
                giveTotem(player, safeDonor, 64);
                showDonorTitle(player, safeDonor, "Kit de Inicio (64 Totems)");
            }
            case "manzanas" -> {
                giveItem(player, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 2));
                showDonorTitle(player, safeDonor, "Envio Manzanas Doradas");
            }
            case "equipo", "eres_increible", "eres increíble" -> giveGear(player, safeDonor);
            case "equipo_avanzado", "corazon_coreano", "corazón coreano" -> giveAdvancedGear(player, safeDonor);

            // --- INVOCACIONES INDIVIDUALES ---
            case "invocar_zombie", "zombie" -> spawnNamedEvent(player, EntityType.ZOMBIE, safeDonor, "Invoco un Zombie");
            case "invocar_piglin", "piglin" -> spawnNamedEvent(player, EntityType.PIGLIN, safeDonor, "Invoco un Piglin");
            case "invocar_esqueleto", "esqueleto", "skeleton" -> spawnNamedEvent(player, EntityType.SKELETON, safeDonor, "Invoco un Esqueleto");
            case "invocar_creeper", "creeper" -> spawnNamedEvent(player, EntityType.CREEPER, safeDonor, "Invoco un Creeper");
            case "invocar_warden", "warden" -> spawnNamedEvent(player, EntityType.WARDEN, safeDonor, "Invoco un Warden");
            case "invocar_wither", "wither" -> spawnNamedEvent(player, EntityType.WITHER, safeDonor, "Invoco un Wither");
            case "invocar_wither_esqueleto", "wither_esqueleto" -> spawnNamedEvent(player, EntityType.WITHER_SKELETON, safeDonor, "Invoco un Wither Esqueleto");
            case "invocar_aldeano", "aldeano", "villager" -> spawnNamedEvent(player, EntityType.VILLAGER, safeDonor, "Invoco un Aldeano");
            case "invocar_oveja", "oveja", "sheep" -> spawnNamedEvent(player, EntityType.SHEEP, safeDonor, "Invoco una Oveja");
            case "invocar_ahogado", "ahogado", "drowned" -> spawnNamedEvent(player, EntityType.DROWNED, safeDonor, "Invoco un Ahogado");
            case "invocar_vindicador", "vindicador", "vindicator" -> spawnNamedEvent(player, EntityType.VINDICATOR, safeDonor, "Invoco un Vindicador");
            case "invocar_bruja", "bruja", "witch" -> spawnNamedEvent(player, EntityType.WITCH, safeDonor, "Invoco una Bruja");
            case "invocar_piglin_bruto", "piglin_bruto" -> spawnNamedEvent(player, EntityType.PIGLIN_BRUTE, safeDonor, "Invoco un Piglin Bruto");
            case "invocar_blaze", "blaze" -> spawnNamedEvent(player, EntityType.BLAZE, safeDonor, "Invoco un Blaze");
            case "invocar_ghast", "ghast" -> spawnNamedEvent(player, EntityType.GHAST, safeDonor, "Invoco un Ghast");
            case "invocar_creeper_cargado", "creeper_cargado" -> {
                showDonorTitle(player, safeDonor, "Invoco un Creeper Cargado");
                spawnMob(player, EntityType.CREEPER, safeDonor, 1, true);
            }
            case "invocar_enderman", "enderman" -> spawnNamedEvent(player, EntityType.ENDERMAN, safeDonor, "Invoco un Enderman");
            case "invocar_rayo", "rayo" -> {
                showDonorTitle(player, safeDonor, "Envio un Rayo");
                strikeLightning(player, false);
            }
            case "invocar_tormenta", "tormenta" -> {
                showDonorTitle(player, safeDonor, "Invoco una Tormenta");
                player.getServerWorld().setWeather(0, 6000, true, true);
                for (int i = 0; i < 3; i++) {
                    strikeLightning(player, false);
                }
            }

            // --- CAOS Y TRAMPAS ---
            case "caer_al_vacio", "vacio" -> {
                showDonorTitle(player, safeDonor, "Te mando al Vacio");
                dropToVoid(player);
            }
            case "tnt", "pop" -> {
                showDonorTitle(player, safeDonor, "Envio una TNT");
                spawnTnt(player, 1, 45);
            }
            case "piso_tnt", "globos" -> {
                showDonorTitle(player, safeDonor, "Envio Piso de TNT");
                floorTnt(player);
            }
            case "jaula_tnt", "corazon_con_las_manos", "corazón con las manos" -> {
                showDonorTitle(player, safeDonor, "Envio Jaula de TNT");
                cageTnt(player);
            }
            case "vaciar" -> {
                showDonorTitle(player, safeDonor, "Vacio tu inventario");
                player.getInventory().clear();
            }
            case "quitar_item_aleatorio", "quitar_item", "quitar_armadura_aleatoria" -> removeRandomItem(player, safeDonor);
            case "expulsar" -> {
                showDonorTitle(player, safeDonor, "Te lanzo por los aires");
                player.addVelocity(0, 2.2, 0);
                player.velocityModified = true;
                playSound(player, SoundEvents.ENTITY_ENDER_DRAGON_FLAP, 1.2f, 0.8f);
            }
            case "reinicio", "reset", "reiniciar" -> {
                showDonorTitle(player, safeDonor, "Reinicio activado");
                player.setHealth(player.getMaxHealth());
                player.getHungerManager().setFoodLevel(20);
                player.clearStatusEffects();
            }

            // --- INVASIONES MASIVAS ---
            case "invasion", "invasion_zombies", "collar_de_amistad", "collar de amistad" -> {
                showDonorTitle(player, safeDonor, "Invasion de Zombies");
                spawnMob(player, EntityType.ZOMBIE, safeDonor, 10, false);
            }
            case "invasion_esqueletos", "perfume" -> {
                showDonorTitle(player, safeDonor, "Invasion de Esqueletos");
                spawnMob(player, EntityType.SKELETON, safeDonor, 10, false);
            }
            case "invasion_piglins" -> {
                showDonorTitle(player, safeDonor, "Invasion de Piglins");
                spawnMob(player, EntityType.PIGLIN, safeDonor, 8, false);
            }
            case "invasion_ghast", "corazones" -> {
                showDonorTitle(player, safeDonor, "Invasion de Ghasts");
                spawnMob(player, EntityType.GHAST, safeDonor, 4, false);
            }
            case "invasion_blaze", "gorra" -> {
                showDonorTitle(player, safeDonor, "Invasion de Blazes");
                spawnMob(player, EntityType.BLAZE, safeDonor, 6, false);
            }
            case "invasion_warden", "corgi" -> {
                showDonorTitle(player, safeDonor, "Invasion de Wardens");
                spawnMob(player, EntityType.WARDEN, safeDonor, 2, false);
            }

            // --- ALIADOS / AYUDA ---
            case "npc_ayuda" -> {
                showDonorTitle(player, safeDonor, "Envio un Guardian Aliado");
                spawnMob(player, EntityType.IRON_GOLEM, "§aGuardian de " + safeDonor, 1, false);
            }
            case "npc_ayudita", "quiereme", "quiéreme" -> {
                showDonorTitle(player, safeDonor, "Envio un Golem de Nieve");
                spawnMob(player, EntityType.SNOW_GOLEM, "§bAyudante de " + safeDonor, 2, false);
            }

            // ==================================================================
            //        NUEVOS EVENTOS EXCLUSIVOS DE MOD (CLIENTE + NAVIDAD)
            // ==================================================================
            case "controles_invertidos", "invertir_controles", "troll_controles" -> {
                showDonorTitle(player, safeDonor, "¡Controles Invertidos (15s)!");
                playSound(player, SoundEvents.ENTITY_WITCH_CELEBRATE, 1.0f, 0.8f);
                StreamNetworking.sendClientEffect(player, "INVERT_CONTROLS", 15 * 20, safeDonor, "Controles Invertidos");
            }
            case "sin_salto", "no_saltar", "sin_saltar" -> {
                showDonorTitle(player, safeDonor, "¡Sin Saltar (15s)!");
                playSound(player, SoundEvents.BLOCK_ANVIL_LAND, 0.8f, 0.7f);
                StreamNetworking.sendClientEffect(player, "NO_JUMP", 15 * 20, safeDonor, "Sin Salto");
            }
            case "camara_invertida", "camara_al_reves", "boca_abajo" -> {
                showDonorTitle(player, safeDonor, "¡Cámara Boca Abajo (15s)!");
                playSound(player, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.6f);
                StreamNetworking.sendClientEffect(player, "UPSIDE_DOWN", 15 * 20, safeDonor, "Cámara Invertida");
            }
            case "temblor", "terremoto", "shake" -> {
                showDonorTitle(player, safeDonor, "¡TERREMOTO!");
                playSound(player, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.2f, 0.5f);
                StreamNetworking.sendClientEffect(player, "CAMERA_SHAKE", 8 * 20, safeDonor, "Terremoto");
            }
            case "congelar", "escarcha", "hielo_navidad", "ventisca" -> {
                showDonorTitle(player, safeDonor, "¡Congelamiento Navideño (15s)!");
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 15 * 20, 1));
                playSound(player, SoundEvents.BLOCK_POWDER_SNOW_PLACE, 1.2f, 0.8f);
                spawnSnowBurst(player, 80);
                StreamNetworking.sendClientEffect(player, "FROST_OVERLAY", 15 * 20, safeDonor, "Tormenta de Hielo");
            }
            case "susto", "jumpscare" -> {
                showDonorTitle(player, safeDonor, "¡BUUUU!");
                playSound(player, SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, 1.3f, 0.7f);
                playSound(player, SoundEvents.ENTITY_WARDEN_ROAR, 1.0f, 1.1f);
                StreamNetworking.sendClientEffect(player, "JUMPSCARE", 60, safeDonor, "¡SUSTO!");
                StreamNetworking.sendClientEffect(player, "CAMERA_SHAKE", 50, safeDonor, "¡SUSTO!");
            }
            case "lluvia_regalos", "regalos_navidad", "navidad", "fuegos_artificiales" -> {
                showDonorTitle(player, safeDonor, "¡Lluvia Navideña de Regalos!");
                spawnChristmasFireworks(player, 4);
                spawnSnowBurst(player, 100);
                giveTotem(player, safeDonor, 2);
                giveItem(player, new ItemStack(Items.GOLDEN_APPLE, 2));
                giveItem(player, new ItemStack(Items.COOKIE, 8));
            }
            case "krampus", "boss_navidad", "navidad_boss" -> {
                showDonorTitle(player, safeDonor, "¡INVOCÓ A KRAMPUS!");
                playSound(player, SoundEvents.ENTITY_WITHER_SPAWN, 0.9f, 0.7f);
                StreamNetworking.sendClientEffect(player, "CAMERA_SHAKE", 60, safeDonor, "¡Krampus!");
                if (!trySpawnModdedEntity(player, safeDonor, "christmas_bosses:krampus", "krampus:krampus", "christmasstrange:krampus")) {
                    spawnCustomChristmasBoss(player, "§4§l☠ KRAMPUS §7(" + safeDonor + ")", EntityType.WITHER_SKELETON, Items.NETHERITE_AXE);
                }
            }
            case "snow_king", "rey_hielo", "frostmaw" -> {
                showDonorTitle(player, safeDonor, "¡INVOCÓ AL REY DE HIELO!");
                playSound(player, SoundEvents.ENTITY_WITHER_SPAWN, 0.9f, 1.2f);
                spawnSnowBurst(player, 120);
                StreamNetworking.sendClientEffect(player, "FROST_OVERLAY", 10 * 20, safeDonor, "Rey de Hielo");
                if (!trySpawnModdedEntity(player, safeDonor, "christmas_bosses:snow_king", "mowziesmobs:frostmaw", "mutantmonsters:mutant_snow_golem")) {
                    spawnCustomChristmasBoss(player, "§b§l❄ REY DE HIELO §7(" + safeDonor + ")", EntityType.STRAY, Items.DIAMOND_SWORD);
                }
            }
            case "gingerbread", "jengibre", "grinch" -> {
                showDonorTitle(player, safeDonor, "¡Jefe Navideño Invocado!");
                spawnChristmasFireworks(player, 2);
                if (!trySpawnModdedEntity(player, safeDonor, "christmas_bosses:gingerbread_giant", "christmas_bosses:jack_frost", "christmas_bosses:nutcracker_general")) {
                    spawnCustomChristmasBoss(player, "§6§l☃ MONSTRUO NAVIDEÑO §7(" + safeDonor + ")", EntityType.RAVAGER, Items.AIR);
                }
            }
            case "gigante" -> {
                showDonorTitle(player, safeDonor, "¡Modo Gigante (20s)!");
                if (!tryPehkuiScale(player, "2.5")) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 20, 1));
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 20 * 20, 1));
                }
            }
            case "enano", "pequeno", "chiquito" -> {
                showDonorTitle(player, safeDonor, "¡Modo Diminuto (20s)!");
                if (!tryPehkuiScale(player, "0.4")) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 20, 2));
                }
            }
            case "tamano_normal", "normal" -> {
                showDonorTitle(player, safeDonor, "Tamaño Normal");
                tryPehkuiScale(player, "1");
            }
            default -> {
                // Allow spawning ANY modded entity directly by passing "modid:entity_name" as action!
                if (tipo.contains(":")) {
                    if (trySpawnModdedEntity(player, safeDonor, tipo)) {
                        showDonorTitle(player, safeDonor, "Invoco " + tipo);
                        return;
                    }
                }
                showDonorTitle(player, safeDonor, "Envio un regalo (" + rawType + ")");
            }
        }
    }

    private static void runCustomAction(CustomActionsConfig.ActionDef action, ServerPlayerEntity player, String donor) {
        String sub = (action.subtitle != null && !action.subtitle.isBlank()) ? action.subtitle : "Envio un regalo";
        showDonorTitle(player, donor, sub.replace("%donor%", donor).replace("%player%", player.getEntityName()));

        if (action.effect != null && !action.effect.isBlank()) {
            int ticks = Math.max(1, action.effectSeconds) * 20;
            String label = (action.effectLabel != null && !action.effectLabel.isBlank()) ? action.effectLabel : action.effect;
            StreamNetworking.sendClientEffect(player, action.effect.toUpperCase(Locale.ROOT).trim(), ticks, donor, label);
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

    private static void spawnNamedEvent(ServerPlayerEntity player, EntityType<?> type, String donor, String actionLabel) {
        showDonorTitle(player, donor, actionLabel);
        spawnMob(player, type, donor, 1, false);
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
        ServerWorld world = player.getServerWorld();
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

    private static void giveTotem(ServerPlayerEntity player, String donor, int count) {
        giveItem(player, new ItemStack(Items.TOTEM_OF_UNDYING, count));
    }

    private static void giveGear(ServerPlayerEntity player, String donor) {
        showDonorTitle(player, donor, "Envio Equipo de Diamante");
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

    private static void giveAdvancedGear(ServerPlayerEntity player, String donor) {
        showDonorTitle(player, donor, "Envio Equipo Avanzado");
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
            exp.putByte("Type", (byte) (i % 2 == 0 ? 1 : 2)); // Large ball / Star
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
