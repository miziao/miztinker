# 陨石坑

结构注册名为 `miztinker:meteorite_crater`，使用原版 `minecraft:jigsaw`、NBT 模板与原版结构处理器。

- 陨石本体直径 9 格，中心 1 个 `miztinker:meteorite_core`，向外封闭包裹约 4 层黑曜石与哭泣的黑曜石。当前模板外壳包含 275 个黑曜石与 113 个哭泣的黑曜石。
- 坑口直径约 27 格，坑底在原地表下约 10 格。核心位于原地表下约 6 格，陨石顶部仍在原地表之下。
- 四周以沙砾、泥土、砂土、圆石形成不规则隆起和放射状溅射，整体影响范围约 41×41 格。碎屑通过 `gravity` 处理器按每列地形高度放置，底部圆石支撑沙砾。
- 主体保持球形，按 `OCEAN_FLOOR_WG` 定位；海洋和河流也以海床、河床为基准。模板空气不直接覆盖已有水体，挖出的空腔交给原版水流更新填充。
- 主体上方的空气用于清理遮挡。NBT 的 41×48×41 是模板边界，包含留空区域；陨石本身仍为 9 格。
- 与原版村庄采用相同的随机分布参数：`spacing: 34`、`separation: 8`，使用独立盐值，避免与村庄绑定在相同位置。允许的群系范围更广，因此实际数量不等同于村庄数量。
- 群系标签包含 `#minecraft:is_overworld`，覆盖海洋、河流及其他主世界群系；模组群系随该标签扩展。按本次选择只使用数据包群系筛选，其他维度复用这些群系时也可能生成。

## 文件

- `data/miztinker/structures/meteorite_crater/impact.nbt`：坑洞、坑壁、陨石外壳与核心。
- `data/miztinker/structures/meteorite_crater/ejecta.nbt`：地形投影的周边碎屑。
- `worldgen/structure/meteorite_crater.json`：原生结构类型、定位方式和深度。
- `worldgen/template_pool/meteorite_crater/start_pool.json`：先放主体，再放周边碎屑。
- `worldgen/processor_list/meteorite_crater/`：保留原有水体、保护不可替换方块、碎屑高度投影。
- `worldgen/structure_set/meteorite_crater.json`：生成间距。
- `tags/worldgen/biome/has_structure/meteorite_crater.json`：允许生成的群系。

这些文件位于 `src/main/resources/data/miztinker/`。`scripts/generate_meteorite_crater.py` 使用 Python 标准库重建两个 NBT，固定种子保证输出一致，不参与游戏运行。

## 游戏内验证

自然生成发生在新生成区块中。可以使用 `/locate structure miztinker:meteorite_crater` 寻找，或使用 `/place structure miztinker:meteorite_crater` 放置验证。测试海床时也使用结构命令，以便应用保水和高度处理器。

外观参考了 [AE2 陨石坑的开挖与溅射布局思路](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/main/src/main/java/appeng/worldgen/meteorite/MeteoritePlacer.java)，不需要安装 AE2。
