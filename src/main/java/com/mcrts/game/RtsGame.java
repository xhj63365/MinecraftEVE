package com.mcrts.game;

import com.mcrts.Team;
import com.mcrts.UnitType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RtsGame {
    public static final String TAG_UNIT = "rts_unit";
    public static final String TAG_CORE = "rts_core";

    private static final Object LOCK = new Object();

    private static boolean running = false;
    private static int goldA = 100;
    private static int goldD = 100;
    private static int incomePerSecond = 10;
    private static int durationSeconds = 600;
    private static long elapsedTicks = 0;
    private static BlockPos spawnA;
    private static BlockPos spawnD;
    private static ResourceKey<Level> levelKey;
    private static UUID coreId;
    private static final Map<UUID, Team> commanderSide = new HashMap<>();

    private RtsGame() {}

    public static Team sideOf(UUID playerUuid) {
        return commanderSide.getOrDefault(playerUuid, Team.ATTACKER);
    }

    public static void setSide(UUID playerUuid, Team team) {
        synchronized (LOCK) {
            commanderSide.put(playerUuid, team);
        }
    }

    public static int goldOf(Team team) {
        return team == Team.ATTACKER ? goldA : goldD;
    }

    public static void setGold(Team team, int amount) {
        synchronized (LOCK) {
            if (team == Team.ATTACKER) goldA = amount;
            else goldD = amount;
        }
    }

    public static int getIncome() { return incomePerSecond; }
    public static void setIncome(int n) { synchronized (LOCK) { incomePerSecond = n; } }
    public static int getDuration() { return durationSeconds; }
    public static void setDuration(int n) { synchronized (LOCK) { durationSeconds = n; } }
    public static boolean isRunning() { return running; }

    public static void setSpawn(Team team, ServerLevel level, BlockPos pos) {
        synchronized (LOCK) {
            levelKey = level.dimension();
            if (team == Team.ATTACKER) spawnA = pos.immutable();
            else spawnD = pos.immutable();
        }
    }

    public static String spawnCore(ServerLevel level, BlockPos pos) {
        synchronized (LOCK) {
            levelKey = level.dimension();
            if (coreId != null) {
                Entity old = level.getEntity(coreId);
                if (old != null) old.discard();
                coreId = null;
            }
            // 核心改用铁傀儡（可被爆炸/近战正常扣血），关掉 AI 让它原地当靶子
            Mob core = EntityTypes.IRON_GOLEM.spawn(level, pos, EntitySpawnReason.COMMAND);
            if (core == null) return "生成核心失败";
            core.setCustomName(Component.literal("基地核心").withStyle(ChatFormatting.GOLD));
            core.setCustomNameVisible(true);
            core.setNoAi(true);
            core.setPersistenceRequired();
            core.addTag(TAG_UNIT);
            core.addTag(TAG_CORE);
            core.addTag(Team.DEFENDER.tag);
            AttributeInstance attr = core.getAttribute(Attributes.MAX_HEALTH);
            if (attr != null) attr.setBaseValue(200.0);
            core.setHealth(200f);
            coreId = core.getUUID();
            return "已在 " + pos.toShortString() + " 生成基地核心（200 血）";
        }
    }

    public static String start() {
        synchronized (LOCK) {
            if (spawnA == null) return "请先用 /rts spawn attacker 设置进攻方出生点";
            if (spawnD == null) return "请先用 /rts spawn defender 设置守方出生点";
            goldA = 100;
            goldD = 100;
            elapsedTicks = 0;
            running = true;
            return "对战开始！双方各 100 币，收入 " + incomePerSecond + "/秒，守方需撑过 " + (durationSeconds / 60) + " 分钟";
        }
    }

    public static void stop() {
        synchronized (LOCK) {
            running = false;
        }
    }

    public static String buy(MinecraftServer server, Team team, UnitType type, int count, ServerLevel level) {
        if (!running) return "对战尚未开始，请先 /rts start";
        if (count <= 0 || count > 200) return "单次购买数量需在 1..200 之间";
        if (!type.allows(team)) return type.zh + " " + type.side.label;
        int cost = type.price * count;
        synchronized (LOCK) {
            int gold = team == Team.ATTACKER ? goldA : goldD;
            if (gold < cost) return "余额不足：需要 " + cost + " 币，当前 " + gold + " 币";
            if (team == Team.ATTACKER) goldA -= cost;
            else goldD -= cost;
        }
        int spawned = spawnUnits(team, type, count, level);
        return "花费 " + cost + " 币购买 " + count + " 只 " + type.zh
                + "（实际生成 " + spawned + "），剩余 " + goldOf(team) + " 币";
    }

    /** 物品栏菜单右键放置：检查金币、扣钱、在指定位置生成一只兵 */
    public static boolean tryPlace(ServerPlayer player, UnitType type, ServerLevel level, BlockPos pos) {
        if (!running) {
            player.sendSystemMessage(Component.literal("对战尚未开始，请先 /rts start").withStyle(ChatFormatting.RED));
            return false;
        }
        Team team = sideOf(player.getUUID());
        if (!type.allows(team)) {
            player.sendSystemMessage(Component.literal(type.zh + " " + type.side.label).withStyle(ChatFormatting.RED));
            return false;
        }
        synchronized (LOCK) {
            int gold = team == Team.ATTACKER ? goldA : goldD;
            if (gold < type.price) {
                player.sendSystemMessage(Component.literal("余额不足：需要 " + type.price + " 币，当前 " + gold + " 币").withStyle(ChatFormatting.RED));
                return false;
            }
            if (team == Team.ATTACKER) goldA -= type.price;
            else goldD -= type.price;
        }
        Mob mob = type.entityType.spawn(level, pos, EntitySpawnReason.COMMAND);
        if (mob == null) {
            synchronized (LOCK) {
                if (team == Team.ATTACKER) goldA += type.price;
                else goldD += type.price;
            }
            player.sendSystemMessage(Component.literal("这个位置放不下，已退回金币").withStyle(ChatFormatting.RED));
            return false;
        }
        mob.addTag(TAG_UNIT);
        mob.addTag(team.tag);
        mob.setPersistenceRequired();
        mob.setCustomName(Component.literal(team.zh + "·" + type.zh).withStyle(team.color));
        mob.setCustomNameVisible(true);
        player.sendSystemMessage(Component.literal("已放置 " + type.zh + " -" + type.price + " 币，剩余 " + goldOf(team) + " 币").withStyle(ChatFormatting.GREEN));
        return true;
    }

    private static int spawnUnits(Team team, UnitType type, int count, ServerLevel level) {
        BlockPos base = team == Team.ATTACKER ? spawnA : spawnD;
        if (base == null) return 0;
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            int dx = level.getRandom().nextInt(7) - 3;
            int dz = level.getRandom().nextInt(7) - 3;
            BlockPos pos = base.offset(dx, 0, dz);
            Mob mob = type.entityType.spawn(level, pos, EntitySpawnReason.COMMAND);
            if (mob == null) continue;
            mob.addTag(TAG_UNIT);
            mob.addTag(team.tag);
            mob.setPersistenceRequired();
            mob.setCustomName(Component.literal(team.zh + "·" + type.zh).withStyle(team.color));
            mob.setCustomNameVisible(true);
            spawned++;
        }
        return spawned;
    }

    public static void onServerTick(MinecraftServer server) {
        tickUnits(server);
        if (!running) return;
        long newElapsed;
        int incomeNow = incomePerSecond;
        synchronized (LOCK) {
            elapsedTicks++;
            newElapsed = elapsedTicks;
            if (newElapsed % 20 == 0) {
                goldA += incomeNow;
                goldD += incomeNow;
            }
        }

        Team winner = null;
        String reason = null;
        ServerLevel level = server.getLevel(levelKey);
        if (level != null && coreId != null) {
            Entity core = level.getEntity(coreId);
            if (core == null || !core.isAlive()) {
                winner = Team.ATTACKER;
                reason = "守方基地核心被摧毁";
            }
        }
        if (winner == null && newElapsed >= (long) durationSeconds * 20L) {
            winner = Team.DEFENDER;
            reason = "守方撑满 " + (durationSeconds / 60) + " 分钟";
        }
        if (winner != null) {
            finish(server, winner, reason);
            return;
        }

        if (newElapsed % 20 == 0) {
            int remaining = (int) Math.max(0, durationSeconds - newElapsed / 20);
            Component msg = Component.literal("[MinecraftEVE] ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("进攻方 ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(goldA + "币 ").withStyle(Team.ATTACKER.color))
                    .append(Component.literal("| 守方 ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(goldD + "币 ").withStyle(Team.DEFENDER.color))
                    .append(Component.literal("| 剩余 " + (remaining / 60) + ":" + String.format("%02d", remaining % 60)).withStyle(ChatFormatting.GRAY));
            server.getPlayerList().broadcastSystemMessage(msg, true);
        }
    }

    private static void finish(MinecraftServer server, Team winner, String reason) {
        synchronized (LOCK) {
            running = false;
        }
        Component msg = Component.literal("【MinecraftEVE】").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(" 胜利方：" + winner.zh).withStyle(winner.color))
                .append(Component.literal("  (" + reason + ")").withStyle(ChatFormatting.GRAY));
        server.getPlayerList().broadcastSystemMessage(msg, false);
    }

    private static void tickUnits(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : level.getAllEntities()) {
                if (!(e instanceof Mob mob)) continue;
                if (!e.entityTags().contains(TAG_UNIT)) continue;
                // 基地核心不参与 AI 处理（它自己不会动，也不能被自己的 AI 改目标）
                if (e.entityTags().contains(TAG_CORE)) continue;
                mob.setPersistenceRequired();
                if (mob.getRemainingFireTicks() > 0) mob.setRemainingFireTicks(0);
                Team team = unitTeam(mob);
                if (team == null) continue;
                LivingEntity target = mob.getTarget();
                boolean valid = target != null
                        && target.isAlive()
                        && isEnemy(team, target)
                        && target.level() == mob.level();
                if (!valid) {
                    LivingEntity next = findNearestEnemy(mob, team);
                    mob.setTarget(next);
                    if (next == null && team == Team.ATTACKER) {
                        BlockPos goal = defenderGoal(level);
                        if (goal != null) {
                            mob.getNavigation().moveTo(
                                    goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5, 1.0);
                        }
                    }
                }
                // 苦力怕贴到目标 3 格内就强制点燃引线，避免被原版目标选择反复打断
                if (mob instanceof Creeper creeper) {
                    LivingEntity t = creeper.getTarget();
                    if (t != null && isEnemy(team, t) && creeper.distanceToSqr(t) < 9.0) {
                        creeper.setSwellDir(1);
                    }
                }
            }
        }
    }

    private static BlockPos defenderGoal(ServerLevel level) {
        if (coreId != null) {
            Entity core = level.getEntity(coreId);
            if (core != null && core.isAlive()) return core.blockPosition();
        }
        return spawnD;
    }

    private static Team unitTeam(Mob mob) {
        for (String tag : mob.entityTags()) {
            if (tag.equals(Team.ATTACKER.tag)) return Team.ATTACKER;
            if (tag.equals(Team.DEFENDER.tag)) return Team.DEFENDER;
        }
        return null;
    }

    private static boolean isEnemy(Team myTeam, LivingEntity target) {
        if (target == null) return false;
        // 核心只有进攻方视为敌方目标；守方单位绝不能攻击自家核心
        if (target.entityTags().contains(TAG_CORE)) {
            return myTeam == Team.ATTACKER;
        }
        return target.entityTags().contains(myTeam.opposite().tag);
    }

    private static LivingEntity findNearestEnemy(Mob mob, Team myTeam) {
        AABB box = mob.getBoundingBox().inflate(48);
        List<LivingEntity> candidates = mob.level().getEntitiesOfClass(
                LivingEntity.class, box, e -> isEnemy(myTeam, e));
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : candidates) {
            double d = mob.distanceToSqr(e);
            if (d < bestDist) {
                bestDist = d;
                best = e;
            }
        }
        return best;
    }

    public static int clear(MinecraftServer server) {
        int removed = 0;
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : level.getAllEntities()) {
                if (e.entityTags().contains(TAG_UNIT)) {
                    e.discard();
                    removed++;
                }
            }
        }
        synchronized (LOCK) {
            coreId = null;
            running = false;
        }
        return removed;
    }
}
