package com.animegacha.player.rank;

import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.config.AGConfig;
import com.animegacha.gacha.currency.CurrencyManager;
import com.animegacha.player.attributes.AttributeManager;
import com.animegacha.quest.QuestManager;
import com.animegacha.util.Lang;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Rank promotion: requires the level of the next rank AND completing its trial quest. */
public final class RankManager {
    private RankManager() {}

    /** Called by trial quest rewards. */
    public static boolean promote(ServerPlayer player, Rank target) {
        PlayerData d = AGCapabilities.get(player);
        if (target.ordinal() != d.rank.ordinal() + 1) return false;
        if (d.level < target.minLevel) {
            player.displayClientMessage(Lang.tr("msg.rank_need_level", target.minLevel), false);
            return false;
        }
        d.rank = target;
        d.skillPoints += AGConfig.SKILL_POINTS_PER_RANK.get();
        d.markDirty();
        CurrencyManager.add(player, AGConfig.CRYSTALS_PER_RANK.get(), "rank");
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1F, 1F);
        player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1, player.getZ(), 60, 0.5, 1, 0.5, 0.3);
        Component title = target.title();
        player.server.getPlayerList().broadcastSystemMessage(Lang.tr("msg.rank_up_broadcast", player.getDisplayName(), target.name(), title)
                .withStyle(s -> s.withColor(target.color)), false);
        AttributeManager.apply(player);
        com.animegacha.party.PartyManager.refreshAll(player);
        QuestManager.refresh(player);
        return true;
    }

    /** Admin: set rank directly. */
    public static void set(ServerPlayer player, Rank rank) {
        PlayerData d = AGCapabilities.get(player);
        d.rank = rank;
        d.markDirty();
        com.animegacha.party.PartyManager.refreshAll(player);
        QuestManager.refresh(player);
    }
}
