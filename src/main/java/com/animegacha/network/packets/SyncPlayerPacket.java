package com.animegacha.network.packets;

import com.animegacha.client.ClientData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> owner only: this player's own Anime Gacha data (never other players'). */
public record SyncPlayerPacket(CompoundTag tag) {
    public static void encode(SyncPlayerPacket p, FriendlyByteBuf buf) {
        buf.writeNbt(p.tag);
    }

    public static SyncPlayerPacket decode(FriendlyByteBuf buf) {
        return new SyncPlayerPacket(buf.readAnySizeNbt());
    }

    public static void handle(SyncPlayerPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.receive(p.tag)));
        ctx.get().setPacketHandled(true);
    }
}
