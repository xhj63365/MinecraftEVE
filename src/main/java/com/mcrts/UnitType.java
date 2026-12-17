package com.mcrts;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public enum UnitType {
    ZOMBIE("zombie", "僵尸", 2, EntityTypes.ZOMBIE, Side.BOTH),
    SKELETON("skeleton", "小白", 4, EntityTypes.SKELETON, Side.BOTH),
    SPIDER("spider", "蜘蛛", 3, EntityTypes.SPIDER, Side.BOTH),
    VINDICATOR("vindicator", "卫道士", 10, EntityTypes.VINDICATOR, Side.BOTH),
    CREEPER("creeper", "苦力怕", 12, EntityTypes.CREEPER, Side.BOTH),
    BLAZE("blaze", "烈焰人", 14, EntityTypes.BLAZE, Side.BOTH),
    WITCH("witch", "女巫", 16, EntityTypes.WITCH, Side.BOTH),
    IRON_GOLEM("golem", "铁傀儡", 30, EntityTypes.IRON_GOLEM, Side.DEFENDER_ONLY),
    ENDERMAN("enderman", "末影人", 22, EntityTypes.ENDERMAN, Side.ATTACKER_ONLY);

    public final String id;
    public final String zh;
    public final int price;
    public final EntityType<? extends Mob> entityType;
    public final Side side;

    UnitType(String id, String zh, int price, EntityType<? extends Mob> entityType, Side side) {
        this.id = id;
        this.zh = zh;
        this.price = price;
        this.entityType = entityType;
        this.side = side;
    }

    public enum Side {
        BOTH("双方"),
        DEFENDER_ONLY("仅守方"),
        ATTACKER_ONLY("仅进攻方");

        public final String label;
        Side(String label) { this.label = label; }
    }

    public boolean allows(Team team) {
        return side == Side.BOTH
                || (side == Side.ATTACKER_ONLY && team == Team.ATTACKER)
                || (side == Side.DEFENDER_ONLY && team == Team.DEFENDER);
    }

    private static final Map<String, UnitType> BY_ID = new HashMap<>();
    static {
        for (UnitType t : values()) BY_ID.put(t.id, t);
    }

    public static UnitType byId(String id) {
        return BY_ID.get(id);
    }

    public static Iterable<UnitType> all() {
        return Arrays.asList(values());
    }
}
