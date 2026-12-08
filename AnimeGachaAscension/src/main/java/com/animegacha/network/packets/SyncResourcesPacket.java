package com.animegacha.network.packets;

import com.animegacha.client.ClientData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Small frequent packet for mana / stamina. */
public record SyncResourcesPacket(float mana, float stamina, float maxMana, float maxStamina) {
    public static void encode(SyncResourcesPacket p, FriendlyByteBuf buf) {
        buf.writeFloat(p.mana);
        buf.writeFloat(p.stamina);
        buf.writeFloat(p.maxMana);
        buf.writeFloat(p.maxStamina);
    }

    public static SyncResourcesPacket decode(FriendlyByteBuf buf) {
        return new SyncResourcesPacket(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(SyncResourcesPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.receiveResources(p.mana, p.stamina, p.maxMana, p.maxStamina)));
        ctx.get().setPacketHandled(true);
    }
}
