# Kibe (NeoForge 1.21.1)

[中文](#中文简介) | [English](#english)

---

## 中文简介

适用于 **Minecraft 1.21.1 (NeoForge)** 的 **Kibe** 原生移植与重构版本。本仓库为独立维护的源码仓库，保留上游 **Mozilla Public License 2.0 (MPL-2.0)** 协议与原作者署名。

### 相对上游的主要改动
- **100% 原生 NeoForge 1.21.1 迁移**：彻底移除 Forgified Fabric API 依赖，事件、配置（`ModConfigSpec`）、能力系统（Capabilities）与客户端隔离全部迁移至原生 NeoForge 实现。
- **Mixin 精简与客户端优化**：Mixin 数量从 34 个精简至 23 个，优化客户端渲染性能、模型、界面及本地化资源。
- **安全与 Bug 修复审计**：修复 `Cooler` 冷却/消耗绕过、只读 `TankBlockItem` 能力修改等物品消耗与模组钩子问题。

### 功能列表
完整功能列表见 [FEATURES.md](FEATURES.md)。

### 依赖
- `Minecraft 1.21.1`
- `NeoForge`
- `Curios`（可选/兼容）

### 原作者与原模组链接
- 原版作者：**D4rkness_King**（`lucaargolo`）
- 原模组仓库：[GitHub - lucaargolo/kibe](https://github.com/lucaargolo/kibe)
- 发布页面：[CurseForge](https://www.curseforge.com/minecraft/mc-mods/kibe) | [Modrinth](https://modrinth.com/mod/kibe)
- 本仓库仅包含 NeoForge 1.21.1 原生移植与维护修改。

### 构建方式
```powershell
.\gradlew.bat build
```

### 许可证
本项目遵循 **Mozilla Public License 2.0 (MPL-2.0)** 协议，详见 [LICENSE](LICENSE)。

---

## English

A native **NeoForge 1.21.1** port and refactor of **Kibe**. This is a standalone repository retaining the original **Mozilla Public License 2.0 (MPL-2.0)** license and upstream copyright attribution.

### Key Modifications (vs. Upstream)
- **100% Native NeoForge 1.21.1 Migration**: Completely removed Forgified Fabric API and migrated events, configs (`ModConfigSpec`), capabilities, and client isolation to native NeoForge APIs.
- **Mixin Reduction & Client Optimizations**: Reduced mixins from 34 to 23, optimized client FPS, fixed renderers/models/screens, and synced localization & assets.
- **Audit & Bug Fixes**: Fixed `Cooler` `finishUsing`/cooldown bypass, read-only `TankBlockItem` capability mutation, and audited item consumption & mod-hook paths.

### Features
See [FEATURES.md](FEATURES.md) for the complete list of features.

### Dependencies
- `Minecraft 1.21.1`
- `NeoForge`
- `Curios` (optional/compat)

### Credits & Original Mod Links
- Original author: **D4rkness_King** (`lucaargolo`)
- Original repository: [GitHub - lucaargolo/kibe](https://github.com/lucaargolo/kibe)
- Download pages: [CurseForge](https://www.curseforge.com/minecraft/mc-mods/kibe) | [Modrinth](https://modrinth.com/mod/kibe)
- Maintained as a native NeoForge 1.21.1 port in this repository.

### Build & Run
```powershell
.\gradlew.bat build
```

### License
Licensed under the **Mozilla Public License 2.0 (MPL-2.0)**. See [LICENSE](LICENSE) for details.
