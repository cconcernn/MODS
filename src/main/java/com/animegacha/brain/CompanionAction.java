package com.animegacha.brain;

import java.util.Locale;

/** Everything a companion can be asked to do from chat. The ids are what the language model returns. */
public enum CompanionAction {
    NONE("none", "just talk, no action"),
    FOLLOW("follow", "follow the player (also ends WAIT/WANDER)"),
    STAY("stay", "wait at the current spot"),
    WANDER("wander", "walk around freely near the current spot"),
    COME("come", "walk over to the player right now"),
    STOP("stop", "stop the current job, bring back what was gathered"),
    MINE("mine", "go to nearby caves and mine exposed ores, then bring them to the player"),
    HARVEST("harvest", "harvest ripe crops nearby, replant them, bring the harvest"),
    FIND_FOOD("find_food", "find food: harvest ripe crops, pick berries, pick up food items or hunt animals"),
    CHOP_WOOD("chop_wood", "chop nearby natural trees and bring the logs"),
    GIVE_ITEMS("give_items", "hand over everything carried to the player"),
    DEFEND("defend", "combat mode: defend the player"),
    AGGRESSIVE("aggressive", "combat mode: attack hostile monsters on sight"),
    PASSIVE("passive", "combat mode: never fight");

    public final String id;
    public final String description;

    CompanionAction(String id, String description) {
        this.id = id;
        this.description = description;
    }

    public boolean isWork() {
        return this == MINE || this == HARVEST || this == FIND_FOOD || this == CHOP_WOOD;
    }

    public static CompanionAction byId(String s) {
        if (s == null) return NONE;
        String k = s.trim().toLowerCase(Locale.ROOT);
        for (CompanionAction a : values()) if (a.id.equals(k)) return a;
        return NONE;
    }
}
