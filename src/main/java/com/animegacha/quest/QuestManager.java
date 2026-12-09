package com.animegacha.quest;

import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.progression.CharacterLeveling;
import com.animegacha.character.progression.CharacterProgress;
import com.animegacha.character.relationship.BondManager;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.gacha.currency.CurrencyManager;
import com.animegacha.player.attributes.Stat;
import com.animegacha.player.level.ExpRewards;
import com.animegacha.player.level.LevelManager;
import com.animegacha.player.rank.Rank;
import com.animegacha.player.rank.RankManager;
import com.animegacha.util.AGMath;
import com.animegacha.util.Lang;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quests, rank trials, class trials and inheritance trials. Progress is event driven (kills, exploration, pulls,
 * abilities); no polling of the world.
 */
public final class QuestManager {
    private record Streak(long last, int count) {}

    private static final Map<UUID, Streak> STREAKS = new ConcurrentHashMap<>();

    private QuestManager() {}

    // ------------------------------------------------------------------ availability

    public static boolean requirementsMet(PlayerData d, QuestDefinition q) {
        if (d.level < q.reqLevel) return false;
        if (!q.reqRank.isEmpty() && !d.rank.atLeast(Rank.byName(q.reqRank))) return false;
        if (q.reqQuest != null) {
            PlayerData.QuestState s = d.quests.get(q.reqQuest);
            if (s == null || s.status < 2) return false;
        }
        if (q.reqCharacter != null) {
            CharacterProgress p = d.character(q.reqCharacter);
            if (p == null || p.bond < q.reqBond) return false;
        }
        if (!q.reqClass.isEmpty()) {
            ResourceLocation c = ResourceLocation.tryParse(q.reqClass.contains(":") ? q.reqClass : "animegacha:" + q.reqClass);
            if (c == null || (!c.equals(d.primaryClass) && !c.equals(d.secondaryClass))) return false;
        }
        // rank trials only for the next rank
        if ("rank_trial".equals(q.category) && !q.rewardRank.isEmpty()) {
            Rank target = Rank.byName(q.rewardRank);
            if (target.ordinal() != d.rank.ordinal() + 1) return false;
        }
        return true;
    }

    /** Creates newly available quests, resets repeatables, evaluates state-based objectives. */
    public static void refresh(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        long now = player.server.overworld().getGameTime();
        boolean changed = false;
        for (QuestDefinition q : AGData.QUESTS.values()) {
            PlayerData.QuestState s = d.quests.get(q.id);
            if (s == null) {
                if (!requirementsMet(d, q)) continue;
                s = new PlayerData.QuestState(q.objectives.size());
                d.quests.put(q.id, s);
                changed = true;
            }
            if (s.progress.length != q.objectives.size()) {
                s.progress = Arrays.copyOf(s.progress, q.objectives.size());
                changed = true;
            }
            if (s.status == 2 && q.repeatable && now - s.claimedAt >= q.cooldownTicks && requirementsMet(d, q)) {
                Arrays.fill(s.progress, 0);
                s.status = 0;
                changed = true;
            }
            if (s.status == 0) {
                for (int i = 0; i < q.objectives.size(); i++) {
                    QuestDefinition.Objective o = q.objectives.get(i);
                    int v = o.type().equals("collect") ? Math.min(o.count(), countItems(player, o.target())) : stateValue(d, o);
                    if (v >= 0 && v != s.progress[i]) {
                        s.progress[i] = v;
                        changed = true;
                    }
                }
                if (checkComplete(player, q, s)) changed = true;
            }
        }
        if (changed) d.markDirty();
    }

    /** For objectives that represent a state (level, collection...) returns the current value, else -1. */
    private static int stateValue(PlayerData d, QuestDefinition.Objective o) {
        switch (o.type()) {
            case "reach_level":
                return d.level;
            case "own_characters":
                return d.collection.size();
            case "bond": {
                ResourceLocation id = ResourceLocation.tryParse(o.target());
                if ("any".equals(o.target())) return d.collection.values().stream().mapToInt(p -> p.bond).max().orElse(0);
                CharacterProgress p = id == null ? null : d.character(id);
                return p == null ? 0 : p.bond;
            }
            case "character_level": {
                if ("any".equals(o.target())) return d.collection.values().stream().mapToInt(p -> p.level).max().orElse(0);
                ResourceLocation id = ResourceLocation.tryParse(o.target());
                CharacterProgress p = id == null ? null : d.character(id);
                return p == null ? 0 : p.level;
            }
            case "stat_total":
                return Arrays.stream(d.stats).sum();
            case "visited_dimensions":
                return d.visitedDimensions.size();
            case "discovered_structures":
                return d.discoveredStructures.size();
            default:
                return -1;
        }
    }

    private static boolean checkComplete(ServerPlayer player, QuestDefinition q, PlayerData.QuestState s) {
        if (s.status != 0) return false;
        for (int i = 0; i < q.objectives.size(); i++) {
            QuestDefinition.Objective o = q.objectives.get(i);
            // collect objectives reflect the current inventory (re-verified and consumed at claim time)
            if (o.type().equals("collect") ? countItems(player, o.target()) < o.count() : s.progress[i] < o.count()) return false;
        }
        s.status = 1;
        player.sendSystemMessage(Lang.tr("msg.quest_complete", q.title()).withStyle(st -> st.withColor(0x9BE0B0)));
        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.8F, 1.4F);
        return true;
    }

    private interface Matcher {
        boolean test(QuestDefinition.Objective o);
    }

    private static void progress(ServerPlayer player, String type, Matcher m, int amount, boolean max) {
        PlayerData d = AGCapabilities.get(player);
        boolean changed = false;
        for (Map.Entry<ResourceLocation, PlayerData.QuestState> e : d.quests.entrySet()) {
            PlayerData.QuestState s = e.getValue();
            if (s.status != 0) continue;
            QuestDefinition q = AGData.QUESTS.get(e.getKey());
            if (q == null) continue;
            for (int i = 0; i < q.objectives.size() && i < s.progress.length; i++) {
                QuestDefinition.Objective o = q.objectives.get(i);
                if (!o.type().equals(type) || !m.test(o)) continue;
                int nv = max ? Math.max(s.progress[i], amount) : Math.min(o.count(), s.progress[i] + amount);
                if (nv != s.progress[i]) {
                    s.progress[i] = Math.min(o.count(), nv);
                    changed = true;
                }
            }
            if (changed) checkComplete(player, q, s);
        }
        if (changed) d.markDirty();
    }

    // ------------------------------------------------------------------ event hooks

    public static boolean matchesEntity(String target, LivingEntity e) {
        if (target == null || target.isEmpty() || target.equals("any")) return true;
        if (target.equals("any_hostile")) return e instanceof Enemy;
        if (target.equals("boss")) return ExpRewards.isBoss(e);
        if (target.equals("elite")) return ExpRewards.isElite(e) || ExpRewards.isBoss(e);
        if (target.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(target.substring(1));
            return tag != null && e.getType().is(TagKey.create(Registries.ENTITY_TYPE, tag));
        }
        ResourceLocation id = ResourceLocation.tryParse(target);
        return id != null && id.equals(ForgeRegistries.ENTITY_TYPES.getKey(e.getType()));
    }

    public static void onKill(ServerPlayer player, LivingEntity victim) {
        progress(player, "kill", o -> matchesEntity(o.target(), victim) && victim.getMaxHealth() >= o.minHealth(), 1, false);
        if (victim instanceof Enemy) {
            long now = player.level().getGameTime();
            Streak s = STREAKS.get(player.getUUID());
            int c = s != null && now - s.last() <= 200 ? s.count() + 1 : 1;
            STREAKS.put(player.getUUID(), new Streak(now, c));
            progress(player, "kill_streak", o -> true, c, true);
        }
    }

    public static void onCompanionKill(ServerPlayer player, ResourceLocation character, LivingEntity victim) {
        progress(player, "companion_kill", o -> o.target().equals("any") || o.target().equals(character.toString()), 1, false);
    }

    public static void onDimension(ServerPlayer player, ResourceLocation dim) {
        progress(player, "visit_dimension", o -> o.target().equals("any") || o.target().equals(dim.toString()), 1, false);
        refresh(player);
    }

    public static void onStructure(ServerPlayer player, ResourceLocation structure) {
        progress(player, "discover_structure", o -> o.target().equals("any") || o.target().equals(structure.toString())
                || (o.target().startsWith("@") && structure.getNamespace().equals(o.target().substring(1))), 1, false);
        refresh(player);
    }

    public static void onAbilityUse(ServerPlayer player, ResourceLocation ability) {
        progress(player, "use_ability", o -> o.target().equals("any") || o.target().equals(ability.toString()), 1, false);
    }

    public static void onPull(ServerPlayer player, int count) {
        progress(player, "summon", o -> true, count, false);
        refresh(player);
    }

    public static void forget(UUID id) {
        STREAKS.remove(id);
    }

    // ------------------------------------------------------------------ claiming

    private static boolean matchesItem(String target, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (target.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(target.substring(1));
            return tag != null && stack.is(TagKey.create(Registries.ITEM, tag));
        }
        ResourceLocation id = ResourceLocation.tryParse(target);
        return id != null && id.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    /** Periodic, cheap update of "collect" objectives so their progress follows the inventory. */
    public static void refreshCollect(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        boolean changed = false;
        for (Map.Entry<ResourceLocation, PlayerData.QuestState> e : d.quests.entrySet()) {
            PlayerData.QuestState s = e.getValue();
            if (s.status != 0 && s.status != 1) continue;
            QuestDefinition q = AGData.QUESTS.get(e.getKey());
            if (q == null) continue;
            boolean has = false, missing = false;
            for (int i = 0; i < q.objectives.size() && i < s.progress.length; i++) {
                QuestDefinition.Objective o = q.objectives.get(i);
                if (!o.type().equals("collect")) continue;
                has = true;
                int v = Math.min(o.count(), countItems(player, o.target()));
                if (v < o.count()) missing = true;
                if (v != s.progress[i]) {
                    s.progress[i] = v;
                    changed = true;
                }
            }
            if (has && s.status == 1 && missing) {
                s.status = 0; // items were dropped/used before claiming
                changed = true;
            } else if (has && checkComplete(player, q, s)) changed = true;
        }
        if (changed) d.markDirty();
    }

    public static int countItems(ServerPlayer player, String target) {
        int n = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (matchesItem(target, s)) n += s.getCount();
        }
        return n;
    }

    public static boolean claim(ServerPlayer player, ResourceLocation questId) {
        PlayerData d = AGCapabilities.get(player);
        QuestDefinition q = AGData.QUESTS.get(questId);
        PlayerData.QuestState s = d.quests.get(questId);
        if (q == null || s == null) return false;
        // collect objectives: verify then consume
        if (s.status == 0) {
            boolean allOthers = true;
            for (int i = 0; i < q.objectives.size(); i++) {
                QuestDefinition.Objective o = q.objectives.get(i);
                if (!o.type().equals("collect") && s.progress[i] < o.count()) allOthers = false;
            }
            if (!allOthers) return false;
        } else if (s.status != 1) {
            return false;
        }
        for (QuestDefinition.Objective o : q.objectives) {
            if (o.type().equals("collect") && countItems(player, o.target()) < o.count()) {
                player.displayClientMessage(Lang.tr("msg.quest_need_items", o.count(), o.target()), true);
                return false;
            }
        }
        for (QuestDefinition.Objective o : q.objectives) {
            if (!o.type().equals("collect") || !o.consume()) continue;
            int left = o.count();
            for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
                ItemStack st = player.getInventory().getItem(i);
                if (matchesItem(o.target(), st)) {
                    int take = Math.min(left, st.getCount());
                    st.shrink(take);
                    left -= take;
                }
            }
        }
        s.status = 2;
        s.claimedAt = player.server.overworld().getGameTime();
        giveRewards(player, d, q);
        d.markDirty();
        refresh(player);
        return true;
    }

    /**
     * Tutorial reward: one random gacha character of the given rarities (preferring one not owned yet). Uses the normal
     * grant path, so a duplicate becomes Soul Shards and the reveal screen is shown.
     */
    private static void giveStarterCharacter(ServerPlayer player, PlayerData d, List<Integer> rarities) {
        List<com.animegacha.character.data.CharacterDefinition> pool = new ArrayList<>();
        for (com.animegacha.character.data.CharacterDefinition c : com.animegacha.data.AGData.CHARACTERS.values())
            if (c.gacha && !c.hidden && rarities.contains(c.rarity)) pool.add(c);
        if (pool.isEmpty()) return;
        List<com.animegacha.character.data.CharacterDefinition> fresh = new ArrayList<>(pool);
        fresh.removeIf(c -> d.collection.containsKey(c.id));
        List<com.animegacha.character.data.CharacterDefinition> from = fresh.isEmpty() ? pool : fresh;
        var pick = from.get(player.getRandom().nextInt(from.size()));
        var r = com.animegacha.gacha.GachaService.grant(player, d, pick.id, null);
        com.animegacha.network.AGNetwork.sendTo(player, new com.animegacha.network.packets.GachaResultPacket(null, List.of(r)));
    }

    /** LUK gives a transparent bonus chance on this mod's own quest rewards only (never on gacha odds). */
    public static double luckBonus(PlayerData d) {
        return AGMath.diminishing(d.stat(Stat.LUK), AGConfig.LUCK_BONUS_PER_LUK.get(), AGConfig.MAX_LUCK_BONUS.get())
                + com.animegacha.player.skills.PlayerAbilities.bonus(d, "luck");
    }

    private static void giveRewards(ServerPlayer player, PlayerData d, QuestDefinition q) {
        double luck = AGConfig.PLAYER_STATS_ENABLED.get() ? luckBonus(d) : 0;
        boolean lucky = luck > 0 && player.getRandom().nextDouble() < luck;
        if (q.rewardExp > 0) LevelManager.addExp(player, q.rewardExp);
        if (q.rewardCrystals > 0) {
            long c = q.rewardCrystals + (lucky ? Math.round(q.rewardCrystals * 0.25) : 0);
            CurrencyManager.addRaw(player, c);
            player.sendSystemMessage(Lang.tr("msg.crystals_gained", c, Lang.tr("reason.quest")).withStyle(st -> st.withColor(0xC9B6FF)));
        }
        d.skillPoints += q.rewardSkillPoints;
        d.statPoints += q.rewardStatPoints;
        d.seals += q.rewardSeals;
        q.rewardShards.forEach((id, n) -> {
            CharacterProgress p = d.character(id);
            if (p != null) p.shards += n;
        });
        List<ResourceLocation> team = new ArrayList<>(d.active.keySet());
        if (team.isEmpty()) team.addAll(d.party);
        if (q.rewardActiveShards > 0) for (ResourceLocation id : team) {
            CharacterProgress p = d.character(id);
            if (p != null) p.shards += q.rewardActiveShards;
        }
        if (q.rewardCharExp > 0) for (ResourceLocation id : team) CharacterLeveling.addExp(player, id, q.rewardCharExp);
        if (q.rewardBond > 0) for (ResourceLocation id : team) BondManager.add(player, id, q.rewardBond);
        for (QuestDefinition.ItemReward ir : q.rewardItems) {
            Item item = ForgeRegistries.ITEMS.getValue(ir.item());
            if (item == null) continue;
            int count = ir.count() + (lucky ? Math.max(1, ir.count() / 4) : 0);
            ItemStack st = new ItemStack(item, count);
            if (!player.getInventory().add(st)) player.drop(st, false);
        }
        if (!q.rewardRandomCharacter.isEmpty()) giveStarterCharacter(player, d, q.rewardRandomCharacter);
        if (lucky) player.sendSystemMessage(Lang.tr("msg.lucky_bonus").withStyle(st -> st.withColor(0xD9C46A)));
        if (!q.rewardRank.isEmpty()) RankManager.promote(player, Rank.byName(q.rewardRank));
        d.addCounter("quests", 1);
    }
}
