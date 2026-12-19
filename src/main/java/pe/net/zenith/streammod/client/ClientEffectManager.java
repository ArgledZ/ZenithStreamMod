package pe.net.zenith.streammod.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

@Environment(EnvType.CLIENT)
public class ClientEffectManager {
    public static class ActiveEffect {
        public final String id;
        public final String label;
        public final String donor;
        public int remainingTicks;
        public final int totalTicks;

        public ActiveEffect(String id, String label, String donor, int ticks) {
            this.id = id;
            this.label = label;
            this.donor = donor;
            this.remainingTicks = ticks;
            this.totalTicks = Math.max(1, ticks);
        }
    }

    private static final Map<String, ActiveEffect> ACTIVE = new LinkedHashMap<>();
    public static boolean hudVisible = true;
    public static String lastDonor = "";
    public static String lastAction = "";
    public static int bannerTicks = 0;

    public static void triggerEffect(String effectId, int durationTicks, String donor, String label) {
        ACTIVE.put(effectId, new ActiveEffect(effectId, label, donor, durationTicks));
        showBanner(donor, label);
    }

    public static void showBanner(String donor, String action) {
        lastDonor = donor != null ? donor : "TikTok";
        lastAction = action != null ? action : "";
        bannerTicks = 100; // 5 seconds
    }

    public static void tick() {
        if (bannerTicks > 0) {
            bannerTicks--;
        }
        Iterator<Map.Entry<String, ActiveEffect>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            ActiveEffect e = it.next().getValue();
            e.remainingTicks--;
            if (e.remainingTicks <= 0) {
                it.remove();
            }
        }
    }

    public static boolean isActive(String effectId) {
        ActiveEffect e = ACTIVE.get(effectId);
        return e != null && e.remainingTicks > 0;
    }

    public static ActiveEffect get(String effectId) {
        return ACTIVE.get(effectId);
    }

    public static Map<String, ActiveEffect> getActiveEffects() {
        return ACTIVE;
    }

    public static void clearAll() {
        ACTIVE.clear();
        bannerTicks = 0;
    }
}
