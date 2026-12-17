package com.mcrts;

import net.minecraft.ChatFormatting;

public enum Team {
    ATTACKER("attacker", "进攻方", ChatFormatting.RED, "rts_team_attacker"),
    DEFENDER("defender", "守方", ChatFormatting.AQUA, "rts_team_defender");

    public final String id;
    public final String zh;
    public final ChatFormatting color;
    public final String tag;

    Team(String id, String zh, ChatFormatting color, String tag) {
        this.id = id;
        this.zh = zh;
        this.color = color;
        this.tag = tag;
    }

    public Team opposite() {
        return this == ATTACKER ? DEFENDER : ATTACKER;
    }

    public static Team byId(String id) {
        if ("attacker".equals(id)) return ATTACKER;
        if ("defender".equals(id)) return DEFENDER;
        return null;
    }
}
