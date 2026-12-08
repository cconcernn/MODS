package com.animegacha.registry.items;

import com.animegacha.player.resources.PlayerResources;
import com.animegacha.util.Lang;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import java.util.List;

/** Drinkable mana or stamina restore. */
public class ResourcePotionItem extends Item {
    private final boolean mana;
    private final int amount;

    public ResourcePotionItem(Properties p, boolean mana, int amount) {
        super(p);
        this.mana = mana;
        this.amount = amount;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 24;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer sp) {
            if (mana) PlayerResources.restoreMana(sp, amount);
            else PlayerResources.restoreStamina(sp, amount);
            if (!sp.getAbilities().instabuild) {
                stack.shrink(1);
                ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                if (!sp.getInventory().add(bottle)) sp.drop(bottle, false);
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Lang.tr(mana ? "tooltip.mana_potion" : "tooltip.stamina_tonic", amount).withStyle(ChatFormatting.GRAY));
    }
}
