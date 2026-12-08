package com.animegacha.network.packets;

import com.animegacha.data.AGData;
import com.animegacha.data.DataRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Server -> client: raw JSON of one data registry (characters, banners, abilities, classes, quests). */
public record SyncDataPacket(String folder, Map<ResourceLocation, String> entries) {
    public static void encode(SyncDataPacket p, FriendlyByteBuf buf) {
        buf.writeUtf(p.folder);
        buf.writeVarInt(p.entries.size());
        p.entries.forEach((k, v) -> {
            buf.writeResourceLocation(k);
            buf.writeUtf(v, 262144);
        });
    }

    public static SyncDataPacket decode(FriendlyByteBuf buf) {
        String folder = buf.readUtf();
        int n = buf.readVarInt();
        Map<ResourceLocation, String> m = new HashMap<>();
        for (int i = 0; i < n; i++) m.put(buf.readResourceLocation(), buf.readUtf(262144));
        return new SyncDataPacket(folder, m);
    }

    public static void handle(SyncDataPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // on an integrated server the registries are shared and already loaded
            if (net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer() != null) return;
            DataRegistry<?> r = AGData.byFolder(p.folder);
            if (r != null) r.load(p.entries);
        });
        ctx.get().setPacketHandled(true);
    }
}
