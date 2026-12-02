# 手表变身动画库

小奇兵、鬼影、恶爆蛙共用 `WatchTransformation.start(...)`，新变身强化只需提供切换自身状态的回调。

```java
@Override
public boolean overrideOtherStackedOnMe(IToolStackView tool, ModifierEntry entry, ItemStack carried,
                                       Slot slot, Player player, SlotAccess access) {
    return WatchTransformation.start(tool, entry, carried, slot, player, serverPlayer -> {
        // 在这里切换该强化自己的变身状态。
    });
}
```

该入口统一检查空光标、完好手表、主副手持有状态、玩家存活与旁观模式，并处理创造背包的服务端点击同步。成功点击后播放抬腕、另一只手抬起、拍击表盘、回弹与收回动作；主手手表由副手拍击，副手手表由主手拍击，物理左右手随玩家设置自动镜像。

动画共 26 tick（1.3 秒），第 12 tick（0.6 秒）触盘时由服务端执行回调，声音、状态提示和能力切换同时发生。变身和解除变身使用相同入口。动作未结束时重复点击不再安排第二次切换。

准备期间若收起、替换、损坏手表或移除对应强化，或者玩家死亡、切换维度、退出游戏，则取消待执行的回调。已经生效的变身仍由各强化原有的生命周期逻辑管理。

## 显示和同步

- `WatchTapPose` 根据真实表盘位置控制整条直臂旋转，不弯曲手肘；抬手、拍击与收回均在身体前方，表盘保持朝上，另一只手从上方拍下。肩部先少量下移、前移，手臂放下后再恢复，避免动作路径穿过头部。兼容 Steve/Alex、左右手与主副手，表盘位置常量与 `TinkerWatchGeometry` 共用。
- `WatchTransformationAnimations` 共用一套第一、第三人称姿势；背包人物预览也沿用第三人称模型。关闭背包时会继续显示尚未结束的第一人称动作。
- 拍表时清除前臂弯曲，袖子、手腕上的材质手表直接跟随原版直臂。拍击过程中临时隐藏手中的普通物品模型，保留两只手腕上的手表。
- 第一人称调整视图定位，从上方看清表盘，并保留鬼影的半透明渲染。动作结束后恢复正常手臂姿势与持物显示。
- 服务端向自身及跟踪玩家同步动画，后来进入视野的玩家会从当前进度开始观察；取消、死亡、换维度、退出时清理播放状态。

`WatchTransformationSequence` 统一管理时长和触发点。之后新增同系列强化不需要新包类型、新模型适配或独立播放逻辑。
