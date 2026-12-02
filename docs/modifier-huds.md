# 特性 HUD 通用库

代码位于 `client/hud`。三个 HUD 已改用同一个注册与绘制入口，特性只提供面板造型和实时数据：

| 特性 | 面板定义 | 锚点 |
| --- | --- | --- |
| `upchuck` | `client/upchuck/UpchuckHud.java` | 左下 |
| `equivalent_armor` | `client/ShieldGuiHandler.java` | 右下 |
| `search_beacon` | `client/SearchBeaconClientHandler.java` 的 `PANEL` | 左上 |

底部两个面板距屏幕底部 52 个 GUI 单位，为原版快捷栏、生命值等 HUD 留出空间。恶爆蛙不再使用垂直居中位置，护盾不再使用“屏幕中心 + 130”的偏移。

## 客户端配置

客户端启动后会自动生成 `config/miztinker-client.toml`，对应独立配置类 `config/MiztinkerClientConfig.java`。之后的其他客户端设置也集中定义在这个类里；服务端不加载此配置，公共配置仍在 `MiztinkerConfig`。

`[hud.positions]` 的每个条目都从通用库已注册的 UI 自动生成，默认值直接取面板声明的锚点。目前内容如下：

```toml
[hud.positions]
"miztinker:upchuck" = "left-down"
"miztinker:equivalent_armor" = "right-down"
"miztinker:search_beacon" = "left-up"
```

| 可选值 | 位置 |
| --- | --- |
| `left-up` | 左上 |
| `up` | 上方居中 |
| `right-up` | 右上 |
| `left` | 左侧居中 |
| `center` | 屏幕中央 |
| `right` | 右侧居中 |
| `left-down` | 左下 |
| `down` | 下方居中 |
| `right-down` | 右下 |

仅接受这些英文位置名称，中文仅用于配置注释。切换位置会保留面板的造型、尺寸、边距和额外缩放；多个 UI 选择同一位置时继续自动排列。Forge 重载配置后，通用绘制入口会读取新的锚点，不需要每个特性单独处理配置事件。

升级后新增的 UI 会自动补齐配置，保留已有位置；缺失或填写了不支持的值会由 Forge 恢复该 UI 的默认位置。

## 新增一个 HUD

在客户端类中定义数据快照和面板，随后在 `ClientModEvents.registerHudPanels` 中注册一次。此方法在配置构建前运行，让库能够自动生成每个 UI 的位置项：

```java
private record Status(double current, double maximum) {}

public static final HudPanel<Status> PANEL = HudPanel
        .<Status>builder(140, 42, minecraft -> {
            // 读取该特性的客户端数据；不需要显示时返回 null。
            if (!isMyModifierActive(minecraft.player)) return null;
            return new Status(readCurrentValue(), readMaximumValue());
        })
        .anchor(HudLayout.Anchor.BOTTOM_LEFT)
        .margin(12, 52)
        .rect(0, 0, 140, 42, 0xCC111111)
        .rect(0, 0, 140, 2, 0xFF00E6E6)
        .text(6, 7, 128, state -> Component.translatable("gui.miztinker.my_modifier.title"), 0xFFFFFF, false)
        .text(6, 19, 128, state -> Component.translatable("gui.miztinker.my_modifier.value",
                HudNumbers.format(state.current)), 0xCCCCCC, false)
        .bar(6, 33, 128, 3, state -> state.maximum > 0 ? state.current / state.maximum : 0,
                0xFF222222, state -> 0xFF00E6E6)
        .build();

// ClientModEvents.registerHudPanels 内：
ModifierHuds.register("my_modifier", MyModifierHud.PANEL);
```

示例中的 `isMyModifierActive`、`readCurrentValue`、`readMaximumValue` 由特性提供；也可以直接读取现有客户端同步数据。库不负责改变数值、发送网络包或执行服务端能力。文本继续使用 `Component.translatable`，在 lang 中填写。

注册阶段不访问玩家或世界，实时数据放在 `source` 回调中读取。注册列表在客户端配置构建时固定，之后尝试注册会明确报错，以免出现新增 UI 没有自动生成配置项的情况。无需在配置类里维护另一份 UI 名单。

## 可填写的样式与数值

- `builder(width, height, source)`：面板原始宽高；每帧读取一次 `source`，同一帧各控件共享同一份数据，返回 `null` 隐藏。
- `anchor(...)`：九种屏幕锚点，默认左上；同一锚点的多个可见面板自动纵向排列。
- `margin(x, y)`：距对应屏幕边缘的间距；`scale(...)` 为面板额外缩放，默认 1，叠加在游戏 GUI 缩放之上。
- `rect(x, y, width, height, color)`：填色矩形；颜色可以填 ARGB 常量，也可以用 `state -> color` 动态提供，组合后可构造边框、装饰和任意像素轮廓。
- `text(x, y, maxWidth, value, color, shadow)`：本地化文本或动态数值；长名称和大数字自动缩小到行宽内，保留文字颜色与样式。
- `bar(x, y, width, height, value, background, color[, highlight])`：进度条，`value` 提供 0～1 的比例；统一处理负值、NaN 和超出上限的值；可选一像素高光。
- `hourglass(x, y, size, background, color)`：可缩放的像素沙漏图标。
- `image(x, y, width, height, texture)`：显示整张纹理，跟随面板一起缩放。
- `screenBands(thickness, color)`：屏幕上下边缘提示条，使用完整 GUI 尺寸，适用于护盾重载警示。
- `HudNumbers.format(number)`：普通小数与大数科学计数法，避免各 HUD 重复创建格式器。

所有控件坐标相对于面板左上角，控件应放在声明的面板宽高以内。先声明的控件先画，因此背景放前面、文字与进度条放后面。

## GUI 缩放与布局

`ModifierHuds` 只使用当前帧 `GuiGraphics.guiWidth()/guiHeight()`，这已经包含视频设置中的 GUI 大小、自动缩放与 Unicode 字体造成的尺寸变化。不要在特性里读取物理窗口像素，也不要自行乘除 GUI 缩放倍数。

库在每帧根据当前可见面板重新布局，改变视频设置、窗口大小或全屏后会立即更新。布局统一保护面板边界；空间不足时等比例缩小所有可见面板，同时保持边缘锚点。同一锚点按注册顺序排布：顶部从上往下，底部从下往上；居中锚点的整组保持居中。不同锚点也预留间隔，避免这三个面板在大 GUI 设置下互相覆盖。

F1 隐藏界面、玩家或世界不存在时统一不绘制。新 HUD 不需要再订阅单独的 `RenderGuiEvent`，也不需要另写 GUI 缩放适配。
