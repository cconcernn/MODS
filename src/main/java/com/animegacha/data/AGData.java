package com.animegacha.data;

import com.animegacha.ability.AbilityDefinition;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.gacha.banner.BannerDefinition;
import com.animegacha.player.classes.ClassDefinition;
import com.animegacha.quest.QuestDefinition;

import java.util.List;

/** All data-driven registries of the mod. */
public final class AGData {
    public static final DataRegistry<CharacterDefinition> CHARACTERS = new DataRegistry<>("gacha_characters", CharacterDefinition::parse);
    public static final DataRegistry<AbilityDefinition> ABILITIES = new DataRegistry<>("gacha_abilities", AbilityDefinition::parse);
    public static final DataRegistry<BannerDefinition> BANNERS = new DataRegistry<>("gacha_banners", BannerDefinition::parse);
    public static final DataRegistry<ClassDefinition> CLASSES = new DataRegistry<>("gacha_classes", ClassDefinition::parse);
    public static final DataRegistry<QuestDefinition> QUESTS = new DataRegistry<>("gacha_quests", QuestDefinition::parse);

    public static final List<DataRegistry<?>> ALL = List.of(CHARACTERS, ABILITIES, BANNERS, CLASSES, QUESTS);

    private AGData() {}

    public static DataRegistry<?> byFolder(String folder) {
        for (DataRegistry<?> r : ALL) if (r.folder.equals(folder)) return r;
        return null;
    }
}
