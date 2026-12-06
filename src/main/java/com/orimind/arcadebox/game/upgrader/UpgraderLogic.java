package com.orimind.arcadebox.game.upgrader;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Серверная часть апгрейдера: меняет уровень предмета или сжигает его при провале. */
public final class UpgraderLogic {

    private UpgraderLogic() {
    }

    public static int level(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return 0;
        }
        return UpgraderMath.clampLevel(data.copyTag().getIntOr(UpgraderMath.LEVEL_KEY, 0));
    }

    public static void apply(ServerPlayer player, boolean success, int newLevel) {
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (stack.isEmpty()) {
            return;
        }

        if (success) {
            int level = UpgraderMath.clampLevel(newLevel);
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(UpgraderMath.LEVEL_KEY, level));
            stack.set(DataComponents.CUSTOM_NAME,
                    Component.literal(UpgraderMath.stars(level) + " +" + level + " " + stack.getItemName().getString()));
            player.displayClientMessage(Component.translatable("arcadebox.upgrader.success", level), true);
        } else {
            stack.shrink(1);
            player.displayClientMessage(Component.translatable("arcadebox.upgrader.fail"), true);
        }
    }
}
