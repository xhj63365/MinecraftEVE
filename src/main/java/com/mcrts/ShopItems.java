package com.mcrts;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 物品栏购买菜单：每个兵种对应一个带自定义名字的刷怪蛋，
 * 右键地面即可放置兵种并扣除对应金币。
 */
public final class ShopItems {
    private ShopItems() {}

    public static Item eggOf(UnitType type) {
        return switch (type) {
            case ZOMBIE -> Items.ZOMBIE_SPAWN_EGG;
            case SKELETON -> Items.SKELETON_SPAWN_EGG;
            case SPIDER -> Items.SPIDER_SPAWN_EGG;
            case VINDICATOR -> Items.VINDICATOR_SPAWN_EGG;
            case CREEPER -> Items.CREEPER_SPAWN_EGG;
            case BLAZE -> Items.BLAZE_SPAWN_EGG;
            case WITCH -> Items.WITCH_SPAWN_EGG;
            case IRON_GOLEM -> Items.IRON_GOLEM_SPAWN_EGG;
            case ENDERMAN -> Items.ENDERMAN_SPAWN_EGG;
        };
    }

    public static ItemStack create(UnitType type) {
        ItemStack stack = new ItemStack(eggOf(type));
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("购买：" + type.zh + "（" + type.price + "币）").withStyle(ChatFormatting.YELLOW));
        return stack;
    }

    /** 只认带自定义名字的商店蛋，避免误拦玩家自己的普通刷怪蛋 */
    public static UnitType shopTypeOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (stack.get(DataComponents.CUSTOM_NAME) == null) return null;
        Item item = stack.getItem();
        for (UnitType type : UnitType.all()) {
            if (eggOf(type) == item) return type;
        }
        return null;
    }

    public static void give(ServerPlayer player) {
        for (UnitType type : UnitType.all()) {
            boolean has = player.getInventory().contains(stack ->
                    stack.getItem() == eggOf(type) && stack.get(DataComponents.CUSTOM_NAME) != null);
            if (!has) {
                player.getInventory().add(create(type));
            }
        }
    }
}
