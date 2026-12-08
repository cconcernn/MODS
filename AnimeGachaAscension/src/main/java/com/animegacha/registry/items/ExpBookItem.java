package com.animegacha.registry.items;

import com.animegacha.character.progression.CharacterLeveling;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.util.Lang;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** Gives character experience, split between currently summoned companions. */
public class ExpBookItem extends Item {
    public final int amount;

    public ExpBookItem(Properties p, int amount) {
        super(p);
        this.amount = amount;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            PlayerData d = AGCapabilities.get(sp);
            List<ResourceLocation> targets = new ArrayList<>(d.active.keySet());
            if (targets.isEmpty()) {
                sp.displayClientMessage(Lang.tr("msg.no_active_companion"), true);
                return InteractionResultHolder.fail(stack);
            }
            int each = Math.max(1, amount / targets.size());
            for (ResourceLocation id : targets) CharacterLeveling.addExp(sp, id, each);
            if (!sp.getAbilities().instabuild) stack.shrink(1);
            sp.displayClientMessage(Lang.tr("msg.exp_book_used", each), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Lang.tr("tooltip.exp_book", amount).withStyle(ChatFormatting.GRAY));
    }
}
