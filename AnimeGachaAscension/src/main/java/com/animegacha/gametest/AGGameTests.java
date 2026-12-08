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
    public static void ratesNormalised(GameTestHelper h) {
        for (BannerDefinition b : AGData.BANNERS.values()) {
            if (GachaService.pool(b).isEmpty()) continue;
            Map<Integer, Double> r = GachaService.rates(b);
            double sum = r.values().stream().mapToDouble(Double::doubleValue).sum();
            check(h, Math.abs(sum - 1.0) < 1e-6, b.id + " rates sum " + sum);
            for (int rarity : r.keySet()) {
                int finalRarity = rarity;
                check(h, GachaService.pool(b).stream().anyMatch(c -> c.rarity == finalRarity), b.id + " has rate for absent rarity " + rarity);
            }
        }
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
        ResourceLocation denji = new ResourceLocation(AnimeGacha.MODID, "denji");
        GachaService.grant(p, d, denji, STANDARD);
        check(h, PartyManager.summon(p, denji), "summon failed");
        PartyManager.summon(p, denji);
        PartyManager.summon(p, denji);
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
        for (CharacterDefinition c : AGData.CHARACTERS.values()) {
            if (c.hidden) continue;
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
    public static void starterQuestGivesTenPull(GameTestHelper h) {
        ServerPlayer p = player(h);
        PlayerData d = AGCapabilities.get(p);
        LevelManager.ensureInitialised(p);
        com.animegacha.quest.QuestManager.refresh(p);
        ResourceLocation q = new ResourceLocation(AnimeGacha.MODID, "astral_awakening");
        check(h, d.quests.containsKey(q) && d.quests.get(q).status == 1, "starter quest not completed automatically");
        long before = d.crystals;
        check(h, com.animegacha.quest.QuestManager.claim(p, q), "claim failed");
        check(h, d.crystals - before >= GachaService.tenCost(AGData.BANNERS.get(STANDARD)), "starter reward below a ten-pull: " + (d.crystals - before));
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
}
