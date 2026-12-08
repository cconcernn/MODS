package com.animegacha.capability;

import com.animegacha.AnimeGacha;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class AGCapabilities {
    public static final Capability<PlayerData> PLAYER_DATA = CapabilityManager.get(new CapabilityToken<>() {});
    public static final ResourceLocation KEY = new ResourceLocation(AnimeGacha.MODID, "player_data");

    private AGCapabilities() {}

    /** Returns the data, or a throwaway instance if the capability is missing (never null). */
    public static PlayerData get(Player player) {
        return player.getCapability(PLAYER_DATA).orElseGet(PlayerData::new);
    }

    public static boolean has(Player player) {
        return player.getCapability(PLAYER_DATA).isPresent();
    }

    public static void register(RegisterCapabilitiesEvent event) {
        event.register(PlayerData.class);
    }

    @Mod.EventBusSubscriber(modid = AnimeGacha.MODID)
    public static final class Events {
        @SubscribeEvent
        public static void attach(AttachCapabilitiesEvent<Entity> event) {
            if (event.getObject() instanceof Player) {
                Provider p = new Provider();
                event.addCapability(KEY, p);
            }
        }

        @SubscribeEvent
        public static void clone(PlayerEvent.Clone event) {
            Player oldP = event.getOriginal();
            oldP.reviveCaps();
            oldP.getCapability(PLAYER_DATA).ifPresent(oldData ->
                    event.getEntity().getCapability(PLAYER_DATA).ifPresent(newData -> newData.copyFrom(oldData)));
            oldP.invalidateCaps();
        }
    }

    public static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final PlayerData data = new PlayerData();
        private final LazyOptional<PlayerData> optional = LazyOptional.of(() -> data);

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return cap == PLAYER_DATA ? optional.cast() : LazyOptional.empty();
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.save(false);
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            data.load(nbt);
        }
    }
}
