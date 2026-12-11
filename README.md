# Dehydrated

> 本模组的 GUI 部分由 AI 编写，此部分不保证后续维护。

Dehydrated 是一个 Minecraft Forge Mod，它为游戏添加了一套简单的水量系统，但是并没有添加更复杂的水质、水源净化等内容，也没有修改 MC 原版食物的属性。

> 原版水瓶和药水的堆叠上限被修改为 16

水量系统参考了原版饱食度的三数值系统，人物的水量属性拥有 水量、水量饱和度和水量疲劳值 三个数值。水量疲劳值会在人物活动过程中累计，每 4 点转化为 1 点水量扣减。扣减水量时，优先使用水量饱和度抵扣，水量饱和度不足时再扣减水量。

## 数据包驱动的物品数值

食物和饮品可以给人物增加水量，也可以扣减人物的水量，增加或扣减的数量完全由数据包定义。本模组默认提供了原版大部分食物的水量数值，你也可以通过自定义数据包新增对更多食物的支持，或是覆盖已有的数值。

数据包中，物品的水量数值配置放在 `data/{物品命名空间}/dehydrated/{物品 ID}.json` 中，其中可自定义配置 水量`hydration` 和 水量饱和度 `saturation` 两个数值，两个数值均可以为负数。使用对应物品后，两个数值将独立累加到当前人物的水量属性中，累加后超出范围的部分会被丢弃，不存在 水量溢出到饱和度 或 水量抵扣饱和度扣减 的处理。

## 水量消耗算法

本模组的水量消耗以原版饱食度的消耗为基准，在此基础上叠加群系系数和自定义系数后得到最终消耗量。

本模组中，每 tick 的水量疲劳值的累计数值为：

$$
\Delta \text{水量疲劳值} = \Delta \text{饱食度疲劳值} \times \text{群系系数} \times \text{rateModifier} \times \left[\text{若在下界等超热维度中}\right]\ \text{superhotDimensionRateModifier}
$$

> 其中 `rateModifier` 与 `superhotDimensionRateModifier` 均取自配置文件。

`群系系数` 由玩家所在群系的降雨量与温度基准值确定，计算公式为：

$$
\text{群系系数} = \frac{\operatorname{clamp}\left(\text{T\_MULTIPLIE}\cdot(\text{T\_SCALE}\cdot T + \text{T\_SHIFT})^2 + \text{T\_CONSTANT},\ \text{T\_MIN},\ \text{T\_MAX}\right)}{\operatorname{clamp}\left(\text{R\_MULTIPLIE}\cdot e^{\text{R\_SCALE}\cdot R + \text{R\_SHIFT}} + \text{R\_CONSTANT},\ \text{R\_MIN},\ \text{R\_MAX}\right)}
$$

> 其中 $T$ 为群系的温度基准值，$R$ 为群系的降雨量，这两个参数均取自群系数据。$e$ 为自然对数的底数。其余参数均可在配置文件的 `DetailedConsumptionRateModifier` 节中设定。
>
> $\operatorname{clamp}(x, a, b)$ 的功能是将 $x$ 的值限定在 $[a, b]$ 的范围内，超出范围的数值将被截断到对应界限上

这意味着温度越宜居且降雨量越高的群系中水量消耗越小，寒冷、炎热和干燥的群系均将增加水量消耗。

在默认配置的情况下，宜居群系（如平原、森林）的水量消耗速率是饱食度的约 0.8 倍，在湿润群系（如沼泽、雨林）约 0.2 倍，在寒冷群系（如冻洋、雪原）约 1.4 倍，在干热群系（如沙漠）约 3.0 倍，在下界则约为 4.5 倍。

你可以通过更改配置文件中 `HydrationConsumptionModifier` 节中两个参数来自定义消耗速率的全局倍率。

如果想对倍率及其差异有更精细的调整，则可以更改 `DetailedConsumptionRateModifier` 节中的数值。项目仓库中提供了一个 AI 生成的工具 `analysis/hydration_consuming_rate.html` 用于可视化的查看各参数变化对各群系的消耗速率的影响。

## 已知特性

1. 本模组将始终渲染 Appleskin 风格的三数值水量 UI，而不会检查 Appleskin 是否存在。在没有 Appleskin 的客户端中使用本模组可能会有 UI 风格上的割裂感。
2. 本模组未对回血机制做任何修改，这意味着即使人物水量不满，人物也能通过填满饱食度回血。但是，原版回血机制会在回血过程中会大量消耗饱食度，因此在此过程中也会消耗大量水量，所以可能会出现回血把水量耗尽的情况。

## Credits

### Third party assets

本模组借用了 Thirst Was Taken 模组的水滴图表贴图，并在此基础上做了修正与完善

`src/main/resources/assets/dehydrated/textures/gui/thirst_icons.png` : Droplet icons modified from [Thirst Was Taken](https://github.com/ghen-git/Thirst-Mod) (`assets/thirst/textures/gui/thirst_icons.png`), MIT License.
