package com.animegacha.network;

import com.animegacha.AnimeGacha;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.data.AGData;
import com.animegacha.data.DataRegistry;
import com.animegacha.network.packets.*;
import com.animegacha.player.attributes.DerivedStats;
import com.animegacha.player.resources.PlayerResources;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class AGNetwork {
    private static final String VERSION = "2"; // 1.1.0: gacha result packet carries item rewards
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(AnimeGacha.MODID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private AGNetwork() {}

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(ActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ActionPacket::encode).decoder(ActionPacket::decode).consumerMainThread(ActionPacket::handle).add();
        CHANNEL.messageBuilder(SyncDataPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncDataPacket::encode).decoder(SyncDataPacket::decode).consumerMainThread(SyncDataPacket::handle).add();
        CHANNEL.messageBuilder(SyncPlayerPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncPlayerPacket::encode).decoder(SyncPlayerPacket::decode).consumerMainThread(SyncPlayerPacket::handle).add();
        CHANNEL.messageBuilder(SyncResourcesPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncResourcesPacket::encode).decoder(SyncResourcesPacket::decode).consumerMainThread(SyncResourcesPacket::handle).add();
        CHANNEL.messageBuilder(GachaResultPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(GachaResultPacket::encode).decoder(GachaResultPacket::decode).consumerMainThread(GachaResultPacket::handle).add();
    }

    /** Players that can actually receive packets (skips fake players from other mods and unconnected test players). */
    public static boolean canReceive(ServerPlayer player) {
        return player != null && !(player instanceof net.minecraftforge.common.util.FakePlayer) && player.connection != null
                && player.connection.connection != null && player.connection.connection.channel() != null;
    }

    public static void sendTo(ServerPlayer player, Object msg) {
        if (!canReceive(player)) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }

    public static void syncDefinitions(ServerPlayer player) {
        for (DataRegistry<?> r : AGData.ALL) sendTo(player, new SyncDataPacket(r.folder, r.raw()));
    }

    public static void syncPlayer(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        d.derived = DerivedStats.compute(player, d);
        sendTo(player, new SyncPlayerPacket(d.save(true)));
        d.dirty = false;
        syncResources(player);
    }

    public static void syncResources(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        sendTo(player, new SyncResourcesPacket(d.mana, d.stamina, (float) PlayerResources.maxMana(d), (float) PlayerResources.maxStamina(d)));
        d.resourcesDirty = false;
    }
}
