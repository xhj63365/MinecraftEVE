package com.mcrts;

import com.mcrts.game.RtsGame;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;

public final class RtsCommands {
    private RtsCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rts")
                .then(Commands.literal("start").executes(ctx -> doStart(ctx.getSource())))
                .then(Commands.literal("stop").executes(ctx -> doStop(ctx.getSource())))
                .then(Commands.literal("spawn")
                        .then(Commands.literal("attacker").executes(ctx -> doSetSpawn(ctx.getSource(), Team.ATTACKER)))
                        .then(Commands.literal("defender").executes(ctx -> doSetSpawn(ctx.getSource(), Team.DEFENDER))))
                .then(Commands.literal("core").executes(ctx -> doSetCore(ctx.getSource())))
                .then(Commands.literal("side")
                        .then(Commands.literal("attacker").executes(ctx -> doSide(ctx.getSource(), Team.ATTACKER)))
                        .then(Commands.literal("defender").executes(ctx -> doSide(ctx.getSource(), Team.DEFENDER))))
                .then(Commands.literal("buy")
                        .then(Commands.argument("unit", StringArgumentType.word())
                                .executes(ctx -> doBuy(ctx.getSource(), StringArgumentType.getString(ctx, "unit"), 1))
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 200))
                                        .executes(ctx -> doBuy(ctx.getSource(), StringArgumentType.getString(ctx, "unit"),
                                                IntegerArgumentType.getInteger(ctx, "count"))))))
                .then(Commands.literal("menu").executes(ctx -> doMenu(ctx.getSource())))
                .then(Commands.literal("status").executes(ctx -> doStatus(ctx.getSource())))
                .then(Commands.literal("income")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(0, 1000))
                                .executes(ctx -> doIncome(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "amount")))))
                .then(Commands.literal("duration")
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(30, 7200))
                                .executes(ctx -> doDuration(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds")))))
                .then(Commands.literal("gold")
                        .then(Commands.literal("attacker")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0, 1_000_000))
                                        .executes(ctx -> doGold(ctx.getSource(), Team.ATTACKER,
                                                IntegerArgumentType.getInteger(ctx, "amount")))))
                        .then(Commands.literal("defender")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0, 1_000_000))
                                        .executes(ctx -> doGold(ctx.getSource(), Team.DEFENDER,
                                                IntegerArgumentType.getInteger(ctx, "amount"))))))
                .then(Commands.literal("clear").executes(ctx -> doClear(ctx.getSource())))
                .then(Commands.literal("help").executes(ctx -> doHelp(ctx.getSource()))));
    }

    private static ServerPlayer requirePlayer(CommandSourceStack src) {
        ServerPlayer p = src.getPlayer();
        if (p == null) {
            src.sendFailure(Component.literal("该命令只能由玩家执行"));
        }
        return p;
    }

    private static int doStart(CommandSourceStack src) {
        String result = RtsGame.start();
        src.sendSuccess(() -> Component.literal(result), false);
        return 1;
    }

    private static int doStop(CommandSourceStack src) {
        RtsGame.stop();
        src.sendSuccess(() -> Component.literal("对战已停止"), false);
        return 1;
    }

    private static int doSetSpawn(CommandSourceStack src, Team team) {
        ServerPlayer p = requirePlayer(src);
        if (p == null) return 0;
        ServerLevel level = p.level();
        BlockPos pos = p.blockPosition();
        RtsGame.setSpawn(team, level, pos);
        src.sendSuccess(() -> Component.literal("已设置 " + team.zh + " 出生点：" + pos.toShortString()).withStyle(team.color), false);
        return 1;
    }

    private static int doSetCore(CommandSourceStack src) {
        ServerPlayer p = requirePlayer(src);
        if (p == null) return 0;
        ServerLevel level = p.level();
        BlockPos pos = p.blockPosition();
        String result = RtsGame.spawnCore(level, pos);
        src.sendSuccess(() -> Component.literal(result).withStyle(ChatFormatting.GOLD), false);
        return 1;
    }

    private static int doSide(CommandSourceStack src, Team team) {
        ServerPlayer p = requirePlayer(src);
        if (p == null) return 0;
        RtsGame.setSide(p.getUUID(), team);
        src.sendSuccess(() -> Component.literal("当前指挥方：" + team.zh).withStyle(team.color), false);
        return 1;
    }

    private static int doBuy(CommandSourceStack src, String unitId, int count) {
        ServerPlayer p = requirePlayer(src);
        if (p == null) return 0;
        UnitType type = UnitType.byId(unitId);
        if (type == null) {
            src.sendFailure(Component.literal("未知单位：" + unitId + "。可选："
                    + "zombie skeleton spider vindicator creeper blaze witch golem enderman"));
            return 0;
        }
        Team team = RtsGame.sideOf(p.getUUID());
        String result = RtsGame.buy(src.getServer(), team, type, count, p.level());
        if (result.startsWith("余额不足") || result.startsWith("对战尚未")
                || result.startsWith("单次购买") || result.equals(type.zh + " " + type.side.label)) {
            src.sendFailure(Component.literal(result));
        } else {
            src.sendSuccess(() -> Component.literal(result), false);
        }
        return 1;
    }

    private static int doMenu(CommandSourceStack src) {
        ServerPlayer p = requirePlayer(src);
        if (p == null) return 0;
        src.sendSystemMessage(Component.literal("=== MinecraftEVE 购买菜单 ===").withStyle(ChatFormatting.GOLD));
        for (UnitType type : UnitType.all()) {
            MutableComponent line = Component.literal("[").withStyle(ChatFormatting.WHITE)
                    .append(Component.literal(type.zh + " " + type.price + "币").withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal("]").withStyle(ChatFormatting.WHITE));
            Style style = Style.EMPTY.withClickEvent(new ClickEvent.RunCommand("/rts buy " + type.id));
            src.sendSystemMessage(line.withStyle(style));
        }
        src.sendSystemMessage(Component.literal("提示：先 /rts side attacker|defender 切换指挥方").withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static int doStatus(CommandSourceStack src) {
        ServerPlayer p = src.getPlayer();
        Team side = p == null ? Team.ATTACKER : RtsGame.sideOf(p.getUUID());
        Component msg = Component.literal("=== MinecraftEVE 状态 ===\n").withStyle(ChatFormatting.GOLD)
                .append(Component.literal("状态：" + (RtsGame.isRunning() ? "对战中" : "未开始") + "\n").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("进攻方金币：" + RtsGame.goldOf(Team.ATTACKER) + "\n").withStyle(Team.ATTACKER.color))
                .append(Component.literal("守方金币：" + RtsGame.goldOf(Team.DEFENDER) + "\n").withStyle(Team.DEFENDER.color))
                .append(Component.literal("每秒收入：" + RtsGame.getIncome() + "\n").withStyle(ChatFormatting.WHITE))
                .append(Component.literal("时长：" + RtsGame.getDuration() + " 秒\n").withStyle(ChatFormatting.WHITE))
                .append(Component.literal("当前指挥方：" + side.zh + "\n").withStyle(side.color));
        src.sendSystemMessage(msg);
        return 1;
    }

    private static int doIncome(CommandSourceStack src, int n) {
        RtsGame.setIncome(n);
        src.sendSuccess(() -> Component.literal("每秒收入已设为 " + n), false);
        return 1;
    }

    private static int doDuration(CommandSourceStack src, int s) {
        RtsGame.setDuration(s);
        src.sendSuccess(() -> Component.literal("对战时长已设为 " + s + " 秒"), false);
        return 1;
    }

    private static int doGold(CommandSourceStack src, Team team, int amount) {
        RtsGame.setGold(team, amount);
        src.sendSuccess(() -> Component.literal(team.zh + " 金币设为 " + amount).withStyle(team.color), false);
        return 1;
    }

    private static int doClear(CommandSourceStack src) {
        int removed = RtsGame.clear(src.getServer());
        src.sendSuccess(() -> Component.literal("已清除 " + removed + " 个 RTS 单位并结束对战").withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int doHelp(CommandSourceStack src) {
        src.sendSystemMessage(Component.literal("=== MinecraftEVE 命令 ===").withStyle(ChatFormatting.GOLD));
        for (String line : new String[]{
                "/rts spawn attacker|defender  — 在自己脚下设置该方出生点",
                "/rts core                   — 在自己位置生成守方基地核心",
                "/rts start                  — 开始对战（每方 1000 币）",
                "/rts stop                   — 立即结束",
                "/rts side attacker|defender — 切换你指挥的阵营",
                "/rts buy <unit> [count]     — 购买兵种并消耗当前阵营金币",
                "/rts menu                   — 打开可点击的购买菜单",
                "/rts status                 — 查看当前金币/收入/时间",
                "/rts income <n>             — 设置每秒收入（默认 10）",
                "/rts duration <seconds>     — 设置对战时长（默认 600）",
                "/rts gold <team> <n>        — 调试改钱",
                "/rts clear                  — 清除所有 RTS 单位并结束对战"
        }) {
            src.sendSystemMessage(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
        return 1;
    }
}
