package com.animegacha.character.progression;

import com.animegacha.character.ai.CompanionMode;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashSet;
import java.util.Set;

/** Per-player progress of one owned character. Lives in player data, never in the entity. */
public final class CharacterProgress {
    public static final int EQUIP_SLOTS = 6; // mainhand, offhand, head, chest, legs, feet
    public final ResourceLocation id;
    public int level = 1;
    public long exp = 0;
    public int bond = 0;
    public int bondExp = 0;
    public int awakening = 0;
    public int shards = 0;
    public String costume = "default";
    public final Set<String> unlockedCostumes = new LinkedHashSet<>();
    public final ItemStack[] equipment = new ItemStack[EQUIP_SLOTS];
    public long recoveryUntil = 0;
    public CompanionMode mode = CompanionMode.FOLLOW;
    public long lastTalk = -100000;
    public long giftDay = -1;
    public int giftsToday = 0;
    public int kills = 0;
    public long obtainedAt = 0;
    public long activeTicks = 0;
    public int duplicates = 0;
    /** 1.1.0: stage 0..4 (level cap 20/40/60/80/100) and kills counted at the level cap for the stage trial. */
    public int stage = 0;
    public int trialKills = 0;

    public CharacterProgress(ResourceLocation id) {
        this.id = id;
        unlockedCostumes.add("default");
        for (int i = 0; i < EQUIP_SLOTS; i++) equipment[i] = ItemStack.EMPTY;
    }

    public boolean isRecovering(long gameTime) {
        return recoveryUntil > gameTime;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("id", id.toString());
        t.putInt("level", level);
        t.putLong("exp", exp);
        t.putInt("bond", bond);
        t.putInt("bondExp", bondExp);
        t.putInt("awakening", awakening);
        t.putInt("shards", shards);
        t.putString("costume", costume);
        ListTag cos = new ListTag();
        unlockedCostumes.forEach(c -> cos.add(StringTag.valueOf(c)));
        t.put("costumes", cos);
        ListTag eq = new ListTag();
        for (int i = 0; i < EQUIP_SLOTS; i++) {
            CompoundTag e = new CompoundTag();
            if (!equipment[i].isEmpty()) equipment[i].save(e);
            eq.add(e);
        }
        t.put("equipment", eq);
        t.putLong("recoveryUntil", recoveryUntil);
        t.putInt("mode", mode.ordinal());
        t.putLong("lastTalk", lastTalk);
        t.putLong("giftDay", giftDay);
        t.putInt("giftsToday", giftsToday);
        t.putInt("kills", kills);
        t.putLong("obtainedAt", obtainedAt);
        t.putLong("activeTicks", activeTicks);
        t.putInt("duplicates", duplicates);
        t.putInt("stage", stage);
        t.putInt("trialKills", trialKills);
        return t;
    }

    public static CharacterProgress load(CompoundTag t) {
        ResourceLocation id = ResourceLocation.tryParse(t.getString("id"));
        if (id == null) return null;
        CharacterProgress p = new CharacterProgress(id);
        p.level = Math.max(1, t.getInt("level"));
        p.exp = t.getLong("exp");
        p.bond = t.getInt("bond");
        p.bondExp = t.getInt("bondExp");
        p.awakening = t.getInt("awakening");
        p.shards = t.getInt("shards");
        p.costume = t.contains("costume") ? t.getString("costume") : "default";
        ListTag cos = t.getList("costumes", Tag.TAG_STRING);
        for (int i = 0; i < cos.size(); i++) p.unlockedCostumes.add(cos.getString(i));
        ListTag eq = t.getList("equipment", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(EQUIP_SLOTS, eq.size()); i++) {
            CompoundTag e = eq.getCompound(i);
            p.equipment[i] = e.isEmpty() ? ItemStack.EMPTY : ItemStack.of(e);
        }
        p.recoveryUntil = t.getLong("recoveryUntil");
        p.mode = CompanionMode.byId(t.getInt("mode"));
        p.lastTalk = t.getLong("lastTalk");
        p.giftDay = t.getLong("giftDay");
        p.giftsToday = t.getInt("giftsToday");
        p.kills = t.getInt("kills");
        p.obtainedAt = t.getLong("obtainedAt");
        p.activeTicks = t.getLong("activeTicks");
        p.duplicates = t.getInt("duplicates");
        // 1.0.0 saves have no stage: derive it from the level so no level is ever lost (see PlayerData migration)
        p.stage = t.contains("stage") ? Math.max(0, Math.min(4, t.getInt("stage"))) : Progression.stageForLevel(p.level);
        p.trialKills = t.getInt("trialKills");
        return p;
    }
}
