# AE2-JEI Bridge 设计规格

## 状态

已确认。本文档描述一个面向 Minecraft 1.20.1 Forge 的独立附属模组，用于把当前打开的 Applied Energistics 2（AE2）终端网络信息叠加到 Just Enough Items（JEI）物品列表上。

## 目标

- 在 JEI 物品图标右下角显示 AE2 网络中的实际库存数量。
- 对网络中没有库存、但 AE2 可以自动合成的物品显示可合成提示。
- 数据源始终是玩家当前打开的 AE2 终端连接的网络。
- 终端关闭后保留最后一次成功同步的显示数据。
- 游戏重启、重新进入存档或离开服务器后清空缓存，避免跨会话显示过期数据。
- 支持单人游戏和多人服务器，服务端负责读取网络并同步结果。

## 非目标

- 不修改 AE2 或 JEI 本体。
- 不把 AE2 网络物品加入 JEI 的物品注册表或配方列表。
- 第一版不处理流体、气体或其他 AEKey 类型，只处理物品。
- 不在 JEI 中直接发起合成请求；可合成标记只表达状态。
- 不实现固定网络选择、附近网络自动发现或跨终端手动绑定。

## 技术基线

- Minecraft：1.20.1。
- Mod Loader：Forge 47.x。
- Java：17。
- AE2：Forge 15.4.x 系列，开发环境固定到 15.4.10。
- JEI：Forge 15.20.x 稳定系列，开发环境固定到 15.20.0.127。
- 构建：Gradle Forge MDK。

AE2 的官方 API 提供 `IGrid`、`IStorageService` 和 `ICraftingService` 等网络服务；JEI 通过 API 和客户端渲染层提供扩展点。JEI 的内部渲染类不是稳定 API，因此渲染兼容层必须隔离并锁定 JEI 版本。

## 用户行为

### 数量显示

- 若物品在当前 AE2 网络中的库存数量大于 0，在图标右下角显示数量。
- 数量使用 `long`，显示格式采用紧凑格式：小于 1,000 时显示完整数字，之后使用 `K`、`M`、`B` 等后缀。
- 已有库存时只显示库存数量，即使该物品也可以自动合成。
- 数量为 0 且物品可由 AE2 自动合成时，在右下角显示绿色 `+` 标记；鼠标悬停时通过 Tooltip 显示「AE2 可自动合成」。
- 数量为 0 且不可合成时不绘制标记。
- 物品的 NBT 是身份的一部分。带不同 NBT 的物品分别统计，不把附魔、颜色或其他变体合并。

### 快照生命周期

| 状态 | 行为 |
| --- | --- |
| 玩家打开 AE2 终端 | 服务端读取该终端所在网络，发送完整快照 |
| 终端保持打开 | 监听网络变化，按节流周期发送增量或完整快照 |
| 终端关闭 | 保留最后一次成功快照，不再更新 |
| 打开另一个 AE2 终端 | 新快照成功同步后替换旧快照；同步前继续显示旧快照 |
| 没有网络、终端失效或同步失败 | 保留旧快照，并在调试日志记录原因 |
| 离开服务器、回到主菜单、重新进入存档 | 清空客户端快照 |

## 总体架构

模组拆成四个边界清晰的部分：

1. **服务端会话管理**：识别玩家当前打开的 AE2 终端，取得对应的 AE2 `IGrid`。
2. **AE2 数据适配器**：把 AE2 存储和自动合成服务转换为稳定的模组内部快照模型。
3. **网络同步与客户端缓存**：服务端发送权威快照，客户端只保存当前会话的最后成功数据。
4. **JEI 渲染适配器**：把快照按 `ItemStack` 身份匹配到 JEI 图标并绘制数量或可合成标记。

模块之间不直接共享 AE2 或 JEI 的内部类。AE2 版本差异集中在数据适配器，JEI 版本差异集中在渲染适配器，核心模型和测试不依赖 Minecraft GUI。

## 服务端数据流

1. Forge 菜单打开事件触发会话检测。
2. 会话管理器确认菜单是 AE2 终端，并从终端宿主取得 `IGrid`。
3. `Ae2GridSnapshotReader` 读取物品存储服务，产生 `ItemIdentity -> storedAmount` 映射。
4. 读取 AE2 自动合成服务可用的物品键，产生 `craftable` 集合。
5. `SnapshotBuilder` 合并两组数据，过滤流体和数量为 0 且不可合成的条目。
6. `SnapshotPacket` 将完整快照或变更条目发送给对应玩家。
7. 客户端收到并校验数据后，原子替换或合并 `ClientSnapshotStore`。

网络变化通过 AE2 的存储监视接口或等价的 grid 变化回调触发。更新发送采用 5 tick（250 ms）节流，避免大量单个物品变动造成每帧网络通信。

## 客户端 JEI 数据流

1. JEI 初始化完成后注册渲染适配器。
2. JEI 绘制每个物品格时，适配器用规范化的 `ItemIdentity` 查询客户端快照。
3. 查询到 `storedAmount > 0` 时绘制数量文本。
4. 查询到 `storedAmount == 0 && craftable == true` 时绘制绿色 `+` 标记。
5. 没有匹配项时直接返回，不改变 JEI 原有绘制结果。
6. 物品 Tooltip 事件只在匹配到可合成标记时追加本地化提示。

JEI 1.20.1 的公开接口不能保证暴露每个内部网格单元的绘制坐标。因此首选在固定版本的 JEI `IngredientGrid` 渲染路径注入，在原版物品图标绘制完成后追加标记；如果该版本提供可用的公开 renderer hook，则优先使用公开 hook。注入失败时必须记录一次警告并禁用叠加层，不能阻止游戏启动。

## 核心模型

### `ItemIdentity`

不可变值对象，字段为：

- `ResourceLocation itemId`。
- 规范化后的 NBT（无 NBT 时为空）。

提供稳定的 `equals`、`hashCode` 和网络序列化。构造时复制 NBT，禁止引用可变的 `ItemStack` 或其内部 Tag。

### `AeItemStatus`

不可变值对象，字段为：

- `long storedAmount`，范围为 `>= 0`。
- `boolean craftable`。

### `AeNetworkSnapshot`

不可变映射和元数据：

- `Map<ItemIdentity, AeItemStatus> items`。
- `long sequence`，用于丢弃乱序数据包。
- `ResourceKey<Level>` 所属维度和网络会话标识，仅用于调试和会话隔离。

## 网络协议

- 使用 Forge `SimpleChannel`，协议版本由模组版本控制。
- `SnapshotFullS2CPacket`：打开终端或检测到需要重同步时发送。
- `SnapshotDeltaS2CPacket`：只包含发生变化的条目及删除条目。
- `SnapshotResetS2CPacket`：离开服务器或服务端会话失效时发送。
- 每个条目编码为物品注册名、可选 NBT、`long` 数量和 1 bit 可合成标记。
- 客户端校验序列号、条目数量和 NBT 长度；不合法数据包丢弃并记录限频警告。
- 服务端不接受来自客户端的库存或合成状态写入，客户端显示始终以服务端为准。

## 错误处理与性能

- 当前菜单不是 AE2 终端时，不创建会话，也不更新快照。
- AE2 网络暂时没有电源、路径或存储服务时，保留上一次快照并等待下一次重试。
- 读取或序列化单个异常条目时跳过该条目，继续发送其余条目；整批失败时保留旧快照。
- 客户端缓存只保留最后一份完整快照和当前增量，收到完整快照后释放旧映射。
- 不在 JEI 每帧遍历网络，只做当前图标的 O(1) 身份查询。
- 日志默认只记录会话建立、失效和协议错误；详细条目统计仅在 DEBUG 级别记录。

## 测试策略

### 单元测试

- `ItemIdentityTest`：相同物品与 NBT 相等，不同 NBT 不相等；Tag 复制后外部修改不影响键。
- `SnapshotBuilderTest`：库存优先于可合成状态；零库存且可合成生成标记；空状态被过滤。
- `NumberFormatterTest`：覆盖 0、999、1,000、1,000,000 和 `long` 最大值附近的格式化。
- `ClientSnapshotStoreTest`：完整快照替换、增量合并、乱序序列号丢弃、关闭终端保留、世界退出清空。
- `PacketCodecTest`：正常条目往返序列化、NBT 长度限制、恶意数量和超大条目列表拒绝。

### 集成验证

- 使用 Forge `runClient` 启动包含 AE2、JEI 和本模组的开发客户端。
- 建立包含存储元件和自动合成样板的 AE2 网络，验证三类物品：有库存、有库存且可合成、无库存但可合成、两者都没有。
- 关闭终端后确认 JEI 数量仍保留；打开另一个网络后确认同步成功时切换。
- 退出世界并重新进入，确认旧快照已清空。
- 使用专用服务器验证服务端读取和客户端同步，服务器未安装 JEI 时仍能启动。
- 运行 `gradlew build`，确认编译、单元测试和资源检查全部通过。

## 交付边界

第一阶段只交付 Forge 1.20.1、AE2 物品库存、AE2 自动合成状态和 JEI 物品列表叠加。配置界面、数量格式自定义、快捷键、流体支持和合成请求按钮不纳入本阶段。

## 参考资料

- [AE2 Addon and Mod API](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/main/API.md)
- [AE2 Forge 1.20.1 15.4.10](https://www.curseforge.com/minecraft/mc-mods/applied-energistics-2/files/7148487)
- [JEI GitHub](https://github.com/mezz/JustEnoughItems)
- [JEI Forge 1.20.1 15.20.0.127](https://www.curseforge.com/minecraft/mc-mods/jei/files/7270446)
