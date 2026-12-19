package pe.net.zenith.streammod;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class AutoTotemHandler {

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, damageSource, damageAmount) -> {
            if (!(entity instanceof ServerPlayerEntity player)) {
                return true;
            }
            if (!ZenithStreamConfig.get().autoTotemEnabled) {
                return true;
            }
            if (consumeTotem(player)) {
                player.setHealth(4.0F);
                player.extinguish();
                player.fallDistance = 0.0F;

                player.removeStatusEffect(StatusEffects.BLINDNESS);
                player.removeStatusEffect(StatusEffects.POISON);
                player.removeStatusEffect(StatusEffects.WITHER);
                player.removeStatusEffect(StatusEffects.SLOWNESS);
                player.removeStatusEffect(StatusEffects.WEAKNESS);
                player.removeStatusEffect(StatusEffects.MINING_FATIGUE);

                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 45 * 20, 1));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 5 * 20, 1));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 40 * 20, 0));

                // Status 35 = Vanilla Totem of Undying resurrection animation + particles + sound
                player.getWorld().sendEntityStatus(player, (byte) 35);
                player.sendMessage(Text.literal("§e§l✨ ¡TÓTEM AUTOMÁTICO ACTIVADO! ✨"), true);
                return false;
            }
            return true;
        });
    }

    public static boolean consumeTotem(ServerPlayerEntity player) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.main.size(); i++) {
            ItemStack stack = inv.main.get(i);
            if (!stack.isEmpty() && stack.isOf(Items.TOTEM_OF_UNDYING)) {
                stack.decrement(1);
                inv.markDirty();
                return true;
            }
        }
        for (int i = 0; i < inv.offHand.size(); i++) {
            ItemStack stack = inv.offHand.get(i);
            if (!stack.isEmpty() && stack.isOf(Items.TOTEM_OF_UNDYING)) {
                stack.decrement(1);
                inv.markDirty();
                return true;
            }
        }
        return false;
    }

    public static int countTotems(ServerPlayerEntity player) {
        int total = 0;
        PlayerInventory inv = player.getInventory();
        for (ItemStack stack : inv.main) {
            if (!stack.isEmpty() && stack.isOf(Items.TOTEM_OF_UNDYING)) {
                total += stack.getCount();
            }
        }
        for (ItemStack stack : inv.offHand) {
            if (!stack.isEmpty() && stack.isOf(Items.TOTEM_OF_UNDYING)) {
                total += stack.getCount();
            }
        }
        return total;
    }
}
