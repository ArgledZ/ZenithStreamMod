package pe.net.zenith.streammod.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.text.Text;
import pe.net.zenith.streammod.StreamNetworking;

@Environment(EnvType.CLIENT)
public class ZenithStreamClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(StreamNetworking.EFFECT_PACKET_ID, (client, handler, buf, responseSender) -> {
            String effectId = buf.readString();
            int duration = buf.readInt();
            String donor = buf.readString();
            String label = buf.readString();
            client.execute(() -> ClientEffectManager.triggerEffect(effectId, duration, donor, label));
        });

        ClientPlayNetworking.registerGlobalReceiver(StreamNetworking.BANNER_PACKET_ID, (client, handler, buf, responseSender) -> {
            String donor = buf.readString();
            String action = buf.readString();
            client.execute(() -> ClientEffectManager.showBanner(donor, action));
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player != null) {
                ClientEffectManager.tick();
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientEffectManager.clearAll());

        HudRenderCallback.EVENT.register(new StreamHudOverlay());

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("zshud").executes(ctx -> {
                    ClientEffectManager.hudVisible = !ClientEffectManager.hudVisible;
                    ctx.getSource().sendFeedback(Text.literal(
                            ClientEffectManager.hudVisible
                                    ? "§a[ZenithStream] HUD activado."
                                    : "§c[ZenithStream] HUD ocultado."
                    ));
                    return 1;
                }))
        );
    }
}
