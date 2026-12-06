# Supreme · 天工开物维护版

本仓库 fork 自 [SlimefunGuguProject/Supreme](https://github.com/SlimefunGuguProject/Supreme)（原作者项目：[Slimefun-Addon-Community/Supreme](https://github.com/Slimefun-Addon-Community/Supreme)），基于上游 `f209886`。`tiangong` 分支是 MiaoMC「天工开物」服务器使用的版本，下方保留上游原有说明。

## 相对上游的改动

### 修复
- **电力加工机吞产物**：输出格放着其他物品时继续扣料，产物被丢弃（上游 #37）。现在 `MachineInventory` 对整批产物一起分配空位，放不下时暂停。
- **多方块核心工厂、魔法工厂满仓判断失效**：原判断对空格抛出异常或恒为真，扣料后产物可能放不下。现在按扣料后的发射器计算输出空间，空间不足不扣料；合成前触发 `MultiBlockCraftEvent`，事件取消、改大产量或监听器移走原料都不会继续扣料。
- **电力加工机少扣原料**：配方中重复出现的原料各自与同一格比较，不累计数量；逐步扣料时某项原料缺失，后面的原料仍会把进度推过它。现在按可用数量累计并停在真实缺口；容量检查与提交在主线程执行。
- **生物科技收集器一次吞掉范围内全部生物**：查询谓词中直接移除实体，一次配方移除所有符合条件的生物。现在一次配方只消耗一只。
- **科技机器人改写共享配方**：直接修改配方输入物品的数量；指南显示的是产物而非输入。现在使用副本，并在输出已满时等待。
- **突变机输出已满时扣料并丢失结果**：现在开工前与完成时检查空间，等待期间不重抽概率。说明文字由“几率获得 2/4 倍产物”改为与代码一致的“成功率提升至 2/4 倍”。
- **生物收集器产量与耗材不一致**：玻璃瓶按机器速度扣除（II/III 级为 5/15 个），产出却固定为 1 个；玻璃瓶不足时也会开工。现在产出与配方声明的批量一致，玻璃瓶不足不开工，金锭按配方数量扣除。
- **虚拟水族馆完工时不检查空间**，放不下的渔获丢失；开工前把概率权重当成数量检查空间。现在完工时只抽取一次并保存结果，输出堵塞时等待。**虚拟花园**只检查第一个产物，现在原木与树叶必须一起放得下。
- **已完成的产物在拆机时丢失**：电力加工机、生物收集器、虚拟花园、虚拟水族馆、突变机、科技机器人拆除时掉落已完成但等待输出的结果。
- **手持捕捉器在掉落被取消时仍移除生物并扣电**：现在捕获物生成成功后才扣 50 J 并移除原生物，期间失效则回滚。
- **环境发电机共享检测结果**：同类型发电机共用一份缓存，一台位置正确即可让全部满功率发电。现在按位置缓存。
- **矿机开关与计数全类型共享**：一名玩家关闭矿机会停掉全服同类矿机。开关改为保存在方块数据中，计数按位置记录。
- **生物沼气发电机跨世界或已移除动物**：缓存目标不在同世界时计算距离抛出异常，已死亡实体仍被当作发电条件。现在校验世界、存活状态与范围。
- **箱子物品检测器异步访问世界**：ticker 改为同步，检测周期只在 `uniqueTick` 推进，灯状态读取各自方块，不再共用静态标志。
- **护甲摔落保护附魔从未生效**：配置使用 `fall_damage`，不是有效的 Minecraft 附魔键。默认配置改为 `feather_falling`，旧配置键仍兼容。
- **生物科技收集器耗电说明**：说明由 20 J/s 改为与实际消耗一致的 400 J/s。

### 调整
- 原 README 的发电机条件说明按代码实际行为更新。

### 兼容与构建
- `.gitignore` 忽略 `lab/**/build/` 与 `lab/**/.gradle/`。

## 验证

`lab/usage-regressions` 是基于 MockBukkit 的定向回归工程，覆盖多方块工厂合成、电力机加工与拆机、箱子物品检测器、生物沼气发电机与手持捕捉器。它加载本服构建的候选 JAR，依赖本地环境，不随插件发布。`prepare-compat.py` 只在测试副本中处理旧附魔字段名。详见 [docs/tiangong-machine-processing.md](docs/tiangong-machine-processing.md)。

## 构建

`mvn clean package`。Slimefun 依赖坐标为 `com.github.SlimefunGuguProject:Slimefun4:2024.3.1`（`provided`）。

## 许可证

沿用上游 GPL-3.0，见 LICENSE。

---

> 以下为上游原 README。

# Supreme - 至尊研究院 2.0
至尊研究院是一个 Slimefun 附属，添加了100多种全新的资源，可以让你合成强力的新物品、武器、工具与防具。你可以使用钛合金、金合金、精金、钍来制作魔法、稀有、史诗、传说、至尊等级的物品。该附属还增加了12种全新的发电机，5种电容，还有更多...

## 重要信息
该附属 "至尊研究院 2.0" 可以兼容 "至尊研究院 1.0"，只需要在配置文件中设置`use-legacy-supremeexpansion-item-id`为`true`即可。

## 下载

[下载 Supreme](https://resources.guizhanss.com/plugin/Supreme)

## 配置 (config.yml)

- **use-legacy-supremeexpansion-item-id** - 使用至尊研究院1.0的物品ID (默认: false)
- **enable-generators** - 是否开启发电机 (默认: true)
- **limit-production-generators** - 是否减少发电机5倍效率 (默认: false)
- **enable-quarry** - 是否开启矿机 (默认: true)
- **limit-production-quarry** - 是否限制矿机效率 (减少50%生产率) (默认: false)
- **custom-ticker-delay** - 矿机生产的粘液刻延迟（类似货运的ticker-delay） (默认: 2)
- **base-time-virtual-garden** - 虚拟花园的基础生产时间 (默认: 15)
- **base-time-virtual-aquarium** - 虚拟水族馆的基础生产时间 (默认: 15)
- **base-time-mob-collector** - 生物收集器的基础生产时间 (默认: 15)
- **base-time-tech-generator** - 科技生成器的基础生产时间 (默认: 1800)
- **tech-generator-max-amount** - 科技生成器的物品数量 (默认: 64)
- **mob-tech-enable-bee** - 生物科技是否启用蜜蜂 (默认: true)
- **mob-tech-enable-iron-golem** - 生物科技是否启用铁傀儡 (默认: true)
- **mob-tech-enable-zombie** - 生物科技是否启用僵尸 (默认: true)
- **quarry-custom-output** - 自定义矿机输出
- **enable-weapons** - 是否启用武器
- **enable-tools** - 是否启用工具
- **enable-armor** - 是否启用护甲
- **enable-tech** - 是否启用生物科技与卡片
- **enable-item-converter-machine** - 是否启用物品转换器, 将旧版物品的ID转换为新版物品ID
- **supreme-enchant** - 设置装备的附魔
- **supreme-effects** - 设置护甲的药水效果

## 反馈 / 建议

你可以在问题追踪器提交问题，或发起pr。你也可以在discord上联系 : @WilianSantos#7381 或 @RelativoBR#9577

<p>
  <a href="https://discord.gg/slimefun">
    <img src="https://discordapp.com/api/guilds/565557184348422174/widget.png?style=banner3" alt="Discord Invite"/>
  </a>
  <a href="https://discord.gg/SqD3gg5SAU">
    <img src="https://discordapp.com/api/guilds/809178621424041997/widget.png?style=banner3" alt="Discord Invite"/>
  </a>
</p>

## 机器
- **核心工厂** - 多方块机器 - 制作核心
- **装备工厂** - 多方块机器 - 制作武器、护甲、装备
- **魔法工厂** - 多方块机器 - 制作魔法
- **电芯机** - 自动制作核心
- **生物收集器** - 自动从附近生物收集战利品
- **虚拟花园** - 可以培育一些资源
- **铸锭机** - 将矿粉变为锭
- **魔法工作台** - 全自动魔法工作台
- **魔法祭坛** - 全自动古代祭坛
- **铸造机** - 使用两种资源合成物品
- **电动合成机** - 全自动增强型工作台
- **虚拟水族馆** - 全自动收集海洋物品
- **生物科技收集器** - 可以收集附近的生物科技
- **突变机** - 可将物品进行突变
- **生物科技生成器** - 使用卡片生成物品，使用生物科技来增加产能/减少电力消耗
- **科技机器人** - 升级生物科技
- 7 种矿机，分别生产不同的资源

## 发电机
- 五种大容量电容
- **生物沼气发电机** - 周围有牛、羊或猪时发电，不消耗动物
- **火电发电机** - 需要下方点火进行发电
- **风力发电机** - 主世界或下界至少一侧紧邻普通空气
- **水力发电机** - 需要下方为水源进行发电
- **光能发电机** - 主世界上方位置的天空光等级为 15
- **地能发电机** - 主世界上方位置天空光不是 15，或位于下界、末地
- **万用发电机** - 任何地方都能发电

## 护甲/工具
使用钛合金、金合金、精金、钍来制作魔法、稀有、史诗、传说、至尊等级的物品。

## 核心资源
- 六种核心 - 合成材料

## 魔法资源
- 五行 - 金木水火土，合成材料
- 四属性 - 合成材料
