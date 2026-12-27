# MTR Map Overlay

把你的 Minecraft Transit Railway (MTR) 铁路网直接渲染进 **Xaero's World Map**、**JourneyMap**，并在 Minecraft **1.20.1 / 1.21.1** 上可选支持 **Ember's Atlas**、**Antique Atlas 4** 与 **Surveyor** 车站标记：物理铁轨、多线并排彩色走廊、全缩放贴轨实时列车、高清矢量地标、统一图层菜单与原生 PIDS 到站屏。

查看最新正式版 [**v1.7.0**](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.7.0)（共 8 个 JAR，完整覆盖 Minecraft **1.20.1**、**1.20.4**、**1.21.1** 与 **1.21.4**）。

![MTR Map Overlay v1.7.0 Xaero 世界地图实机截图](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/hero.webp)

## v1.7.0 新增：Ember's Atlas、Antique Atlas 4 与 Surveyor（MC 1.20.1 / 1.21.1）

- **Ember's Atlas（#34）**：全屏渲染 MTR 轨道、并排彩色线路、矢量地标、贴轨实时列车与实时到站看板，共用 `Routes` / `Tracks` / `MTR ▾` 控件与图层菜单。
- **Antique Atlas 4**：专属手绘古籍视觉风格，包含墨线轨道与随轨道距离锁定的枕木排线（远景自动隐藏）、印章式车站、木刻风格车厢、折纸风提示签、羊皮纸到站板，以及位于左侧栏的红色铁路书签图层开关。点击车站后选择 **Expand（展开）** 即可查看到站板。
- **Surveyor（#35）**：向兼容的 Surveyor 前端（如 Hoofprint）共享车站标记（**仅限车站图钉**，悬停可查看站名），同时保留已有提供方的标记（例如 `mtrsurveyor:train_station/`）。
- **Forge / NeoForge 前置要求**：在 Forge 或 NeoForge 上使用 **Surveyor** 与 **Antique Atlas 4** 需要安装 **Sinytra Connector** 和 **Forgified Fabric API**（MC `1.21.1` 要求 NeoForge `21.1.262+`）。若多款地图共用 `M` 键，请在按键设置中分别指定快捷键。

> **AI 辅助声明：** Atlas 兼容代码、Surveyor 车站适配和相关测试由 AI 工具（Codex）辅助生成。该兼容功能由 MTR Map Overlay 独立维护，遇到问题请向本项目反馈。

![Antique Atlas 4 羊皮纸到站板与木刻风格列车](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/antique-atlas-board.webp)

![Antique Atlas 4 左侧红色铁路书签与图层菜单](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/antique-atlas-layers.webp)

![Ember's Atlas 全屏地图与实时到站板](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/embers-atlas-board.webp)

![Hoofprint 中的 Surveyor 车站标记悬停效果](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/surveyor-hoofprint.webp)

## 看见你的完整铁路网

- **物理铁轨与共线走廊**：直接采样 MTR 真实轨道几何。多条线路共线时并排绘制彩色带宽不重叠；轻轨采用 70% 标准宽度，高铁采用“线路色 + 白块”交替样式并带有连续外边框。
- **全缩放贴轨实时列车**：双端安装后，以约 4 Hz 同步当前维度全部列车，在任意缩放倍率下保持沿轨道贴合的完整多节车厢编组。悬停车厢可查看车型、线路、终点站与编组节数；左下角深色状态胶囊（`MTR · All trains: N`）悬停可查看同步诊断。
- **高清矢量地标与分级缩放**：程序化绘制矢量车站圆环（最多 4 线分段换乘环，空站为中空灰环）、路线色斜切站台停靠牌（近景 `>=1.50x` 短标识升级为紧凑号牌胶囊）与琥珀色车厂菱形，且仅绘制在全屏地图上，绝不挤占 Xaero 路径点、指南针或小地图；未与母站分离的重叠站台会自动收纳直至放大显现。

![全城路网俯瞰与全图 91 列实时列车](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/overview.webp)

![物理铁轨、多线并排走廊与贴轨多节列车](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/routes-and-tracks.webp)

## 统一图层菜单与双风格 PIDS 到站屏

- **宿主避让控件与共用浮层**：Xaero 与 Ember's Atlas 提供本地化的 `Routes` / `Tracks` / `MTR ▾` 按钮（Xaero 默认停靠右上角 `top_right` 避让 HowToGo 与 Create 控件，也可在菜单或通过 `/mtrmap config hudDock` 切换至左侧 `left`）；JourneyMap 新增原生第 3 个 `LAYERS` 工具栏按钮；Antique Atlas 4 在左侧栏提供红色铁路书签。所有地图共用 8 项图层开关、PIDS 主题与停靠位置设置并即时保存。
- **交互式到站看板**：点击车站或站台图标固定信息卡片，点击 **Expand** 展开 MTR/TSC 原生实时到站预测。支持线路色块、规范化 `||`/`|` 名称、自适应列宽、`Terminating`/`Scheduled` 状态、静态终点回退、`…` 省略截断与 3px 滚动条。
- **英式与欧式主题（Antique Atlas 为羊皮纸风格）**：可在图层菜单中直接点击切换，或通过 `/mtrmap config pidsStyle british|european` 切换经典英式黑底琥珀字与欧式／机场风格。

![停靠于右上角的 MTR 统一图层菜单](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/layers-menu-topright.webp)

![经典英式黑底琥珀字 PIDS 到站屏](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/pids-british.webp)

![欧式机场风格 PIDS 到站屏](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/pids-european.webp)

![近景站台编号胶囊与固定到站信息卡](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/platform-details.webp)

## 导航扩展 API 与四语言界面

- **逐站可用性检查的 Navigate**：车站卡片会检查哪些已注册的第三方导航服务能处理当前车站，并在点击时再确认一次。Overlay 提供可视化图层与公共 API（`OverlayApi`），路线规划由第三方导航模组提供，详见[开发者 API 指南](https://github.com/teamCreating/MTR-Map-Overlay/blob/main/docs/api/overlay-api-v1.md)。
- **四语言界面**：地图控件、图层菜单、PIDS 看板、悬停提示与命令反馈跟随 Minecraft 语言设置（英文、简体中文、繁体中文、日语）；玩家自定义的站名与线路名保持原样。

![悬停查看车站与高铁列车编组详情](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/station-hover-hsr.webp)

## 兼容平台（v1.7.0 · 共 8 个 JAR）

| Minecraft | 加载器 | Java | MTR | 兼容地图模组 |
| --- | --- | --- | --- | --- |
| **1.21.4** | NeoForge 21.4.x / Fabric + Fabric API | 21 | `4.1.0-beta.2` | Xaero's World Map / JourneyMap `6.0.0-beta.47+` |
| **1.21.1** | NeoForge 21.1.x（使用 Forgified Fabric API 需 `21.1.262+`）/ Fabric + Fabric API | 21 | `4.1.0-beta.2` | Xaero's World Map `1.45.0+` / JourneyMap `6.0.8+` / **Ember's Atlas** `1.2.1` / **Antique Atlas 4** `3.1.2` + **Surveyor** `1.2.4` |
| **1.20.1** | Forge 47.x / Fabric + Fabric API | 17+ | `>=4.0.5, <4.1`（实测 `4.0.5`） | Xaero's World Map `1.45.0+` / JourneyMap `6.0.6+` / **Ember's Atlas** / **Antique Atlas 4** + **Surveyor** |
| **1.20.4** | Forge 49.x / Fabric + Fabric API | 17+ | `>=4.0.5, <4.1`（实测 `4.0.5`） | Xaero's World Map `1.45.0+` / JourneyMap `5.10.0` |

请严格按你的 Minecraft 版本与加载器选择对应的单个 JAR（文件名包含已测试的 MTR 版本）。Fabric 需匹配 Fabric API；地图模组可任选其一或同时安装。在 Forge 或 NeoForge 上使用 Surveyor 与 Antique Atlas 4 需安装 **Sinytra Connector** 和 **Forgified Fabric API**。

## 客户端与服务端安装

- **仅客户端**：客户端安装匹配的 Overlay JAR、MTR 与支持的全屏地图模组，即可显示玩家附近已加载的 MTR 路网。
- **客户端 + 服务端（推荐）**：在服务端同时安装匹配版本的 Overlay 与 MTR，即可解锁全维度完整路网快照、全图实时列车与原生站点 PIDS 到站屏。服务端无需安装地图模组。
- **常用控制**：可通过地图上的 `MTR ▾` / `LAYERS` 浮层或 Antique Atlas 左侧铁路书签直接切换开关，或使用 `/mtrmap config hudDock top_right|left`、`/mtrmap config pidsStyle british|european`、`/mtrmap config trainCars true|false`。

## 链接与支持

[官网与文档](https://mtrmapoverlay.benli06.site/zh/) · [源码与问题反馈](https://github.com/teamCreating/MTR-Map-Overlay) · [v1.7.0 发布说明](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.7.0)

欢迎通过 [Ko-fi](https://ko-fi.com/Z8C424REOO) 或[爱发电](https://afdian.com/a/benli06)支持开发。

本项目采用 MIT 许可证，保留原作者版权声明，为 Minecraft Transit Railway 独立开发。
