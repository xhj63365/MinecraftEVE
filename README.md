# MinecraftEVE（mcrts）

一个用 Fabric 实现的 Minecraft 26.3 模组，把怪物变成你可以用金币购买的"兵种"，和守方基地核心进行攻防对战。

## 玩法简介

- 进攻方/守方各获得 100 币作为启动资金。
- 随时间获得稳定收入（默认每秒 +10）。
- 进攻方：用金币购买怪物，摧毁守方"基地核心"（200 血的 ArmorStand）。
- 守方：守住基地，撑满指定时长（默认 10 分钟）或全歼进攻方。
- 所有兵种自动攻击敌方单位，进攻方在没有敌人时会自动朝守方基地行军。
- 爆炸对 rts 单位无伤（防止苦力怕误伤友军）。
- 同阵营的 rts 单位之间伤害无效（铁傀儡不会打死自家僵尸）。
- 苦力怕爆炸只破坏羊毛方块，其余方块保留。

## 兵种价格表

| 单位        | id          | 价格 | 性价比说明              |
|-------------|-------------|------|-------------------------|
| 僵尸        | zombie      | 2    | 近战填线，便宜量大      |
| 蜘蛛        | spider      | 3    | 16 血，靠速度与爬墙     |
| 小白        | skeleton    | 4    | 远程无伤输出            |
| 卫道士      | vindicator  | 10   | 24 血 + 13 伤害，近战王 |
| 苦力怕      | creeper     | 12   | 43 爆炸伤害，只炸羊毛   |
| 烈焰人      | blaze       | 14   | 飞行 + 远程火球         |
| 女巫        | witch       | 16   | 药水持续输出            |
| 铁傀儡      | golem       | 30   | 100 血肉盾，仅守方可买  |
| 末影人      | enderman    | 22   | 40 血瞬移，仅攻方可买   |

## 安装

1. 安装 Minecraft 26.3 的 Fabric Loader（推荐 0.20.1）和 [Fabric API 0.169.4+26.3](https://modrinth.com/mod/fabric-api)。
2. 把 `build/libs/minecrafteve-0.1.4.jar` 放入 `.minecraft/mods/`。
3. 启动游戏，进入单人世界（需要开作弊）。

## 命令列表（游戏内）

```
/rts help                            查看所有命令
/rts spawn attacker|defender         在自己脚下设置该方出生点
/rts core                            在自己位置生成守方基地核心
/rts start                           开始对战（双方各 100 币）
/rts stop                            立即结束
/rts side attacker|defender          切换你指挥的阵营（默认进攻方）
/rts buy <单位id> [数量]             购买兵种
/rts menu                   — 把购买菜单（兵种蛋）放进物品栏，右键召唤
/rts status                          查看金币/收入/剩余时间
/rts income <n>                      设置每秒收入（默认 10）
/rts duration <seconds>              设置对战时长（默认 600 秒 = 10 分钟）
/rts gold <attacker|defender> <n>    调试改钱
/rts clear                           清除所有 RTS 单位并结束对战
```

## 本地构建

需要 JDK 25 和 Gradle 9.9+（已附 Wrapper）。

```sh
./gradlew build
```

产物在 `build/libs/minecrafteve-0.1.4.jar`。

## 测试建议（单机沙盒）

1. `/rts spawn attacker` —— 走到一块空地设置进攻方出生点。
2. 走到另一侧（建议隔 50~100 格）`/rts spawn defender`。
3. `/rts core` 在自己脚下生成守方核心。
4. `/rts start` 开始对战。
5. `/rts side attacker`（或 defender）切换指挥方，然后用 `/rts menu` 拿取兵种蛋；选中蛋右键即可在己方出生点召唤并扣币。
6. 切旁观模式（`/gamemode spectator`）方便观察。

## 设计取舍

- 单位 AI 每 tick 校正一次目标，保证不会乱跑。
- 进攻方在没有敌人时会朝核心行军。
- 守方在没有敌人时会原地待命（便于防守）。
- 苦力怕贴到目标 3 格内就强制点燃引线，避免被原版目标选择反复打断。
- 爆炸伤害会扣核心血量，但对所有 RTS 单位（包括友军）无效，防止苦力怕误伤。
- 基地核心是 200 血的铁傀儡（关掉 AI），可被普通近战和爆炸扣血。
- 右键兵种蛋会在己方出生点召唤对应的兵，并自动扣金币。
- 核心是 200 血的 ArmorStand，被摧毁即进攻方获胜。
- 爆炸伤害对带有 `rts_unit` 标签的非玩家实体无效（防止友军误伤）。
