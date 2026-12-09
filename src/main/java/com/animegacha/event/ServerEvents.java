package com.animegacha.event;

import com.animegacha.AnimeGacha;
import com.animegacha.ability.Scheduler;
import com.animegacha.ability.Stances;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.command.AGCommands;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.data.DataRegistry;
import com.animegacha.gacha.currency.CurrencyManager;
import com.animegacha.network.AGNetwork;
import com.animegacha.network.packets.ActionPacket;
import com.animegacha.party.PartyManager;
import com.animegacha.player.attributes.AttributeManager;
import com.animegacha.player.level.ExpRewards;
import com.animegacha.player.level.LevelManager;
import com.animegacha.player.resources.PlayerResources;
import com.animegacha.quest.QuestManager;
import com.animegacha.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Player lifecycle, data loading, ticking and exploration rewards. */
@Mod.EventBusSubscriber(modid = AnimeGacha.MODID)
public final class ServerEvents {
    private ServerEvents() {}

    @SubscribeEvent
    public static void reload(AddReloadListenerEvent event) {
        for (DataRegistry<?> r : AGData.ALL) event.addListener(r.listener(() -> {}));
    }

    @SubscribeEvent
    public static void datapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            AGNetwork.syncDefinitions(event.getPlayer());
        } else {
            for (ServerPlayer p : event.getPlayerList().getPlayers()) {
                AGNetwork.syncDefinitions(p);
                QuestManager.refresh(p);
                AGCapabilities.get(p).markDirty();
            }
        }
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        AGCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        LevelManager.ensureInitialised(player);
        PlayerData d = AGCapabilities.get(player);
        AttributeManager.apply(player);
        if (d.counter("codex_given") == 0) {
            d.addCounter("codex_given", 1);
            ItemStack codex = new ItemStack(ModItems.CODEX.get());
            if (!player.getInventory().add(codex)) player.drop(codex, false);
        }
        d.visitedDimensions.add(player.level().dimension().location().toString());
        if (d.migratedFrom1) {
            d.migratedFrom1 = false;
            com.animegacha.AnimeGacha.LOGGER.info("Migrated Anime Gacha data of {} from 1.0.0 (collection: {} characters, crystals: {}, pity kept)",
                    player.getGameProfile().getName(), d.collection.size(), d.crystals);
        }
        PartyManager.onLogin(player);
        QuestManager.refresh(player);
        d.markDirty();
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PartyManager.onLogout(player);
        ExpRewards.forget(player.getUUID());
        QuestManager.forget(player.getUUID());
        ActionPacket.forget(player.getUUID());
        Stances.clearAll(player.getUUID());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        AttributeManager.apply(player);
        if (!event.isEndConquered()) {
            // a fresh player entity starts at 20 HP: fill up to the (bonus-including) max so bonuses never look like a loss
            player.setHealth(player.getMaxHealth());
            PlayerResources.fill(AGCapabilities.get(player));
        }
        PartyManager.bringFollowers(player);
        AGCapabilities.get(player).markDirty();
    }

    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        AttributeManager.apply(player); // idempotent: never stacks
        PlayerData d = AGCapabilities.get(player);
        ResourceLocation dim = event.getTo().location();
        if (d.visitedDimensions.add(dim.toString())) {
            CurrencyManager.add(player, AGConfig.CRYSTALS_PER_DIMENSION.get(), "dimension");
            LevelManager.addExp(player, 250);
            d.addCounter("dimensions", 1);
            QuestManager.onDimension(player, dim);
        }
        PartyManager.bringFollowers(player);
        d.markDirty();
    }

    @SubscribeEvent
    public static void wakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.wakeImmediately()) {
            PartyManager.reviveAll(player); // resting at base heals defeated companions
        }
    }

    @SubscribeEvent
    public static void advancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getAdvancement().getDisplay() == null) return; // skip recipe / hidden technical advancements
        CurrencyManager.add(player, AGConfig.CRYSTALS_PER_ADVANCEMENT.get(), "advancement");
        LevelManager.addExp(player, 40);
        AGCapabilities.get(player).addCounter("advancements", 1);
    }

    @SubscribeEvent
    public static void spawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() == MobSpawnType.SPAWNER) event.getEntity().getPersistentData().putBoolean(ExpRewards.SPAWNER_TAG, true);
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Scheduler.tick();
        if (event.getServer().getTickCount() % 1200 == 0) Stances.purge(event.getServer().overworld().getGameTime());
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        Scheduler.clear();
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player instanceof net.minecraftforge.common.util.FakePlayer) return;
        PlayerData d = AGCapabilities.get(player);
        int t = player.tickCount;
        if (t % 10 == 0) PlayerResources.regen(player);
        if ((t + (player.getId() & 63)) % 100 == 0) QuestManager.refreshCollect(player);
        int interval = AGConfig.STRUCTURE_CHECK_INTERVAL.get();
        if ((t + (player.getId() & 31)) % interval == 0) checkStructures(player, d);
        if (d.dirty && t % 2 == 0) AGNetwork.syncPlayer(player);
        else if (d.resourcesDirty && t % 5 == 0) AGNetwork.syncResources(player);
    }

    /** Cheap local check: only structures referenced by the player's current chunk. */
    private static void checkStructures(ServerPlayer player, PlayerData d) {
        ServerLevel level = player.serverLevel();
        var sm = level.structureManager();
        if (!sm.hasAnyStructureAt(player.blockPosition())) return;
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (Structure s : sm.getAllStructuresAt(player.blockPosition()).keySet()) {
            StructureStart start = sm.getStructureWithPieceAt(player.blockPosition(), s);
            if (start == null || !start.isValid()) continue;
            ResourceLocation id = registry.getKey(s);
            if (id == null) continue;
            long key = start.getChunkPos().toLong() * 31 + level.dimension().location().hashCode();
            if (d.structureStarts.contains(key)) continue;
            if (d.structureStarts.size() >= 4096) d.structureStarts.remove(d.structureStarts.iterator().next());
            d.structureStarts.add(key);
            boolean newType = d.discoveredStructures.add(id.toString());
            long crystals = newType ? AGConfig.CRYSTALS_PER_STRUCTURE.get() : AGConfig.CRYSTALS_PER_STRUCTURE.get() / 4;
            CurrencyManager.add(player, crystals, "structure");
            LevelManager.addExp(player, newType ? 120 : 30);
            d.addCounter("structures", 1);
            QuestManager.onStructure(player, id);
            d.markDirty();
        }
    }
}
