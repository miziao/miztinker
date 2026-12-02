# 客户端光束

已接入 BFG-2000 和觉醒奥特曼，替换它们的激光粒子显示。保留原伤害数值、方块破坏、耐久消耗、蓄力和音效，奥特曼射程和粗细按下述设置调整。

- BFG-2000：荧绿 `#38FF0A`、黄绿 `#A5FF48`、浅绿白光芯 `#E9FFD4` 三组实体，共 9 个叠层，参考《毁灭战士永恒》的高亮绿光和能量电弧。射程 90 格，最外层半径仍为 0.2 格；总寿命 20 tick，所有分层在最后 10 tick 一起平滑淡出。
- 觉醒奥特曼：淡蓝紫外缘 `#8D8BFF`、青蓝内层 `#87DDFF`、蓝白光芯 `#F5FDFF`，共 13 个叠层，参考奈克斯特进化光线的明亮白芯及蓝紫光晕。射程 120 格；标准巨大化时最外层直径 3 格，更大体型会继续放大，命中半径同步匹配。每名玩家的每层使用固定 ID，每 2 tick 更新，复用实体；停止释放时主动移除，并以 6 tick 的短寿命兜底回收。

视觉参考：[《毁灭战士永恒》游戏截图](https://www.gry-online.pl/poradniki/doom-eternal/bfg-jak-zdobyc-kiedy-jej-uzywac/zf19bba)、[圆谷提供的《ULTRAMAN: THE NEXT》剧照及资料](https://www.scifijapan.com/ultraman-tsuburaya/ultraman-the-next)。这些参考用于配色、亮芯和外围能量流的设计，不改变射击、伤害及破坏逻辑。

两者统一尊重实体的 `isDeadOrDying()` 状态，不包含假人专用判断、反射或自动回血修复。BFG 沿用普通受伤入口，每次基础伤害为 20；奥特曼沿用原来的 `forceHurt(target, player.damageSources().generic(), 35)`，不使用普通魔法伤害事件。

## 服务端调用

```java
LaserBeamStyle style = new LaserBeamStyle(0x40FF40, 0.35F, 0.25F, 8);
UUID beamId = LaserBeams.show(serverLevel, start, end, style, 10);
// 持续光束：保存 beamId，建议每 2～5 tick 更新一次，刷新位置及剩余寿命。
LaserBeams.update(serverLevel, beamId, newStart, newEnd, style, 10);
// 提前结束。
LaserBeams.remove(serverLevel, beamId);
```

导入 `com.mizi.miztinker.util.LaserBeamStyle` 和 `com.mizi.miztinker.util.LaserBeams`。

`LaserBeamStyle` 依次为 **RGB颜色、单层透明度、半径（格）、叠放实体数**。透明度为 0～1；不会随实体数增加而被平均分配，因此叠放越多越浓。每层沿同一条线排列，略微调整半径和纹理角度。长度由起点和终点决定。可通过 `style.withFadeOut(10)` 设置末尾 10 tick 淡出，或通过第 5 个构造参数指定；默认不淡出。`style.withRadius(radius)` 用于动态缩放，保留颜色和淡出配置。

服务端只向同维度、距光束线段 128 格以内（另加半径）的玩家发送参数，每次更新一条消息；不创建服务端实体，不同步每个叠层。伤害、破坏方块及判定范围仍由调用方在服务端处理。客户端中途进入可见范围时，会在下一次更新收到光束；持续效果应定期刷新同一个 ID。

## 客户端预览

```text
/miztinker_laser_preview
/miztinker_laser_preview 40FF40 0.35 8 0.25
/miztinker_laser_preview clear
```

参数顺序同上，颜色不加 `#`。预览长 32 格、持续 10 秒，留在释放时的位置；移动后可以从侧面观察。重复执行会复用并移动预览光束。`clear` 清理当前客户端全部通用光束。命令只在本地显示，无伤害，不向服务器发送请求。

纯客户端效果也可在客户端主线程调用：

```java
ClientLaserBeams.receive(new LaserBeamPacket(level.dimension().location(), beamId,
        start, end, style, 10));
```

这两个类分别位于 `com.mizi.miztinker.client.laser` 和 `com.mizi.miztinker.network.packets`。公共服务端代码使用 `LaserBeams`，避免直接引用客户端管理器。

## 渲染与清理

每个叠层都是一个 `LaserBeamEntity` 实例，由客户端管理器自行更新和绘制，不加入世界实体列表，不参与碰撞、选中、寻路、区块保存或实体追踪。实体类型的工厂在服务端返回空，并关闭召唤及存档。

使用原版纯白灰度纹理 `minecraft:textures/misc/white.png` 绘制连续光核，守卫者光束灰度纹理 `minecraft:textures/entity/guardian_beam.png` 绘制滚动等离子外层，统一通过顶点 RGB 上色。光核使用自发光半透明渲染，外围光晕和流动能量丝使用 `SRC_ALPHA + ONE` 叠加发光，透明度仍控制亮度及淡出，不会因普通透明混合稀释光芯。所有层保持墙体深度检测，不写入深度。

光束有八边形侧面和实心端盖；每个实体附带一条流动能量带，最多 48 段，叠加多个实体时形成交织纹路。三个渲染通道分别使用固定缓冲区，整批绘制，避免每个实体切换材质时单独提交。没有新增粒子、服务端实体或每种颜色各自的贴图。

同 ID 更新复用现有实体；到期、移除、退出游戏或切换世界时回收。单束最多 32 个实体，客户端合计最多 256 个，超出时移除最久未更新的一组。半径最大 16 格，长度最大 1024 格，寿命最大 1200 tick。正寿命最少 2 tick；0 或负值移除。透明度、半径或数量为 0 同样移除；NaN、无限值、非法坐标不会进入渲染器。
