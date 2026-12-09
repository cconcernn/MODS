package com.animegacha.registry;

import com.animegacha.AnimeGacha;
import com.animegacha.registry.items.*;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, AnimeGacha.MODID);

    public static final RegistryObject<Item> CODEX = ITEMS.register("gacha_codex", () -> new CodexItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> ASTRAL_CRYSTAL = ITEMS.register("astral_crystal", () -> new AstralCrystalItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> EXP_BOOK = ITEMS.register("character_exp_book", () -> new ExpBookItem(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON), 400));
    public static final RegistryObject<Item> GREATER_EXP_BOOK = ITEMS.register("greater_character_exp_book", () -> new ExpBookItem(new Item.Properties().stacksTo(64).rarity(Rarity.RARE), 2500));
    public static final RegistryObject<Item> MANA_POTION = ITEMS.register("mana_potion", () -> new ResourcePotionItem(new Item.Properties().stacksTo(16), true, 60));
    public static final RegistryObject<Item> STAMINA_TONIC = ITEMS.register("stamina_tonic", () -> new ResourcePotionItem(new Item.Properties().stacksTo(16), false, 80));
    public static final RegistryObject<Item> REVIVAL_CHARM = ITEMS.register("revival_charm", () -> new RevivalCharmItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> SKILL_RESET_SCROLL = ITEMS.register("skill_reset_scroll", () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    /** Needed to raise a character's stage (level cap 20 -> 40 -> 60 -> 80 -> 100). */
    public static final RegistryObject<Item> ASCENSION_STONE = ITEMS.register("ascension_stone", () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> ASTRAL_ALTAR = ITEMS.register("astral_altar", () -> new BlockItem(ModBlocks.ASTRAL_ALTAR.get(), new Item.Properties().rarity(Rarity.RARE)));

    private ModItems() {}
}
