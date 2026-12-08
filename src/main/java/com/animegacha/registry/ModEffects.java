package com.animegacha.registry;

import com.animegacha.AnimeGacha;
import com.animegacha.ability.effects.AmaterasuEffect;
import com.animegacha.ability.effects.GenjutsuEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, AnimeGacha.MODID);

    public static final RegistryObject<MobEffect> AMATERASU = EFFECTS.register("amaterasu", AmaterasuEffect::new);
    public static final RegistryObject<MobEffect> GENJUTSU = EFFECTS.register("genjutsu", GenjutsuEffect::new);

    private ModEffects() {}
}
