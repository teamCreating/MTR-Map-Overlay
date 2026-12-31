<div align="center">
  <img src="src/main/resources/pack.png" alt="MTR Map Overlay logo" width="128" height="128">

  <h1>MTR Map Overlay</h1>

  <p>在全屏地图上直接绘制 Minecraft Transit Railway (MTR) 的轨道、彩色线路、贴轨实时列车、矢量地标与车站到站显示屏。</p>

  <p>
    <a href="README.md">English</a> &ensp;
    <a href="README.zh-CN.md">简体中文</a> &ensp;
    <a href="https://mtrmapoverlay.benli06.site/zh/">官网与文档</a> &ensp;
    <a href="https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.7.0">v1.7.0 正式版</a> &ensp;
    <a href="https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/snapshot">快照构建</a>
  </p>

  <p>
    <a href="https://modrinth.com/project/ZU7SzyH7"><img src="docs/assets/badges/modrinth-cozy.svg" alt="Available on Modrinth" height="56"></a>
    <a href="https://www.curseforge.com/minecraft/mc-mods/mtr-map-overlay"><img src="docs/assets/badges/curseforge-cozy.svg" alt="Available on CurseForge" height="56"></a>
  </p>

  <img src="docs/assets/screenshots/hero.webp" alt="MTR Map Overlay v1.7.0 Xaero 世界地图实机截图" width="960">
</div>

**MTR Map Overlay** 可将 [Minecraft Transit Railway (MTR)](https://github.com/Minecraft-Transit-Railway/Minecraft-Transit-Railway) 的交通网络直接渲染至 **Xaero's World Map（Xaero 的世界地图）**、**JourneyMap（旅行地图）**，并在 Minecraft **1.20.1 / 1.21.1** 上可选支持 [**Ember’s Atlas**](https://modrinth.com/mod/embers-atlas)、[**Antique Atlas 4**](https://modrinth.com/mod/antique-atlas-4) 以及 [**Surveyor**](https://modrinth.com/mod/surveyor) 车站标记。本模组直接读取 MTR 原生数据（不依赖 MTR Surveyor），支持显示物理铁轨、彩色运营线路、全缩放贴轨实时列车、高清矢量地标以及交互式车站 PIDS 到站看板。

**当前支持版本（`v1.7.0`）：** Minecraft **1.20.1 / 1.20.4**（Forge & Fabric）以及 **1.21.1 / 1.21.4**（NeoForge & Fabric）— 全系列共 8 个 JAR。

## 核心特性

| 地图模组 | 支持的叠加层功能 |
| :--- | :--- |
| **Xaero's World Map** | 物理铁轨、彩色线路带、贴轨多节实时列车、矢量车站/站台/车厂图标、宿主避让的 `Routes` / `Tracks` / `MTR ▾` 控件、统一浮动图层菜单，以及可固定的车站实时到站信息卡（PIDS）。 |
| **JourneyMap** | 全屏物理铁轨、共线彩色线路带、实时列车、矢量地标与车站信息板；工具栏提供原生的 `TRACKS`、`ROUTES` 与 `LAYERS` 三个开关按钮（兼容 JourneyMap 5 & 6）。 |
| **Ember’s Atlas** *(1.20.1 / 1.21.1)* | 全屏 MTR 轨道、并排彩色线路、贴轨实时列车、矢量地标、实时到站板，以及共用的 `Routes` / `Tracks` / `MTR ▾` 图层菜单。 |
| **Antique Atlas 4** *(1.20.1 / 1.21.1)* | 手绘古籍视觉风格：墨线轨道与随轨道距离锁定的枕木排线（远景自动隐藏）、印章式车站、木刻风格车厢、折纸风提示签、羊皮纸到站板，以及位于左侧书栏的红色铁路书签图层开关。 |
| **Surveyor** *(1.20.1 / 1.21.1)* | 向兼容的 Surveyor 前端（如 Hoofprint）共享车站标记（仅限车站图钉，悬停可看站名），并保留已有提供方的标记（如 `mtrsurveyor:train_station/`）。 |

- **可选 Atlas 与 Surveyor 支持（MC 1.20.1 / 1.21.1）**：在 **Antique Atlas 4** 中，打开左侧栏的红色铁路书签即可管理图层；悬停车站查看纸签提示，点击车站后选择「展开（Expand）」查看羊皮纸到站板。**Ember’s Atlas** 共用 `MTR ▾` 图层菜单。在 Forge 或 NeoForge 下使用 **Surveyor** 与 **Antique Atlas 4** 需要安装 **Sinytra Connector** 和 **Forgified Fabric API**（1.21.1 要求 NeoForge `21.1.262+`）；多张地图共用 `M` 键时请分别设置快捷键。详见 [Antique Atlas 实机截图](docs/validation/antique-atlas.md)与 [Atlas/Surveyor 测试记录](docs/validation/atlas-surveyor.md)。
  > *AI 辅助声明：* Atlas 兼容代码、Surveyor 车站适配和相关测试由 AI 工具（Codex）辅助生成。该兼容功能由 MTR Map Overlay 独立维护，遇到问题请向本项目反馈。

- **宿主避让控件与统一图层菜单**：Xaero 世界地图保留本地化的 `Routes` / `Tracks` / `MTR ▾` 按钮，默认停靠右上角（`top_right`）以避让 HowToGo `Map display` 与 Create 控件（可通过菜单或 `/mtrmap config hudDock` 切换至左侧 `left`）；JourneyMap 新增第 3 个原生 `LAYERS` 工具栏按钮。双地图共用浮动图层菜单，集中控制 8 项图层开关、PIDS 主题与停靠位置并即时保存。
- **重设计矢量地标与连续缩放分级**：采用高清矢量绘制车站圆环（最多 4 线分段换乘环，空站显示中空灰环，极远视野自动收束为微点）、路线色斜切站台停靠牌（近景 `>=1.50x` 短标识自动升级为带路线色条的紧凑号牌胶囊）与琥珀色车厂菱形；未与母站分离的重叠站台自动收纳直至放大显现，绝不挤占 Xaero 路径点、指南针或小地图。
- **共线并排与多制式区分**：多条线路共用同一段铁轨时，会以并排色带绘制而不会互相遮盖。轻轨采用 70% 标准宽度渲染；高铁则采用“线路色+白块”交替样式并带有连续外边框。
- **全缩放贴轨实时列车与状态诊断**：双端安装后，按约 4 Hz 同步当前维度全部列车，并在所有缩放倍率下沿轨道方向保持世界坐标比例的多节车厢编组。悬停车厢可查看车型、线路、终点站与编组节数；左下角深色状态胶囊（`MTR  All trains: N`）悬停可查看三行同步诊断提示。
- **交互式车站 PIDS 看板**：点击任意车站或站台可固定信息卡片，点击 **Expand（展开）** 查看实时到站倒计时。支持线路色块、规范化 `||`/`|` 名称、自适应列宽、`Terminating`/`Scheduled` 状态、静态终点回退、`…` 省略截断与 3px 滚动条，并可在图层菜单或通过 `/mtrmap config pidsStyle british|european` 切换英式（黑底琥珀字）与欧式（机场风格）主题。
- **纯客户端兼容**：若服务端未安装本模组，客户端依然可以利用 MTR 同步的周围区块数据正常渲染附近路网；在服务端安装本模组后即可解锁全图路网快照、全图实时列车与实时到站预测。

## 实机截图

<table>
  <tr>
    <td width="50%"><img src="docs/assets/screenshots/overview.webp" alt="全城路网俯瞰与全图 91 列实时列车" /><br /><sub><b>全城路网俯瞰</b> — 同屏呈现完整线网与全维度 91 列实时列车</sub></td>
    <td width="50%"><img src="docs/assets/screenshots/routes-and-tracks.webp" alt="物理铁轨与多线并排彩色走廊" /><br /><sub><b>铁轨与共线走廊</b> — 物理铁轨、并排路线色带、高铁虚线与贴轨车厢</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/assets/screenshots/pids-british.webp" alt="英式琥珀风格 PIDS 到站屏" /><br /><sub><b>英式 PIDS 风格</b> — 经典黑底琥珀字到站看板与线路色块</sub></td>
    <td width="50%"><img src="docs/assets/screenshots/pids-european.webp" alt="欧式机场风格 PIDS 到站屏" /><br /><sub><b>欧式 PIDS 风格</b> — 机场风格看板，支持自适应列宽与状态提示</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/assets/screenshots/layers-menu-topright.webp" alt="统一 MTR 图层菜单与右上角停靠" /><br /><sub><b>统一图层菜单</b> — 集中开关 8 项图层、PIDS 主题与停靠位置</sub></td>
    <td width="50%"><img src="docs/assets/screenshots/platform-details.webp" alt="近景站台编号胶囊与固定信息卡" /><br /><sub><b>近景矢量地标</b> — 紧凑站台编号胶囊与精准站台到站预测</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/assets/screenshots/antique-atlas-board.webp" alt="Antique Atlas 4 羊皮纸到站板与木刻风格列车" /><br /><sub><b>Antique Atlas 4 羊皮纸到站板</b> — 墨线轨道、木刻车厢与古籍风 PIDS</sub></td>
    <td width="50%"><img src="docs/assets/screenshots/antique-atlas-layers.webp" alt="Antique Atlas 4 左侧红色铁路书签与图层菜单" /><br /><sub><b>Antique Atlas 4 图层控制</b> — 左侧书栏红色铁路书签切换叠加图层</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/assets/screenshots/embers-atlas-board.webp" alt="Ember’s Atlas 全屏地图与实时到站板" /><br /><sub><b>Ember’s Atlas</b> — 共用 MTR 控件、实时列车与车站到站板</sub></td>
    <td width="50%"><img src="docs/assets/screenshots/surveyor-hoofprint.webp" alt="Hoofprint 中的 Surveyor 车站标记悬停效果" /><br /><sub><b>Surveyor 车站标记</b> — 在 Hoofprint 中悬停车站图钉查看站名</sub></td>
  </tr>
</table>

## v1.7.0 更新亮点

- **Ember’s Atlas（#34）**：在 Minecraft `1.20.1` 与 `1.21.1` 上提供完整的全屏 MTR 图层、实时列车、到站板与共用 `Routes` / `Tracks` / `MTR ▾` 控件。
- **Antique Atlas 4**：专属手绘古籍风格（墨线轨道与随轨道距离锁定的枕木排线、印章式车站、木刻车厢、折纸风提示签、羊皮纸到站板及左侧红色铁路书签），支持 `1.20.1` 与 `1.21.1`。
- **Surveyor（#35）**：向 Hoofprint 等 Surveyor 前端共享车站标记（仅图钉位置），并保留已有提供方标记。
- **Xaero 与 JourneyMap**：沿用原有界面与交互风格，继续覆盖 `1.20.1`、`1.20.4`、`1.21.1`、`1.21.4` 全系列共 8 个 JAR。

[阅读完整 v1.7.0 发布说明 →](docs/releases/v1.7.0.md) &ensp; [Antique Atlas 实机截图](docs/validation/antique-atlas.md) &ensp; [Atlas 与 Surveyor 测试记录](docs/validation/atlas-surveyor.md)

## 1.21.1 与 1.21.4 内置导航

本分支为 NeoForge 和 Fabric 加入导航。测试时请使用本 PR 的构建产物，已发布的 1.7.0 尚未包含这些改动。启动前移除独立版 `mtrnav` JAR，保留 `mtrnav-client.properties`、`mtrnav.properties`、个人与存档步行库以及[离线底图](docs/navigation-terrain.md)，无需迁移数据。

按 **N**、输入 `/mtrmap navigation` 或 `/mtrnav`，也可以从地图的图层菜单打开导航。优先使用上次打开的兼容地图。没有兼容地图时，沿用 Nav 的地形视图。在地图上选站或按名称搜索，点击方案预览线路，在行程详情里开始导航。拖动标题栏可移动侧栏，切换页面会保留位置。点 **−** 收起后仍可拖动。关闭地图后由 HUD 继续引导。

底部五个入口依次为换乘查询、车站到发、当前行程、步行换乘和 HUD 设置。到站提醒默认提前 9 分钟，可设为 1～60 分钟。数据过期或无法确认班次时会暂停提醒。服务端安装后可共享步行建议并由管理员审核。服务端查询使用个人步行数据前需先征得同意。服务端未安装匹配版本时，可用 MTR 客户端已有数据查询并手动引导。

内置导航可与第三方导航服务共存，接入方式见 [API 指南](docs/api/overlay-api-v1.md)。界面跟随 Minecraft 的语言设置。

## 环境要求与安装

| Minecraft | 加载器 (Loader) | Java | MTR 版本要求 | 兼容的地图模组 |
| :--- | :--- | :--- | :--- | :--- |
| **1.21.4** | NeoForge 21.4.x / Fabric (+ Fabric API) | 21 | `4.1.0-beta.2` | Xaero's World Map / JourneyMap `6.0.0-beta.47+` |
| **1.21.1** | NeoForge 21.1.x / Fabric (+ Fabric API) | 21 | `4.1.0-beta.2` | Xaero's World Map `1.45.0+` / JourneyMap `6.0.8+` / Ember’s Atlas / Antique Atlas 4 |
| **1.20.1** | Forge 47.x / Fabric (+ Fabric API) | 17+ | `>=4.0.5, <4.1` | Xaero's World Map `1.45.0+` / JourneyMap `6.0.6+` / Ember’s Atlas / Antique Atlas 4 |
| **1.20.4** | Forge 49.x / Fabric (+ Fabric API) | 17+ | `>=4.0.5, <4.1` | Xaero's World Map `1.45.0+` / JourneyMap `5.10.0` |

*注：无需安装 Xaero's Minimap（小地图）；若已安装，本模组仅会用它来清理早期版本遗留的 `[MTR]` 旧路径点。在 Forge 或 NeoForge 下使用 **Surveyor** 与 **Antique Atlas 4** 需安装 **Sinytra Connector** 和 **Forgified Fabric API**（1.21.1 要求 NeoForge `21.1.262+`）。多张地图共用 `M` 键时请分别设置快捷键。*

1. 前往 [Releases v1.7.0](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.7.0) 下载与你的 **MC 版本 + 加载器** 完全匹配的单个 JAR 文件，放入客户端 `.minecraft/mods` 目录（文件名中已标明对应的加载器与 MTR 版本）。
2. 安装对应版本的 **MTR**，Fabric 环境需额外安装 **Fabric API**。1.21.x 内置导航可在没有第三方地图的情况下使用。
3. *（可选但推荐）* 在服务端同样放入匹配的 **MTR Map Overlay** JAR 文件，以启用全维度路网同步、全图实时列车与车站到站看板。*（注意：新版 Mod ID 已统一为 `mtrmap`，升级前请删除旧版 `mtrsurveyor` 文件。）*
4. 进入游戏并打开全屏地图，可通过 `Routes` / `Tracks` / `MTR ▾`（Xaero 或 Ember’s Atlas）、左侧铁路书签（Antique Atlas 4）、`TRACKS` / `ROUTES` / `LAYERS`（JourneyMap）或客户端指令控制图层显示。

## 指令与配置

所有 `/mtrmap` 指令均在**客户端**注册，即使服务端未安装本模组也可正常使用：

| 指令 | 功能说明 |
| :--- | :--- |
| `/mtrmap syncRoutes` | 向服务端请求一次全维度路网快照（需服务端支持）。 |
| `/mtrmap syncLandmarks` | 刷新 JourneyMap 地标图层。 |
| `/mtrmap testMarker` | 在 JourneyMap 当前玩家位置生成一个测试标记。 |
| `/mtrmap mode station\|platform\|both` | 设置纯客户端模式下的地标回退显示粒度。 |
| `/mtrmap config enabled <true\|false>` | 启用或禁用整个地图叠加层。 |
| `/mtrmap config routeLines <true\|false>` | 显示或隐藏彩色运营线路。 |
| `/mtrmap config trackLines <true\|false>` | 显示或隐藏物理铁轨。 |
| `/mtrmap config trainCars <true\|false>` | 显示或隐藏实时列车图层（默认：`true`）。 |
| `/mtrmap config showStations <true\|false>` | 显示或隐藏车站图标。 |
| `/mtrmap config showPlatforms <true\|false>` | 显示或隐藏站台图标。 |
| `/mtrmap config showDepots <true\|false>` | 显示或隐藏车厂图标（默认：`false`）。 |
| `/mtrmap config pidsStyle [british\|european]` | 切换或查询车站 PIDS 显示屏主题（默认：`british`）。 |
| `/mtrmap config hudDock [top_right\|left]` | 切换或查询 Xaero 地图控件停靠位置（默认：`top_right`）。 |

**配置文件路径：**
- **NeoForge / Forge**：位于 `config/mtrmap.toml`（首次启动若检测到旧版 `mtrsurveyor.toml` 会自动迁移配置）。常规开关（`enabled`、`routeLinesEnabled`、`trackLinesEnabled`、`trainCarsEnabled`、`pidsStyle`、`hudDock`、`networkSync.*`）位于 `[general]` 分区，地标可见性开关（`showStationLandmarks`、`showPlatformLandmarks`、`showDepotLandmarks`、`showEmptyStation`、`showHiddenRoute`）位于 `[visibility]` 分区。
- **Fabric**：位于 `config/mtrmap.properties`。

## 从源码构建

需要 **Java 21** 工具链。`main` 主分支对应 **Minecraft 1.21.1** 与 **1.21.4**；如需构建 `1.20.1` 或 `1.20.4` 版本，请切换至 [`compat/mtr-4.0-mc-1.20`](https://github.com/teamCreating/MTR-Map-Overlay/tree/compat/mtr-4.0-mc-1.20) 分支。

| 构建目标 | Windows | macOS / Linux | 构建产物路径 |
| :--- | :--- | :--- | :--- |
| **NeoForge 1.21.1** | `.\gradlew.bat build` | `./gradlew build` | `build/libs/CRTools-MTR-Map-Overlay-1.7.0.jar` |
| **Fabric 1.21.1** | `.\fabric\gradlew.bat -p fabric build` | `./fabric/gradlew -p fabric build` | `fabric/build/libs/CRTools-MTR-Map-Overlay-fabric-1.7.0.jar` |
| **NeoForge 1.21.4** | `.\gradlew.bat build -Pminecraft_version=1.21.4` | `./gradlew build -Pminecraft_version=1.21.4` | `build/mc1.21.4/libs/CRTools-MTR-Map-Overlay-mc1.21.4-1.7.0.jar` |
| **Fabric 1.21.4** | `.\fabric\gradlew.bat -p fabric build -Pminecraft_version=1.21.4` | `./fabric/gradlew -p fabric build -Pminecraft_version=1.21.4` | `fabric/build/mc1.21.4/libs/CRTools-MTR-Map-Overlay-fabric-mc1.21.4-1.7.0.jar` |

## 常见问题排查 (Troubleshooting)

- **地图上只显示附近的车站和轨道**：将鼠标悬停在地图左下角的深色状态胶囊上，查看三行诊断提示（可区分全图同步、手动关闭 `networkSync.enabled` 回退、以及服务端未装本模组回退）。
- **Xaero 地图上没有任何线条**：请确认安装的是 **Xaero's World Map（世界地图）** 而非仅有小地图，在右上角 `MTR ▾` 菜单中确认总开关、`Routes` 与 `Tracks` 已勾选，并检查 `latest.log` 中是否输出了 `Path layer render hook into Xaero's World Map is active`。
- **小地图或游戏画面里没有路径点**：这是正常设计。所有图标仅绘制在全屏大地图上，避免遮挡日常游戏视野。
- **从旧版 `mtrsurveyor` 升级失败**：请先删掉 `mods` 文件夹里的旧版 `mtrsurveyor` JAR 包，切勿新旧混装。
- **Forge / NeoForge 下使用 Atlas 与 Surveyor**：需安装 **Sinytra Connector** 和 **Forgified Fabric API**（MC `1.21.1` 要求 NeoForge `21.1.262+`）；多款地图共用 `M` 键时请在按键设置中分别指定快捷键。
- **Forge 快速进入问题**：1.6.0/1.6.1 已修复 Forge 1.20.4 单人加载和 Forge 1.20.1 连接未装 Overlay 服务器的问题。若 Forge 1.20.1 启动器自动直连超时，可改用游戏内多人服务器列表连接；详情见 [v1.6.1 发布说明](docs/releases/v1.6.1.md) 和 [1.6.0 实机记录](docs/validation/release-1.6.0.md)。

## 支持开发

如果 MTR Map Overlay 对你的铁路建设有所帮助，欢迎通过 Ko-fi 或爱发电支持后续开发：

[![ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/Z8C424REOO)
<a href="https://afdian.com/a/benli06"><img src="docs/assets/badges/afdian.svg" alt="Support me on Afdian &ensp; 爱发电" height="30"></a>

## 开源协议与致谢

本项目采用 [MIT 协议](LICENSE) 开源。AmberFrost 的早期贡献版权声明保留于 [`LICENSE`](LICENSE) 及 Git 提交历史中，后续版本由 BenLi06 维护开发。
