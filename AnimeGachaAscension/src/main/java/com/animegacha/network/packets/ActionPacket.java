package com.animegacha.network.packets;

import com.animegacha.ability.AbilityDefinition;
import com.animegacha.ability.AbilityExecutor;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.ai.CompanionMode;
import com.animegacha.character.progression.CharacterLeveling;
import com.animegacha.character.progression.InheritanceManager;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.gacha.GachaService;
import com.animegacha.party.PartyManager;
import com.animegacha.player.attributes.Stat;
import com.animegacha.player.classes.ClassManager;
import com.animegacha.player.level.LevelManager;
import com.animegacha.quest.QuestManager;
import com.animegacha.registry.ModItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * The single client -> server request type. The client only asks; every action is validated here
 * (ownership, currency, resources, limits, rate limiting). Malformed input is ignored.
 */
public record ActionPacket(Action action, String a, String b, int n) {
    public enum Action {
        PULL, SET_TARGET, REDEEM_TARGET, ALLOCATE_STAT, CHOOSE_CLASS, UNLOCK_NODE, RESET_SKILLS, SET_SLOT, USE_ABILITY,
        SUMMON, RECALL, PARTY_ADD, PARTY_REMOVE, SET_MODE, AWAKEN, COSTUME, LEARN, EQUIP, REVIVE_ITEM, CLAIM_QUEST,
        SUMMON_PARTY, RECALL_ALL, CYCLE_MODES, USE_EXP_BOOK, REQUEST_SYNC, ASCEND
    }

    private static final int MAX_STR = 256;
    private static final Map<UUID, long[]> RATE = new ConcurrentHashMap<>();

    public static ActionPacket of(Action action) {
        return new ActionPacket(action, "", "", 0);
    }

    public static ActionPacket of(Action action, String a) {
        return new ActionPacket(action, a, "", 0);
    }

    public static ActionPacket of(Action action, String a, String b, int n) {
        return new ActionPacket(action, a == null ? "" : a, b == null ? "" : b, n);
    }

    public static void encode(ActionPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.action.ordinal());
        buf.writeUtf(p.a, MAX_STR);
        buf.writeUtf(p.b, MAX_STR);
        buf.writeVarInt(p.n);
    }

    public static ActionPacket decode(FriendlyByteBuf buf) {
        int ord = buf.readVarInt();
        Action[] values = Action.values();
        Action action = ord >= 0 && ord < values.length ? values[ord] : Action.REQUEST_SYNC;
        return new ActionPacket(action, buf.readUtf(MAX_STR), buf.readUtf(MAX_STR), buf.readVarInt());
    }

    public static void forget(UUID id) {
        RATE.remove(id);
    }

    /** At most 30 actions per second per player (anti spam / anti dupe). */
    private static boolean allowed(ServerPlayer p) {
        long now = p.server.getTickCount();
        long[] r = RATE.computeIfAbsent(p.getUUID(), k -> new long[]{now, 0});
        if (now - r[0] >= 20) {
            r[0] = now;
            r[1] = 0;
        }
        return ++r[1] <= 30;
    }

    public static void handle(ActionPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !AGCapabilities.has(player) || !allowed(player)) return;
            try {
                process(player, p);
            } catch (Exception e) {
                com.animegacha.AnimeGacha.LOGGER.warn("Rejected malformed action {} from {}: {}", p.action, player.getGameProfile().getName(), e.toString());
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private static ResourceLocation rl(String s) {
        return s == null || s.isEmpty() ? null : ResourceLocation.tryParse(s);
    }

    private static void process(ServerPlayer player, ActionPacket p) {
        PlayerData d = AGCapabilities.get(player);
        ResourceLocation ra = rl(p.a);
        switch (p.action) {
            case PULL -> {
                if (ra != null && (p.n == 1 || p.n == 10)) GachaService.pull(player, ra, p.n);
            }
            case SET_TARGET -> {
                if (ra != null) GachaService.setTarget(player, ra);
            }
            case REDEEM_TARGET -> GachaService.redeemTarget(player);
            case ALLOCATE_STAT -> {
                Stat s = Stat.byName(p.a);
                if (s != null && p.n > 0 && p.n <= 1000) LevelManager.allocate(player, s, p.n);
            }
            case CHOOSE_CLASS -> {
                if (ra != null) ClassManager.choose(player, ra);
            }
            case UNLOCK_NODE -> {
                if (ra != null) ClassManager.unlock(player, ra, p.b);
            }
            case RESET_SKILLS -> ClassManager.reset(player, false);
            case SET_SLOT -> ClassManager.setSlot(player, p.n, ra);
            case USE_ABILITY -> {
                int slots = d.unlockedSlots(AGConfig.BASE_ABILITY_SLOTS.get(), AGConfig.MAX_ABILITY_SLOTS.get());
                if (p.n < 0 || p.n >= slots) return;
                ResourceLocation id = d.abilitySlots[p.n];
                if (id == null) return;
                AbilityDefinition def = AGData.ABILITIES.get(id);
                AbilityExecutor.sendResult(player, def, AbilityExecutor.castPlayer(player, id));
            }
            case SUMMON -> {
                if (ra != null) PartyManager.summon(player, ra);
            }
            case RECALL -> {
                if (ra != null) PartyManager.recall(player, ra);
            }
            case PARTY_ADD -> {
                if (ra != null) PartyManager.addToParty(player, ra);
            }
            case PARTY_REMOVE -> {
                if (ra != null) PartyManager.removeFromParty(player, ra);
            }
            case SET_MODE -> {
                if (ra != null && p.n >= 0 && p.n < CompanionMode.values().length) PartyManager.setMode(player, ra, CompanionMode.byId(p.n));
            }
            case AWAKEN -> {
                if (ra != null) CharacterLeveling.awaken(player, ra);
            }
            case COSTUME -> {
                if (ra != null) CharacterLeveling.selectCostume(player, ra, p.b);
            }
            case LEARN -> {
                ResourceLocation ab = rl(p.b);
                if (ra != null && ab != null) InheritanceManager.learn(player, ra, ab);
            }
            case EQUIP -> {
                if (ra != null) PartyManager.equip(player, ra, p.n);
            }
            case REVIVE_ITEM -> {
                if (ra == null) return;
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack s = player.getInventory().getItem(i);
                    if (s.is(ModItems.REVIVAL_CHARM.get())) {
                        if (PartyManager.revive(player, ra)) s.shrink(1);
                        break;
                    }
                }
            }
            case CLAIM_QUEST -> {
                if (ra != null) QuestManager.claim(player, ra);
            }
            case SUMMON_PARTY -> PartyManager.summonParty(player);
            case RECALL_ALL -> PartyManager.recallAll(player);
            case CYCLE_MODES -> {
                for (ResourceLocation id : d.active.keySet()) {
                    var prog = d.character(id);
                    if (prog != null) PartyManager.setMode(player, id, prog.mode.next());
                }
            }
            case USE_EXP_BOOK -> {
                if (ra == null || d.character(ra) == null) return;
                var prog = d.character(ra);
                if (prog.level >= CharacterLeveling.cap(prog)) {
                    // never consume a book that would give nothing
                    player.displayClientMessage(com.animegacha.util.Lang.tr("msg.stage_cap_book"), true);
                    return;
                }
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack s = player.getInventory().getItem(i);
                    if (s.getItem() instanceof com.animegacha.registry.items.ExpBookItem book) {
                        int amount = book.amount;
                        s.shrink(1);
                        CharacterLeveling.addExp(player, ra, amount);
                        break;
                    }
                }
            }
            case REQUEST_SYNC -> d.markDirty();
            case ASCEND -> {
                if (ra != null) CharacterLeveling.ascend(player, ra);
            }
        }
    }
}
