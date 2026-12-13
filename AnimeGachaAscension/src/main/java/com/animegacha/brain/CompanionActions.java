package com.animegacha.brain;

import com.animegacha.character.CompanionEntity;
import com.animegacha.character.ai.CompanionMode;
import com.animegacha.character.ai.WorkTask;
import com.animegacha.character.animation.CompanionAnimations;
import com.animegacha.character.relationship.DialogueManager;
import com.animegacha.config.AGConfig;
import com.animegacha.party.PartyManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Turns a chat action into companion behaviour. Server thread only. */
public final class CompanionActions {
    private CompanionActions() {}

    /**
     * @param ack speak a short prewritten confirmation (offline brain); a language model already answered in its own words
     */
    public static void perform(ServerPlayer owner, CompanionEntity e, CompanionAction action, boolean ack) {
        if (action == CompanionAction.NONE) return;
        switch (action) {
            case FOLLOW -> mode(owner, e, CompanionMode.FOLLOW, true);
            case STAY -> mode(owner, e, CompanionMode.WAIT, true);
            case WANDER -> mode(owner, e, CompanionMode.WANDER, true);
            case DEFEND -> mode(owner, e, CompanionMode.DEFEND, false);
            case AGGRESSIVE -> mode(owner, e, CompanionMode.AGGRESSIVE, false);
            case PASSIVE -> mode(owner, e, CompanionMode.PASSIVE, false);
            case COME -> {
                ensureFollowing(owner, e);
                e.startWork(WorkTask.COME);
            }
            case STOP -> e.cancelWork();
            case GIVE_ITEMS -> {
                if (e.carry().isEmpty()) {
                    DialogueManager.speak(e, owner, Component.translatable("brain.work.empty"), 0);
                    return;
                }
                ensureFollowing(owner, e);
                e.startWork(WorkTask.RETURN);
            }
            case MINE, HARVEST, FIND_FOOD, CHOP_WOOD -> {
                if (!AGConfig.WORK_ENABLED.get()) {
                    DialogueManager.speak(e, owner, Component.translatable("brain.work.disabled"), 0);
                    return;
                }
                ensureFollowing(owner, e);
                e.startWork(switch (action) {
                    case MINE -> WorkTask.MINE;
                    case HARVEST -> WorkTask.HARVEST;
                    case FIND_FOOD -> WorkTask.FIND_FOOD;
                    default -> WorkTask.CHOP_WOOD;
                });
            }
            default -> {
            }
        }
        if (ack) {
            int variant = e.getRandom().nextInt(2);
            DialogueManager.speak(e, owner, Component.translatable("brain.ack." + action.id + "." + variant), 0);
        }
        e.triggerAnim(CompanionAnimations.ACTION, "greet");
    }

    private static void mode(ServerPlayer owner, CompanionEntity e, CompanionMode mode, boolean stopWork) {
        if (stopWork && mode != CompanionMode.FOLLOW) e.cancelWork();
        if (mode == CompanionMode.FOLLOW && e.getWork() != WorkTask.RETURN) e.cancelWork();
        PartyManager.setMode(owner, e.getCharacterId(), mode);
    }

    /** Jobs need a moving companion: WAIT / WANDER switch back to FOLLOW, combat modes are kept. */
    private static void ensureFollowing(ServerPlayer owner, CompanionEntity e) {
        if (!e.getMode().follows()) PartyManager.setMode(owner, e.getCharacterId(), CompanionMode.FOLLOW);
    }
}
