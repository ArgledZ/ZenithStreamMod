package pe.net.zenith.streammod.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.Map;

@Environment(EnvType.CLIENT)
public class StreamHudOverlay implements HudRenderCallback {
    private static final ItemStack TOTEM_ICON = new ItemStack(Items.TOTEM_OF_UNDYING);

    @Override
    public void onHudRender(DrawContext ctx, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) {
            return;
        }

        int width = client.getWindow().getScaledWidth();
        int height = client.getWindow().getScaledHeight();
        TextRenderer tr = client.textRenderer;

        // 1. Frost / Christmas blizzard overlay
        if (ClientEffectManager.isActive("FROST_OVERLAY")) {
            int border = 18;
            int iceColor = 0x5577DDFF;
            ctx.fill(0, 0, width, border, iceColor);
            ctx.fill(0, height - border, width, height, iceColor);
            ctx.fill(0, border, border, height - border, iceColor);
            ctx.fill(width - border, border, width, height - border, iceColor);
            // Animated falling snowflakes
            long t = System.currentTimeMillis() / 35L;
            for (int i = 0; i < 24; i++) {
                int sx = (int) ((i * 73 + t * (1 + (i % 3))) % Math.max(1, width));
                int sy = (int) ((i * 47 + t * (2 + (i % 2))) % Math.max(1, height));
                ctx.fill(sx, sy, sx + 3, sy + 3, 0xCCFFFFFF);
            }
        }

        // 2. Jumpscare flash overlay
        ClientEffectManager.ActiveEffect scare = ClientEffectManager.get("JUMPSCARE");
        if (scare != null) {
            boolean flash = (scare.remainingTicks / 3) % 2 == 0;
            int bg = flash ? 0xAA880000 : 0xCC000000;
            ctx.fill(0, 0, width, height, bg);
            String msg = "§c§l☠ " + scare.donor.toUpperCase() + " TE ASUSTÓ ☠";
            int tw = tr.getWidth(msg);
            ctx.drawTextWithShadow(tr, msg, (width - tw) / 2, height / 2 - 20, 0xFFFFFF);
        }

        if (!ClientEffectManager.hudVisible) {
            return;
        }

        // 3. Totem counter pill (top-left)
        int totems = countClientTotems(client);
        String totemText = "§e§lx" + totems;
        int boxW = 30 + tr.getWidth(totemText);
        ctx.fill(8, 8, 8 + boxW, 30, 0x88000000);
        ctx.fill(8, 8, 8 + boxW, 10, 0xFFFFD700);
        ctx.drawItem(TOTEM_ICON, 11, 11);
        ctx.drawTextWithShadow(tr, totemText, 30, 15, 0xFFFFFF);

        // 4. Donor toast banner (top-center)
        if (ClientEffectManager.bannerTicks > 0 && !ClientEffectManager.lastDonor.isEmpty()) {
            String line1 = "§6§l❄ " + ClientEffectManager.lastDonor + " ❄";
            String line2 = "§f" + ClientEffectManager.lastAction;
            int bw = Math.max(tr.getWidth(line1), tr.getWidth(line2)) + 20;
            int bx = (width - bw) / 2;
            int by = 10;
            ctx.fill(bx, by, bx + bw, by + 28, 0xAA111827);
            ctx.fill(bx, by, bx + bw, by + 2, 0xFFFF4444);
            ctx.fill(bx, by + 26, bx + bw, by + 28, 0xFF22CC66);
            ctx.drawTextWithShadow(tr, line1, bx + (bw - tr.getWidth(line1)) / 2, by + 5, 0xFFFFFF);
            ctx.drawTextWithShadow(tr, line2, bx + (bw - tr.getWidth(line2)) / 2, by + 16, 0xFFFFFF);
        }

        // 5. Active chaos effects countdown (top-right)
        int y = 10;
        for (Map.Entry<String, ClientEffectManager.ActiveEffect> entry : ClientEffectManager.getActiveEffects().entrySet()) {
            ClientEffectManager.ActiveEffect eff = entry.getValue();
            int secs = (eff.remainingTicks + 19) / 20;
            String line = "§b❄ §f" + eff.label + " §e" + secs + "s";
            int lw = tr.getWidth(line) + 12;
            int lx = width - lw - 8;
            ctx.fill(lx, y, lx + lw, y + 16, 0x99000000);
            ctx.fill(lx, y, lx + 2, y + 16, 0xFF38BDF8);
            ctx.drawTextWithShadow(tr, line, lx + 6, y + 4, 0xFFFFFF);
            y += 19;
        }
    }

    private int countClientTotems(MinecraftClient client) {
        if (client.player == null) return 0;
        int total = 0;
        for (ItemStack s : client.player.getInventory().main) {
            if (!s.isEmpty() && s.isOf(Items.TOTEM_OF_UNDYING)) {
                total += s.getCount();
            }
        }
        for (ItemStack s : client.player.getInventory().offHand) {
            if (!s.isEmpty() && s.isOf(Items.TOTEM_OF_UNDYING)) {
                total += s.getCount();
            }
        }
        return total;
    }
}
