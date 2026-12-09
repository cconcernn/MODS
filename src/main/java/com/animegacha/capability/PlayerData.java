package com.animegacha.capability;

import com.animegacha.character.progression.CharacterProgress;
import com.animegacha.player.attributes.Stat;
import com.animegacha.player.rank.Rank;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/**
 * All persistent per-player state of Anime Gacha. Stored as a Forge capability on the player, copied on death,
 * versioned via {@link #DATA_VERSION} with migration in {@link #load(CompoundTag)}.
 */
public final class PlayerData {
    public static final int DATA_VERSION = 2; // 2 = 1.1.0 (character stages)
    public static final int MAX_SLOTS = 6;

    // ---------- player progression
    public int level = 1;
    public long exp = 0;
    public int statPoints = 0;
    public int skillPoints = 0;
    public final int[] stats = new int[Stat.values().length];
    public Rank rank = Rank.E;
    public ResourceLocation primaryClass = null;
    public ResourceLocation secondaryClass = null;
    public final Set<String> unlockedNodes = new LinkedHashSet<>();
    public final Set<ResourceLocation> learnedAbilities = new LinkedHashSet<>();
    public final ResourceLocation[] abilitySlots = new ResourceLocation[MAX_SLOTS];
    public float mana = 0;
    public float stamina = 0;
    public final Map<ResourceLocation, Long> cooldowns = new HashMap<>();
    public boolean statsInitialised = false;

    // ---------- gacha
    public long crystals = 0;
    public int seals = 0;
    public int pity4 = 0;
    public int pity5 = 0;
    public int pity6 = 0;
    public long totalPulls = 0;
    public final Deque<HistoryEntry> history = new ArrayDeque<>();
    public ResourceLocation target = null;
    public ResourceLocation lastBanner = null;

    // ---------- collection & party
    public final Map<ResourceLocation, CharacterProgress> collection = new LinkedHashMap<>();
    public final List<ResourceLocation> party = new ArrayList<>();
    public final Map<ResourceLocation, ActiveSummon> active = new LinkedHashMap<>();
    public final Set<ResourceLocation> resummonOnLogin = new LinkedHashSet<>();

    // ---------- quests & exploration
    public final Map<ResourceLocation, QuestState> quests = new LinkedHashMap<>();
    public final Set<String> discoveredStructures = new LinkedHashSet<>();
    public final Set<Long> structureStarts = new LinkedHashSet<>();
    public final Set<String> visitedDimensions = new LinkedHashSet<>();
    public final Map<String, Long> counters = new TreeMap<>();

    // ---------- runtime only (not saved)
    public transient boolean dirty = true;
    public transient boolean resourcesDirty = true;
    public transient Map<String, Double> bonusCache = null;
    public transient CompoundTag derived = new CompoundTag();
    public transient boolean migratedFrom1 = false;

    /** character is null for a pull that gave tier reward items. */
    public record HistoryEntry(@javax.annotation.Nullable ResourceLocation character, int rarity, ResourceLocation banner, long time, boolean isNew) {
        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("c", character == null ? "" : character.toString()); // empty = tier reward items
            t.putInt("r", rarity);
            if (banner != null) t.putString("b", banner.toString());
            t.putLong("t", time);
            t.putBoolean("n", isNew);
            return t;
        }

        static HistoryEntry load(CompoundTag t) {
            String cs = t.getString("c");
            ResourceLocation c = cs.isEmpty() ? null : ResourceLocation.tryParse(cs);
            if (c == null && !cs.isEmpty()) return null;
            return new HistoryEntry(c, t.getInt("r"), t.contains("b") ? ResourceLocation.tryParse(t.getString("b")) : null, t.getLong("t"), t.getBoolean("n"));
        }
    }

    public record ActiveSummon(UUID entity, UUID token) {}

    public static final class QuestState {
        public int[] progress;
        public int status; // 0 active, 1 completed (claimable), 2 claimed
        public long claimedAt;

        public QuestState(int objectives) {
            progress = new int[objectives];
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putIntArray("p", progress);
            t.putInt("s", status);
            t.putLong("c", claimedAt);
            return t;
        }

        static QuestState load(CompoundTag t) {
            int[] p = t.getIntArray("p");
            QuestState q = new QuestState(p.length);
            q.progress = p;
            q.status = t.getInt("s");
            q.claimedAt = t.getLong("c");
            return q;
        }
    }

    public int stat(Stat s) {
        return stats[s.ordinal()];
    }

    public void markDirty() {
        dirty = true;
        bonusCache = null;
    }

    public void addCounter(String key, long amount) {
        counters.merge(key, amount, Long::sum);
    }

    public long counter(String key) {
        return counters.getOrDefault(key, 0L);
    }

    public CharacterProgress character(ResourceLocation id) {
        return collection.get(id);
    }

    public int unlockedSlots(int base, int max) {
        int slots = base;
        if (rank.atLeast(Rank.C)) slots++;
        if (rank.atLeast(Rank.A)) slots++;
        return Math.min(Math.min(max, MAX_SLOTS), slots);
    }

    // ------------------------------------------------------------------ NBT

    public CompoundTag save(boolean forClient) {
        CompoundTag t = new CompoundTag();
        t.putInt("version", DATA_VERSION);
        t.putInt("level", level);
        t.putLong("exp", exp);
        t.putInt("statPoints", statPoints);
        t.putInt("skillPoints", skillPoints);
        t.putIntArray("stats", stats);
        t.putString("rank", rank.name());
        if (primaryClass != null) t.putString("class", primaryClass.toString());
        if (secondaryClass != null) t.putString("class2", secondaryClass.toString());
        t.put("nodes", strings(unlockedNodes));
        ListTag learned = new ListTag();
        learnedAbilities.forEach(a -> learned.add(StringTag.valueOf(a.toString())));
        t.put("learned", learned);
        ListTag slots = new ListTag();
        for (ResourceLocation s : abilitySlots) slots.add(StringTag.valueOf(s == null ? "" : s.toString()));
        t.put("slots", slots);
        t.putFloat("mana", mana);
        t.putFloat("stamina", stamina);
        t.putBoolean("statsInit", statsInitialised);
        CompoundTag cds = new CompoundTag();
        cooldowns.forEach((k, v) -> cds.putLong(k.toString(), v));
        t.put("cooldowns", cds);

        t.putLong("crystals", crystals);
        t.putInt("seals", seals);
        t.putInt("pity4", pity4);
        t.putInt("pity5", pity5);
        t.putInt("pity6", pity6);
        t.putLong("totalPulls", totalPulls);
        ListTag hist = new ListTag();
        history.forEach(h -> hist.add(h.save()));
        t.put("history", hist);
        if (target != null) t.putString("target", target.toString());
        if (lastBanner != null) t.putString("lastBanner", lastBanner.toString());

        ListTag coll = new ListTag();
        collection.values().forEach(c -> coll.add(c.save()));
        t.put("collection", coll);
        ListTag partyTag = new ListTag();
        party.forEach(p -> partyTag.add(StringTag.valueOf(p.toString())));
        t.put("party", partyTag);
        ListTag act = new ListTag();
        active.forEach((k, v) -> {
            CompoundTag a = new CompoundTag();
            a.putString("id", k.toString());
            a.putUUID("entity", v.entity());
            a.putUUID("token", v.token());
            act.add(a);
        });
        t.put("active", act);
        ListTag res = new ListTag();
        resummonOnLogin.forEach(r -> res.add(StringTag.valueOf(r.toString())));
        t.put("resummon", res);

        CompoundTag q = new CompoundTag();
        quests.forEach((k, v) -> q.put(k.toString(), v.save()));
        t.put("quests", q);
        t.put("structures", strings(discoveredStructures));
        if (!forClient) {
            long[] starts = structureStarts.stream().mapToLong(Long::longValue).toArray();
            t.putLongArray("structureStarts", starts);
        }
        t.put("dimensions", strings(visitedDimensions));
        CompoundTag cnt = new CompoundTag();
        counters.forEach(cnt::putLong);
        t.put("counters", cnt);
        if (forClient) t.put("derived", derived.copy());
        return t;
    }

    public void load(CompoundTag t) {
        int version = t.getInt("version");
        if (version > DATA_VERSION) {
            com.animegacha.AnimeGacha.LOGGER.warn("Player data was saved by a newer Anime Gacha version ({} > {}); loading what is understood.", version, DATA_VERSION);
        }
        level = Math.max(1, t.getInt("level"));
        exp = t.getLong("exp");
        statPoints = t.getInt("statPoints");
        skillPoints = t.getInt("skillPoints");
        int[] st = t.getIntArray("stats");
        Arrays.fill(stats, 0);
        System.arraycopy(st, 0, stats, 0, Math.min(st.length, stats.length));
        rank = Rank.byName(t.getString("rank"));
        primaryClass = t.contains("class") ? ResourceLocation.tryParse(t.getString("class")) : null;
        secondaryClass = t.contains("class2") ? ResourceLocation.tryParse(t.getString("class2")) : null;
        unlockedNodes.clear();
        readStrings(t.getList("nodes", Tag.TAG_STRING), unlockedNodes);
        learnedAbilities.clear();
        ListTag learned = t.getList("learned", Tag.TAG_STRING);
        for (int i = 0; i < learned.size(); i++) {
            ResourceLocation r = ResourceLocation.tryParse(learned.getString(i));
            if (r != null) learnedAbilities.add(r);
        }
        Arrays.fill(abilitySlots, null);
        ListTag slots = t.getList("slots", Tag.TAG_STRING);
        for (int i = 0; i < Math.min(MAX_SLOTS, slots.size()); i++) {
            String s = slots.getString(i);
            abilitySlots[i] = s.isEmpty() ? null : ResourceLocation.tryParse(s);
        }
        mana = t.getFloat("mana");
        stamina = t.getFloat("stamina");
        statsInitialised = t.getBoolean("statsInit");
        cooldowns.clear();
        CompoundTag cds = t.getCompound("cooldowns");
        for (String k : cds.getAllKeys()) {
            ResourceLocation r = ResourceLocation.tryParse(k);
            if (r != null) cooldowns.put(r, cds.getLong(k));
        }

        crystals = t.getLong("crystals");
        seals = t.getInt("seals");
        pity4 = t.getInt("pity4");
        pity5 = t.getInt("pity5");
        pity6 = t.getInt("pity6");
        totalPulls = t.getLong("totalPulls");
        history.clear();
        ListTag hist = t.getList("history", Tag.TAG_COMPOUND);
        for (int i = 0; i < hist.size(); i++) {
            HistoryEntry h = HistoryEntry.load(hist.getCompound(i));
            if (h != null) history.addLast(h);
        }
        target = t.contains("target") ? ResourceLocation.tryParse(t.getString("target")) : null;
        lastBanner = t.contains("lastBanner") ? ResourceLocation.tryParse(t.getString("lastBanner")) : null;

        collection.clear();
        ListTag coll = t.getList("collection", Tag.TAG_COMPOUND);
        for (int i = 0; i < coll.size(); i++) {
            CharacterProgress c = CharacterProgress.load(coll.getCompound(i));
            if (c != null) collection.put(c.id, c);
        }
        party.clear();
        ListTag partyTag = t.getList("party", Tag.TAG_STRING);
        for (int i = 0; i < partyTag.size(); i++) {
            ResourceLocation r = ResourceLocation.tryParse(partyTag.getString(i));
            if (r != null && !party.contains(r)) party.add(r);
        }
        active.clear();
        ListTag act = t.getList("active", Tag.TAG_COMPOUND);
        for (int i = 0; i < act.size(); i++) {
            CompoundTag a = act.getCompound(i);
            ResourceLocation r = ResourceLocation.tryParse(a.getString("id"));
            if (r != null && a.hasUUID("entity") && a.hasUUID("token")) active.put(r, new ActiveSummon(a.getUUID("entity"), a.getUUID("token")));
        }
        resummonOnLogin.clear();
        ListTag res = t.getList("resummon", Tag.TAG_STRING);
        for (int i = 0; i < res.size(); i++) {
            ResourceLocation r = ResourceLocation.tryParse(res.getString(i));
            if (r != null) resummonOnLogin.add(r);
        }

        quests.clear();
        CompoundTag q = t.getCompound("quests");
        for (String k : q.getAllKeys()) {
            ResourceLocation r = ResourceLocation.tryParse(k);
            if (r != null) quests.put(r, QuestState.load(q.getCompound(k)));
        }
        discoveredStructures.clear();
        readStrings(t.getList("structures", Tag.TAG_STRING), discoveredStructures);
        structureStarts.clear();
        for (long l : t.getLongArray("structureStarts")) structureStarts.add(l);
        visitedDimensions.clear();
        readStrings(t.getList("dimensions", Tag.TAG_STRING), visitedDimensions);
        counters.clear();
        CompoundTag cnt = t.getCompound("counters");
        for (String k : cnt.getAllKeys()) counters.put(k, cnt.getLong(k));
        derived = t.contains("derived") ? t.getCompound("derived") : new CompoundTag();

        // ---- migrations: version 0 (pre-release) had no stat initialisation flag
        if (version < 1 && !statsInitialised && Arrays.stream(stats).sum() > 0) statsInitialised = true;
        // version 1 (1.0.0) -> 2 (1.1.0): character stages are derived from levels in CharacterProgress.load, so every
        // owned character keeps its level, exp, bond, awakening, shards, costumes and equipment. Pity counters, crystals,
        // seals, history, stats, skills and quests are read unchanged above. Counted once for the server log.
        if (version >= 1 && version < 2 && !collection.isEmpty()) migratedFrom1 = true;
        bonusCache = null;
        dirty = true;
    }

    public void copyFrom(PlayerData other) {
        load(other.save(false));
    }

    private static ListTag strings(Collection<String> c) {
        ListTag l = new ListTag();
        c.forEach(s -> l.add(StringTag.valueOf(s)));
        return l;
    }

    private static void readStrings(ListTag l, Collection<String> out) {
        for (int i = 0; i < l.size(); i++) out.add(l.getString(i));
    }
}
