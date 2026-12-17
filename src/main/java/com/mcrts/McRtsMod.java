package com.mcrts;

import com.mcrts.game.RtsGame;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class McRtsMod implements ModInitializer {
    public static final String MOD_ID = "mcrts";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            RtsCommands.register(dispatcher);
        });
        ServerTickEvents.END_SERVER_TICK.register(RtsGame::onServerTick);

        // 爆炸不伤害 RTS 单位（防止苦力怕误伤友军），但基地核心例外，允许被炸
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((LivingEntity entity, net.minecraft.world.damagesource.DamageSource source, float amount) -> {
            if (entity instanceof Player) return true;
            boolean isRtsUnit = entity.entityTags().contains(RtsGame.TAG_UNIT);
            boolean isCore = entity.entityTags().contains(RtsGame.TAG_CORE);
            if (isRtsUnit && !isCore && source.is(DamageTypeTags.IS_EXPLOSION)) {
                return false;
            }
            // 同阵营友军伤害免疫：RTS 单位打到自己人（含核心）直接判无效
            if (isRtsUnit) {
                Team victimTeam = RtsGame.teamOf(entity);
                Entity attacker = source.getEntity();
                if (attacker == null) attacker = source.getDirectEntity();
                Team attackerTeam = attacker == null ? null : RtsGame.teamOf(attacker);
                if (victimTeam != null && attackerTeam == victimTeam) {
                    return false;
                }
            }
            return true;
        });

        // 物品栏购买菜单：右键地面放置兵种
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            ItemStack stack = player.getItemInHand(hand);
            UnitType type = ShopItems.shopTypeOf(stack);
            if (type == null) return InteractionResult.PASS;
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
            RtsGame.tryPlace(sp, type, sl);
            return InteractionResult.SUCCESS;
        });

        // 对着空气右键也能放（放自己脚下）
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack stack = player.getItemInHand(hand);
            UnitType type = ShopItems.shopTypeOf(stack);
            if (type == null) return InteractionResult.PASS;
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
            RtsGame.tryPlace(sp, type, sl);
            return InteractionResult.SUCCESS;
        });

        LOGGER.info("MinecraftEVE 加载完成");
    }
}
