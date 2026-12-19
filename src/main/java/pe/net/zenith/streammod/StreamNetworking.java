package pe.net.zenith.streammod;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public class StreamNetworking {
    public static final Identifier EFFECT_PACKET_ID = new Identifier(ZenithStreamMod.MOD_ID, "client_effect");
    public static final Identifier BANNER_PACKET_ID = new Identifier(ZenithStreamMod.MOD_ID, "donor_banner");

    public static void sendClientEffect(ServerPlayerEntity player, String effectId, int durationTicks, String donor, String label) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(effectId);
        buf.writeInt(durationTicks);
        buf.writeString(donor != null ? donor : "TikTok");
        buf.writeString(label != null ? label : effectId);
        ServerPlayNetworking.send(player, EFFECT_PACKET_ID, buf);
    }

    public static void sendDonorBanner(ServerPlayerEntity player, String donor, String action) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(donor != null ? donor : "TikTok");
        buf.writeString(action != null ? action : "Envio un regalo");
        ServerPlayNetworking.send(player, BANNER_PACKET_ID, buf);
    }
}
