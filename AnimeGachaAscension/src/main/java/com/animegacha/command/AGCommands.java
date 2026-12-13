package com.animegacha.command;

import com.animegacha.ability.Scheduler;
import com.animegacha.ability.Stances;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.progression.CharacterLeveling;
import com.animegacha.character.progression.CharacterProgress;
import com.animegacha.character.relationship.BondManager;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.data.DataRegistry;
import com.animegacha.gacha.GachaService;
import com.animegacha.gacha.currency.CurrencyManager;
import com.animegacha.party.CompanionWorldData;
import com.animegacha.party.PartyManager;
import com.animegacha.player.attributes.AttributeManager;
import com.animegacha.player.classes.ClassDefinition;
import com.animegacha.player.classes.ClassManager;
import com.animegacha.player.level.LevelManager;
import com.animegacha.player.rank.Rank;
import com.animegacha.player.skills.PlayerAbilities;
import com.animegacha.player.skills.SkillNode;
import com.animegacha.quest.QuestManager;
import com.animegacha.registry.ModEntities;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** /animegacha ... — admin commands require permission level 2; destructive ones require a trailing "confirm". */
public final class AGCommands {
    private static final SuggestionProvider<CommandSourceStack> CHARACTERS = (c, b) -> SharedSuggestionProvider.suggestResource(AGData.CHARACTERS.keys(), b);
    private static final SuggestionProvider<CommandSourceStack> RANKS = (c, b) -> {
        for (Rank r : Rank.values()) b.suggest(r.name());
        return b.buildFuture();
    };
    private static final SuggestionProvider<CommandSourceStack> SKILLS = (c, b) -> {
        List<ResourceLocation> ids = new ArrayList<>();
        for (ClassDefinition cls : AGData.CLASSES.values())
            for (SkillNode n : cls.nodes) ids.add(new ResourceLocation(cls.id.getNamespace(), cls.id.getPath() + "/" + n.id()));
        return SharedSuggestionProvider.suggestResource(ids, b);
    };

    private AGCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("animegacha");
        root.then(Commands.literal("help").executes(AGCommands::help));
        root.executes(AGCommands::help);
        root.then(Commands.literal("brain").executes(c -> ok(c, () -> Component.literal("Companion chat brain: " + com.animegacha.brain.ChatBrain.status()
                + ". Talk by starting a chat message with a summoned companion's name, e.g. \"Levi, go mine\"."))));
        root.then(admin("brain_reload").executes(c -> com.animegacha.AnimeGacha.reloadAIConfig()
                ? ok(c, () -> Component.literal("Reloaded animegacha-ai.toml. Chat brain: " + com.animegacha.brain.ChatBrain.status()))
                : fail(c, "Could not reload animegacha-ai.toml")));
        root.then(admin("brain_chat").then(player().then(Commands.argument("message", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                .executes(c -> {
                    ServerPlayer p = target(c);
                    com.animegacha.brain.ChatBrain.handle(p, com.mojang.brigadier.arguments.StringArgumentType.getString(c, "message"));
                    return 1;
                }))));

        root.then(admin("give_character").then(player().then(Commands.argument("character", ResourceLocationArgument.id()).suggests(CHARACTERS)
                .executes(c -> giveCharacter(c, target(c), id(c, "character"))))));
        root.then(admin("remove_character").then(player().then(Commands.argument("character", ResourceLocationArgument.id()).suggests(CHARACTERS)
                .executes(c -> needConfirm(c, "remove_character"))
                .then(Commands.literal("confirm").executes(c -> removeCharacter(c, target(c), id(c, "character")))))));
        root.then(admin("give_currency").then(player().then(Commands.argument("amount", LongArgumentType.longArg(-1000000000L, 1000000000L))
                .executes(c -> {
                    ServerPlayer p = target(c);
                    long a = LongArgumentType.getLong(c, "amount");
                    CurrencyManager.addRaw(p, a);
                    return ok(c, () -> Component.literal("Gave " + a + " Astral Crystals to " + p.getGameProfile().getName() + " (now " + AGCapabilities.get(p).crystals + ")"));
                }))));
        root.then(admin("set_level").then(player().then(Commands.argument("level", IntegerArgumentType.integer(1, 10000)).executes(c -> {
            ServerPlayer p = target(c);
            LevelManager.setLevel(p, IntegerArgumentType.getInteger(c, "level"));
            return ok(c, () -> Component.literal("Level of " + p.getGameProfile().getName() + " = " + AGCapabilities.get(p).level));
        }))));
        root.then(admin("add_exp").then(player().then(Commands.argument("amount", LongArgumentType.longArg(1, Long.MAX_VALUE / 4)).executes(c -> {
            ServerPlayer p = target(c);
            long a = LongArgumentType.getLong(c, "amount");
            double mult = AGConfig.EXP_MULTIPLIER.get();
            LevelManager.addExp(p, Math.round(a / Math.max(0.0001, mult)));
            return ok(c, () -> Component.literal("Added " + a + " exp to " + p.getGameProfile().getName()));
        }))));
        root.then(admin("set_rank").then(player().then(Commands.argument("rank", StringArgumentType.word()).suggests(RANKS).executes(c -> {
            ServerPlayer p = target(c);
            Rank r = Rank.byName(StringArgumentType.getString(c, "rank"));
            com.animegacha.player.rank.RankManager.set(p, r);
            return ok(c, () -> Component.literal("Rank of " + p.getGameProfile().getName() + " = " + r.name()));
        }))));
        root.then(admin("give_stat_points").then(player().then(Commands.argument("amount", IntegerArgumentType.integer(-100000, 100000)).executes(c -> {
            ServerPlayer p = target(c);
            PlayerData data = AGCapabilities.get(p);
            data.statPoints = Math.max(0, data.statPoints + IntegerArgumentType.getInteger(c, "amount"));
            data.markDirty();
            return ok(c, () -> Component.literal("Stat points of " + p.getGameProfile().getName() + " = " + data.statPoints));
        }))));
        root.then(admin("reset_stats").then(player().executes(c -> needConfirm(c, "reset_stats"))
                .then(Commands.literal("confirm").executes(c -> {
                    ServerPlayer p = target(c);
                    LevelManager.resetStats(p);
                    return ok(c, () -> Component.literal("Stats of " + p.getGameProfile().getName() + " reset; points refunded."));
                }))));
        root.then(admin("reset_skills").then(player().executes(c -> needConfirm(c, "reset_skills"))
                .then(Commands.literal("confirm").executes(c -> {
                    ServerPlayer p = target(c);
                    ClassManager.reset(p, true);
                    return ok(c, () -> Component.literal("Skill tree of " + p.getGameProfile().getName() + " reset; points refunded."));
                }))));
        root.then(admin("unlock_skill").then(player().then(Commands.argument("skill", ResourceLocationArgument.id()).suggests(SKILLS).executes(c -> {
            ServerPlayer p = target(c);
            ResourceLocation s = id(c, "skill");
            int slash = s.getPath().indexOf('/');
            if (slash < 0) return fail(c, "Use <class>/<node>, e.g. animegacha:swordsman/blade_rush");
            ResourceLocation cls = new ResourceLocation(s.getNamespace(), s.getPath().substring(0, slash));
            ClassDefinition def = AGData.CLASSES.get(cls);
            String node = s.getPath().substring(slash + 1);
            if (def == null || def.node(node) == null) return fail(c, "Unknown skill " + s);
            PlayerData data = AGCapabilities.get(p);
            data.unlockedNodes.add(PlayerAbilities.nodeKey(cls, node));
            if (data.primaryClass == null) data.primaryClass = cls;
            SkillNode n = def.node(node);
            if (n.ability() != null) ClassManager.autoSlot(data, n.ability());
            data.markDirty();
            AttributeManager.apply(p);
            return ok(c, () -> Component.literal("Unlocked " + s + " for " + p.getGameProfile().getName()));
        }))));
        root.then(admin("character_level").then(player().then(Commands.argument("character", ResourceLocationArgument.id()).suggests(CHARACTERS)
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 10000)).executes(c -> {
                    ServerPlayer p = target(c);
                    CharacterProgress cp = AGCapabilities.get(p).character(id(c, "character"));
                    if (cp == null) return fail(c, "Player does not own that character");
                    CharacterLeveling.setLevel(p, cp, IntegerArgumentType.getInteger(c, "level"));
                    return ok(c, () -> Component.literal("Character level set to " + cp.level));
                })))));
        root.then(admin("character_stage").then(player().then(Commands.argument("character", ResourceLocationArgument.id()).suggests(CHARACTERS)
                .then(Commands.argument("stage", IntegerArgumentType.integer(0, 4)).executes(c -> {
                    ServerPlayer p = target(c);
                    CharacterProgress cp = AGCapabilities.get(p).character(id(c, "character"));
                    if (cp == null) return fail(c, "Player does not own that character");
                    cp.stage = IntegerArgumentType.getInteger(c, "stage");
                    cp.trialKills = 0;
                    if (cp.level > com.animegacha.character.progression.Progression.levelCap(cp.stage))
                        cp.level = com.animegacha.character.progression.Progression.levelCap(cp.stage);
                    AGCapabilities.get(p).markDirty();
                    CharacterLeveling.refreshEntity(p, cp);
                    return ok(c, () -> Component.literal("Stage set to " + cp.stage + " (level cap " + com.animegacha.character.progression.Progression.levelCap(cp.stage) + ")"));
                })))));
        root.then(admin("transform").then(player().then(Commands.argument("character", ResourceLocationArgument.id()).suggests(CHARACTERS)
                .then(Commands.argument("form", StringArgumentType.word()).executes(c -> {
                    ServerPlayer p = target(c);
                    CompanionEntity e = PartyManager.findActive(p, id(c, "character"));
                    if (e == null) return fail(c, "That character is not summoned");
                    String form = StringArgumentType.getString(c, "form");
                    if (form.equals("base")) {
                        com.animegacha.character.transformation.TransformationManager.revert(e);
                        return ok(c, () -> Component.literal("Reverted to base form"));
                    }
                    if (e.definition() == null || e.definition().form(form) == null || e.definition().form(form).isBase())
                        return fail(c, "Unknown form: " + form);
                    // admin/test: bypasses level, rank and cooldown requirements, but still uses the normal transform path
                    if (!e.getForm().equals("base")) com.animegacha.character.transformation.TransformationManager.revert(e);
                    e.formCooldowns().remove(form);
                    e.setFormData(form);
                    e.setFormTicks(Math.max(40, e.definition().form(form).durationTicks()));
                    e.recalcStats();
                    e.triggerAnim(com.animegacha.character.animation.CompanionAnimations.ACTION, "transform");
                    return ok(c, () -> Component.literal("Transformed into " + form));
                })))));
        root.then(admin("character_bond").then(player().then(Commands.argument("character", ResourceLocationArgument.id()).suggests(CHARACTERS)
                .then(Commands.argument("level", IntegerArgumentType.integer(0, BondManager.MAX_BOND)).executes(c -> {
                    ServerPlayer p = target(c);
                    PlayerData data = AGCapabilities.get(p);
                    CharacterProgress cp = data.character(id(c, "character"));
                    if (cp == null) return fail(c, "Player does not own that character");
                    cp.bond = IntegerArgumentType.getInteger(c, "level");
                    cp.bondExp = 0;
                    data.markDirty();
                    CharacterLeveling.refreshEntity(p, cp);
                    QuestManager.refresh(p);
                    return ok(c, () -> Component.literal("Bond set to " + cp.bond));
                })))));
        root.then(Commands.literal("summon").then(Commands.argument("character", ResourceLocationArgument.id()).suggests(CHARACTERS).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            boolean r = PartyManager.summon(p, id(c, "character"));
            return r ? 1 : 0;
        })));
        root.then(admin("revive").then(player().executes(c -> {
            ServerPlayer p = target(c);
            int n = PartyManager.reviveAll(p);
            return ok(c, () -> Component.literal("Revived " + n + " exhausted companion(s) of " + p.getGameProfile().getName()));
        })));
        root.then(Commands.literal("recall_all").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int n = PartyManager.recallAll(p);
            return ok(c, () -> Component.literal("Recalled " + n + " companion(s)."));
        }));
        root.then(admin("reset_pity").then(player().executes(c -> needConfirm(c, "reset_pity"))
                .then(Commands.literal("confirm").executes(c -> {
                    ServerPlayer p = target(c);
                    PlayerData data = AGCapabilities.get(p);
                    data.pity4 = data.pity5 = data.pity6 = 0;
                    data.markDirty();
                    return ok(c, () -> Component.literal("Pity counters reset for " + p.getGameProfile().getName()));
                }))));
        root.then(admin("repair_attributes").then(player().executes(c -> {
                    ServerPlayer p = target(c);
                    int removed = AttributeManager.removeAll(p);
                    AttributeManager.apply(p);
                    return ok(c, () -> Component.literal("Rebuilt Anime Gacha attribute modifiers for " + p.getGameProfile().getName()
                            + " (removed " + removed + " own modifier(s), other mods untouched). Own modifiers now: " + AttributeManager.countOwn(p)));
                })
                .then(Commands.literal("strip").executes(c -> {
                    ServerPlayer p = target(c);
                    int removed = AttributeManager.removeAll(p);
                    return ok(c, () -> Component.literal("Removed " + removed + " Anime Gacha modifier(s) (they return on next login unless the mod is removed or stats are disabled)."));
                }))));
        root.then(admin("debug").executes(AGCommands::debug));
        d.register(root);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> admin(String name) {
        return Commands.literal(name).requires(s -> s.hasPermission(2));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, ?> player() {
        return Commands.argument("player", EntityArgument.player());
    }

    private static ServerPlayer target(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return EntityArgument.getPlayer(c, "player");
    }

    private static ResourceLocation id(CommandContext<CommandSourceStack> c, String name) {
        return ResourceLocationArgument.getId(c, name);
    }

    private static int ok(CommandContext<CommandSourceStack> c, Supplier<Component> msg) {
        c.getSource().sendSuccess(msg, true);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendFailure(Component.literal(msg));
        return 0;
    }

    private static int needConfirm(CommandContext<CommandSourceStack> c, String what) {
        c.getSource().sendFailure(Component.literal("This is destructive. Repeat the command with 'confirm' at the end to execute " + what + "."));
        return 0;
    }

    private static int giveCharacter(CommandContext<CommandSourceStack> c, ServerPlayer p, ResourceLocation id) {
        CharacterDefinition def = AGData.CHARACTERS.get(id);
        if (def == null) return fail(c, "Unknown character " + id);
        PlayerData data = AGCapabilities.get(p);
        GachaService.PullResult r = GachaService.grant(p, data, id, null);
        return ok(c, () -> Component.literal((r.isNew() ? "Gave " : "Duplicate: +" + r.shards() + " Soul Shards for ") + id + " to " + p.getGameProfile().getName()));
    }

    private static int removeCharacter(CommandContext<CommandSourceStack> c, ServerPlayer p, ResourceLocation id) {
        PlayerData data = AGCapabilities.get(p);
        PartyManager.recall(p, id);
        CharacterProgress cp = data.collection.remove(id);
        if (cp == null) return fail(c, "Player does not own " + id);
        for (var stack : cp.equipment) if (!stack.isEmpty() && !p.getInventory().add(stack.copy())) p.drop(stack.copy(), false);
        data.party.remove(id);
        data.resummonOnLogin.remove(id);
        data.markDirty();
        return ok(c, () -> Component.literal("Removed " + id + " from " + p.getGameProfile().getName()));
    }

    private static int help(CommandContext<CommandSourceStack> c) {
        String[] lines = {
                "/animegacha help", "/animegacha brain  — chat brain status (talk: \"<name>, <message>\" in chat)", "/animegacha summon <character>  — summon your own character", "/animegacha recall_all",
                "[op] give_character <player> <character>", "[op] remove_character <player> <character> confirm",
                "[op] give_currency <player> <amount>", "[op] set_level <player> <level>", "[op] add_exp <player> <amount>",
                "[op] set_rank <player> <E..SSS>", "[op] give_stat_points <player> <amount>", "[op] reset_stats <player> confirm",
                "[op] reset_skills <player> confirm", "[op] unlock_skill <player> <class/node>", "[op] character_level <player> <character> <level>",
                "[op] character_bond <player> <character> <0-10>", "[op] character_stage <player> <character> <0-4>",
                "[op] transform <player> <character> <form|base>", "[op] reset_pity <player> confirm",
                "[op] revive <player>", "[op] brain_reload", "[op] brain_chat <player> <message>", "[op] repair_attributes <player> [strip]", "[op] debug"};
        c.getSource().sendSuccess(() -> Component.literal("Anime Gacha: Ascension commands").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), false);
        for (String l : lines) c.getSource().sendSuccess(() -> Component.literal("  " + l).withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int debug(CommandContext<CommandSourceStack> c) {
        StringBuilder sb = new StringBuilder("Anime Gacha debug: ");
        for (DataRegistry<?> r : AGData.ALL) sb.append(r.folder).append('=').append(r.size()).append(' ');
        int companions = 0, temporaries = 0;
        for (ServerLevel level : c.getSource().getServer().getAllLevels()) {
            for (var e : level.getEntities(ModEntities.COMPANION.get(), e -> true)) {
                if (e.isTemporary()) temporaries++;
                else companions++;
            }
        }
        sb.append("| companions=").append(companions).append(" temporaries=").append(temporaries)
                .append(" tokens=").append(CompanionWorldData.get(c.getSource().getServer()).tokenCount())
                .append(" scheduled=").append(Scheduler.size()).append(" stances=").append(Stances.size());
        String msg = sb.toString();
        c.getSource().sendSuccess(() -> Component.literal(msg), false);
        if (c.getSource().getEntity() instanceof ServerPlayer p) {
            PlayerData d = AGCapabilities.get(p);
            String m2 = "You: level=" + d.level + " exp=" + d.exp + " rank=" + d.rank + " crystals=" + d.crystals + " seals=" + d.seals
                    + " pity4/5/6=" + d.pity4 + "/" + d.pity5 + "/" + d.pity6 + " owned=" + d.collection.size() + " active=" + d.active.size()
                    + " ownModifiers=" + AttributeManager.countOwn(p) + " maxHealth=" + p.getMaxHealth();
            c.getSource().sendSuccess(() -> Component.literal(m2), false);
        }
        return 1;
    }
}
