package com.animegacha.character.ai;

/** A job given from chat. Not saved: after a reload the companion simply follows again (carried items are saved). */
public enum WorkTask {
    NONE, MINE, HARVEST, FIND_FOOD, CHOP_WOOD, COME, RETURN;

    public boolean gathers() {
        return this == MINE || this == HARVEST || this == FIND_FOOD || this == CHOP_WOOD;
    }
}
