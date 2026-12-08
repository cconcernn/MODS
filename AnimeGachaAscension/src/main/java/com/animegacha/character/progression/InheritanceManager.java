package com.animegacha.character.progression;

import com.animegacha.ability.AbilityDefinition;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.data.InheritanceDefinition;
import com.animegacha.data.AGData;
import com.animegacha.player.attributes.AttributeManager;
import com.animegacha.player.attributes.Stat;
import com.animegacha.player.classes.ClassManager;
import com.animegacha.player.rank.Rank;
import com.animegacha.util.Lang;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Learning abilities from owned characters ("ability inheritance"). */
public final class InheritanceManager {
    private InheritanceManager() {}

    /** @return null if learnable, otherwise the reason. */
    public static Component check(PlayerData d, CharacterDefinition def, InheritanceDefinition inh) {
        CharacterProgress p = d.character(def.id);
        if (p == null) return Lang.tr("inherit.reason.not_owned");
        if (d.learnedAbilities.contains(inh.ability())) return Lang.tr("inherit.reason.known");
        if (p.bond < inh.bond()) return Lang.tr("inherit.reason.bond", inh.bond());
        if (p.level < inh.characterLevel()) return Lang.tr("inherit.reason.char_level", inh.characterLevel());
        if (p.awakening < inh.awakening()) return Lang.tr("inherit.reason.awakening", inh.awakening());
        if (d.level < inh.playerLevel()) return Lang.tr("inherit.reason.player_level", inh.playerLevel());
        if (!d.rank.atLeast(Rank.byName(inh.rank()))) return Lang.tr("inherit.reason.rank", inh.rank());
        Stat s = Stat.byName(inh.stat());
        if (s != null && d.stat(s) < inh.statValue()) return Lang.tr("inherit.reason.stat", s.name(), inh.statValue());
        if (inh.quest() != null) {
            PlayerData.QuestState q = d.quests.get(inh.quest());
            if (q == null || q.status < 1) return Lang.tr("inherit.reason.trial");
        }
        return null;
    }

    public static boolean learn(ServerPlayer player, ResourceLocation character, ResourceLocation ability) {
        PlayerData d = AGCapabilities.get(player);
        CharacterDefinition def = AGData.CHARACTERS.get(character);
        if (def == null) return false;
        InheritanceDefinition inh = null;
        for (InheritanceDefinition i : def.inheritance) if (i.ability().equals(ability)) inh = i;
        if (inh == null) return false;
        Component reason = check(d, def, inh);
        if (reason != null) {
            player.displayClientMessage(reason, true);
            return false;
        }
        d.learnedAbilities.add(ability);
        ClassManager.autoSlot(d, ability);
        d.markDirty();
        AttributeManager.apply(player);
        AbilityDefinition a = AGData.ABILITIES.get(ability);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1F, 1F);
        if (a != null) player.sendSystemMessage(Lang.tr("msg.inherited", a.name(), def.name()).withStyle(st -> st.withColor(0xF2C94C)));
        return true;
    }
}
