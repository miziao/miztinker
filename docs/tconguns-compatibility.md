# 匠魂枪内容与联动开发参考

匠魂枪 `Tinkers Guns` 在匠魂工具体系上增加可组装的枪械和弹药。后续 Miztinker 联动以 **已加载 `tconguns` 且版本至少为 `0.1.0`** 为统一启用条件，覆盖特性、材料、工具及其获取和展示入口。

下文整理模组内容与接口，联动结构部分作为开发约定。匠魂枪架现已接入三部件工具、实体放置、装卸回收和射击状态，外观、交互与目录约定见 [匠魂枪架](../tcon_gun/README.md)。

## 模组身份与依赖

| 项目 | 本地包中的值 |
| --- | --- |
| 文件 | `lib/TconGun-0.1.0.jar` |
| 实际 Mod ID | `tconguns`，注意末尾有 `s` |
| 版本 | `0.1.0` |
| 主类 | `com.kirisamey.tconguns.TconGuns` |
| 作者 | `KirisameY(Web__13234)` |
| 声明许可证 | `GPL 3.0` |
| Minecraft | `[1.20.1,1.21)` |
| Forge | `[47,)`，JavaFML 加载器 `[47,)` |
| Mantle | 必需，`[0,)`，双端 |
| 匠魂 | 必需，声明范围原文为 `[1.20.1-3.11.2.166,)`，双端 |
| TooManyTinkers | `toomanytinkers`，必需，`[1.1.2,2.0.0)`，元数据标记为客户端依赖 |

以上依赖范围来自包内 `META-INF/mods.toml`。`TicgModuleBase` 的通用静态注册项也直接引用 TooManyTinkers 注册表，因此不能仅凭依赖的 `CLIENT` 标记推断专用服务端可以省略它；服务端部署需要单独验证。

## 工具与使用方式

| 工具 ID | 中文名 | 按材料数组顺序排列的部件 | 初始槽位 |
| --- | --- | --- | --- |
| `tconguns:gun_small` | 工匠手枪 | 小型枪体、枪管、枪机、弹匣、枪柄 | 1 能力、3 升级 |
| `tconguns:base_bullet` | 基础工匠子弹 | 基础弹头、基础弹壳、火药 | 1 能力、3 升级 |

两者都是不可堆叠的 `ModifiableItem`，通过匠魂 `tconstruct:tool_building` 配方组装。手枪默认支持双持，工具定义另乘 `0.91` 精准度系数；两个工具的主部件均为第 0 项。当前只有这一种枪械和这一种成品弹药；说明中的“特种弹药”没有对应更多独立成品注册项。

枪械使用流程：潜行时单击右键打开弹仓，放入一件工匠子弹，按默认 `R` 键装填，然后通过射击输入开火。默认枪机为半自动，安装全自动特性后允许持续射击。右键使用枪械时，发射方向的散布角减半。

弹仓内存放的是一件有耐久的弹药工具。每次开火消耗枪械和弹药各 1 点耐久，同时已装填数量减 1；换弹完成时，装填量取弹匣容量与弹药剩余耐久的较小值。它不是每发删除一件普通子弹的模式。换弹时移开对应手中的枪械会中断装填。

## 部件与材料属性类型

以下 ID 均属于 `tconguns` 命名空间。部件制作同时提供部件制造、金质铸模、沙子铸模、红沙铸模及材料浇铸配方。铸模物品名为部件物品名加 `_cast`、`_sand_cast` 或 `_red_sand_cast`。

| 部件物品 ID | 名称 | 材料属性类型 ID | JSON 字段 | 材料单位成本 |
| --- | --- | --- | --- | --- |
| `gunbody_small` | 小型枪体 | `gunbody` | `durability` | 5 |
| `barrel` | 枪管 | `barrel` | `durability`, `velocity`, `accuracy` | 2 |
| `bolt` | 枪机 | `bolt` | `shot_speed` | 1 |
| `magazine` | 弹匣 | `magazine` | `capacity`, `reloadSpeed` | 2 |
| `gun_handle` | 枪柄 | `gun_handle` | `durability`, `recoil`, `recoil_return` | 2 |
| `base_bullet_head` | 基础弹头 | `bullet_head` | `durability`, `attack`, `velocity_attenuation` | 1 |
| `base_bullet_shell` | 基础弹壳 | `bullet_shell` | `durability`, `velocity`, `recoil` | 1 |
| `gunpowder` | 火药部件 | `gunpowder` | `velocity`, `recoil` | 2 |

尤其注意：弹头和弹壳的**物品名**包含 `base_`，对应的**材料属性类型名**没有；弹匣字段确实是驼峰 `reloadSpeed`，其他属性不能据此改为驼峰。

枪体、枪管、弹头提供基础耐久，枪柄和弹壳的 `durability` 通过 `percent` 参与耐久修正。不能把这些同名字段全部当作直接增加的耐久点数。

## 内置材料

包内新增 3 种材料，均可制作、默认可见，仅手写火药属性，默认特性等级均为 1。

| 材料 ID | 名称 | 阶级 | 火药初速度 | 火药后坐力 | 默认特性 |
| --- | --- | --- | --- | --- | --- |
| `tconguns:gunpowder` | 火药 | 1 | 500 | 1.0 | `tconguns:gunpowder_default` |
| `tconguns:redstone` | 红石 | 1 | 200 | 0.25 | `tconguns:gunpowder_redstone` |
| `tconguns:blaze_powder` | 烈焰粉 | 2 | 800 | 1.5 | `tconguns:gunpowder_blaze` |

原料转换：`forge:gunpowder`、`forge:dusts/redstone`、`minecraft:blaze_powder` 每件各提供 1 材料单位；`forge:storage_blocks/redstone` 每件提供 9 单位。火药部件本身成本为 2 材料单位。

## 现有材料的自动适配

`MaterialStatsManagerMixin` 在匠魂材料属性加载完成时补充枪械属性。它只生成材料尚未提供的属性类型，**手写的同类型属性会保留**。所以 Miztinker 现有材料可能已经能制作部分枪械部件，是否能制作要看它具备哪些匠魂属性。

下表是自动生成的单类部件属性，不代表成品工具的最终数值。`head`、`handle`、`limb`、`grip` 分别指现有匠魂头部、手柄、弓臂、弓把属性。

| 自动生成类型 | 所需现有类型 | 转换公式 |
| --- | --- | --- |
| `gunbody` | `head` | `durability = head.durability` |
| `barrel` | `limb` | 耐久沿用弓臂；`velocity = limb.velocity`；`accuracy = 1 + limb.accuracy` |
| `bolt` | `limb` | `shot_speed = 4 + limb.drawSpeed × 6` |
| `magazine` | `head` 和 `handle` | `capacity = max(((int) head.attack) × 4, 1)`；`reloadSpeed = 1 + handle.meleeSpeed × 2.5` |
| `gun_handle` | `handle` 和 `grip` | `durability = grip.durability`；`recoil = max(-handle.miningSpeed, -0.8)`；`recoil_return = grip.accuracy` |
| `bullet_head` | `head` 和 `handle` | 耐久和攻击沿用头部；`velocity_attenuation = 1 / max(0, handle.meleeSpeed + 1)` |
| `bullet_shell` | `handle` | `durability = handle.durability`；`velocity = recoil = handle.attackDamage` |
| `gunpowder` | 无自动转换 | 需要显式提供火药属性 |

弹匣容量先把攻击力转为整数再乘 4。弹头衰减公式在分母为 0 时没有额外保护，设计极端手柄属性时要处理这一边界。

材料特性另有两类回退分组：枪械五类部件回退到 `tconguns:gun`，弹药三类部件回退到 `tconguns:bullet`。如果具体类型及其分组没有专用特性，则使用材料 `default` 特性。数值自动适配不会将原先只配置在 `tconstruct:head` 等类型下的特性自动复制到枪械类型。

## 成品属性与射击结算

`com.kirisamey.tconguns.tools.TicgToolStats` 提供以下工具属性；完整 ID 均为 `tconguns:` 加下列名称。

| 类别 | 属性 | 用途 |
| --- | --- | --- |
| 弹药 | `bullet_attack` | 弹药基础伤害 |
| 弹药 | `bullet_velocity` | 出膛速度，显示单位为米每秒 |
| 弹药 | `bullet_velocity_attenuation` | 速度衰减，越大衰减越快 |
| 弹药 | `bullet_recoil` | 弹药提供的后坐力 |
| 弹药 | `bullet_volume` | 已注册音量属性，当前播放开火声音仍使用固定音量 1 |
| 枪械 | `gun_attack` | 弹药伤害修正，计算使用 `1 + 属性值` |
| 枪械 | `gun_velocity` | 弹药初速度修正，计算使用 `1 + 属性值` |
| 枪械 | `gun_recoil`, `gun_recoil_return` | 后坐力修正和回正修正 |
| 枪械 | `gun_shot_speed` | 射击频率，属性上限 20 |
| 枪械 | `gun_accuracy` | 精准度，影响发射散布 |
| 枪械 | `gun_magazine_capacity` | 装弹量，实际装填时转换为整数 |
| 枪械 | `gun_reload_speed` | 换弹速度，属性上限 20 |
| 枪械 | `gun_bolt_type` | 枪机类型，默认 `tconguns:semi_auto`，另有 `tconguns:full_auto` |
| 枪械 | `gun_dual_wieldable` | 是否可双持 |

射击和伤害的主要公式：

```text
出膛速度 m/s = bullet_velocity × (1 + gun_velocity)
实体初始速度 格/tick = 出膛速度 / 20
完整一 tick 后的速度 = 上一 tick 速度 × 0.8 ^ bullet_velocity_attenuation
命中前基础伤害 = bullet_attack × (1 + gun_attack) × 命中速度 m/s / 150
换弹时长 tick = ceil(20 / gun_reload_speed)
开火间隔要求 tick >= 20 / gun_shot_speed
客户端后坐力 = bullet_recoil × (1 + gun_recoil) × 5
客户端回正参数 = 1 + gun_recoil_return
```

速度衰减按当 tick 实际移动距离占预期距离的比例调整；表中给出完整移动一 tick 的情况。实体生成时速度上限为 `2048` 格/tick，超出部分另存伤害倍率。子弹使用自己的分段碰撞与速度衰减流程，继承 `Projectile`，不是 `AbstractArrow`；限定箭实体的特性不能直接套用。

## 已注册特性

包内共注册 9 个特性。以下 ID 均属于 `tconguns` 命名空间；“最高等级”指包内强化配方提供的等级。

| ID | 名称 | 适用对象和配方 | 0.1.0 实际实现 |
| --- | --- | --- | --- |
| `full_auto` | 全自动 | 枪械，1 能力槽，1 级 | 将枪机改为全自动 |
| `extended_barrel` | 延长枪管 | 枪械，每级 1 升级槽，最高 4 级 | 每级精准度 `+0.05`、速度修正 `+0.03` |
| `shortened_barrel` | 截短枪管 | 枪械，每级 1 升级槽，最高 4 级 | 每级精准度 `-0.05`、速度修正 `-0.03`，与延长枪管互斥 |
| `extended_magazine` | 扩展弹匣 | 枪械，每级 1 升级槽，最高 4 级 | 调用容量属性的 `add(0.5 × 等级)`；代码是加法，与“百分比增加”的描述不一致 |
| `sight_holo` | 全息瞄具 | 枪械，不占槽，1 级 | `NoLevelsModifier` 占位，未实现瞄具功能 |
| `shaped_charge` | 锥形装药 | 弹药，1 能力槽，1 级 | 特殊碰撞筛选、忽略命中事件的取消结果，并在攻击期间临时调整射手位置 |
| `gunpowder_default` | 火药 | 普通火药材料默认特性 | 无额外效果 |
| `gunpowder_redstone` | 溢能 | 红石材料默认特性 | 命中方块方法为空，临时强充能尚未实现 |
| `gunpowder_blaze` | 余热 | 烈焰粉材料默认特性 | 在投射物命中钩子中设置目标剩余燃烧时间，至少为 `20 × 等级` tick |

主要强化原料：全自动使用红石 3 个、拉杆、比较器；锥形装药使用烟火之星、铁粒标签、下界合金碎片；全息瞄具使用末地烛 13 个。三类分级升级及其回收配方位于 `data/tconguns/recipes/tools/modifiers/`。

“锥形装药”的介绍为无视投射物免疫，但当前代码不能据此视为能穿透所有免疫、护盾或事件保护。其对取消事件的特殊处理还意味着：用 `PROJECTILE_HIT` 返回 `true` 来替换默认伤害时，需要专门处理带锥形装药的弹药，避免追加默认伤害。

## 特性接入入口

它有独立的射击流程，特性接口主要复用匠魂标准 `ModifierHooks`，没有在包内发现独立的枪械特性 Hook 注册体系。

| 时机 | 实际入口 | 特性来源与注意事项 |
| --- | --- | --- |
| 工具属性构建 | `TOOL_STATS` | 可直接修改 `TicgToolStats` 中的属性 |
| 发射子弹 | `PROJECTILE_LAUNCH` | 只遍历枪械特性，传入枪械、弹药、投射物和持久数据；槽位参数为 `null` |
| 投射物特性保存 | `EntityModifierCapability` | 合并枪械和弹药全部特性，同一特性的等级相加 |
| 命中实体或方块 | Forge `ProjectileImpactEvent` → 匠魂 `PROJECTILE_HIT` | 由匠魂 `ToolEvents.projectileHit` 读取合并后的投射物特性；发生在默认命中伤害之前 |
| 命中基础伤害调整 | `MELEE_DAMAGE` | 只遍历弹药特性，工具为弹药；攻击上下文固定副手、满蓄力、`extraAttack` |
| 命中前后与失败 | `MELEE_HIT` | 只遍历弹药特性，调用 `beforeMeleeHit`、`afterMeleeHit` 或 `failedMeleeHit` |

由此，枪械上的近战加伤特性不会自动进入弹药的 `MELEE_DAMAGE` 循环；弹药上的发射特性也不会自动进入枪械的 `PROJECTILE_LAUNCH` 循环。命中特效优先使用合并后的 `PROJECTILE_HIT`，具体伤害计算要结合弹药近战钩子设计。代码检查 `context.isExtraAttack()` 后直接退出的现有特性，也可能跳过子弹伤害流程。

有射手的攻击期间，代码把枪械临时放到射手主手、弹药临时放到副手，结束后恢复。后续联动不能只凭命中时的主手物品推断原始发射槽位。该恢复流程没有 `try/finally`；联动回调抛异常可能影响恢复。

另外，`BulletAttackUtils` 虽然创建 `GunShotDamageSource`，但有射手时实际调用 `MeleeHitToolHook.dealDamage`，由攻击上下文创建伤害源；自定义枪击伤害源只在无射手分支直接使用。后续不能仅靠 `tconguns:gun_shot` 伤害类型识别全部子弹伤害。

现有远程属性还有一次自动转发：`DRAW_SPEED` → `GUN_SHOT_SPEED`，`VELOCITY` → `GUN_VELOCITY`，`PROJECTILE_DAMAGE` → `GUN_ATTACK`，`ACCURACY` → `GUN_ACCURACY`。`add` 的转发系数分别为 `6`、`1`、`0.5`、`1`。`update` 另外采用基础值 `4`、`0`、`0`、`1`。当前适配器对 `percent`、`multiply`、`multiplyAll` 使用基础值代替传入倍率，不能推断所有远程倍率强化都已正确兼容；新特性优先直接操作枪械属性。

## 后续联动结构

### 统一加载与版本判断

沿用现有 `ModList.get().isLoaded("tconguns")` 条件注册方式即可；需要最低版本限制时，在同一检测方法中追加版本比较。本次最低版本为 `0.1.0`，可用一个简单的公共方法复用，不需要单独建立版本范围管理结构。

```java
public static boolean isLoaded(String modId, String minimumVersion) {
    ModList mods = ModList.get();
    return mods.isLoaded(modId) && mods.getModContainerById(modId)
        .map(container -> container.getModInfo().getVersion()
            .compareTo(new DefaultArtifactVersion(minimumVersion)) >= 0)
        .orElse(false);
}

// 注册时沿用现有三元表达式；ExampleModifier 代表后续新增特性。
public static final StaticModifier<ExampleModifier> EXAMPLE =
    isLoaded("tconguns", "0.1.0")
        ? MODIFIERS.register("example", ExampleModifier::new)
        : null;
```

示例依赖 `net.minecraftforge.fml.ModList` 与 `org.apache.maven.artifact.versioning.DefaultArtifactVersion`；使用版本对象比较，避免字符串比较的问题。当前 `tcon_gun/TconGunCompat.java` 已按这一方式提供匠魂枪的公共检测，示例中的特性注册仍为后续用法。

现有 `MiztinkerModifiers.BLOOD_SHIELD_STATIC_MODIFIER` 的条件注册方式可以沿用，但后续匠魂枪特性表统一调用上述条件。该表的每个新增特性都必须受同一检测控制，适用于既有材料获得的枪械专用特性，也适用于新材料特性。

特性可以继续放在现有注册表中，每项使用同一检测条件。涉及 `GunTool`、`BulletTool`、`TicgToolStats` 等外部类型的实现只在启用后加载；采用未启用时返回 `null` 的 `StaticModifier` 字段时，所有 `.get()` 调用、创造栏和数据生成器都需要避免无条件访问。公共特性库主要用于复用射击和命中效果逻辑。

### 材料工具和配方的隐藏

| 内容 | 后续处理要求 |
| --- | --- |
| 新特性 | 条件成立才注册，并限制在约定的工具或弹药范围 |
| 新工具及专用原料 | 条件注册；同步处理创造栏、工具台列表及书页 |
| 材料定义 | 使用同一版本条件；本项目材料定义使用单数 `condition`，`hidden: true` 只是展示隐藏，不能代替联动条件 |
| 制造和强化配方 | 使用同一版本条件；普通 Forge 配方使用复数 `conditions` |
| 材料 stats 与 traits | 核对各加载器对条件的支持；不得让未加载模组时的数据解析无条件依赖其属性类型或未注册特性，必要时按条件装载兼容资源 |
| 标签 | 外部物品使用可选引用，或按兼容资源条件提供，避免缺少条目时加载报错 |
| JEI、工匠站与书页 | 与内容启用状态一致；不能只隐藏 JEI 配方而保留材料或工具入口 |

`forge:mod_loaded` 只检测安装状态，不能表达 `>= 0.1.0`。如需旧版本也正常进入游戏但关闭 Miztinker 联动，应新增复用相同检测的配方条件，或统一控制兼容资源加载。若在 `mods.toml` 的可选依赖直接写 `[0.1.0,)`，未安装可继续，但安装过低版本会触发 Forge 依赖校验失败；应按最终期望选择这一行为。

### 公共特性库的职责

后续可以在 Miztinker 内建立 `compat/tconguns` 公共层，统一处理：

1. 复用 `isLoaded` 和最低版本检测，以及整张特性表的条件注册。
2. 枪械、弹药、子弹投射物判断，枪械与弹药特性来源区分。
3. `PROJECTILE_LAUNCH` 的投射物持久数据写入，以及 `PROJECTILE_HIT` 的实体和方块命中分发。
4. 枪械属性修改、等级计算和重复伤害保护，兼顾锥形装药的特殊行为。
5. 与同一启用条件一致的数据条件和展示入口。

弹药通用命中特性可以只使用匠魂 `ProjectileHitModifierHook` 和投射物能力；确实需要外部类型或属性的代码再放入条件加载的实现类。这样后续每个特性只需实现自己的效果，无需重复版本检测与来源处理。

## 标签能力与文件索引

- `#tconguns:gun` 包含 `tconguns:gun_small`，`#tconguns:bullet` 包含 `tconguns:base_bullet`。弹仓界面使用弹药标签筛选，实际开火还要求物品继承 `BulletTool`；只加标签不足以让普通物品成为弹药。
- 两件工具直接加入匠魂 `modifiable/durability`、`modifiable/multipart`、`modifiable/small` 标签；手枪另加入 `modifiable/ranged/launcher`。
- 枪械能力：`TicgGunCapabilities.GUN_AMMO`、`GUN_STATS`、`GUN_TMP_STATS`。弹仓只有 1 个物品槽，另外暴露 `ForgeCapabilities.ITEM_HANDLER`；已装填数量保存在 `GunStats`，临时射击和换弹状态另存。
- 枪械基类：`com.kirisamey.tconguns.tools.tools.guns.GunTool`；弹药基类：`com.kirisamey.tconguns.tools.tools.bullets.BulletTool`。
- 子弹实体：`com.kirisamey.tconguns.entity.projectiles.BulletProjectile`；伤害流程：`com.kirisamey.tconguns.attacking.BulletAttackUtils`。
- 物品和工具定义注册：`TicgTools`、`TicgToolDefinitions`；部件：`TicgToolParts`；材料属性：`toolparts.materialstats`；内置特性：`TicgModifiers`。
- 数据位置：`data/tconguns/tinkering/materials/{definition,stats,traits}`、`tinkering/tool_definitions`、`tinkering/station_layouts`、`recipes/tools`；中文名和说明位于 `assets/tconguns/lang/zh_cn.json`。
- 本项目特性注册入口：`src/main/java/com/mizi/miztinker/modifier/register/MiztinkerModifiers.java`。`build.gradle` 已将匠魂枪从普通 `fileTree` 排除，通过本地 flatDir 坐标交给 ForgeGradle 重映射，并补充 TooManyTinkers 开发运行依赖；Mantle 开发版本改为满足当前匠魂要求的 `1.11.104`。

## 版本复核依据

本次对应 JAR 的 SHA256：`928f94e185ea5bcec5667b2eab3ce1f377b5010abada346da451c152c8595605`。内容以该 JAR 的注册类、配方、语言文件、材料数据和字节码反编译结果为依据；投射物命中分发与特性回退另核对项目缓存中的匠魂 `3.11.2.166` 实现。

反编译工作文件位于已被 Git 忽略的 `build/inspection/tconguns-0.1.0/`，清理构建目录后可由原 JAR 重新生成。当前未运行游戏验证；首次实现联动后应覆盖未安装、低于最低版本、符合版本三种加载状态，以及客户端、专用服务端、数据重载、双持和锥形装药命中场景。
