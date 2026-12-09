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
import javax.annotation.Nullable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Server-authoritative gacha (1.1.0 rules).
 * <ul>
 *   <li>The rarity of every pull is rolled from the configured rates (default 50 / 32 / 15 / 2.7 / 0.3 %), the same
 *   on every banner. Rates are never shifted towards higher rarities when a banner lacks some rarity.</li>
 *   <li>If the banner has no character of the rolled rarity, a character of that rarity is taken from the banner's
 *   fill pool (the standard banner); if none exists anywhere, the pull gives the configured tier reward items.</li>
 *   <li>Independent hard guarantees: 4-star+ by pull {@code pity4Star}, 5-star+ by {@code pity5Star}, 6-star by
 *   {@code pity6Star}. A higher result also satisfies (resets) the lower counters.</li>
 * </ul>
 * LUK never affects these odds.
 */
public final class GachaService {
    public static final int MIN_RARITY = 2;
    public static final int MAX_RARITY = 6;

    private GachaService() {}

    /**
     * One pull. {@code character} is null when the pull gave tier reward items ({@code items}) instead.
     * {@code fromFill}: the character came from the fill (standard) pool, not from this banner's own pool.
     */
    public record PullResult(@Nullable ResourceLocation character, int rarity, boolean isNew, int shards, boolean featured,
                             List<ItemStack> items, boolean fromFill) {
        public PullResult(ResourceLocation character, int rarity, boolean isNew, int shards, boolean featured) {
            this(character, rarity, isNew, shards, featured, List.of(), false);
        }

        public boolean isItems() {
            return character == null;
        }
    }

    /** Where results of a rarity come from on a banner (shown in the UI). */
    public enum Source { BANNER, FILL, ITEMS }

    public record RateLine(int rarity, double chance, Source source, int count) {}

    public static List<CharacterDefinition> pool(BannerDefinition banner) {
        List<CharacterDefinition> out = new ArrayList<>();
        for (CharacterDefinition c : AGData.CHARACTERS.values()) if (banner.matches(c)) out.add(c);
        return out;
    }

    @Nullable
    public static BannerDefinition fillBanner(BannerDefinition banner) {
        if (banner.fillFrom == null || banner.fillFrom.equals(banner.id)) return null;
        return AGData.BANNERS.get(banner.fillFrom);
    }

    /** Configured probability (0..1) of each rarity 2..6. Identical for every banner. */
    public static Map<Integer, Double> rates(BannerDefinition banner) {
        return baseRates();
    }

    public static Map<Integer, Double> baseRates() {
        Map<Integer, Double> m = new TreeMap<>();
        double total = 0;
        for (int r = MIN_RARITY; r <= MAX_RARITY; r++) total += Math.max(0, AGConfig.rateFor(r));
        for (int r = MIN_RARITY; r <= MAX_RARITY; r++) m.put(r, total <= 0 ? (r == MIN_RARITY ? 1.0 : 0.0) : Math.max(0, AGConfig.rateFor(r)) / total);
        return m;
    }

    /** Full transparency table for the UI: chance, where the result comes from and how many characters are possible. */
    public static List<RateLine> rateTable(BannerDefinition banner) {
        List<CharacterDefinition> own = pool(banner);
        BannerDefinition fill = fillBanner(banner);
        List<CharacterDefinition> fillPool = fill == null ? List.of() : pool(fill);
        List<RateLine> out = new ArrayList<>();
        baseRates().forEach((r, p) -> {
            long n = own.stream().filter(c -> c.rarity == r).count();
            if (n > 0) out.add(new RateLine(r, p, Source.BANNER, (int) n));
            else {
                long f = fillPool.stream().filter(c -> c.rarity == r).count();
                out.add(f > 0 ? new RateLine(r, p, Source.FILL, (int) f) : new RateLine(r, p, Source.ITEMS, 0));
            }
        });
        return out;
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
        if (pool.isEmpty() && fillBanner(banner) == null) {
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
        int rarity = rollRarity(d.pity4, d.pity5, d.pity6, random);
        // pity bookkeeping: a higher result satisfies the lower guarantees too
        d.pity4 = rarity >= 4 ? 0 : d.pity4 + 1;
        d.pity5 = rarity >= 5 ? 0 : d.pity5 + 1;
        d.pity6 = rarity >= 6 ? 0 : d.pity6 + 1;
        d.totalPulls++;
        d.seals += AGConfig.SEALS_PER_PULL.get();
        d.addCounter("pulls", 1);
        d.addCounter("pulls_" + rarity, 1);
        Pick pick = pickCharacter(banner, pool, rarity, random);
        if (pick == null) {
            List<ItemStack> items = tierRewards(rarity);
            for (ItemStack st : items) {
                ItemStack copy = st.copy();
                if (!player.getInventory().add(copy)) player.drop(copy, false);
            }
            d.history.addFirst(new PlayerData.HistoryEntry(null, rarity, banner.id, player.level().getGameTime(), false));
            while (d.history.size() > AGConfig.HISTORY_SIZE.get()) d.history.removeLast();
            d.markDirty();
            return new PullResult(null, rarity, false, 0, false, items, false);
        }
        PullResult r = grant(player, d, pick.character().id, banner.id);
        return new PullResult(r.character(), r.rarity(), r.isNew(), r.shards(), pick.character().id.equals(banner.featured), List.of(), pick.fromFill());
    }

    /**
     * Rarity of one pull from the configured rates and the three independent pity counters (pulls since the last
     * 4+, 5+ and 6-star result). Pure function: used by the server and by the probability simulations in GameTests.
     */
    public static int rollRarity(int pity4, int pity5, int pity6, RandomSource random) {
        int min = MIN_RARITY;
        if (pity6 + 1 >= AGConfig.PITY_6.get()) return MAX_RARITY;
        if (pity5 + 1 >= AGConfig.PITY_5.get()) min = 5;
        else if (pity4 + 1 >= AGConfig.PITY_4.get()) min = 4;
        Map<Integer, Double> rates = baseRates();
        double total = 0;
        for (Map.Entry<Integer, Double> e : rates.entrySet()) if (e.getKey() >= min) total += e.getValue();
        if (total <= 0) return min;
        double roll = random.nextDouble() * total;
        double acc = 0;
        int last = min;
        for (Map.Entry<Integer, Double> e : rates.entrySet()) {
            if (e.getKey() < min) continue;
            acc += e.getValue();
            last = e.getKey();
            if (roll < acc) return e.getKey();
        }
        return last;
    }

    public record Pick(CharacterDefinition character, boolean fromFill) {}

    /** Character of exactly the rolled rarity: banner pool first, then the fill pool; null means tier reward items. */
    @Nullable
    public static Pick pickCharacter(BannerDefinition banner, List<CharacterDefinition> pool, int rarity, RandomSource random) {
        List<CharacterDefinition> candidates = new ArrayList<>();
        for (CharacterDefinition c : pool) if (c.rarity == rarity) candidates.add(c);
        boolean fromFill = false;
        if (candidates.isEmpty()) {
            BannerDefinition fill = fillBanner(banner);
            if (fill != null) for (CharacterDefinition c : pool(fill)) if (c.rarity == rarity) candidates.add(c);
            fromFill = true;
        }
        if (candidates.isEmpty()) return null;
        CharacterDefinition featured = null;
        for (CharacterDefinition c : candidates) if (c.id.equals(banner.featured)) featured = c;
        if (featured != null && candidates.size() > 1 && random.nextDouble() < banner.featuredShare) return new Pick(featured, fromFill);
        return new Pick(candidates.get(random.nextInt(candidates.size())), fromFill);
    }

    /** Parsed {@code tierRewards} config entries for a rarity. */
    public static List<ItemStack> tierRewards(int rarity) {
        List<ItemStack> out = new ArrayList<>();
        for (String s : AGConfig.TIER_REWARDS.get()) {
            int eq = s.indexOf('=');
            if (eq <= 0) continue;
            try {
                if (Integer.parseInt(s.substring(0, eq).trim()) != rarity) continue;
                String rest = s.substring(eq + 1).trim();
                int count = 1;
                int star = rest.indexOf('*');
                if (star > 0) {
                    count = Integer.parseInt(rest.substring(star + 1).trim());
                    rest = rest.substring(0, star).trim();
                }
                ResourceLocation id = ResourceLocation.tryParse(rest);
                Item item = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
                if (item != null && item != Items.AIR && count > 0) out.add(new ItemStack(item, Math.min(count, item.getMaxStackSize() * 4)));
            } catch (NumberFormatException ignored) {
                // malformed entry: skipped
            }
        }
        if (out.isEmpty()) out.add(new ItemStack(com.animegacha.registry.ModItems.EXP_BOOK.get(), rarity));
        return out;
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
