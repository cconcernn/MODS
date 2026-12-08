package com.animegacha.gacha;

import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.progression.CharacterProgress;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.gacha.banner.BannerDefinition;
import com.animegacha.gacha.currency.CurrencyManager;
import com.animegacha.network.AGNetwork;
import com.animegacha.network.packets.GachaResultPacket;
import com.animegacha.party.PartyManager;
import com.animegacha.quest.QuestManager;
import com.animegacha.util.Lang;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.*;

/**
 * Server-authoritative gacha. Rates come from config and are renormalised over rarities that actually exist in a
 * banner's pool, so a pull can never produce an empty/missing reward. Pity counters (4/5/6 star) persist in player
 * data. LUK never affects these odds.
 */
public final class GachaService {
    public static final int MIN_RARITY = 2;
    public static final int MAX_RARITY = 6;

    private GachaService() {}

    public record PullResult(ResourceLocation character, int rarity, boolean isNew, int shards, boolean featured) {}

    public static List<CharacterDefinition> pool(BannerDefinition banner) {
        List<CharacterDefinition> out = new ArrayList<>();
        for (CharacterDefinition c : AGData.CHARACTERS.values()) if (banner.matches(c)) out.add(c);
        return out;
    }

    /** Effective probability (0..1) of each rarity for a banner, as shown in the UI. */
    public static Map<Integer, Double> rates(BannerDefinition banner) {
        Set<Integer> present = new TreeSet<>();
        for (CharacterDefinition c : pool(banner)) present.add(c.rarity);
        return normalise(present, MIN_RARITY);
    }

    private static Map<Integer, Double> normalise(Set<Integer> present, int minRarity) {
        Map<Integer, Double> m = new TreeMap<>();
        double total = 0;
        for (int r : present) if (r >= minRarity) total += AGConfig.rateFor(r);
        if (total <= 0) {
            // all configured weights are zero for present rarities: fall back to uniform
            long n = present.stream().filter(r -> r >= minRarity).count();
            for (int r : present) if (r >= minRarity) m.put(r, 1.0 / Math.max(1, n));
            return m;
        }
        for (int r : present) if (r >= minRarity) m.put(r, AGConfig.rateFor(r) / total);
        return m;
    }

    public static int singleCost(BannerDefinition b) {
        return b.singleCost >= 0 ? b.singleCost : AGConfig.SINGLE_PULL_COST.get();
    }

    public static int tenCost(BannerDefinition b) {
        return b.tenCost >= 0 ? b.tenCost : AGConfig.TEN_PULL_COST.get();
    }

    /** Validates, charges and performs the pulls; sends results to the client. */
    public static List<PullResult> pull(ServerPlayer player, ResourceLocation bannerId, int count) {
        BannerDefinition banner = AGData.BANNERS.get(bannerId);
        if (banner == null || !banner.enabled || (count != 1 && count != 10)) return List.of();
        List<CharacterDefinition> pool = pool(banner);
        if (pool.isEmpty()) {
            player.displayClientMessage(Lang.tr("msg.banner_empty"), true);
            return List.of();
        }
        PlayerData d = AGCapabilities.get(player);
        long cost = count == 10 ? tenCost(banner) : singleCost(banner);
        if (!CurrencyManager.spend(d, cost)) {
            player.displayClientMessage(Lang.tr("msg.not_enough_crystals", cost, d.crystals), true);
            return List.of();
        }
        List<PullResult> results = new ArrayList<>();
        for (int i = 0; i < count; i++) results.add(rollAndGrant(player, d, banner, pool, player.getRandom()));
        d.lastBanner = bannerId;
        d.markDirty();
        QuestManager.onPull(player, count);
        AGNetwork.sendTo(player, new GachaResultPacket(bannerId, results));
        return results;
    }

    /** One roll with pity rules; also used by tests. Applies the reward to player data. */
    public static PullResult rollAndGrant(ServerPlayer player, PlayerData d, BannerDefinition banner, List<CharacterDefinition> pool, RandomSource random) {
        int rarity = rollRarity(d, pool, random);
        CharacterDefinition chosen = pickCharacter(banner, pool, rarity, random);
        // pity bookkeeping: guarantees interact correctly because higher rarities reset lower counters too
        d.pity4 = chosen.rarity >= 4 ? 0 : d.pity4 + 1;
        d.pity5 = chosen.rarity >= 5 ? 0 : d.pity5 + 1;
        d.pity6 = chosen.rarity >= 6 ? 0 : d.pity6 + 1;
        d.totalPulls++;
        d.seals += AGConfig.SEALS_PER_PULL.get();
        d.addCounter("pulls", 1);
        PullResult r = grant(player, d, chosen.id, banner.id);
        return new PullResult(r.character(), r.rarity(), r.isNew(), r.shards(), chosen.id.equals(banner.featured));
    }

    static int rollRarity(PlayerData d, List<CharacterDefinition> pool, RandomSource random) {
        Set<Integer> present = new TreeSet<>();
        for (CharacterDefinition c : pool) present.add(c.rarity);
        int highest = ((TreeSet<Integer>) present).last();
        int min = MIN_RARITY;
        // hard guarantees (the pull number that reaches the threshold is guaranteed)
        if (d.pity6 + 1 >= AGConfig.PITY_6.get() && present.contains(6)) return 6;
        if (d.pity5 + 1 >= AGConfig.PITY_5.get()) min = Math.max(min, 5);
        else if (d.pity4 + 1 >= AGConfig.PITY_4.get()) min = Math.max(min, 4);
        if (min > highest) min = highest; // banner without such rarity: best available
        Map<Integer, Double> rates = normalise(present, min);
        if (rates.isEmpty()) return highest;
        double roll = random.nextDouble();
        double acc = 0;
        int last = highest;
        for (Map.Entry<Integer, Double> e : rates.entrySet()) {
            acc += e.getValue();
            last = e.getKey();
            if (roll < acc) return e.getKey();
        }
        return last;
    }

    static CharacterDefinition pickCharacter(BannerDefinition banner, List<CharacterDefinition> pool, int rarity, RandomSource random) {
        List<CharacterDefinition> candidates = new ArrayList<>();
        for (CharacterDefinition c : pool) if (c.rarity == rarity) candidates.add(c);
        if (candidates.isEmpty()) candidates.addAll(pool); // cannot happen with present-rarity rolls, but never return nothing
        CharacterDefinition featured = null;
        for (CharacterDefinition c : candidates) if (c.id.equals(banner.featured)) featured = c;
        if (featured != null && candidates.size() > 1 && random.nextDouble() < banner.featuredShare) return featured;
        return candidates.get(random.nextInt(candidates.size()));
    }

    /** Gives a character: new entry, or Soul Shards for a duplicate (never a second NPC). */
    public static PullResult grant(ServerPlayer player, PlayerData d, ResourceLocation id, ResourceLocation banner) {
        CharacterDefinition def = AGData.CHARACTERS.get(id);
        int rarity = def == null ? 3 : def.rarity;
        CharacterProgress p = d.collection.get(id);
        boolean isNew = p == null;
        int shards = 0;
        if (isNew) {
            p = new CharacterProgress(id);
            p.obtainedAt = PartyManager.now(player);
            d.collection.put(id, p);
            if (d.party.size() < AGConfig.MAX_PARTY_SIZE.get()) d.party.add(id);
        } else {
            shards = AGConfig.duplicateShards(rarity);
            p.shards += shards;
            p.duplicates++;
        }
        d.history.addFirst(new PlayerData.HistoryEntry(id, rarity, banner, player.level().getGameTime(), isNew));
        while (d.history.size() > AGConfig.HISTORY_SIZE.get()) d.history.removeLast();
        d.markDirty();
        if (isNew) QuestManager.refresh(player);
        return new PullResult(id, rarity, isNew, shards, false);
    }

    /** Target system: spend Astral Seals to obtain the chosen character directly (no randomness). */
    public static boolean redeemTarget(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        CharacterDefinition def = AGData.CHARACTERS.get(d.target);
        if (def == null || def.hidden) {
            player.displayClientMessage(Lang.tr("msg.no_target"), true);
            return false;
        }
        int cost = AGConfig.targetSealCost(def.rarity);
        if (d.seals < cost) {
            player.displayClientMessage(Lang.tr("msg.not_enough_seals", cost, d.seals), true);
            return false;
        }
        d.seals -= cost;
        PullResult r = grant(player, d, def.id, null);
        d.markDirty();
        AGNetwork.sendTo(player, new GachaResultPacket(null, List.of(r)));
        return true;
    }

    public static boolean setTarget(ServerPlayer player, ResourceLocation id) {
        CharacterDefinition def = AGData.CHARACTERS.get(id);
        if (def == null || def.hidden) return false;
        PlayerData d = AGCapabilities.get(player);
        d.target = id;
        d.markDirty();
        return true;
    }
}
