package com.animegacha.brain;

import com.animegacha.AnimeGacha;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.ai.WorkTask;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.progression.CharacterProgress;
import com.animegacha.character.relationship.BondManager;
import com.animegacha.character.relationship.DialogueManager;
import com.animegacha.party.PartyManager;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The companions' "brain": reads normal chat, finds out which of the player's own summoned companions is addressed
 * by name, and answers - with a language model when one is configured, otherwise with the offline brain.
 */
@Mod.EventBusSubscriber(modid = AnimeGacha.MODID)
public final class ChatBrain {
    private static final Logger LOG = LoggerFactory.getLogger("AnimeGacha/Brain");
    private static final Set<String> EVERYONE = Set.of("all", "everyone", "team", "guys", "все", "всем", "ребята", "команда", "отряд");

    private static final Map<String, Deque<LlmClient.Turn>> HISTORY = new ConcurrentHashMap<>();
    private static final Map<UUID, Deque<Long>> REQUESTS = new HashMap<>();
    private static final Map<UUID, Long> LAST_TICK = new HashMap<>();
    private static final Set<UUID> PENDING = new HashSet<>();
    private static final Map<ResourceLocation, List<String>> ALIASES = new HashMap<>();
    private static long lastErrorLog;

    private ChatBrain() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onChat(ServerChatEvent event) {
        if (event.isCanceled() || !AIConfig.ENABLED.get()) return;
        ServerPlayer player = event.getPlayer();
        String raw = event.getRawText();
        if (player == null || raw == null || raw.isBlank()) return;
        // run after the player's own message has been broadcast, so the answer appears below it
        com.animegacha.ability.Scheduler.schedule(2, () -> handle(player, raw.trim()));
    }

    /** Companions never trample farmland (they walk over fields while harvesting). */
    @SubscribeEvent
    public static void onTrample(net.minecraftforge.event.level.BlockEvent.FarmlandTrampleEvent event) {
        if (event.getEntity() instanceof CompanionEntity) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        HISTORY.keySet().removeIf(k -> k.startsWith(id + "|"));
        REQUESTS.remove(id);
        LAST_TICK.remove(id);
        PENDING.remove(id);
    }

    // ------------------------------------------------------------------ addressing

    /** Names a companion answers to: English and Russian full names and their longer parts. Lower case. */
    static List<String> aliases(CharacterDefinition def) {
        return ALIASES.computeIfAbsent(def.id, id -> {
            Set<String> out = new LinkedHashSet<>();
            String key = def.translationBase() + ".name";
            List<String> names = new ArrayList<>();
            if (def.nameLiteral != null) names.add(def.nameLiteral);
            for (String lang : new String[]{"en_us", "ru_ru"}) {
                String n = LangLookup.get(lang, key);
                if (n != null) names.add(n);
            }
            names.add(id.getPath().replace('_', ' '));
            for (String n : names) {
                String l = n.toLowerCase(Locale.ROOT).replace('ё', 'е').trim();
                if (l.isEmpty()) continue;
                out.add(l);
                for (String part : l.split("[\\s\\-]+")) if (part.length() >= 3) out.add(part);
            }
            List<String> list = new ArrayList<>(out);
            list.sort((a, b) -> b.length() - a.length()); // longest first
            return list;
        });
    }

    /** Returns the length of the address prefix ("Леви, " / "@levi ") or -1 when the text does not start with it. */
    public static int addressLength(String lower, String alias) {
        String t = lower.startsWith("@") ? lower.substring(1) : lower;
        int off = lower.length() - t.length();
        if (!t.startsWith(alias)) return -1;
        int end = alias.length();
        if (end < t.length() && Character.isLetterOrDigit(t.charAt(end))) return -1;
        while (end < t.length() && ",.:;!?- —".indexOf(t.charAt(end)) >= 0) end++;
        return off + end;
    }

    record Addressed(List<CompanionEntity> companions, String body) {}

    static Addressed resolve(ServerPlayer player, String text) {
        PlayerData d = AGCapabilities.get(player);
        List<CompanionEntity> mine = new ArrayList<>();
        for (ResourceLocation id : d.active.keySet()) {
            CompanionEntity e = PartyManager.findActive(player, id);
            if (e != null && !e.isTemporary()) mine.add(e);
        }
        if (mine.isEmpty()) return null;
        String lower = text.toLowerCase(Locale.ROOT).replace('ё', 'е');
        if (AIConfig.ALL_KEYWORD.get()) {
            for (String w : EVERYONE) {
                int n = addressLength(lower, w);
                if (n > 0) return new Addressed(mine, text.substring(Math.min(n, text.length())).trim());
            }
        }
        CompanionEntity best = null;
        int bestLen = -1;
        for (CompanionEntity e : mine) {
            CharacterDefinition def = e.definition();
            if (def == null) continue;
            for (String a : aliases(def)) {
                int n = addressLength(lower, a);
                if (n > bestLen) {
                    bestLen = n;
                    best = e;
                }
            }
        }
        if (best == null || bestLen <= 0) return null;
        return new Addressed(List.of(best), text.substring(Math.min(bestLen, text.length())).trim());
    }

    // ------------------------------------------------------------------ handling

    public static void handle(ServerPlayer player, String text) {
        if (player.hasDisconnected()) return;
        Addressed a = resolve(player, text);
        if (a == null) return;
        ReplyLanguage.noteMessage(player, a.body()); // the name itself says nothing about the language
        String body = a.body();
        if (body.length() > AIConfig.MAX_MESSAGE_LENGTH.get()) body = body.substring(0, AIConfig.MAX_MESSAGE_LENGTH.get());
        AIConfig.Provider provider = AIConfig.effective();
        if (a.companions().size() > 1) {
            // "all, ...": only commands, no chorus of small talk
            CompanionAction act = OfflineBrain.parse(body);
            if (act == CompanionAction.NONE) return;
            for (CompanionEntity e : a.companions()) CompanionActions.perform(player, e, act, true);
            return;
        }
        if (provider == AIConfig.Provider.OFFLINE) {
            for (CompanionEntity e : a.companions()) offline(player, e, body);
            return;
        }
        CompanionEntity e = a.companions().get(0);
        if (!allowRequest(player)) {
            offline(player, e, body);
            return;
        }
        askModel(player, e, body.isEmpty() ? "(calls your name)" : body, provider);
    }

    /** Offline brain: keyword actions, otherwise a prewritten line in the character's voice. */
    static void offline(ServerPlayer player, CompanionEntity e, String body) {
        CompanionAction action = OfflineBrain.parse(body);
        if (action != CompanionAction.NONE) {
            CompanionActions.perform(player, e, action, true);
            return;
        }
        int bond = e.getBond();
        String event = OfflineBrain.smallTalkEvent(body, bond);
        CharacterDefinition def = e.definition();
        if (def == null) return;
        if (def.dialogue.getOrDefault(event, 0) <= 0) event = bond >= 8 ? "talk_high" : bond >= 4 ? "talk_mid" : "talk_low";
        if (def.dialogue.getOrDefault(event, 0) <= 0) event = "greeting";
        int n = def.dialogue.getOrDefault(event, 0);
        if (n > 0) DialogueManager.speak(e, player, DialogueManager.line(def, event, e.getRandom().nextInt(n)), AIConfig.REPLY_RANGE.get());
        e.triggerAnim(com.animegacha.character.animation.CompanionAnimations.ACTION, "greet");
        BondManager.talkBond(player, e);
    }

    private static boolean allowRequest(ServerPlayer player) {
        UUID id = player.getUUID();
        if (PENDING.contains(id)) return false;
        long tick = player.server.getTickCount();
        Long last = LAST_TICK.get(id);
        if (last != null && tick - last < AIConfig.PLAYER_COOLDOWN_TICKS.get()) return false;
        Deque<Long> q = REQUESTS.computeIfAbsent(id, k -> new ArrayDeque<>());
        long now = System.currentTimeMillis();
        while (!q.isEmpty() && now - q.peekFirst() > 60_000) q.pollFirst();
        if (q.size() >= AIConfig.REQUESTS_PER_MINUTE.get()) return false;
        q.addLast(now);
        LAST_TICK.put(id, tick);
        return true;
    }

    private static void askModel(ServerPlayer player, CompanionEntity e, String body, AIConfig.Provider provider) {
        CharacterDefinition def = e.definition();
        if (def == null) return;
        UUID pid = player.getUUID();
        ResourceLocation cid = e.getCharacterId();
        String key = pid + "|" + cid;
        Deque<LlmClient.Turn> hist = HISTORY.computeIfAbsent(key, k -> new ArrayDeque<>());
        List<LlmClient.Turn> turns = new ArrayList<>(hist);
        turns.add(new LlmClient.Turn("user", body));
        String lang = ReplyLanguage.forPlayer(player);
        if (lang == null) lang = ReplyLanguage.detect(body);
        String system = PromptBuilder.system(player, e, def, lang);
        PENDING.add(pid);
        player.displayClientMessage(ReplyLanguage.localize(Component.translatable("brain.thinking", def.name()), player), true);
        MinecraftServer server = player.server;
        LlmClient.ask(provider, system, turns).thenAccept(res -> server.execute(() -> {
            PENDING.remove(pid);
            ServerPlayer p = server.getPlayerList().getPlayer(pid);
            if (p == null) return;
            CompanionEntity c = PartyManager.findActive(p, cid);
            if (c == null) return;
            if (res.reply() == null) {
                long now = System.currentTimeMillis();
                if (now - lastErrorLog > 60_000) {
                    lastErrorLog = now;
                    LOG.warn("Chat brain ({}) failed: {} - answering offline", provider, res.error());
                }
                p.displayClientMessage(ReplyLanguage.localize(Component.translatable("brain.offline_fallback"), p), true);
                offline(p, c, body);
                return;
            }
            if (!res.reply().isEmpty()) DialogueManager.speak(c, p, Component.literal(res.reply()), AIConfig.REPLY_RANGE.get());
            CompanionActions.perform(p, c, res.action(), false);
            if (res.action() == CompanionAction.NONE) c.triggerAnim(com.animegacha.character.animation.CompanionAnimations.ACTION, "greet");
            BondManager.talkBond(p, c);
            remember(key, body, res);
        }));
    }

    private static void remember(String key, String body, LlmClient.Result res) {
        int max = AIConfig.HISTORY_TURNS.get();
        Deque<LlmClient.Turn> hist = HISTORY.computeIfAbsent(key, k -> new ArrayDeque<>());
        if (max <= 0) {
            hist.clear();
            return;
        }
        JsonObject o = new JsonObject();
        o.addProperty("reply", res.reply());
        o.addProperty("action", res.action().id);
        hist.addLast(new LlmClient.Turn("user", body));
        hist.addLast(new LlmClient.Turn("assistant", o.toString()));
        while (hist.size() > max * 2) {
            hist.pollFirst();
            hist.pollFirst();
        }
    }

    /** For /animegacha brain status. */
    public static String status() {
        AIConfig.Provider p = AIConfig.effective();
        String model = switch (p) {
            case ANTHROPIC -> AIConfig.ANTHROPIC_MODEL.get();
            case OPENAI_COMPATIBLE -> AIConfig.OPENAI_MODEL.get() + " @ " + AIConfig.OPENAI_URL.get();
            default -> "-";
        };
        return (AIConfig.ENABLED.get() ? "on" : "off") + ", provider " + p + ", model " + model + ", reply language " + AIConfig.REPLY_LANGUAGE.get();
    }

    static boolean isWorking(CompanionEntity e) {
        return e.getWork() != WorkTask.NONE;
    }
}
