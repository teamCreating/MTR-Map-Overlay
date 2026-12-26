# MTR Map Overlay — MC 1.20 兼容分支

[Snapshot 开发构建（未经实机验收）](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/snapshot)

开发分支 `feat/atlas-surveyor-mc120` 保留版本号 **1.6.1**。已移植主线最新功能，主线仍支持 NeoForge/Fabric 1.21.1。

历史版本 [v1.5.3](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.5.3)，附件文件名标明 Minecraft、MTR 和加载器。[发布说明](docs/releases/v1.5.3.md)。

### 本开发分支的可选地图支持（Minecraft 1.20.1）

[Ember’s Atlas](https://modrinth.com/mod/embers-atlas) 和 [Antique Atlas 4](https://modrinth.com/mod/antique-atlas-4) 可在全屏地图中使用 MTR 图层、车站到站板和图层控制。[Surveyor](https://modrinth.com/mod/surveyor) 还可向其他前端提供车站地标。Forge 或 NeoForge 下使用 Surveyor 和 Antique Atlas 需要 Connector 和 Forgified Fabric API。多张地图共用 M 键时，请分别设置快捷键。

在 Antique Atlas 4 中，点击左侧红色铁路书签可管理图层。悬停车站可查看纸签，点击车站后选择「展开」可查看到站板。[查看实机截图](docs/validation/antique-atlas.md)。

请使用本分支的构建，已发布的 1.6.1 不包含这项功能。其他 Surveyor 地图前端仅显示车站标记。详见[测试版本和实机截图](docs/validation/atlas-surveyor.md)。

Atlas 兼容代码、Surveyor 车站适配和相关测试由 AI 工具 Codex 生成。兼容功能由 MTR Map Overlay 独立维护，遇到问题请向本项目反馈。

## 支持版本

| 组件 | 版本 |
| --- | --- |
| Minecraft | **1.20.1 / 1.20.4**；游戏运行需要 Java 17+，两版本使用独立 JAR |
| MTR | **4.0.5**（2026-09-30 核实的最新稳定 4.0.x）；必须匹配加载器 |
| 加载器 | Forge 47.x（1.20.1）/ 49.x（1.20.4），或 Fabric Loader 0.16.14 + 对应版本 Fabric API |
| 地图 | Xaero's World Map 1.45.0+；JourneyMap **6.0.6+（1.20.1）/ 5.10.0（1.20.4）**，均需匹配 MC 和加载器 |
| Xaero's Minimap | 可选；仅用于清理早期版本的旧航点 |

四个目标分别覆盖两种 MC 版本和两种加载器。每份 JAR 元数据严格匹配对应 MC 版本，要求 MTR >=4.0.5 且 <4.1；安装时需同时匹配 MC 版本和加载器。

## 1.5.3 站点到站板与扩展接口

点击站点固定旧式信息框，默认折叠，点击 **Expand** 查看 MTR/TSC 原生到站预测。默认英式 PIDS，`/mtrmap config pidsStyle british|european` 可切换并保存。统一[公共 API](docs/api/overlay-api-v1.md)提供站点预测、独立视图、已走/未用区段 dimmed 和导航 provider 入口；原生快照需客户端和服务端安装匹配版本。

本分支的 [Forge 1.20.4 单人回归](docs/validation/atlas-surveyor.md) 未复现 [1.5.3 测试中的快速启动断线](docs/validation/pids-and-dimmed-1.5.3.md)。

## 功能

- 1.5.2引入原生曲线/接头、轻铁0.7宽、Rail与高铁等宽、高铁彩白描边块及随缩放收细的共线带。
- 全图列车由TSC采集/下发，客户端只缓存、插值、按视口及三级缩放绘制抽象车厢；两地图共用悬停。全图能力需两端更新，无动态服务端能力仅附近回退。纯2D，车体悬停距离/ETA仍暂停。
- 保留主线的真实轨道、共线路线彩虹带、地图内车站/站台/车厂图标及悬停信息。
- Xaero / JourneyMap 全屏地图均支持轨道和路线开关，图标不进入普通航点列表。
- 服务端也安装同加载器的本模组时可同步全维度网络；仅客户端安装时使用 MTR 下发的附近数据。
- `/mtrmap config trainCars <true|false>` 控制车厢显示。
- `/mtrmap syncRoutes`、`syncLandmarks`、`mode station|platform|both` 和 `config` 命令保留。
- Forge 配置为 `config/mtrmap.toml`；Fabric 配置为 `config/mtrmap.properties`。

## 构建

构建 Gradle 使用 **JDK 21**，产物编译为 Java 17。Windows 命令：

```powershell
.\gradlew.bat build
.\fabric\gradlew.bat -p fabric build
.\gradlew.bat build "-Pminecraft_version=1.20.4"
.\fabric\gradlew.bat -p fabric build "-Pminecraft_version=1.20.4"
```

产物：

- `build/libs/CRTools-MTR-Map-Overlay-forge-mc1.20.1-1.6.1.jar`
- `fabric/build/libs/CRTools-MTR-Map-Overlay-fabric-mc1.20.1-1.6.1.jar`
- `build/mc1.20.4/libs/CRTools-MTR-Map-Overlay-forge-mc1.20.4-1.6.1.jar`
- `fabric/build/mc1.20.4/libs/CRTools-MTR-Map-Overlay-fabric-mc1.20.4-1.6.1.jar`

只安装对应加载器的一份 JAR。Forge 使用 Gradle 8.8 / ForgeGradle 6.0.54；Fabric 使用 Gradle 9.5.0 / Loom 1.17.21。JourneyMap 发布包内的 v2 API 会按原包校验、提取并重映射作为编译依赖，不打包进本模组。

四个构建都会运行共用测试。产物检查使用 `python tools/verify_artifacts.py` 及 `python tools/verify_artifacts.py --minecraft 1.20.4`。写入测试存档的生成器默认跳过；在明确需要生成存档时用 `-PmtrmapGenerateTestWorld=true` 启用。四目标各104项测试通过，新PIDS两地图开发环境回归及Forge49单人限制见[1.5.3验证](docs/validation/pids-and-dimmed-1.5.3.md)；旧1.5.1记录见[MC 1.20运行验证报告](docs/validation/mc120-runtime.md)；production JAR 启动及跨机器联机仍未验证。

1.20.4 的专用适配位于 `compat/mc1204/`，包含 Forge 49 网络、JourneyMap 5 插件及两平台地图按钮事件。在 JourneyMap 地图绘制后、工具栏绘制前叠加轨道与地标；复用共用数据、筛选、寻路及静态v8/独立动态v1协议。1.20.4 Fabric API 使用 0.97.3+1.20.4。JourneyMap 地标/存在性适配由 `gradle/minecraft-target.gradle` 从共用源码生成，避免复制数据处理逻辑。

完整功能、命令与源码说明见 [English README](README.md)。许可证和原作者署名保留于 [LICENSE](LICENSE)。
