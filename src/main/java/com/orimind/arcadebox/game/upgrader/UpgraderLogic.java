package com.orimind.arcadebox.game.upgrader;

import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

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

        return UpgraderMath.clampLevel(
                data.copyTag().getIntOr(
                        UpgraderMath.LEVEL_KEY,
                        0));
    }

    public static void apply(ServerPlayer player) {
        ItemStack stack = player.getItemInHand(
                InteractionHand.MAIN_HAND);

        if (stack.isEmpty()) {
            return;
        }

        int currentLevel = level(stack);

        if (!UpgraderMath.canUpgrade(currentLevel)) {
            player.sendSystemMessage(
                    Component.translatable(
                            "arcadebox.upgrader.max"));

            return;
        }

        float chance = UpgraderMath.successChance(currentLevel);
        boolean success = ThreadLocalRandom.current()
                .nextFloat() < chance;

        if (success) {
            int newLevel = UpgraderMath.clampLevel(
                    currentLevel + 1);

            CustomData.update(
                    DataComponents.CUSTOM_DATA,
                    stack,
                    tag -> tag.putInt(
                            UpgraderMath.LEVEL_KEY,
                            newLevel));

            stack.set(
                    DataComponents.CUSTOM_NAME,
                    Component.literal(
                            UpgraderMath.stars(newLevel)
                                    + " +"
                                    + newLevel
                                    + " "
                                    + stack.getItemName().getString()));

            player.sendSystemMessage(
                    Component.translatable(
                            "arcadebox.upgrader.success",
                            newLevel));
        } else {
            stack.shrink(1);

            player.sendSystemMessage(
                    Component.translatable(
                            "arcadebox.upgrader.fail"));
        }
    }
}
