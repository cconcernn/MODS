package com.animegacha.character.relationship;

import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.animation.CompanionAnimations;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.progression.CharacterProgress;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.party.PartyManager;
import com.animegacha.quest.QuestManager;
import com.animegacha.util.Lang;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Friendship / trust levels 0..10. No romance is required anywhere. */
public final class BondManager {
    public static final int MAX_BOND = 10;
    /** Bond levels at which a story chapter unlocks. */
    public static final int[] STORY_BONDS = {2, 5, 8, 10};

    private BondManager() {}

    public static int needed(int level) {
        return 100 + 60 * level;
    }

    public static void add(ServerPlayer player, ResourceLocation id, int amount) {
        if (!AGConfig.BOND_ENABLED.get() || amount <= 0) return;
        PlayerData d = AGCapabilities.get(player);
        CharacterProgress p = d.character(id);
        if (p == null || p.bond >= MAX_BOND) return;
        p.bondExp += (int) Math.max(1, Math.round(amount * AGConfig.BOND_MULTIPLIER.get()));
        boolean up = false;
        while (p.bond < MAX_BOND && p.bondExp >= needed(p.bond)) {
            p.bondExp -= needed(p.bond);
            p.bond++;
            up = true;
        }
        if (p.bond >= MAX_BOND) p.bondExp = 0;
        d.markDirty();
        if (up) {
            CharacterDefinition def = AGData.CHARACTERS.get(id);
            if (def != null) player.sendSystemMessage(Lang.tr("msg.bond_up", def.name(), p.bond).withStyle(s -> s.withColor(0xF2A7D8)));
            CompanionEntity e = PartyManager.findActive(player, id);
            if (e != null) {
                e.applyProgress(p.level, p.awakening, p.bond, null);
                DialogueManager.say(e, player, "bond_up");
                e.triggerAnim(CompanionAnimations.ACTION, "greet");
            }
            QuestManager.refresh(player);
        }
    }

    public static void talk(ServerPlayer player, CompanionEntity e) {
        PlayerData d = AGCapabilities.get(player);
        CharacterProgress p = d.character(e.getCharacterId());
        if (p == null) return;
        String tier = p.bond >= 8 ? "talk_high" : p.bond >= 4 ? "talk_mid" : "talk_low";
        if (!DialogueManager.say(e, player, tier)) DialogueManager.say(e, player, "greeting");
        e.triggerAnim(CompanionAnimations.ACTION, "greet");
        talkBond(player, e);
    }

    /** Talking (right click or chat) gives a little bond, at most once per talk cooldown. */
    public static void talkBond(ServerPlayer player, CompanionEntity e) {
        CharacterProgress p = AGCapabilities.get(player).character(e.getCharacterId());
        if (p == null) return;
        long now = player.level().getGameTime();
        if (now - p.lastTalk >= AGConfig.TALK_COOLDOWN.get()) {
            p.lastTalk = now;
            add(player, p.id, 8);
        }
    }

    /** @return true when the item was accepted as a gift (and consumed). */
    public static boolean tryGift(ServerPlayer player, CompanionEntity e, ItemStack stack) {
        CharacterDefinition def = e.definition();
        PlayerData d = AGCapabilities.get(player);
        CharacterProgress p = d.character(e.getCharacterId());
        if (def == null || p == null) return false;
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        boolean loved = def.lovedGifts.contains(itemId);
        boolean liked = def.likedGifts.contains(itemId);
        boolean food = stack.isEdible();
        if (!loved && !liked && !food) return false;
        long day = player.level().getDayTime() / 24000L;
        if (p.giftDay != day) {
            p.giftDay = day;
            p.giftsToday = 0;
        }
        if (p.giftsToday >= AGConfig.GIFTS_PER_DAY.get()) {
            player.displayClientMessage(Lang.tr("msg.gift_limit", def.name()), true);
            return true;
        }
        p.giftsToday++;
        if (!player.getAbilities().instabuild) stack.shrink(1);
        int amount = loved ? 40 : liked ? 20 : 6;
        e.heal(4.0F);
        DialogueManager.say(e, player, loved ? "gift_loved" : "gift");
        if (e.level() instanceof ServerLevel sl) {
            sl.sendParticles(loved ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER, e.getX(), e.getY() + e.getBbHeight() + 0.2, e.getZ(), loved ? 6 : 4, 0.3, 0.2, 0.3, 0.02);
            sl.playSound(null, e.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.5F, 1.2F);
        }
        add(player, p.id, amount);
        return true;
    }

    public static int unlockedStories(CharacterDefinition def, int bond) {
        int n = 0;
        for (int b : STORY_BONDS) if (bond >= b) n++;
        return Math.min(n, def.stories);
    }
}
