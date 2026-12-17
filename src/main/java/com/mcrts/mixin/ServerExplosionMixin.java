package com.mcrts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.ArrayList;
import java.util.List;

/**
 * 苦力怕的爆炸只允许破坏羊毛方块，其他方块一律保留。
 * 入口是 ServerExplosion.interactWithBlocks(List<BlockPos>)，在方法头把待破坏列表过滤一遍。
 */
@Mixin(ServerExplosion.class)
public class ServerExplosionMixin {

    @ModifyVariable(method = "interactWithBlocks", at = @At("HEAD"), argsOnly = true)
    private List<BlockPos> mcrts$onlyWool(List<BlockPos> positions) {
        ServerExplosion self = (ServerExplosion) (Object) this;
        Entity source = self.getDirectSourceEntity();
        if (!(source instanceof Creeper)) {
            return positions;
        }
        ServerLevel level = self.level();
        List<BlockPos> filtered = new ArrayList<>();
        for (BlockPos pos : positions) {
            if (level.getBlockState(pos).is(BlockTags.WOOL)) {
                filtered.add(pos);
            }
        }
        return filtered;
    }
}
