package com.animegacha.gametest;

import com.animegacha.AnimeGacha;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.data.AGData;
import com.animegacha.gacha.GachaService;
import com.animegacha.gacha.banner.BannerDefinition;
import com.animegacha.party.PartyManager;
import com.animegacha.player.attributes.AttributeManager;
import com.animegacha.player.attributes.Stat;
import com.animegacha.player.level.LevelManager;
import com.animegacha.registry.ModEntities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Automated server-side checks. Run with {@code ./gradlew runGameTestServer}. Each test uses fresh mock players.
 */
@GameTestHolder(AnimeGacha.MODID)
@PrefixGameTestTemplate(false)
public class AGGameTests {
    private static final String T = "empty";
    private static final ResourceLocation STANDARD = new ResourceLocation(AnimeGacha.MODID, "standard");

    private static int counter;

    /**
     * Test player. GameTestHelper.makeMockServerPlayerInLevel() crashes on Forge 1.20.1 (NPE in Forge NetworkFilters
     * during placeNewPlayer), so tests use Forge fake players with a unique profile each. Fake players receive no packets.
     */
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = net.minecraftforge.common.util.FakePlayerFactory.get(h.getLevel(),
                new com.mojang.authlib.GameProfile(UUID.randomUUID(), "ag_test_" + (counter++)));
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5)));
        return p;
    }

    private static void check(GameTestHelper h, boolean ok, String msg) {
        if (!ok) h.fail(msg);
    }

    @GameTest(template = T)
    public static void dataLoaded(GameTestHelper h) {
        check(h, AGData.CHARACTERS.size() >= 6, "characters not loaded: " + AGData.CHARACTERS.size());
        check(h, AGData.ABILITIES.size() >= 30, "abilities not loaded: " + AGData.ABILITIES.size());
        check(h, AGData.CLASSES.size() >= 6, "classes not loaded");
        check(h, AGData.BANNERS.get(STANDARD) != null, "standard banner missing");
        check(h, AGData.QUESTS.size() >= 20, "quests not loaded");
        for (CharacterDefinition c : AGData.CHARACTERS.values()) {
            for (ResourceLocation a : c.allActiveAbilities()) check(h, AGData.ABILITIES.get(a) != null, c.id + " references missing ability " + a);
        }
        h.succeed();
    }

    @GameTest(template = T)
    public static void ratesAreFixedAndTransparent(GameTestHelper h) {
        double[] expected = {0.50, 0.32, 0.15, 0.027, 0.003};
        for (BannerDefinition b : AGData.BANNERS.values()) {
            List<GachaService.RateLine> table = GachaService.rateTable(b);
            double sum = table.stream().mapToDouble(GachaService.RateLine::chance).sum();
            check(h, Math.abs(sum - 1.0) < 1e-6, b.id + " rates sum " + sum);
            for (GachaService.RateLine line : table) {
                check(h, Math.abs(line.chance() - expected[line.rarity() - 2]) < 1e-9, b.id + " rate of " + line.rarity() + "★ changed: " + line.chance());
            }
        }
        h.succeed();
    }

    /** One million rolls without pity must match the configured rates (missing rarities are never moved up). */
    @GameTest(template = T, timeoutTicks = 400)
    public static void rateSimulation(GameTestHelper h) {
        net.minecraft.util.RandomSource rnd = net.minecraft.util.RandomSource.create(12345L);
        int n = 1_000_000;
        int[] hits = new int[7];
        for (int i = 0; i < n; i++) hits[GachaService.rollRarity(0, 0, 0, rnd)]++;
        double[] expected = {0, 0, 0.50, 0.32, 0.15, 0.027, 0.003};
        StringBuilder sb = new StringBuilder();
        for (int r = 2; r <= 6; r++) {
            double obs = hits[r] / (double) n;
            double sigma = Math.sqrt(expected[r] * (1 - expected[r]) / n);
            sb.append(r).append("★=").append(String.format(java.util.Locale.ROOT, "%.4f", obs)).append(' ');
            check(h, Math.abs(obs - expected[r]) < 5 * sigma + 1e-4, r + "★ observed " + obs + " expected " + expected[r]);
        }
        AnimeGacha.LOGGER.info("[gametest] rate simulation (1M rolls, no pity): {}", sb);
        h.succeed();
    }

    /** Pity state machine over 500k pulls: max gaps 10 / 80 / 200, a higher result resets the lower counters. */
    @GameTest(template = T, timeoutTicks = 400)
    public static void pitySimulation(GameTestHelper h) {
        net.minecraft.util.RandomSource rnd = net.minecraft.util.RandomSource.create(777L);
        int p4 = 0, p5 = 0, p6 = 0, max4 = 0, max5 = 0, max6 = 0;
        int[] hits = new int[7];
        int n = 500_000;
        for (int i = 0; i < n; i++) {
            int r = GachaService.rollRarity(p4, p5, p6, rnd);
            hits[r]++;
            p4 = r >= 4 ? 0 : p4 + 1;
            p5 = r >= 5 ? 0 : p5 + 1;
            p6 = r >= 6 ? 0 : p6 + 1;
            max4 = Math.max(max4, p4);
            max5 = Math.max(max5, p5);
            max6 = Math.max(max6, p6);
        }
        check(h, max4 <= 9, "4★ pity gap " + (max4 + 1));
        check(h, max5 <= 79, "5★ pity gap " + (max5 + 1));
        check(h, max6 <= 199, "6★ pity gap " + (max6 + 1));
        AnimeGacha.LOGGER.info("[gametest] pity simulation (500k pulls): effective 2★ {} 3★ {} 4★ {} 5★ {} 6★ {}; max gaps {}/{}/{}",
                hits[2] / (double) n, hits[3] / (double) n, hits[4] / (double) n, hits[5] / (double) n, hits[6] / (double) n, max4 + 1, max5 + 1, max6 + 1);
        h.succeed();
    }

    @GameTest(template = T)
    public static void everyRarityHasCharactersOrRewards(GameTestHelper h) {
        BannerDefinition std = AGData.BANNERS.get(STANDARD);
        for (int r = 2; r <= 6; r++) {
            int fr = r;
            boolean chars = GachaService.pool(std).stream().anyMatch(c -> c.rarity == fr);
            check(h, chars || !GachaService.tierRewards(r).isEmpty(), r + "★ has neither characters nor reward items");
        }
        long low = GachaService.pool(std).stream().filter(c -> c.rarity == 2).count();
        long mid = GachaService.pool(std).stream().filter(c -> c.rarity == 3).count();
        check(h, low >= 2 && mid >= 2, "need at least two 2★ and 3★ characters: " + low + "/" + mid);
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 200)
    public static void pullCostsAndPity(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        d.crystals = 0;
        check(h, GachaService.pull(p, STANDARD, 1).isEmpty(), "pull without crystals must fail");
        int cost = GachaService.singleCost(AGData.BANNERS.get(STANDARD));
        d.crystals = (long) cost * 80;
        List<GachaService.PullResult> all = new java.util.ArrayList<>();
        for (int i = 0; i < 8; i++) all.addAll(GachaService.pull(p, STANDARD, 10));
        check(h, all.size() == 80, "expected 80 results, got " + all.size());
        check(h, d.crystals == 0, "crystals not spent exactly: " + d.crystals);
        check(h, all.stream().anyMatch(r -> r.rarity() >= 5), "80 pulls without a 5★ (pity broken)");
        // 4★ pity: every window of 10 consecutive pulls contains a 4★ or better
        for (int i = 0; i + 10 <= all.size(); i++) {
            boolean has = false;
            for (int j = i; j < i + 10; j++) has |= all.get(j).rarity() >= 4;
            check(h, has, "10 pulls in a row without 4★ at " + i);
        }
        check(h, d.totalPulls == 80, "totalPulls " + d.totalPulls);
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 200)
    public static void duplicatesGiveShards(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        d.crystals = 160L * 200;
        for (int i = 0; i < 20; i++) GachaService.pull(p, STANDARD, 10);
        int pool = GachaService.pool(AGData.BANNERS.get(STANDARD)).size();
        check(h, d.collection.size() <= pool, "collection larger than pool");
        int shards = d.collection.values().stream().mapToInt(c -> c.shards + c.duplicates).sum();
        check(h, shards > 0, "200 pulls produced no shards from duplicates");
        h.succeed();
    }

    @GameTest(template = T)
    public static void attributesDoNotStack(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        AttributeInstance hp = p.getAttribute(Attributes.MAX_HEALTH);
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        double baseHp = hp.getBaseValue(), baseSpeed = speed.getBaseValue();
        UUID foreign = UUID.fromString("00000000-1111-2222-3333-444444444444");
        hp.addPermanentModifier(new AttributeModifier(foreign, "other_mod", 6, AttributeModifier.Operation.ADDITION));
        d.stats[Stat.VIT.ordinal()] = 50;
        d.stats[Stat.AGI.ordinal()] = 50;
        AttributeManager.apply(p);
        double once = p.getMaxHealth();
        for (int i = 0; i < 10; i++) AttributeManager.apply(p);
        check(h, Math.abs(p.getMaxHealth() - once) < 1e-6, "max health changed on re-apply: " + once + " -> " + p.getMaxHealth());
        check(h, hp.getBaseValue() == baseHp, "base max health was overwritten");
        check(h, speed.getBaseValue() == baseSpeed, "base speed was overwritten");
        check(h, speed.getValue() >= baseSpeed, "speed penalty applied");
        check(h, hp.getModifier(foreign) != null, "foreign modifier removed by apply");
        check(h, AttributeManager.countOwn(p) <= 6, "too many own modifiers");
        // relog simulation: save + load data into a fresh object, re-apply
        CompoundTag tag = d.save(false);
        PlayerData copy = new PlayerData();
        copy.load(tag);
        d.copyFrom(copy);
        AttributeManager.apply(p);
        check(h, Math.abs(p.getMaxHealth() - once) < 1e-6, "max health changed after relog simulation");
        AttributeManager.removeAll(p);
        check(h, AttributeManager.countOwn(p) == 0, "removeAll left own modifiers");
        check(h, hp.getModifier(foreign) != null, "removeAll touched a foreign modifier");
        check(h, Math.abs(p.getMaxHealth() - (baseHp + 6)) < 1e-6, "health after strip should be base + foreign");
        h.succeed();
    }

    @GameTest(template = T)
    public static void playersAreIndependent(GameTestHelper h) {
        ServerPlayer a = player(h), b = player(h);
        PlayerData da = AGCapabilities.get(a), db = AGCapabilities.get(b);
        check(h, da != db, "players share one data object");
        da.crystals = 1600;
        long before = db.crystals;
        GachaService.pull(a, STANDARD, 10);
        check(h, db.crystals == before && db.totalPulls == 0 && db.collection.isEmpty(), "player B changed by player A's pull");
        check(h, !da.collection.isEmpty(), "player A got nothing");
        h.succeed();
    }

    @GameTest(template = T)
    public static void saveRoundTrip(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        d.crystals = 4321;
        d.level = 17;
        d.pity5 = 33;
        d.stats[Stat.INT.ordinal()] = 9;
        GachaService.grant(p, d, new ResourceLocation(AnimeGacha.MODID, "denji"), STANDARD);
        CompoundTag t = d.save(false);
        PlayerData copy = new PlayerData();
        copy.load(t);
        check(h, copy.crystals == 4321 && copy.level == 17 && copy.pity5 == 33 && copy.stat(Stat.INT) == 9, "scalar fields lost");
        check(h, copy.collection.containsKey(new ResourceLocation(AnimeGacha.MODID, "denji")), "collection lost");
        check(h, copy.save(false).equals(t), "second save differs from first");
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 100)
    public static void companionNeverDuplicates(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        d.rank = com.animegacha.player.rank.Rank.SSS;
        ResourceLocation denji = new ResourceLocation(AnimeGacha.MODID, "denji");
        GachaService.grant(p, d, denji, STANDARD);
        check(h, PartyManager.summon(p, denji), "summon failed");
        PartyManager.summon(p, denji);
        PartyManager.summon(p, denji);
        // "summon party" with a member whose entity is gone (left waiting in an unloaded chunk in 1.0.0)
        ResourceLocation kobeni = new ResourceLocation(AnimeGacha.MODID, "kobeni");
        GachaService.grant(p, d, kobeni, STANDARD);
        d.party.clear(); d.party.add(denji); d.party.add(kobeni);
        d.active.put(kobeni, new PlayerData.ActiveSummon(java.util.UUID.randomUUID(), java.util.UUID.randomUUID()));
        PartyManager.summonParty(p);
        PartyManager.summonParty(p);
        check(h, PartyManager.findActive(p, kobeni) != null, "summon party did not restore a stale member");
        PartyManager.recall(p, kobeni);
        h.runAfterDelay(5, () -> {
            long n = p.serverLevel().getEntities(ModEntities.COMPANION.get(), e -> p.getUUID().equals(e.getOwnerUUID()) && !e.isTemporary()).size();
            check(h, n == 1, "expected exactly 1 companion, found " + n);
            CompanionEntity e = PartyManager.findActive(p, denji);
            check(h, e != null, "active companion not found");
            check(h, e.getMaxHealth() > 0 && e.getHealth() > 0, "companion has no health");
            PartyManager.recall(p, denji);
            h.runAfterDelay(2, () -> {
                long m = p.serverLevel().getEntities(ModEntities.COMPANION.get(), x -> p.getUUID().equals(x.getOwnerUUID())).size();
                check(h, m == 0, "companion still present after recall: " + m);
                check(h, d.active.isEmpty(), "active map not cleared");
                h.succeed();
            });
        });
    }

    @GameTest(template = T)
    public static void levelUpGivesPoints(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        LevelManager.ensureInitialised(p);
        int sp = d.statPoints;
        LevelManager.addExp(p, LevelManager.needed(1) + LevelManager.needed(2));
        check(h, d.level == 3, "level should be 3, is " + d.level);
        check(h, d.statPoints == sp + 10, "expected +10 stat points, got " + (d.statPoints - sp));
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 200)
    public static void everyAbilityRunsForPlayers(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        d.level = 100;
        // blocks around the target: abilities must never break blocks while blockDestruction=false (default)
        int[][] probes = {{0, 1, 4}, {4, 1, 4}, {2, 2, 4}, {1, 1, 3}, {3, 1, 3}};
        for (int[] b : probes) h.setBlock(b[0], b[1], b[2], net.minecraft.world.level.block.Blocks.GLASS);
        net.minecraft.world.entity.monster.Zombie z = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, 2, 1, 4);
        int ok = 0;
        StringBuilder failures = new StringBuilder();
        for (com.animegacha.ability.AbilityDefinition a : AGData.ABILITIES.values()) {
            if (a.passive) continue;
            d.learnedAbilities.clear();
            d.learnedAbilities.add(a.id);
            d.cooldowns.clear();
            d.mana = 100000;
            d.stamina = 100000;
            p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 1.5)));
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, z.position());
            try {
                com.animegacha.ability.AbilityExecutor.Result r = com.animegacha.ability.AbilityExecutor.castPlayer(p, a.id);
                if (r == com.animegacha.ability.AbilityExecutor.Result.OK || r == com.animegacha.ability.AbilityExecutor.Result.FAILED) ok++;
                else failures.append(a.id).append('=').append(r).append(' ');
            } catch (Throwable t) {
                AnimeGacha.LOGGER.error("ability {} threw", a.id, t);
                failures.append(a.id).append(" threw ").append(t).append(' ');
            }
            if (!z.isAlive()) z = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, 2, 1, 4);
        }
        String f = failures.toString();
        // let scheduled hits / projectiles run for a while, then verify nothing crashed and block damage stayed off
        h.runAfterDelay(80, () -> {
            check(h, f.isEmpty(), "ability failures: " + f);
            for (int[] b : probes) h.assertBlockPresent(net.minecraft.world.level.block.Blocks.GLASS, b[0], b[1], b[2]);
            h.succeed();
        });
    }

    @GameTest(template = T, timeoutTicks = 300)
    public static void everyCompanionCastsAbilities(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        StringBuilder failures = new StringBuilder();
        d.rank = com.animegacha.player.rank.Rank.SSS;
        for (CharacterDefinition c : AGData.CHARACTERS.values()) {
            if (c.hidden) continue;
            GachaService.grant(p, d, c.id, STANDARD);
            // max level so every ability is unlocked for this smoke test
            com.animegacha.character.progression.CharacterLeveling.setLevel(p, d.character(c.id), 100);
            GachaService.grant(p, d, c.id, STANDARD);
            if (!PartyManager.summon(p, c.id)) {
                failures.append(c.id).append(" summon failed ");
                continue;
            }
            CompanionEntity e = PartyManager.findActive(p, c.id);
            net.minecraft.world.entity.monster.Zombie z = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, 2, 1, 4);
            for (ResourceLocation id : c.allActiveAbilities()) {
                com.animegacha.ability.AbilityDefinition a = AGData.ABILITIES.get(id);
                try {
                    com.animegacha.ability.AbilityExecutor.castCompanion(e, a, z);
                } catch (Throwable t) {
                    AnimeGacha.LOGGER.error("companion ability {} threw", id, t);
                    failures.append(id).append(" threw ").append(t).append(' ');
                }
                if (!z.isAlive()) z = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, 2, 1, 4);
            }
            com.animegacha.character.transformation.TransformationManager.revert(e);
            PartyManager.recall(p, c.id);
            z.discard();
        }
        String f = failures.toString();
        h.runAfterDelay(60, () -> {
            check(h, f.isEmpty(), f);
            long temps = h.getLevel().getEntities(ModEntities.COMPANION.get(), x -> true).stream().filter(CompanionEntity::isTemporary).count();
            check(h, temps <= 30, "too many temporary clones: " + temps);
            h.succeed();
        });
    }

    @GameTest(template = T, timeoutTicks = 400)
    public static void companionFightsZombie(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        d.rank = com.animegacha.player.rank.Rank.SSS;
        ResourceLocation guts = new ResourceLocation(AnimeGacha.MODID, "guts");
        GachaService.grant(p, d, guts, STANDARD);
        PartyManager.summon(p, guts);
        CompanionEntity e = PartyManager.findActive(p, guts);
        check(h, e != null, "no companion");
        e.setMode(com.animegacha.character.ai.CompanionMode.AGGRESSIVE);
        net.minecraft.world.entity.monster.Zombie z = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, 3, 1, 3);
        e.setTarget(z);
        // the owner is a fake player (not in the level), so the companion removes itself after ~40 ticks as an orphan;
        // within that window it must at least damage the zombie
        float start = z.getHealth();
        h.runAfterDelay(35, () -> {
            check(h, !z.isAlive() || z.getHealth() < start, "companion did not damage the zombie");
            PartyManager.recall(p, guts);
            h.succeed();
        });
    }

    @GameTest(template = T)
    public static void starterQuestGivesCompanionNotExcess(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        LevelManager.ensureInitialised(p);
        com.animegacha.quest.QuestManager.refresh(p);
        ResourceLocation q = new ResourceLocation(AnimeGacha.MODID, "astral_awakening");
        check(h, d.quests.containsKey(q) && d.quests.get(q).status == 1, "starter quest not completed automatically");
        long before = d.crystals;
        int owned = d.collection.size();
        check(h, com.animegacha.quest.QuestManager.claim(p, q), "claim failed");
        long got = d.crystals - before;
        check(h, got <= GachaService.singleCost(AGData.BANNERS.get(STANDARD)), "starter gives too many crystals: " + got);
        check(h, d.collection.size() == owned + 1, "starter companion not granted");
        check(h, d.collection.keySet().stream().allMatch(id -> AGData.CHARACTERS.get(id).rarity <= 3), "starter companion is above 3★");
        check(h, !com.animegacha.quest.QuestManager.claim(p, q), "claimed twice");
        h.succeed();
    }

    @GameTest(template = T)
    public static void collectQuestNeedsItems(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        LevelManager.ensureInitialised(p);
        LevelManager.setLevel(p, 12);
        com.animegacha.quest.QuestManager.refresh(p);
        ResourceLocation q = new ResourceLocation(AnimeGacha.MODID, "bounty_gems");
        check(h, d.quests.containsKey(q), "bounty_gems not unlocked at level 12");
        check(h, d.quests.get(q).status == 0, "collect quest completed without items");
        check(h, !com.animegacha.quest.QuestManager.claim(p, q), "claimed without items");
        p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 3));
        com.animegacha.quest.QuestManager.refreshCollect(p);
        check(h, d.quests.get(q).status == 1, "collect quest not completed with items");
        p.getInventory().clearContent();
        com.animegacha.quest.QuestManager.refreshCollect(p);
        check(h, d.quests.get(q).status == 0, "collect quest stays completed after items were removed");
        p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 4));
        check(h, com.animegacha.quest.QuestManager.claim(p, q), "claim with items failed");
        check(h, p.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) == 1, "items not consumed correctly");
        h.succeed();
    }

    @GameTest(template = T)
    public static void targetSystemIsDeterministic(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        ResourceLocation itachi = new ResourceLocation(AnimeGacha.MODID, "itachi");
        check(h, GachaService.setTarget(p, itachi), "setTarget failed");
        d.seals = 0;
        check(h, !GachaService.redeemTarget(p), "redeem without seals must fail");
        d.seals = 1000;
        check(h, GachaService.redeemTarget(p), "redeem failed");
        check(h, d.collection.containsKey(itachi), "target not granted");
        h.succeed();
    }

    @GameTest(template = T)
    public static void rankNeedsLevelAndTrial(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        d.level = 5;
        check(h, !com.animegacha.player.rank.RankManager.promote(p, com.animegacha.player.rank.Rank.D), "promoted below level");
        d.level = 12;
        check(h, !com.animegacha.player.rank.RankManager.promote(p, com.animegacha.player.rank.Rank.C), "skipped a rank");
        check(h, com.animegacha.player.rank.RankManager.promote(p, com.animegacha.player.rank.Rank.D), "valid promotion refused");
        check(h, d.rank == com.animegacha.player.rank.Rank.D, "rank not D");
        h.succeed();
    }

    // ------------------------------------------------------------------ 1.1.0 progression

    private static ResourceLocation id(String path) {
        return new ResourceLocation(AnimeGacha.MODID, path);
    }

    @GameTest(template = T, timeoutTicks = 60)
    public static void rankLockKeepsCharacter(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        d.rank = com.animegacha.player.rank.Rank.E;
        GachaService.grant(p, d, id("denji"), STANDARD);
        check(h, !PartyManager.summon(p, id("denji")), "5★ summoned at rank E");
        check(h, d.collection.containsKey(id("denji")), "locked character left the collection");
        d.rank = com.animegacha.player.rank.Rank.B;
        check(h, PartyManager.summon(p, id("denji")), "5★ not summonable at rank B");
        PartyManager.recallAll(p);
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 60)
    public static void teamCapacityLimitsSummons(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        d.rank = com.animegacha.player.rank.Rank.E; // capacity 3
        for (String c : new String[]{"kobeni", "iruka", "hanataro"}) GachaService.grant(p, d, id(c), STANDARD);
        check(h, PartyManager.summon(p, id("kobeni")) && PartyManager.summon(p, id("iruka")) && PartyManager.summon(p, id("hanataro")), "three 2★ should fit");
        PartyManager.recall(p, id("hanataro"));
        d.rank = com.animegacha.player.rank.Rank.D;
        GachaService.grant(p, d, id("aki"), STANDARD);
        // D capacity 4: 1 + 1 + 2 = 4 fits
        check(h, PartyManager.summon(p, id("aki")), "aki should fit capacity 4");
        PartyManager.recall(p, id("kobeni"));
        PartyManager.recall(p, id("aki"));
        GachaService.grant(p, d, id("levi"), STANDARD);
        check(h, PartyManager.summon(p, id("aki")), "aki re-summon");
        check(h, !PartyManager.summon(p, id("levi")), "capacity exceeded: 1 + 2 + 2 > 4");
        PartyManager.recallAll(p);
        h.succeed();
    }

    @GameTest(template = T)
    public static void stagesCapLevelAndAscend(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        GachaService.grant(p, d, id("aki"), STANDARD);
        com.animegacha.character.progression.CharacterProgress cp = d.character(id("aki"));
        com.animegacha.character.progression.CharacterLeveling.addExp(p, id("aki"), 10_000_000L);
        check(h, cp.level == 20, "stage 0 must cap at 20, level " + cp.level);
        check(h, !com.animegacha.character.progression.CharacterLeveling.ascend(p, id("aki")), "ascended without rank / stones / trial");
        d.rank = com.animegacha.player.rank.Rank.D;
        p.getInventory().add(new net.minecraft.world.item.ItemStack(com.animegacha.registry.ModItems.ASCENSION_STONE.get(), 5));
        check(h, !com.animegacha.character.progression.CharacterLeveling.ascend(p, id("aki")), "ascended without the trial");
        int need = com.animegacha.config.AGConfig.stageTrialKills(1);
        for (int i = 0; i < need + 5; i++) com.animegacha.character.progression.CharacterLeveling.onTrialKill(p, cp);
        check(h, cp.trialKills == need, "trial kills not capped: " + cp.trialKills);
        int stones = p.getInventory().countItem(com.animegacha.registry.ModItems.ASCENSION_STONE.get());
        check(h, com.animegacha.character.progression.CharacterLeveling.ascend(p, id("aki")), "valid ascension refused");
        check(h, cp.stage == 1 && cp.trialKills == 0, "stage not advanced");
        int used = stones - p.getInventory().countItem(com.animegacha.registry.ModItems.ASCENSION_STONE.get());
        check(h, used == com.animegacha.config.AGConfig.stageStones(3, 1), "wrong stone cost " + used);
        com.animegacha.character.progression.CharacterLeveling.addExp(p, id("aki"), 10_000_000L);
        check(h, cp.level == 40, "stage 1 must cap at 40, level " + cp.level);
        h.succeed();
    }

    @GameTest(template = T)
    public static void abilitiesUnlockByLevel(GameTestHelper h) {
        CharacterDefinition kobeni = AGData.CHARACTERS.get(id("kobeni"));
        ResourceLocation a = kobeni.abilities.get(0);
        var E = com.animegacha.player.rank.Rank.E;
        check(h, !com.animegacha.character.progression.Progression.abilityUnlocked(kobeni, a, 1, E, false), "first active unlocked at level 1");
        check(h, com.animegacha.character.progression.Progression.abilityUnlocked(kobeni, a, 10, E, false), "first active locked at level 10");
        CharacterDefinition itachi = AGData.CHARACTERS.get(id("itachi"));
        check(h, !com.animegacha.character.progression.Progression.abilityUnlocked(itachi, itachi.ultimate, 60, com.animegacha.player.rank.Rank.A, false),
                "6★ ultimate must need rank SS");
        h.succeed();
    }

    /** Level-1 base stats follow the rarity hierarchy 20/30/45/65/90 health, 3/5/7/10/14 damage (adjusted by class). */
    @GameTest(template = T)
    public static void powerHierarchy(GameTestHelper h) {
        double[] avgHp = new double[7], avgDmg = new double[7];
        int[] n = new int[7];
        var SSS = com.animegacha.player.rank.Rank.SSS;
        for (CharacterDefinition c : AGData.CHARACTERS.values()) {
            if (c.hidden) continue;
            double[] st = com.animegacha.character.progression.Progression.cardStats(c, 1, 0, SSS);
            avgHp[c.rarity] += st[0];
            avgDmg[c.rarity] += st[1];
            n[c.rarity]++;
            double base = com.animegacha.character.progression.Progression.HEALTH_BASE[c.rarity - 2];
            check(h, st[0] >= base * 0.8 && st[0] <= base * 1.35, c.id + " level-1 health " + st[0] + " outside its rarity band");
            // never buffed by the rank seal when the rank is high enough
            double[] low = com.animegacha.character.progression.Progression.cardStats(c, 1, 0, com.animegacha.player.rank.Rank.E);
            check(h, low[0] <= st[0] + 1e-6, c.id + " gets more health at a lower rank");
        }
        for (int r = 3; r <= 6; r++) {
            if (n[r] == 0 || n[r - 1] == 0) continue;
            check(h, avgHp[r] / n[r] > avgHp[r - 1] / n[r - 1], "average health of " + r + "★ not above " + (r - 1) + "★");
        }
        h.succeed();
    }

    @GameTest(template = T)
    public static void migrationFrom100KeepsEverything(GameTestHelper h) {
        CompoundTag old = new CompoundTag();
        old.putInt("version", 1);
        old.putInt("level", 33);
        old.putLong("crystals", 4321);
        old.putInt("pity4", 7);
        old.putInt("pity5", 55);
        old.putInt("pity6", 120);
        old.putString("rank", "C");
        net.minecraft.nbt.ListTag coll = new net.minecraft.nbt.ListTag();
        CompoundTag c = new CompoundTag();
        c.putString("id", "animegacha:denji");
        c.putInt("level", 47);
        c.putInt("bond", 6);
        c.putInt("awakening", 2);
        coll.add(c);
        old.put("collection", coll);
        PlayerData d = new PlayerData();
        d.load(old);
        var cp = d.character(id("denji"));
        check(h, cp != null, "character lost in migration (collection format changed?)");
        check(h, cp.level == 47 && cp.bond == 6 && cp.awakening == 2, "progress changed: lvl " + cp.level + " bond " + cp.bond + " awk " + cp.awakening);
        check(h, cp.stage == 2 && cp.level <= com.animegacha.character.progression.Progression.levelCap(cp.stage), "stage not derived: " + cp.stage);
        check(h, d.crystals == 4321 && d.pity4 == 7 && d.pity5 == 55 && d.pity6 == 120, "currency or pity changed");
        check(h, d.level == 33 && d.rank == com.animegacha.player.rank.Rank.C, "player level / rank changed");
        h.succeed();
    }

    @GameTest(template = T)
    public static void killCrystalsHaveDailyCap(GameTestHelper h) {
        PlayerData d = new PlayerData();
        int cap = com.animegacha.config.AGConfig.DAILY_KILL_CRYSTAL_CAP.get();
        long total = 0;
        for (int i = 0; i < 1000; i++) total += com.animegacha.gacha.currency.KillRewards.applyDailyCap(d, 100, 3);
        check(h, total == cap, "daily total " + total + " != cap " + cap);
        check(h, com.animegacha.gacha.currency.KillRewards.applyDailyCap(d, 24000 + 100, 3) == 3, "cap did not reset on the next day");
        ServerPlayer p = player(h);
        PlayerData pd = AGCapabilities.get(p);
        net.minecraft.world.entity.monster.Zombie z = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, 2, 1, 2);
        long one = com.animegacha.gacha.currency.KillRewards.onKill(p, pd, z, 1.0);
        check(h, one >= 1 && one <= 3, "normal mob reward " + one + " outside 1-3");
        z.getPersistentData().putBoolean(com.animegacha.player.level.ExpRewards.SPAWNER_TAG, true);
        check(h, com.animegacha.gacha.currency.KillRewards.onKill(p, pd, z, 1.0) == 0, "spawner mob gave crystals");
        z.discard();
        h.succeed();
    }

    @GameTest(template = T)
    public static void headLookMath(GameTestHelper h) {
        for (float yaw = -720; yaw <= 720; yaw += 7.5F) {
            float[] t = com.animegacha.util.HeadLook.target(yaw, yaw / 4, false, false, 70, 40);
            check(h, Math.abs(t[0]) <= 70.001F && Math.abs(t[1]) <= 40.001F, "target out of limits for " + yaw + ": " + t[0] + "/" + t[1]);
        }
        float v = 0;
        for (int i = 0; i < 200; i++) v = com.animegacha.util.HeadLook.approach(v, 60, 1, 0.35);
        check(h, Math.abs(v - 60) < 0.5F, "smoothing does not converge: " + v);
        float step = com.animegacha.util.HeadLook.approach(0, 60, 1, 0.35);
        check(h, step > 0 && step < 60, "smoothing jumps instantly: " + step);
        check(h, !Float.isNaN(com.animegacha.util.HeadLook.approach(Float.NaN, 10, 1, 0.35)), "NaN not guarded");
        h.succeed();
    }

    // ------------------------------------------------------------------ 1.3.0: chat brain & jobs

    /** Test hook: when true, every block break is vetoed like a claim/protection mod would do. */
    private static volatile boolean denyBreaks;
    static {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.level.BlockEvent.BreakEvent ev) -> {
            if (denyBreaks) ev.setCanceled(true);
        });
    }

    @GameTest(template = T)
    public static void brainOfflineIntents(GameTestHelper h) {
        Object[][] cases = {
                {"иди в шахту", "MINE"}, {"go mine some ore", "MINE"}, {"tell me more about you", "NONE"},
                {"собери урожай", "HARVEST"}, {"найди еды", "FIND_FOOD"}, {"I'm hungry", "FIND_FOOD"}, {"наруби дров", "CHOP_WOOD"},
                {"иди ко мне", "COME"}, {"за мной", "FOLLOW"}, {"стой тут", "STAY"}, {"хватит копать", "STOP"},
                {"отдай что собрал", "GIVE_ITEMS"}, {"great job", "NONE"}, {"победа!", "NONE"}, {"как дела?", "NONE"}};
        for (Object[] c : cases) {
            String got = com.animegacha.brain.OfflineBrain.parse((String) c[0]).name();
            check(h, got.equals(c[1]), "'" + c[0] + "' -> " + got + ", expected " + c[1]);
        }
        check(h, com.animegacha.brain.ChatBrain.addressLength("леви, иди в шахту", "леви") == 6, "address prefix not found");
        check(h, com.animegacha.brain.ChatBrain.addressLength("левиафан", "леви") < 0, "alias matched inside a longer word");
        check(h, com.animegacha.brain.ChatBrain.addressLength("@levi go", "levi") == 6, "@name not accepted");
        h.succeed();
    }

    @GameTest(template = T)
    public static void brainReplyLanguage(GameTestHelper h) {
        check(h, "ru_ru".equals(com.animegacha.brain.ReplyLanguage.detect("Леви, иди в шахту")), "cyrillic not detected");
        check(h, "ru_ru".equals(com.animegacha.brain.ReplyLanguage.detect("Levi, иди")), "mixed text not russian");
        check(h, "en_us".equals(com.animegacha.brain.ReplyLanguage.detect("Levi, go mine")), "latin not detected");
        check(h, com.animegacha.brain.ReplyLanguage.detect("@levi 123 !") != null, "name is latin");
        check(h, com.animegacha.brain.ReplyLanguage.detect("123 !?") == null, "no letters must keep the language");
        net.minecraft.network.chat.Component done = net.minecraft.network.chat.Component.literal("")
                .append(net.minecraft.network.chat.Component.translatable("character.animegacha.levi.name"))
                .append(": ").append(net.minecraft.network.chat.Component.translatable("brain.work.done", 7));
        String ru = com.animegacha.brain.ReplyLanguage.localize(done, "ru_ru").getString();
        String expected = com.animegacha.brain.LangLookup.get("ru_ru", "character.animegacha.levi.name") + ": "
                + com.animegacha.brain.LangLookup.get("ru_ru", "brain.work.done").replace("%s", "7");
        check(h, ru.equals(expected), "russian text: " + ru + " expected " + expected);
        check(h, com.animegacha.brain.ReplyLanguage.localize(done, (String) null) == done, "client mode must keep the component");
        h.succeed();
    }

    @GameTest(template = T)
    public static void brainReplyParsing(GameTestHelper h) {
        var r = com.animegacha.brain.LlmClient.parseReply("{\"reply\":\"Тц. Ладно.\",\"action\":\"mine\"}");
        check(h, "Тц. Ладно.".equals(r.reply()) && r.action() == com.animegacha.brain.CompanionAction.MINE, "strict JSON: " + r);
        r = com.animegacha.brain.LlmClient.parseReply("Sure! ```json\n{\"reply\": \"On it\", \"action\": \"chop_wood\"}\n```");
        check(h, "On it".equals(r.reply()) && r.action() == com.animegacha.brain.CompanionAction.CHOP_WOOD, "fenced JSON: " + r);
        r = com.animegacha.brain.LlmClient.parseReply("<think>x</think>Just text\nsecond line");
        check(h, "Just text second line".equals(r.reply()) && r.action() == com.animegacha.brain.CompanionAction.NONE, "plain text: " + r);
        r = com.animegacha.brain.LlmClient.parseReply("{\"reply\":\"x\",\"action\":\"launch_nukes\"}");
        check(h, r.action() == com.animegacha.brain.CompanionAction.NONE, "unknown action accepted");
        check(h, com.animegacha.brain.LlmClient.parseReply("   ").reply() == null, "empty reply accepted");
        check(h, !com.animegacha.brain.LlmClient.parseReply("{\"reply\":\"\u00a7kx\",\"action\":\"none\"}").reply().contains("\u00a7"), "formatting code kept");
        h.succeed();
    }

    private static CompanionEntity worker(GameTestHelper h, ServerPlayer p, String id) {
        PlayerData d = AGCapabilities.get(p);
        d.rank = com.animegacha.player.rank.Rank.SSS;
        ResourceLocation rl = new ResourceLocation(AnimeGacha.MODID, id);
        GachaService.grant(p, d, rl, STANDARD);
        PartyManager.summon(p, rl);
        return PartyManager.findActive(p, rl);
    }

    @GameTest(template = T, timeoutTicks = 60)
    public static void jobHarvestReplantsAndRespectsProtection(GameTestHelper h) {
        ServerPlayer p = player(h);
        CompanionEntity e = worker(h, p, "power");
        check(h, e != null, "no companion");
        net.minecraft.core.BlockPos soil = new net.minecraft.core.BlockPos(4, 1, 4);
        h.setBlock(soil, net.minecraft.world.level.block.Blocks.FARMLAND);
        net.minecraft.world.level.block.CropBlock wheat = (net.minecraft.world.level.block.CropBlock) net.minecraft.world.level.block.Blocks.WHEAT;
        h.setBlock(soil.above(), wheat.getStateForAge(wheat.getMaxAge()));
        net.minecraft.core.BlockPos abs = h.absolutePos(soil.above());
        var st = h.getLevel().getBlockState(abs);
        check(h, com.animegacha.character.ai.WorkScanner.matches(e, h.getLevel(), com.animegacha.character.ai.WorkTask.HARVEST, abs, st), "ripe wheat not recognised");
        denyBreaks = true;
        boolean ok;
        try {
            ok = com.animegacha.character.ai.WorkScanner.harvest(e, h.getLevel(), com.animegacha.character.ai.WorkTask.HARVEST, abs, st);
        } finally {
            denyBreaks = false;
        }
        check(h, !ok && h.getLevel().getBlockState(abs).is(net.minecraft.world.level.block.Blocks.WHEAT)
                && wheat.isMaxAge(h.getLevel().getBlockState(abs)), "a vetoed break still changed the crop");
        ok = com.animegacha.character.ai.WorkScanner.harvest(e, h.getLevel(), com.animegacha.character.ai.WorkTask.HARVEST, abs, st);
        var after = h.getLevel().getBlockState(abs);
        check(h, ok, "harvest failed");
        check(h, after.is(net.minecraft.world.level.block.Blocks.WHEAT) && wheat.getAge(after) == 0, "not replanted: " + after);
        check(h, e.carry().countItem(net.minecraft.world.item.Items.WHEAT) >= 1, "no wheat in the bag");
        check(h, !com.animegacha.character.ai.WorkScanner.matches(e, h.getLevel(), com.animegacha.character.ai.WorkTask.HARVEST, abs, after), "young crop counted as ripe");
        e.handOver(p);
        check(h, e.carry().isEmpty() && p.getInventory().countItem(net.minecraft.world.item.Items.WHEAT) >= 1, "hand-over failed");
        PartyManager.recall(p, e.getCharacterId());
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 60)
    public static void jobMiningNeedsTheRightTool(GameTestHelper h) {
        ServerPlayer p = player(h);
        CompanionEntity e = worker(h, p, "levi");
        check(h, e != null, "no companion");
        net.minecraft.core.BlockPos coal = h.absolutePos(new net.minecraft.core.BlockPos(4, 2, 4));
        net.minecraft.core.BlockPos diamond = h.absolutePos(new net.minecraft.core.BlockPos(6, 2, 4));
        h.getLevel().setBlockAndUpdate(coal, net.minecraft.world.level.block.Blocks.COAL_ORE.defaultBlockState());
        h.getLevel().setBlockAndUpdate(diamond, net.minecraft.world.level.block.Blocks.DIAMOND_ORE.defaultBlockState());
        var mine = com.animegacha.character.ai.WorkTask.MINE;
        e.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
        check(h, com.animegacha.character.ai.WorkScanner.matches(e, h.getLevel(), mine, coal, h.getLevel().getBlockState(coal)), "coal ore not minable bare-handed");
        check(h, !com.animegacha.character.ai.WorkScanner.matches(e, h.getLevel(), mine, diamond, h.getLevel().getBlockState(diamond)), "diamond ore minable without an iron pickaxe");
        e.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
        check(h, com.animegacha.character.ai.WorkScanner.matches(e, h.getLevel(), mine, diamond, h.getLevel().getBlockState(diamond)), "iron pickaxe does not reach diamond ore");
        check(h, com.animegacha.character.ai.WorkScanner.harvest(e, h.getLevel(), mine, coal, h.getLevel().getBlockState(coal)), "mining failed");
        check(h, h.getLevel().getBlockState(coal).isAir() && e.carry().countItem(net.minecraft.world.item.Items.COAL) >= 1, "coal not mined into the bag");
        // the bag survives a recall: it goes to the owner (fake owners are offline, so it drops in the world instead)
        int before = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, e.getBoundingBox().inflate(4)).size();
        PartyManager.recall(p, e.getCharacterId());
        int dropped = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, e.getBoundingBox().inflate(4)).size();
        check(h, dropped > before, "carried items vanished on recall");
        h.succeed();
    }
}
