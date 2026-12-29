# Kibe NeoForge 1.21.1 重构与优化进度清单（断点续传）

- **项目路径**：`g:\Mods\kibe-neoforge`
- **基准分支**：基于上游 `lucaargolo/kibe` 的 `1.21-forge`（commit `b836bce`，含 2.3.2 开发版改动）切出的本地分支 `neoforge-refactor`
- **编译环境**：
  - JDK 21：`G:\.gradle\jdks\eclipse_adoptium-21-amd64-windows.2`
  - 本地缓存 Gradle 9.2.1：`G:\.gradle\wrapper\dists\gradle-9.2.1-bin\2t0n5ozlw9xmuyvbp7dnzaxug\gradle-9.2.1\bin\gradle.bat`
  - 离线快速构建命令（依赖已完整缓存，~1 分钟出包）：
    ```powershell
    $env:JAVA_HOME = "G:\.gradle\jdks\eclipse_adoptium-21-amd64-windows.2"
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
    Set-Location "g:\Mods\kibe-neoforge"
    & "G:\.gradle\wrapper\dists\gradle-9.2.1-bin\2t0n5ozlw9xmuyvbp7dnzaxug\gradle-9.2.1\bin\gradle.bat" remapJar --no-daemon --console=plain --offline
    ```
  - 如需联网下载新依赖，追加系统代理参数：`"-Dhttp.proxyHost=127.0.0.1" "-Dhttp.proxyPort=7897" "-Dhttps.proxyHost=127.0.0.1" "-Dhttps.proxyPort=7897"`
- **注意**：当前项目在 M0~M4 仍使用 Architectury Loom + Yarn mappings 构建；**M5** 再执行彻底去除 FFAPI 与纯 NeoForge 原生化迁移。每完成一个里程碑必须跑通编译并 `git commit`。

---

## 里程碑总览

- [x] **M0：环境与基线**
  - [x] 克隆 `1.21-forge` 到 `g:\Mods\kibe-neoforge` 并切分支 `neoforge-refactor`
  - [x] 核对上游 2.3.1 -> `b836bce` 已修项（已加 `fabric_api` 依赖、部分缓存 `bakeLayer`、`handleFallDamage` 加了 `cancellable=true` 但仍缺 `setReturnValue(false)`）
  - [x] 首次基线构建（使用本地缓存 Gradle 9.2.1 + 系统代理 `127.0.0.1:7897`）通过
  - [x] 提交 M0 基线进度文件

- [x] **M1：P0 安全漏洞、刷物品漏洞与必崩止血**（`remapJar --offline` 构建通过，产出 `build/libs/kibe-2.3.2-neoforge-1.21.1.jar`）
  - [x] `kibe.mixins.json` 移除重复注册的 `WorldMixin`（仅保留在 `client`）；修复 `pack.mcmeta` 为 1.21.1 格式（`pack_format: 34`）
  - [x] `PacketCompendium.kt`：`ChunkMapClickPacket` 改为 `&&`、补 `ownerUUID` + 距离 + `isChunkLoaded` + 列表上限、通过 `ChunkLoaderState.removePos/addPos` 彻底修复原版永久强加载区块泄漏
  - [x] `PacketCompendium.kt`：`ChunkPlayerCheckPacket` 补 `isChunkLoaded` + 距离校验
  - [x] `RequestDirtyTankStatesPacket.kt` & `PacketCompendium.kt` & `EntangledTankSync.kt` & `EntangledTankState.kt`：限制集合上限（<=64）与字符串长度（<=128）、校验合法 key/色码、仅查询已存在状态禁止由客户端请求新建 `SavedData`、仅服务端写入 `SERVER_STATES`、停服/断线清理
  - [x] `CoolerBlockItemScreenHandler.kt`：修复 `canUse`、拦截 `SWAP`（数字键/`F` 键）与 `OFF_HAND` 防刷食物、修复 `<= slots.size` 越界
  - [x] `VacuumHopperScreenHandler.kt` & `VacuumHopperEntity.kt`：移除 `if (invSlot == 0) player.dropItem(...)` 防单点无限刷物；修复 `addStack` 合并后归零原 `count` 与空槽 `.copy()`、仅变更时 `markDirty()`、服务端执行吸附与满罐不吞经验球
  - [x] `XpDrain.kt` & `XpUtils.kt`：对齐 `810L` 整数倍并按实际提取/插入量增减经验，防止白嫖无限刷 XP；事务统一用 `use {}` 防线程事务栈永久损坏
  - [x] `PlayerEntityMixin.java` & `AbilityRing.kt`：清理过期活跃戒指防丢地上永久飞行漏洞；修复 `ringQnt == -1` 反逻辑（改为 `maxRings == -1`）；移除 `AbilityRing` 单例 `lastworld`/`togglenexttick` 防多人跨维互相摔死；顺带修复客户端误删服务端 `SlimeBounceHandler` 跨线程并发 bug
  - [x] `Lasso.kt`：校验存活/非死亡动画/非骑乘无乘客/`c:bosses`/监守者/远古守卫者/`Tameable` 归属/`canPlayerModifyAt`/`saveSelfNbt` 返回值与释放碰撞
  - [x] `TankBlockItem.kt`：禁止模拟事务原地改 `stack`；检查堆叠 `extract`/`insert`/`exchange` 原子性；用 `use {}` 关事务
  - [x] `LightRing.kt`：移除 `increment(1)` 改用临时副本 `ItemPlacementContext` 防无限复制
  - [x] `EntangledBag.kt` / `EntangledBucket.kt` / `VoidBucket.kt` / `WoodenBucket.kt` / `ItemCompendium.kt`：私有锁绑定校验 `owner`/`key` 防窃取；`fakeInteraction` 移入 `canPlayerModifyAt` 保护且改用 1.21 `onUseWithItem` + `finally` 清空主手；先检查流体再 `tryDrainFluid`、防 `as BucketItem` 强转崩服、补空炼药锅交互
  - [x] `LivingEntityMixin.java`：`handleFallDamage` 改为 `info.setReturnValue(false)` 防拆箱 NPE
  - [x] `MobSpawnerLogicMixin.java`：改为 `@At("RETURN")` 防刷怪笼下放诅咒泥土永久瘫痪全服大火把
  - [x] `RawShapedRecipeAccessor.java` & `ShapedRecipeMixin.java`：改用 `@Invoker("matches")` 非镜像匹配修复滑翔翼左/右翼配方冲突
  - [x] `ChunkLoaderState.kt` & `ChunkLoader.kt` & `ChunkLoaderBlockEntity.kt`：彻底移除写错的 `lastCacheReset.clear()` 与距离遍历，直接用 `chunkReferenceMap` 实现 O(1) 判定；修复 `maxPerPlayer` 边界与空 `ownerUUID`；`onPlaced` 持久化；仅服务端 tick
  - [x] `CurioAbilityRing.kt` / `CurioMagnet.kt` / `CurioCoolerBlockItem.kt`：补充实现 `curioTick()` 恢复 Curios 集成
  - [x] `KibeMod.kt`：固定 `FAKE_PLAYER_UUID` 常量（`UUID.nameUUIDFromBytes("kibe:fake_player")`）

- [x] **M2：服务端 TPS 性能、自动化方块与内存泄漏治理**（`classes --offline` 编译通过）
  - [x] `ChunkLoaderState` + `ThreadedAnvilChunkStorageMixin` + `ChunkLoaderBlockEntity`：零分配 O(1) 查询与 state 缓存
  - [x] `Magnet.kt`：先查实体为空短路、每 10 tick 缓存抑制方块扫描、同 tick 多磁铁去重、跳过旁观者与 `PreventRemoteMovement`
  - [x] `CursedDirt.kt`：修正 `Y = 0..256` -> `bottomY..topY`、清理无效 `scheduleBlockTick`、`try-finally` 保护 `isException`、修正 `initialize` 顺序
  - [x] `EntangledChestEntity` / `EntangledChestState` / `EntangledTankEntity` / `EntangledTank`：单频道保存、缓存 `colorCode`、修复 `storageMap` 缓存与空频道返回、修复比较器更新风暴、仅服务端 tick
  - [x] `VacuumHopperEntity` / `VacuumHopperRecipe` / `FluidHopperBlockEntity` / `TankBlockEntity` / `XpShowerBlockEntity`：读取合并经验球 `pickingCount`、满罐不吞经验、流体漏斗停发无用同步包、配方多产出与原子扣流体、`isChunkLoaded` 检查、`tanksChangeLights` 生效
  - [x] `Drawbridge` / `Breaker` / `Placer` / `WitherBuilder` / `Spikes`：修 `silkTouchStack`、撞墙死循环、`markDirty()`、潜影盒收回、破坏器工具掉落与 `BreakEvent`、清空共享 `FakePlayer` 主手、`SpikeHelper` `try-finally`
  - [x] `BigTorchBlockEntity` / `BigTorch` / `SpawnRestrictionMixin`：修复 `until` -> `..`、多火把重叠引用计数、减少粒子数、`@At("RETURN")`、`@Volatile`
  - [x] `HeaterBlockEntity` / `DehumidifierBlockEntity` / `WorldMixin` / `WorldRendererMixin`：降频+`Mutable`+`isChunkLoaded`、除湿器按维度隔离、`@WrapOperation` + 动态高度
  - [x] `SlimeBounceHandler` / `GliderHelper` / `SleepingBag` / `EntangledChestOpenState` / `EntangledChestAnimationState` / `EscapeRope` / `ThrownTorchEntity` / `ConveyorBelt` / `EntityMixin` / `LivingEntityMixin` / `RedstoneTimer` / `BlockGeneratorBlockEntity` / `CoolerBlockItem` / `CursedEffect` / `BooleanItem` / `LiquidXpFluid` / `KibeMod`：修功能 BUG、线程安全与全部静态集合停服/卸载/登出统一清理

- [x] **M3：客户端 FPS 性能、渲染 BUG 与资源/本地化修复**（`classes --offline` 编译通过）
  - [x] `EntangledBagBakedModel` / `EntangledBucketBakedModel` / `GliderDynamicRenderer` / `ItemCompendium`：缓存 `ModelTransformation`、`.use {}` 关闭流、16 色滑翔翼单例化、`missingSprite` 随重载刷新、纯位运算平均色防 `/ 8` 越界
  - [x] `EntangledChest/Tank/RedstoneTimer` 渲染器与动态物品渲染器：复用单例 dummy BE、消除 `previousAnimations` 泄漏与 FPS 相关插值、修复 `RedstoneTimer` 法线双旋、去除 EndPortal 无效 RNG 着色
  - [x] `DrawbridgeCustomModel`：消除 100% 双重绘制、传 `coverState`、判空着色与 `colorIndex`
  - [x] `TankBlockEntityRenderer` / `EntangledTankEntityRenderer`：修 `FluidVariant.isBlank`、移除 Fabulous 强制 `solid`、6 面正确法线、排空归零、相连储罐内部面剔除
  - [x] `ChunkLoaderScreen`：改 `Heightmap` O(1) 采样、`y+108` 边界、`removed()` 释放 GPU 纹理
  - [x] 11 个 Screen 移除多余 `renderBackground()`；修复 `BlockGeneratorScreen` GPU stall 与合批、`VacuumHopperScreen` 除零与合批、`PocketTrashCanScreen` 适配中文标题、`startX/Y` 改 `x/y`、`EntangledBagScreen.hasSameColors` 长度校验
  - [x] `KibeModClient` 卷尺叠加层 UV/法线/副手提前 return 修复与登出清理；`BipedEntityModelMixin` `leftLeg.yaw` 修复；`HeldItemRendererMixin`/`PlayerEntityRendererMixin` `@At("RETURN")` 防栈泄漏；`LivingEntityRendererMixin` 静态纹理缓存
  - [x] `zh_cn.json` 同步 217/217 键；修正 `en_us.json` `basalt_generator_mk2`；修正 `ru_ru.json` `blue_elevator`；`ArmorMaterialCompendium` 与 `slime_boots_layer_1.png` 迁回 `kibe` 命名空间；`mineable/pickaxe.json` 补 `kibe:tank`；清理 `blessed_dirt*.png`；`RUNE_SET` 限长 8

- [x] **M4：Mixin 减负与专用服类隔离**（`classes --offline` 编译通过）
  - [x] 删除 11 个可替代/冗余 Mixin（34 -> 23）：`AnvilScreenHandlerMixin` -> `AnvilUpdateEvent`、`EndermanEntityMixin` -> `EntityTeleportEvent.EnderEntity`、`HostileEntityMixin` + `LivingEntityMixin#shouldDropLoot` -> `LivingDropsEvent`、`MobEntityMixin` -> `MobDespawnEvent` + `PlayerInteractEvent.EntityInteract`、`ItemMixin` -> `ItemTooltipEvent`、`GameRendererMixin` -> `RenderGuiEvent.Post`、`ClientPlayNetworkHandlerMixin` + `WorldChunkMixin` -> `SyncableBlockEntity` 原生覆写 `onDataPacket`/`handleUpdateTag`（同时修复 `ThrownTorchEntity` 重复生成静止实体的 BUG）、删除未使用的 `PlayerInventoryMixin`/`PersistentStateManagerAccessor`/`DyeItemAccessor`；移除 `kibe.mixins.json` 中不存在的 `refmap`
  - [x] `EntangledChest`/`EntangledTank` 缓存 `VoxelShape` 常量与 `DyeItem.byColor`，并修复手持钻石/金锭时轮廓丢失箱体的问题；移除 `LIGHT_SOURCE` 无效的 `ticksRandomly()`
  - [x] 彻底隔离非客户端包中所有 `net.minecraft.client.*` / `kibe.client.*` 引用：新增 `ClientHooks.kt`、`KibeClientRegistry.kt`、`CoolerTooltipComponent.kt`、`MeasuringTapePredicateProvider.kt`，`KibeModClient` 改用 `@Mod(value = KibeMod.MOD_ID, dist = [Dist.CLIENT])`；顺带修复 `MeasuringTape` 距离取整 `roundToLong()` 防溢出与动态 `PLAYER_BLOCK_INTERACTION_RANGE`
  - [x] `LootHelper` 迁至原生 `LivingDropsEvent`（修复模组生物带诅咒效果不掉诅咒液滴，支持抢夺附魔）
  - [x] `ModConfig` 迁至 NeoForge `ModConfigSpec`（带安全区间与加载前默认值兜底，`Glider.getMaxDamage` 动态读取配置）

- [x] **M5：彻底去除 FFAPI（纯原生 NeoForge 1.21.1）**（`remapJar --offline` 构建通过，产出纯原生 `build/libs/kibe-2.3.2-neoforge-1.21.1.jar`）
  - [x] 从 `build.gradle.kts` 与 `META-INF/neoforge.mods.toml` 移除 `forgified-fabric-api` 依赖（改为可选 `curios` 依赖），删除空壳 `kibe.accesswidener`；源码中 `net.fabricmc.*` 引用彻底清零（61 -> 0）
  - [x] `TransferHelper` + 所有储罐/流体系统（`FluidHelper`/`XpUtils`/`EntangledTankState`/`TankBlockEntity`/`EntangledTankEntity`/`FluidHopperBlockEntity`/`VacuumHopperEntity`/`VacuumHopperRecipe`/`XpDrain`/`XpShowerBlockEntity`/`TankBlockItem`/`EntangledBucket`/`EntangledTankBlockItem`）全量迁至原生 NeoForge `RegisterCapabilitiesEvent`、`FluidTank`/`FluidStack`/`IFluidHandler`/`IFluidHandlerItem`/`InvWrapper`/`SidedInvWrapper`（统一 1000 mB/桶、10 mB/XP，彻底消除 81:1 液滴精度损失，并保留旧 Fabric NBT/CUSTOM_DATA 存档自动迁移）
  - [x] `TANK` 从 `minecraft:custom_data` 升级为强类型 `kibe:fluid_content`（`SimpleFluidContent`），同步更新 `CreativeTab`、`TankBlockEntity`、`TankBlockItem` 与战利品表 `tank.json`
  - [x] `PacketCompendium`/`SynchronizeDirtyTankStatesPacket`/`EntangledTankSync`/`EntangledChestOpenState`/`ChunkLoaderScreen` 迁至原生 `RegisterPayloadHandlersEvent` + `PacketDistributor` + `ServerTickEvent`/`ClientTickEvent`/`ClientPlayerNetworkEvent`（并修复 `SynchronizeDirtyTankStatesPacket` 频道 ID 碰撞）
  - [x] `ScreenHandlerCompendium`/`BlockScreenHandlerFactory`/`ItemScreenHandlerFactory` 迁至原生 `IMenuTypeExtension` + `player.openMenu`；`FakePlayer` 迁至 `KibeFakePlayer`（`FakePlayerFactory` + 固定 UUID）；`ParticleCompendium` 迁至 `SimpleParticleType`；`CreativeTab` 迁至 `ItemGroup.builder()`；`Cooler` 移除 `PlayerInventoryStorage`
  - [x] 客户端渲染/模型迁至 100% 原生 NeoForge：`ClientFluidHelper`（`IClientFluidTypeExtensions`）、`DrawbridgeCustomModel`/`TankCustomModel`（`BakedModelWrapper` + `ModelData` + `QuadBakingVertexConsumer` + 缓存 + 线程安全）、`SlimyBootsModel`（`BakedModelWrapper.getRenderPasses`）、`BuiltinWrapperModel` + `IClientItemExtensions`（`EntangledChest`/`EntangledTank`/`Tank`/`EntangledBag`/`EntangledBucket`/`Glider` 全部 `BuiltinModelItemRenderer`）、`RenderLevelStageEvent`、`EntityRenderersEvent`、`RegisterParticleProvidersEvent`、`RegisterClientTooltipComponentFactoriesEvent`、`RegisterColorHandlersEvent`、`ModelEvent`
  - [x] `datagen/` 全量迁至原生 NeoForge `GatherDataEvent`（`BlockTagsProvider`/`ItemTagProvider`/`TagProvider`/`LootTableProvider`/`RecipeProvider`/`DatapackBuiltinEntriesProvider` + `Tags.Items`/`Tags.Blocks`）

- [x] **最终静态与字节码审查（未执行游戏内测试）**
  - [x] 最终产物 `build/libs/kibe-2.3.2-neoforge-1.21.1.jar`：444 个类文件与内置 `pal-neoforge-1.10.0.jar` 中 `net/fabricmc/` 引用均为 **0**；无未重映射 Yarn/intermediary 类名
  - [x] `javap -v -p` 逐个核验全部 23 个重映射后 Mixin（17 common + 6 client，0 重复、0 `@Redirect`、0 `LocalCapture`、0 `method_*`/`field_*` 合成名、0 异常目标签名）
  - [x] 专用服隔离核验：非客户端类 0 个 `net/minecraft/client/` 引用；`KotlinLanguageLoader` 字节码确认 `@Mod(dist = [Dist.CLIENT])` 仅在客户端加载 `KibeModClient`
  - [x] 资源与配置核验：全部 JSON/mcmeta 合法、44/44 独立额外模型齐备、0 缺失方块状态模型、`zh_cn.json` 与 `en_us.json` 217/217 键对齐、0 `assets/minecraft/` 污染、`kibe:tank` 已加入 `mineable/pickaxe.json` 且战利品表复制 `kibe:fluid_content`
  - [x] 审查补修：`TankBlockItem.createFluidHandler` 避免在只读能力查询时原地修改旧 `CUSTOM_DATA`（改为延迟到 `EXECUTE` 写入时清理）；消除 `ItemCompendium.kt` 泛型边界告警并重新 `remapJar --offline` 通过
  - [x] 专项补修（钩子绕过与误消耗排查）：`CoolerBlockItem` 改走 `finishUsing` + `EventHooks.onItemUseFinish` + `itemCooldownManager` 冷却校验 + NeoForge `getFoodProperties`（彻底防止永恒牛排等不消耗/耐久/冷却食物被误吃毁）；同步修复 `CursedSeeds`（创造模式误消耗/缺权限检查/服务端无效音效）、`EntangledChest`/`EntangledTank`（私有锁与符文防陌生人金锭强行解锁偷钻石、仅服务端消耗/掉落、流体交互无操作不冗余同步）、`VacuumHopperEntity`（尊重 `PreventRemoteMovement`/`AllowMachineRemoteMovement`）、`WoodenBucket`（`exchangeStack` 防堆叠吞桶）、`TorchSling`（支持副手火把与 `decrementUnlessCreative`）、`Placer`/`Drawbridge`/`WitherBuilder`（写回模组方块物品替换后的手部栈）
  - [x] 专项增强（防刷经验加成漏洞配置 + `neo_mod_menu` 游戏内配置界面）：
    - 新增配置项 `miscellaneous.preventXpBonusExploit`（默认 `true`），通过 4 层防护（`XpShowerBlockEntity` 打标 `kibe:from_shower` + `kibe:base_xp`、`ExperienceOrbEntityMixin` 隔离合并、`KibeEvents.onPickupXp` `HIGHEST` 拦截并保留经验修补 `kibe$repairPlayerGears` + `kibe$addRawExperience`、`XpDrain`/`XpUtils` 绕过 `PlayerXpEvent` 及 `VacuumHopperEntity` 钳制吸收上限）阻断经验地漏/花洒/饮用储罐/真空漏斗在存在经验获取加成模组时的无限刷经验循环，同时完全保留打怪经验加成与经验修补
    - 客户端 `KibeModClient` 注册 NeoForge 原生 `IConfigScreenFactory`（`ConfigurationScreen`），原生兼容 `1foxy2/neo_mod_menu` 与 NeoForge 模组菜单；全量 16 项配置实时热生效，并补齐中英文 39 条 `kibe.configuration.*` 翻译键（`en_us.json` / `zh_cn.json` 256/256 对齐）；`remapJar --offline` 与字节码重映射校验全通过
