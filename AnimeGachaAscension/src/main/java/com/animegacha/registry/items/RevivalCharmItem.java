package com.animegacha.registry.items;

import com.animegacha.party.PartyManager;
import com.animegacha.util.Lang;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Instantly ends the recovery state of all defeated companions. */
public class RevivalCharmItem extends Item {
    public RevivalCharmItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            int n = PartyManager.reviveAll(sp);
            if (n == 0) {
                sp.displayClientMessage(Lang.tr("msg.nobody_recovering"), true);
                return InteractionResultHolder.fail(stack);
            }
            if (!sp.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Lang.tr("tooltip.revival_charm").withStyle(ChatFormatting.GRAY));
    }
}
