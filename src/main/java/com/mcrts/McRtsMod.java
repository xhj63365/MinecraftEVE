package com.mcrts;

import com.mcrts.game.RtsGame;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((LivingEntity entity, net.minecraft.world.damagesource.DamageSource source, float amount) -> {
            if (entity instanceof Player) return true;
            if (entity.entityTags().contains(RtsGame.TAG_UNIT) && source.is(DamageTypeTags.IS_EXPLOSION)) {
                return false;
            }
            return true;
        });
        LOGGER.info("MinecraftEVE 加载完成");
    }
}
