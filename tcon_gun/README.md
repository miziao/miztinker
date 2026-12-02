# 匠魂枪架

匠魂枪架 `Tinker Gun Mount` 的首版外观为双脚支架，上方带 U 形托枪座。左右支脚使用不同的材料槽，顶端连接座和托枪座合为第三个部件。模型共 9 个方块，支脚向外倾斜 22.5 度。

## 目录与注册

相关 Java 实现放在 `src/main/java/com/mizi/miztinker/tcon_gun/`：

- `tool/TinkerGunMountItem.java`：三部件匠魂工具，右键地面转为实体。
- `entity/TinkerGunMountEntity.java`：装卸、回收、耐久生命值、占用状态和保存同步。
- `client/TinkerGunMountRenderer.java`：分部件读取匠魂 MaterialVariant，保留材料颜色、变体和发光信息。
- `client/GunMountClientEvents.java`：趴卧状态和移动输入；`mixin/` 接入持枪视图、枪口方向和子弹快照。
- `GunMountStats.java`：射击状态的临时数值、特性和数据还原。
- `GunMountHands.java`：显示持枪及命中回调期间的手持上下文，枪械仍由实体保存。
- `client/effect/`：预留客户端效果目录。
- `modifier/`：预留联动特性目录。
- `TconGunCompat.java`：`isLoaded` 与最低版本 `0.1.0` 检测，不引用匠魂枪的类。

工具仍在 `MiztinkerTools` 和 `ToolDefinitions` 注册，实体仍在 `MiztinkerEntityRegister` 注册，模型和渲染器仍在 `ClientModEvents` 接入。未安装 `tconguns` 或版本低于 `0.1.0` 时，不注册枪架工具、实体及其渲染器；配方通过结果物品的 `forge:item_exists` 条件保持一致。

本目录保存 Blockbench 源模型、预览和可重复生成资源的脚本。运行时模型与贴图分别位于 `assets/miztinker/models/tcon_gun/` 和 `assets/miztinker/textures/tcon_gun/`。

## 三个部件

| 材料数组下标 | 部件 | 灰度贴图 | 实体 NBT 字段 |
| --- | --- | --- | --- |
| 0 | 左枪柄，左支脚及左脚垫 | `left_leg.png` | `Materials.LeftLeg` |
| 1 | 右枪柄，右支脚及右脚垫 | `right_leg.png` | `Materials.RightLeg` |
| 2 | 枪管，顶端连接座及 U 形托座 | `top.png` | `Materials.Top` |

三张贴图均为透明背景的 16×16 RGBA PNG，可按左脚、右脚、顶端的顺序叠在同一画布上，形成完整的工具图标。原图只有灰度，材质颜色由匠魂材料系统提供；左右脚不共享材料值。实体的三维模型也使用这三张图，面 UV 取各自图中不透明的区域。

`models/item/tinker_gun_mount.json` 的三个材料 index 与上表一致。装配顺序为 `tconguns:gun_handle`、`tconguns:gun_handle`、`tconguns:barrel`，每个部件 scale 为 1，工具无额外固定数值和倍率，初始升级、能力、防御和灵魂槽均为 0。材料特性按匠魂原有规则提供；枪管是修复和材料命名的主部件。

工匠砧装配槽位的左上角坐标依次为左枪柄 `(22, 55)`、右枪柄 `(46, 55)`、枪管 `(34, 31)`。按原版背景图的 3.7 倍缩放、绘制偏移和槽位中心的 8 像素偏移计算，使槽位分别覆盖背景图的左支脚、右支脚和顶端。

零初始槽位通过省略整个 `tconstruct:modifier_slots` 模块表示。匠魂要求该模块包含至少一个正整数槽位条目，显式填写 `"upgrades": 0` 或保留空的 `"slots": {}` 都会导致整个工具定义加载失败，连带丢失部件信息。未添加该模块时，初始槽位默认均为 0。

中英文匠魂大百科页面位于小型工具分类，写明组装、放置、装卸、射击和耐久规则。

## 放置与使用

| 操作 | 结果 |
| --- | --- |
| 持枪架右键地面上表面 | 消耗这件工具，生成保留三份材料及工具 NBT 的实体 |
| 持匠魂枪右键空枪架 | 将枪转移到枪架，保留枪械、弹仓和耐久数据 |
| 双手空手右键已装枪的枪架 | 在后侧地面趴卧，进入架上瞄准视角；锁住行走和跳跃，可转动视角瞄准 |
| 射击状态按潜行 | 退出并优先回到进入前的位置，恢复原视角；枪仍留在枪架上 |
| 潜行空手右键已装枪架 | 枪械掉落到地上，枪架保留 |
| 潜行空手右键空枪架 | 枪架以工具物品掉落，保留当前耐久 |

开火和换弹沿用匠魂枪原有按键及弹药系统。先给枪放入弹药，再装上枪架，之后仍可按换弹键装填。切换快捷栏、交换副手或操作物品栏也会先退出持枪状态。枪架同一时间只供一名玩家使用。

人物趴卧位置在枪架后侧 0.9 格，脚底与枪架支撑面齐平。射击视点固定在枪架中心、枪轴上方 1.5 像素处，不随身体位置绕架晃动。相机、准星射线和服务端子弹发射共用这个瞄准点；第三人称仍保留原版相机距离与碰撞检查。第三人称躯干保持水平，头部和双臂采用持枪姿势，第一人称手臂交给枪械自身渲染。

右键开镜期间保持匠魂枪的使用状态，沿用瞄具标记与开镜过渡，并切换到第一人称；松开右键恢复开镜前的视角模式。枪架使用期间移除乘坐视角插值、手持延迟、行走晃动和受伤歪头造成的视觉偏移，并使后坐力直接归零，原有散布仍保留。客户端会在枪械输入处理前先同步当前朝向，准星与子弹发射读取相同起点和朝向。

退出时同时停止开镜、清除瞄具过渡和后坐力回正，恢复进入枪架前的视角模式、普通眼高与 FOV。位置优先恢复到进入前的坐标；原位置被挡住时选择枪架后侧或附近的安全落点。服务端在完整下坐骑流程结束后同步退出位置，避免客户端再次被乘坐更新拉回架子；低矮空间无法站立时保留可容纳的姿势，离开障碍后由原版恢复。

趴卧及手臂处理参考 [TaCZ 的趴卧状态实现](https://github.com/MCModderAnchor/TACZ/blob/1.20.1/src/main/java/com/tacz/guns/client/gameplay/LocalPlayerCrawl.java)和[第一人称手臂处理](https://github.com/MCModderAnchor/TACZ/blob/1.20.1/src/main/java/com/tacz/guns/mixin/client/PlayerModelMixin.java)。枪架的固定瞄准点与服务端射击同步由本联动实现，不需要安装 TaCZ。

## 耐久生命值与射击加成

枪架生命值等于工具剩余耐久，最大生命值等于工具最大耐久。每次正伤害向上取整扣耐久；回收不修复。生命归零时掉落可修复的损坏枪架，已装枪单独掉落。枪架和枪械的工具数据都参与实体保存。

进入射击状态后，枪械临时叠加枪架的数字属性，同名特性等级相加，同时构建特性的 volatile 数据和原始数据效果。材料特性保留各自的钩子及触发条件。两个枪柄的负数后坐力、回正等相对修正也按实际值保留；此处理只作用于枪架和临时加成，不修改其他枪械的基础材料计算。

架设射击额外提供零后坐力：临时枪械的 `tconguns:gun_recoil` 修正覆盖为 `-1`，使原模组 `子弹后坐力 × (1 + 枪械修正)` 的最终倍率为 0。客户端同时阻止开火抬枪和后坐力回正，避免残留状态推动瞄准方向。退出或卸枪后还原原枪数值；该效果不消除枪械散布。

实体保存一件真实枪械，玩家物品栏不另放枪械副本。手持显示和原有射击输入读取这件枪；退出后还原原生数值、特性和临时原始数据，保留实际消耗的耐久、弹药与持久特性数据。已经发射的子弹保存发射时快照，因此退出或卸枪不撤销在途子弹的加成。

## 查看模型

打开 `tinker_gun_mount.bbmodel` 可在 Blockbench 中编辑，三组名称分别为 `left_leg`、`right_leg` 和 `top`，三张 16×16 贴图已嵌入。`preview/tinker_gun_mount.png` 给出灰度三维图、独立着色示例、正面和三张分层图；着色示例用于区分三个材料槽。

满足模组加载条件后，游戏内可以查看实体：

```mcfunction
/summon miztinker:tinker_gun_mount ~ ~ ~
/summon miztinker:tinker_gun_mount ~ ~ ~ {Materials:{LeftLeg:"tconstruct:iron",RightLeg:"tconstruct:copper",Top:"tconstruct:cobalt"}}
```

上述召唤方式会生成一件默认枪架工具，默认为铁左脚、铜右脚和钴顶端。也支持材料变体 ID，例如 `tconstruct:wood#crimson`。正常游戏通过工具放置，并完整保留原工具的材料、特性和耐久。

## 重新生成

`generate_mount_assets.py` 以明确的像素格和同一套方块坐标生成贴图、Minecraft 模型、Blockbench 文件及预览，依赖 Python 和 Pillow 13。从项目根目录运行：

```text
python tcon_gun/generate_mount_assets.py
```

重新生成会覆盖本工具的上述生成文件；如果在 Blockbench 手动修改，先保留修改后的版本，再调整脚本中的 `MODELS`，避免覆盖。

`GunMountMaterialAssets.java` 使用匠魂原生调色器生成实体与工具共用的材料贴图；当前覆盖匠魂和 Miztinker 的 173 种色卡，共 519 张 16×16 图片。修改灰度原图后运行：

```text
.\gradlew.bat gunMountMaterialAssets --init-script tcon_gun/assets.init.gradle
```

## 开发依赖与构建

`build.gradle` 已使用以下 CurseForge 文件坐标，修改后可在 IDE 中重新配置依赖：

- [Mantle 1.11.104](https://www.curseforge.com/minecraft/mc-mods/mantle/files/7563777)：`curse.maven:mantle-74924:7563777`，满足现有匠魂 `3.11.2.166` 要求的 Mantle 至少 `1.11.97`。
- [TooManyTinkers 1.1.2](https://www.curseforge.com/minecraft/mc-mods/too-many-tinkers/files/8300555)：`curse.maven:too-many-tinkers-1437457:8300555`，作为匠魂枪必需的开发运行依赖。
- 匠魂枪继续使用用户提供的 `lib/TconGun-0.1.0.jar`，经本地 flatDir 坐标和 ForgeGradle 重映射接入，避免直接运行未重映射的模组。

编译打包：

```text
.\gradlew.bat build -x test
```

客户端画面、多人联机和实际射击需要游戏内验证。
