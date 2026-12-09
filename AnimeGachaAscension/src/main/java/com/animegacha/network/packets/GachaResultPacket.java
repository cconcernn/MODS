package com.animegacha.network.packets;

import com.animegacha.client.ClientData;
import com.animegacha.gacha.GachaService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> client: the already decided and saved pull results, used only for the reveal animation. */
public record GachaResultPacket(ResourceLocation banner, List<GachaService.PullResult> results) {
    public static void encode(GachaResultPacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.banner != null);
        if (p.banner != null) buf.writeResourceLocation(p.banner);
        buf.writeVarInt(p.results.size());
        for (GachaService.PullResult r : p.results) {
            buf.writeBoolean(r.character() != null);
            if (r.character() != null) buf.writeResourceLocation(r.character());
            buf.writeVarInt(r.rarity());
            buf.writeBoolean(r.isNew());
            buf.writeVarInt(r.shards());
            buf.writeBoolean(r.featured());
            buf.writeBoolean(r.fromFill());
            buf.writeVarInt(r.items().size());
            for (net.minecraft.world.item.ItemStack st : r.items()) buf.writeItem(st);
        }
    }

    public static GachaResultPacket decode(FriendlyByteBuf buf) {
        ResourceLocation banner = buf.readBoolean() ? buf.readResourceLocation() : null;
        int n = Math.min(buf.readVarInt(), 64);
        List<GachaService.PullResult> l = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ResourceLocation c = buf.readBoolean() ? buf.readResourceLocation() : null;
            int rarity = buf.readVarInt();
            boolean isNew = buf.readBoolean();
            int shards = buf.readVarInt();
            boolean featured = buf.readBoolean();
            boolean fromFill = buf.readBoolean();
            int items = Math.min(buf.readVarInt(), 16);
            List<net.minecraft.world.item.ItemStack> st = new ArrayList<>();
            for (int k = 0; k < items; k++) st.add(buf.readItem());
            l.add(new GachaService.PullResult(c, rarity, isNew, shards, featured, st, fromFill));
        }
        return new GachaResultPacket(banner, l);
    }

    public static void handle(GachaResultPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.receiveGacha(p.results)));
        ctx.get().setPacketHandled(true);
    }
}
