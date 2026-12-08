# MTR Map Overlay

在 **Xaero's World Map（Xaero 的世界地图）** 与 **JourneyMap（旅行地图）** 中直接呈现你的 Minecraft Transit Railway (MTR) 路网：物理铁轨、多线并排彩色走廊、全缩放贴轨实时列车、高清矢量地标、统一图层菜单与原生站点 PIDS 到站屏。

查看最新稳定版 [**v1.6.1**](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.6.1)（8 个 JAR 覆盖 Minecraft **1.20.1**、**1.20.4**、**1.21.1** 与 **1.21.4**）。

![MTR Map Overlay v1.6.1 Xaero 世界地图主图](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/hero.webp)

## 看清整个铁路网络

- **物理铁轨与共线走廊**：直接采样 MTR 原生轨道曲线。多条线路共轨时并排绘制彩色带而不互相覆盖；轻轨为 70% 标准宽度，高铁采用带外框的彩白交替条纹样式。
- **全缩放贴轨实时列车**：双端安装后，按约 4 Hz 同步当前维度全部运行列车，在所有缩放层级下沿轨道方向保持世界坐标比例的多节车厢编组。悬停列车可查看车型、线路、终点站与编组节数；悬停左下角深色状态胶囊（`MTR · All trains: N`）可查看三行同步诊断提示。
- **矢量地标与连续分级缩放**：采用高清矢量绘制车站圆环、多线换乘分段色环（最多 4 线，空站显示中空灰环）、路线色斜切站台停靠牌（近景 `>=1.50x` 升级为带路线色条的紧凑号牌胶囊）与琥珀色车厂菱形，且仅绘制在全屏地图上，绝不挤占 Xaero 路径点、指南针或小地图；未与母站分离的重叠站台会自动收纳直至放大显现。

![全城路网俯瞰与全图 91 列实时列车](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/overview.webp)

![物理铁轨、多线并排走廊与贴轨多节列车](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/routes-and-tracks.webp)

## 统一图层菜单与双风格 PIDS 到站屏

- **宿主避让控件与共用浮层**：Xaero 保留本地化的 `Routes` / `Tracks` / `MTR ▾` 按钮（默认停靠右上角 `top_right` 避让 HowToGo 与 Create 控件，也可在菜单或通过 `/mtrmap config hudDock` 切换至左侧 `left`）；JourneyMap 新增原生第 3 个 `LAYERS` 工具栏按钮。双方共用浮动图层菜单，一键切换 8 项图层、PIDS 主题与停靠位置并即时保存。
- **交互式到站看板**：点击车站或站台图标固定信息卡片，点击 **Expand** 展开 MTR/TSC 原生实时到站预测。v1.6.1 新增线路色块、规范化 `||`/`|` 名称、自适应列宽、`Terminating`/`Scheduled` 状态、静态终点回退、`…` 省略截断与 3px 滚动条。
- **英式与欧式主题**：可在图层菜单中直接点击切换，或通过 `/mtrmap config pidsStyle british|european` 切换经典英式黑底琥珀字与欧式／机场风格。

![停靠于右上角的 MTR 统一图层菜单](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/layers-menu-topright.webp)

![经典英式黑底琥珀字 PIDS 到站屏](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/pids-british.webp)

![欧式机场风格 PIDS 到站屏](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/pids-european.webp)

![近景站台编号胶囊与固定到站信息卡](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/platform-details.webp)

## 导航扩展 API 与四语言界面

- **逐站可用性检查的 Navigate**：车站卡片会检查哪些已注册的第三方导航服务能处理当前车站，并在点击时再确认一次。Overlay 提供可视化图层与公共 API（`OverlayApi`），路线规划由第三方导航模组提供，详见[开发者 API 指南](https://github.com/teamCreating/MTR-Map-Overlay/blob/main/docs/api/overlay-api-v1.md)。
- **四语言界面**：地图控件、图层菜单、PIDS 看板、悬停提示与命令反馈跟随 Minecraft 语言设置（英文、简体中文、繁体中文、日语）；玩家自定义的站名与线路名保持原样。

![悬停查看车站与高铁列车编组详情](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/station-hover-hsr.webp)

## 兼容平台（v1.6.1 · 共 8 个 JAR）

| Minecraft | 加载器 | Java | MTR | 兼容地图模组 |
| --- | --- | --- | --- | --- |
| **1.21.4** | NeoForge 21.4.x / Fabric + Fabric API | 21 | `4.1.0-beta.2` | Xaero's World Map / JourneyMap `6.0.0-beta.47+` |
| **1.21.1** | NeoForge 21.1.x / Fabric + Fabric API | 21 | `4.1.0-beta.2` | Xaero's World Map `1.45.0+` / JourneyMap `6.0.8+` |
| **1.20.1** | Forge 47.x / Fabric + Fabric API | 17+ | `>=4.0.5, <4.1`（实测 `4.0.5`） | Xaero's World Map `1.45.0+` / JourneyMap `6.0.6+` |
| **1.20.4** | Forge 49.x / Fabric + Fabric API | 17+ | `>=4.0.5, <4.1`（实测 `4.0.5`） | Xaero's World Map `1.45.0+` / JourneyMap `5.10.0` |

请严格按你的 Minecraft 版本与加载器选择对应的单个 JAR（文件名包含已测试的 MTR 版本）。Fabric 需匹配 Fabric API；地图模组可任选其一或同时安装。

## 客户端与服务端安装

- **仅客户端**：客户端安装匹配的 Overlay JAR、MTR 与支持的全屏地图模组，即可显示玩家附近已加载的 MTR 路网。
- **客户端 + 服务端（推荐）**：在服务端同时安装匹配版本的 Overlay 与 MTR，即可解锁全维度完整路网快照、全图实时列车与原生站点 PIDS 到站屏。服务端无需安装地图模组。
- **常用控制**：可通过地图上的 `MTR ▾` / `LAYERS` 浮层直接切换开关，或使用 `/mtrmap config hudDock top_right|left`、`/mtrmap config pidsStyle british|european`、`/mtrmap config trainCars true|false`。

## 链接与支持

[官网与文档](https://mtrmapoverlay.benli06.site/zh/) · [源码与问题反馈](https://github.com/teamCreating/MTR-Map-Overlay) · [v1.6.1 发布说明](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.6.1)

欢迎通过 [Ko-fi](https://ko-fi.com/Z8C424REOO) 或[爱发电](https://afdian.com/a/benli06)支持开发。

本项目采用 MIT 许可证，保留原作者版权声明，为 Minecraft Transit Railway 独立开发。
