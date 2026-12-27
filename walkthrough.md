# walkthrough.md — MTR Map Overlay 开发全导览

> 面向接手本项目的开发者或 AI agent。读完这一篇，你应当能独立完成构建、测试、排错和二次开发。
> **开始任何工作前，请先阅读 [AGENTS.md](AGENTS.md)（多 agent 协作协议）。**

## 1. 项目是什么

MTR Map Overlay 是一个 **Minecraft 1.21.1 NeoForge / Fabric 双平台 mod**，把
[Minecraft Transit Railway (MTR) 4.x](https://github.com/Minecraft-Transit-Railway/Minecraft-Transit-Railway)
的交通网络呈现在 [Xaero's World Map](https://modrinth.com/mod/xaeros-world-map) 上（对标 Create 6.0 的列车地图体验），并在地图图层直接绘制站点/站台图标。

核心能力（v1.2.0）：

| 能力 | 说明 | 生效条件 |
|---|---|---|
| 地图地标 | 服务端全量站点/站台/车辆段 → 全屏地图小图标；不创建正常 waypoint | Xaero World Map 或 JourneyMap |
| 路线层 | 每条 MTR 路线一条着色折线（环线自动闭合），悬浮显示站名→终点站 | 客户端装 Xaero's World Map |
| 轨道层 | 沿真实轨道几何（含弧线/坡度）采样的暗色底层线 | 同上 |
| 全网同步 | 服务端把整张轨道网+路线快照分块推给客户端，任意维度全景显示 | **服务端也装本 mod** |
| 纯客户端回退 | 无服务端组件时，自动退回 MTR 客户端半径数据（渲染距离内） | 无 |

## 2. 平台与依赖（不要凭记忆改版本，改前查 Modrinth API）

| 依赖 | 版本 | Gradle 坐标（Modrinth maven） |
|---|---|---|
| Minecraft | 1.21.1 | — |
| NeoForge | 21.1.249 | ModDevGradle `neoForge { version }` |
| MTR | 4.1.0-beta.2 | `maven.modrinth:minecraft-transit-railway:NEOFORGE-4.1.0-beta.2+1.21.1`（compileOnly） |
| Xaero's World Map | 1.45.0+ | `maven.modrinth:xaeros-world-map:neoforge-1.21.1-1.45.0`（compileOnly） |
| Xaero's Minimap | 26.4.2+ | `maven.modrinth:xaeros-minimap:neoforge-1.21.1-26.4.2`（compileOnly） |

- 构建：Gradle 8.8 + **JDK 21**（`gradle.properties` 的 `org.gradle.java.home` 指向本机路径，换机器要改）。
- 历史：项目 2026-09-05 从 Forge 1.20.1 整体移植到 NeoForge 1.21.1；2026-09-23 新增 Fabric 并行构建。旧 Forge 1.20.1 代码只在 git 历史里（`77121f5` 之前），不能移除现有 NeoForge 支持。
- **MTR 4.1 包名注意**：mod 侧类在 `org.mtr.client.*`（不是 4.0 的 `org.mtr.mod.client.*`），入口类 `org.mtr.MTR`（持有 `private static Main main`）。mtr-core 层（`org.mtr.core.data.*`、`org.mtr.core.simulation.Simulator`）未变。

## 3. 目录结构

```
src/main/java/io/github/teamcreating/mtrmap/
├── MTRMap.java            # @Mod 入口：mod 总线/游戏总线注册、配置注册
├── CommandRegistration.java    # /mtrmap 客户端命令树
├── MTRDataSummary.java         # 车站→路线 摘要（地图图标 hover 信息用）
├── config/MTRMapConfig.java   # ModConfigSpec（TOML）
├── integration/
│   ├── xaero/XaeroRouteRenderer.java  # 路线、轨道与地图内地标图标
│   └── journeymap/             # JourneyMap 全屏地图 MarkerOverlay
├── mapdata/
│   ├── MapRoute.java           # 路线渲染 DTO（站点折线+名称）
│   ├── MapTrack.java           # 轨道折线 DTO
│   ├── MapDataCache.java       # 维度→渲染数据缓存（服务端快照优先，客户端回退）
│   └── TrackSampler.java       # RailMath 采样（客户端/服务端共用）
├── mixin/
│   ├── XaeroMixinPlugin.java   # 条件加载：Xaero 不在场时跳过 xaero mixins
│   ├── MainAccessorMixin.java  # @Accessor Main.simulators（服务端全网数据入口）
│   ├── MTRAccessorMixin.java   # @Accessor org.mtr.MTR.main（静态字段）
│   ├── MTRSimulatorMixin.java  # Simulator.sync 钩子（当前为空操作，留作扩展点）
│   └── client/
│       ├── MinecraftClientDataMixin.java  # MTR 客户端数据同步 → 刷新地图 overlay 缓存
│       ├── ClientCommonListenerAccessor.java # 读 NeoForge ConnectionType
│       └── xaero/
│           ├── XaeroWorldMapAccessor.java # GuiMap.cameraX/cameraZ/scale/mapProcessor
│           └── XaeroWorldMapMixin.java    # 注入 GuiMap.render 尾部画路径层
└── network/
    ├── MTRNetwork.java             # RegisterPayloadHandlersEvent 注册
    ├── RequestNetworkSync.java     # C2S 请求快照
    ├── NetworkSyncChunk.java       # S2C 分块传输 + 二进制编解码（含 PendingDimension）
    ├── ServerNetworkCollector.java # 服务端采集（Simulator 线程上读取，分块发送）
    └── ClientNetworkSync.java      # 客户端请求调度/重组/缓存写入
src/main/resources/
├── META-INF/neoforge.mods.toml # mod 元数据 + 依赖 + mixin 注册
└── mtrmap.mixins.json     # mixin 清单（plugin: XaeroMixinPlugin）
```

## 4. 运行时架构（数据流）

### 4.1 路径层渲染（每帧）

```
Xaero GuiMap.render
  └─(mixin@INVOKE blit)→ XaeroRouteRenderer.onRender
      ├─ 读 cameraX/Z/scale/mapProcessor（Accessor）→ 变换 PoseStack（屏幕中心→地图比例→相机偏移）
      ├─ 解析当前查看维度 → key = "namespace/path"（⚠️ MTR 世界 id 用斜杠不是冒号）
      ├─ MapDataCache.get(dim)：
      │    ① SERVER_DATA（全网快照，服务端装了本 mod 才有）
      │    ② 回退：MinecraftClientData（只有玩家周围 renderDistance×16 格的数据！）
      ├─ 画轨道层（MapTrack 折线，1.25px 暗灰）→ 画路线层（MapRoute，3px 线+站点方帽）
      ├─ RenderSystem.disableCull + endBatch(RenderType.gui())  # 立即落盘，防后续批处理剔除
      ├─ ROUTES/TRACKS 开关按钮（写配置，持久化）
      └─ 鼠标反投影 → 世界坐标 → 最近站点/线段 → 悬停 tooltip
```

### 4.2 全网同步（方案 C，对标 Create TrainMapSync）

```
客户端 LoggingIn → +3s / 每 refreshIntervalSeconds / /mtrmap syncRoutes
  → 检查 ConnectionType == NEOFORGE（否则退避 10 分钟，走纯客户端回退）
  → PacketDistributor.sendToServer(RequestNetworkSync)
服务端：ctx.enqueueWork(服务器线程) → 对每个 Simulator：
  simulator.run(() -> collect(...))   # 在 MTR 模拟器线程上读数据，避免竞态
    routes: Route.getRoutePlatforms() → 站点坐标/名称/自定义终点 + color/circular
    rails:  TrackSampler.sample → RailMath.getPosition 每 8 格采样（≤256 点/轨）
  → server.execute(发送) → 200KB/块 → NetworkSyncChunk{transferId,index,total,data}
客户端：按 transferId 重组 → NetworkSyncChunk.readDimensionList
  → MapDataCache.putServerData(dim, DimensionData)
渲染器发现 SERVER_DATA 命中即用全网数据（含玩家没去过的区域）。
```

### 4.3 地图内地标

协议 v5 的 `MapLandmark` 随全网快照进入 `MapDataCache`。Xaero 在 `GuiMap` overlay 中直接绘制固定像素大小的站点/站台图标；JourneyMap 使用仅限 `Fullscreen` 的 `MarkerOverlay`。两者都不创建正常 waypoint。纯客户端模式从 MTR 半径数据临时生成附近地标。

## 5. 关键设计决策（为什么这样做）

1. **mixin 而非官方 API**：Xaero 双图闭源且无 overlay API，社区（含 Create 本体）都是 mixin 进 `xaero.map.gui.GuiMap`。注入点是 render 尾部的 `GuiGraphics.blit(RL,IIIIII)` INVOKE——与 Create 的 `XaeroFullscreenMapMixin` 相同，1.45.0 实测命中。
2. **`require = 0`**：Xaero 升级若移动内部结构，注入静默跳过而不是崩溃。配套诊断：MixinPlugin 打日志 + 首帧渲染成功打 `Path layer render hook ... is active`（看不到这行 = mixin 没生效）。**不要改回 require=1**，会让不兼容版本直接崩。
3. **为什么必须做服务端同步**：MTR 客户端数据同步带半径过滤（`InitClient` 用 `renderDistance*16` 作 `DataRequest` 半径；`DataRequest.getData` 里 `station.inArea`/`rail.closeTo` 过滤）。纯客户端永远拿不到全网。
4. **服务端读数据必须在 Simulator 线程**：`simulator.run(Runnable)` 入队，采集完再 `server.execute` 发包。直接在服务器线程读会与模拟竞态。
5. **维度 key 格式是 `namespace/path`**：MTR `Init.getWorldId` 用斜杠（`minecraft/overworld`），而 `ResourceLocation.toString()` 是冒号——曾经因此 key 对不上（已在渲染端统一）。新增维度相关代码时警惕。
6. **payload 双侧 `optional()`**：即使目标服务器是 NeoForge 但没装本 mod，发送也不会踢人；配合客户端经验性退避（30s 重试直到首包，失败退避 10 分钟）。
7. **Xaero 界面上的图层顺序**：注入点在地图瓦片之后；路线/轨道先绘制，地图内地标图标再绘制，保证图标位于线路上方。

## 6. 开发与构建

```bash
# 环境：JDK 21（gradle.properties 指定 java.home），Gradle wrapper 8.8
./gradlew build            # 出包 build/libs/CRTools-MTR-Map-Overlay-<ver>.jar
./gradlew compileJava      # 只编译（快）
./gradlew runClient        # 开发客户端
./gradlew runClient -Pquickplay=TestWorld   # 直接进入 run/saves/TestWorld 世界
./gradlew runServer        # 开发服务器（游戏目录 run-server/）

# Fabric 使用独立的 Loom / Gradle wrapper，版本号读取仓库根目录 gradle.properties
./fabric/gradlew -p fabric build   # 出包 fabric/build/libs/CRTools-MTR-Map-Overlay-fabric-<ver>.jar
```

测试环境准备（本仓库 `run/mods/` 已就绪，换机器需重新下载）：

1. 下载 MTR（neoforge 4.1.0-beta.2+1.21.1）、Xaero 双图 jar 放入 `run/mods/`（和 `run-server/mods/`）。
2. `run/options.txt` 首行加 `onboardAccessibility:false`——否则首次启动卡在无障碍引导页，quickplay 不会执行。
3. 测试世界 `run/saves/TestWorld` 由 `run-server` 生成后拷贝而来（超平坦、和平难度、allowCommands=1；level.dat 是 NBT，改配置用 python gzip+NBT 补丁）。

## 7. 测试清单（每次大改后过一遍）

启动 `runClient -Pquickplay=TestWorld`，对照 `run/logs/latest.log`：

| # | 检查点 | 期望日志（Grep 关键字） |
|---|---|---|
| 1 | mod 加载 | `MTR Map Overlay 1.4.5 (mtrmap)` |
| 2 | Xaero 检测 | `Xaero's World Map detected - map path layer mixins will be applied` |
| 3 | mixin 应用 | `Applied XaeroWorldMapMixin to GuiMap` |
| 4 | payload 注册 | `Full-network sync payloads registered (protocol 5)` |
| 5 | 进世界 | `Dev joined the game` |
| 6 | 服务端发送 | `Sent full-network snapshot for minecraft/overworld to Dev` |
| 7 | 客户端入库 | `Full-network snapshot applied for minecraft/overworld` |
| 8 | **渲染钩子**（按 M 打开地图） | `Path layer render hook into Xaero's World Map is active` |
| 9 | 视觉 | 地图左上角 ROUTES/TRACKS 开关可见；有数据时路线线/轨道线出现 |

自动化提示：如果测试环境的键盘注入不可靠（无头/远程桌面场景），可临时在
`ClientNetworkSync.onClientTick` 里程序化触发 Xaero 的地图键：
`xaero.map.controls.ControlsRegister.keyOpenMap`（public static KeyMapping，`setDown(true)` + `KeyMapping.click(key)`）。
debugLog 开启时每 3 秒会输出 `screen-trace: <当前 Screen>`，可用于确认地图是否真的打开了。

## 8. 排错手册（实战踩过的坑）

| 症状 | 原因 | 处理 |
|---|---|---|
| 地图上什么都不画 | mixin 未命中（Xaero 升级移动了内部结构） | grep 日志确认无 `Path layer render hook`；javap 检查新版 GuiMap 的 render/blit 签名；改 mixin 描述符 |
| 路线只在玩家附近出现 | 没装服务端组件，走了客户端回退（MTR 数据半径限制） | 预期行为；装服务端后看 `Sent full-network snapshot` |
| 全网同步无响应 | 服务器不是 NeoForge / 未装本 mod | 客户端已自动退避 10 分钟；`debugLog=true` 看 `Snapshot request failed` |
| quickplay 停在标题屏 | `onboardAccessibility:true`（全新 run 目录） | options.txt 设 false |
| 维度对不上、数据不显示 | 维度 key 冒号/斜杠混淆 | 统一用 MTR 的 `namespace/path` 格式 |
| 客户端被服务器踢出 payload 错误 | payload 未注册 optional() | 检查 MTRNetwork 注册两侧都在 |
| 编译报 `org.mtr.mod.*` 不存在 | 用了 MTR 4.0 的旧包名 | 改 `org.mtr.client.*` / `org.mtr.MTR` |
| gradle 报 JDK 版本错 | java.home 指向不存在路径 | 改 gradle.properties |

## 9. 发布流程

1. 改 `gradle.properties` 的 `mod_version`（默认只增加 patch 位；minor 位仅在用户明确要求时增加）。
2. 更新 `RELEASE_NOTES.md`（新版本小节置顶）与 `README.md`（功能/依赖表）。
3. `./gradlew build` 与 `./fabric/gradlew -p fabric build` → 分别验证 `build/libs/`、`fabric/build/libs/` 的 JAR。
4. **每完成一个逻辑步骤就 commit & push**（本项目的既定约定），commit message 说明动机与验证方式。
5. 打 tag（历史上有 `V1.0.0`/`v1.0.1` 先例）。

## 10. 参考实现与资料

- **Create 6.0 列车地图**（本项目的对标与模板）：`CreateMod/src/main/java/com/simibubi/create/compat/trainmap/`（XaeroTrainMap / TrainMapManager / TrainMapRenderer / TrainMapSync）。
- 反编译参考：`trainmap_decomp/`（Create trainmap + Xaero GuiMap 1.40.x）、`xaero_extracted/`（旧版 Xaero jar 展开）——仅本地参考，已加入 .gitignore。
- MTR 4.1 jar：`run/mods/MTR-neoforge-4.1.0-beta.2+1.21.1.jar`（110MB fat jar，javap 分析 API 用）。
- 上游issue：Create #9590（Xaero 上图层顺序问题，本项目同样存在、同样接受）。

## 11. 已知限制 / 未来方向

- 只渲染 TRAIN 模式轨道（船/缆车轨道未画）。
- 列车实时位置未上地图（客户端 `MinecraftClientData.vehicles` 已有数据，低成本可加）。
- 洞穴图层（cave layers）下路径线悬浮显示，与 Create 行为一致，暂无解。
- 路线层画的是站台顺序折线，不沿轨道走线（轨道层负责真实几何；路线沿轨需要图上寻路，工程量大）。


## [2026-11-11T01:17:23+08:00] Codex — HowToGo and localization work claimed

- Inspect the actual HowToGo API and artifact before choosing an adapter; keep navigation optional and avoid reconstructing another mod's internals.
- Extend Navigate availability per selected station/world, disable unavailable actions, and preserve existing consumers.
- Audit visible text and supply matching English, Simplified Chinese, Traditional Chinese, and Japanese resources. Validate both loader builds and focused integration behavior; record precise runtime limits.


## [2026-11-11T01:21:17+08:00] Codex — Per-target Navigate availability

- Added an optional four-argument registration overload with a cheap availability predicate. Existing three-argument consumers remain compatible; older implementations explicitly reject the new optional overload.
- Extracted the client-thread navigation registry so unavailable, closed, replaced or failing providers cannot be invoked. Checks run while rendering choices and again on click; provider failures are isolated and logged once per owner.
- Overlay validates the current catalog epoch and selected station before offering providers. Empty choices dim Navigate and dismiss an obsolete provider menu.
- Validation: NeoForge build and all unit tests passed, including availability changes between render/click, stale registrations, missing optional classes, and multiple providers. Version remains 1.5.3.


## [2026-11-11T01:25:55+08:00] Codex — Optional HowToGo destination handoff

- Added an optional adapter using public `Destination(String,int,int,int,String)` and `Navigation.setTarget(Destination)` entry points. Reflection stays at the optional class boundary; no private fields, fake passengers, road edits, or copied routing implementation.
- Offer the adapter only for finite block coordinates in the player's current dimension. An explicit Navigate click passes the actual catalog station name/position to HowToGo using its configured travel mode, then closes the map for its normal navigation HUD.
- Added a SHA256-pinned download helper for published HowToGo NeoForge 0.2.1 (CurseForge file 9082013). Offline tests inspect genuine class-file signatures without fabricating Minecraft stubs; destination execution is reserved for the real client check.
- Validation: NeoForge build/unit suite and Fabric build passed. Mod version remains 1.5.3; no HowToGo classes or JAR are bundled. Game handoff verification will be recorded separately.


## [2026-11-11T01:32:33+08:00] Codex — Complete four-language UI resources

- English remains the resource fallback; the game's selected language controls Simplified Chinese, Traditional Chinese and Japanese. All four catalogs contain the same 100 keys, with matching formatting placeholders and no duplicate entries.
- Localized command feedback on both loaders, map tooltips, JourneyMap toolbar text, PIDS style names, and diagnostic marker text. Xaero buttons now sample only the language-neutral icon from the old texture and draw translated labels. Station/route names remain user-owned data.
- Replaced English-string parsing for diagnostic success with a typed marker result. A not-yet-ready JourneyMap API or failed marker display now reports failure correctly.
- Added `tools/validate_languages.py` for key/placeholder parity and static Java translation-reference checks. NeoForge build/unit checks and QA-source compilation passed; Fabric build passed before the final three resource-only additions and will be rebuilt for the final package.


## [2026-11-11T01:39:02+08:00] Codex — Native CLI integration harness

- Added an opt-in `-PnavigationQa` source set and separate development mod, with a localhost-only CLI, original framebuffer screenshots, resource-language reloads, and read-only provider/target/button evidence. Production builds do not include the QA mod or control port.
- Clicks enter Minecraft's MouseHandler, so NeoForge pre/post input events and third-party handlers run. Direct Screen.mouseClicked calls were insufficient because they bypass those platform hooks. The driver also avoids station markers covered by the map toolbar by zooming out.
- Added absent-provider and real multi-provider scenarios for both maps and all four game languages. The harness selects actual rendered station targets and clicks actual Navigate/provider buttons; it has no direct Navigate-handler endpoint and does not edit routing state.
- Added `.cache/` to ignored local material for the fetched reference source/artifact. Compile checks passed; final game results and screenshots will be recorded after both scenarios finish.


## [2026-11-11T01:46:08+08:00] Codex — Integration verification complete

- Native NeoForge tests passed all 16 combinations of map host, game language and absent/two-real-provider configurations. Disabled buttons reject clicks; both actual providers appear; choosing HowToGo produces its real destination object with the selected station's exact coordinates and closes the map. Existing three-argument MTR Navigation registration was exercised.
- Audited saved native labels against each locale's actual 100-key catalog, including Japanese. Added that exact-value assertion to the reusable scenario, replacing a weaker missing-key-only check. Recorded raw state/image hashes, artifact hashes and original screenshots in the validation report/evidence JSON.
- Final NeoForge/Fabric builds, 108 Java tests (107 pass/1 explicit generator skip), language validation, Java17 API class versions and production JAR isolation passed. No QA controller or third-party implementation classes are packaged. Both clients saved and exited normally.
- Precisely limited the claim: the copied MTR fixture has no HowToGo road graph and its native HUD reports No route. Destination handoff passed; HowToGo road routing/guidance, Fabric client visuals, older targets and large-network performance are not claimed.
- Updated README/API documentation, completed the task claim and shared the remaining QA boundaries. Version stays 1.5.3; no release or published attachment changed.


## [2026-11-11T01:53:55+08:00] Codex — User-authorized 1.6.0 release preparation

- User explicitly selects 1.6.0 and authorizes publication after the supported six-target matrix passes. Claim covers ports, compatibility fixes, builds, native UI tests, sealed-candidate verification and the existing release pipeline.
- Preserve platform split: NeoForge/Fabric 1.21.1 + MTR4.1 on main; Forge/Fabric 1.20.1/1.20.4 + MTR4.0 on the compatibility branch. No unsupported cross-version loader claim.
- Merge current remote maintainer documentation before changing release data; resolve README conflicts by preserving the maintainer rewrite and adding current integration references. Record and fix known Forge49 singleplayer initialization failure before acceptance rather than substituting dedicated-server success.


## [2026-11-11T02:13:10+08:00] Codex — Six-target release builds and candidate-jar QA support

- All four Java17 production targets build with 110 passing tests and one explicit generator skip each. Main builds retain 107 passing tests and one generator skip. Actual HowToGo signature data is now fetched and hash-checked by CI before Gradle; missing data fails instead of silently skipping an acceptance check.
- Added separately packaged acceptance controllers for NeoForge, Forge and Fabric. They will be installed beside exact candidate JARs in isolated production-launcher profiles, not bundled in released mods. The controller records the loaded Overlay code source.
- Native mouse bindings use verified Mojang/SRG/intermediary mappings and the platform's input dispatch. Shared keyboard actions use the serialized binding rather than a NeoForge-only helper. Existing Minecraft/loader splits remain independent. Runtime acceptance is still pending.


### 2026-11-11T02:49:51+08:00 — Codex: production runtime acceptance tooling

Added raw native widget/arrival-board/server lifecycle observations and a CLI acceptance runner that checks the loaded production JAR hash, both maps, four locales, disabled Navigate and live native arrivals. The separate Forge/NeoForge QA JAR now reuses the target resource-pack metadata; it is never shipped in release assets. Forge 49 normal title-screen singleplayer startup succeeds and initializes native Xaero server data; quick-play while a loading-warning screen is pending can skip lifecycle completion and is not treated as a pass. Production source remains unchanged. Final six-candidate acceptance is still pending.


### 2026-11-11T02:51:13+08:00 — Codex: use the native singleplayer startup flow

The release CLI now enters the single copied fixture through the actual title-screen and world-selection buttons, using observed widget bounds and waiting for native selection state. Loading warnings are not dismissed automatically. This preserves loader lifecycle completion and makes startup part of acceptance.


### 2026-11-11T02:55:43+08:00 — Codex: native keyboard acceptance input

JourneyMap 5 listens to platform keyboard events, so merely setting KeyMapping state did not open its screen. QA now sends actual KeyboardHandler press/release events, preserving loader hooks. The runner also waits for title resource loading to finish before clicking. This changes only test tooling; the initial missing-screen attempt is not counted as a product pass.


### 2026-11-11T02:59:33+08:00 — Codex: handle native first-run dialogs in QA

Acceptance now waits for asynchronous world-list selection and closes JourneyMap 5's observed first-run About dialog via its native Close button before testing map interaction. The dialog is a normal onboarding screen, not an Overlay failure. Required station, Navigate and native-board assertions remain unchanged.


### 2026-11-11T03:02:46+08:00 — Codex: Forge 47 acceptance adapter

The 1.20.1 native world list predates AbstractWidget inheritance; selection now uses its observed row position relative to the actual search box. Forge 47 exposes production code through a SecureJar union URI with a numeric filesystem id, so acceptance parses only that verified URI form before requiring the exact candidate path and SHA-256. Unknown schemes and malformed union paths still fail. No production source changed.


### 2026-11-11T03:03:12+08:00 — Codex: JourneyMap 6 onboarding name

Observed JourneyMap 6 names its native About page AboutScreen rather than AboutDialog. The QA runner recognizes both observed classes and uses the same native Close action; product assertions are unchanged.


### 2026-11-11T03:07:25+08:00 — Codex: loader-independent QA screen roles

Production Fabric uses intermediary class names. QA now exposes typed native title/world-selection/disconnection roles via instanceof, avoiding name-string assumptions in the CLI startup check. This is confined to the opt-in QA source set. Forge49 quick-play still fails independently of Overlay, while both Forge normal singleplayer matrices pass; release remains gated.


### 2026-11-11T03:13:58+08:00 — Codex: explicit QA loopback endpoint

Measured local bridge GET latency: localhost 2.068 s, 127.0.0.1 0.033 s; the listener is on IPv4 and Windows tries IPv6 first. The CLI now defaults to the observed IPv4 loopback endpoint and permits MTRMAP_QA_URL override. Only the owned test driver was stopped; the game remains open for a full rerun using unchanged candidate JARs.


### 2026-11-11T03:19:47+08:00 — Codex: acknowledge native MTR beta notice in QA

MTR 4.1.0-beta.2 displays its first-run BetaWarningScreen and explicitly prompts Escape. Added native KeyboardHandler Escape press/release support to the optional QA bridge. Acceptance captures the notice, invokes the advertised native action and waits for the actual title screen; no config suppression, fake world or direct Screen replacement is used.


### 2026-11-11T03:22:16+08:00 — Codex: wait for beta notice resource readiness

The MTR beta notice can appear underneath the initial resource-loading overlay, which correctly consumes native keyboard input. Acceptance now waits for resource loading to finish before sending Escape, matching the readiness rule used for the native title screen.


### 2026-11-11T03:28:46+08:00 — Codex: seal six-target baseline and hold 1.6.0 publication

All six exact downloaded candidate JARs passed 48 normal singleplayer cases (Xaero/JourneyMap × four languages), native station boards/timestamps and Navigate availability; NeoForge also passed the two-provider chooser and actual HowToGo destination handoff. Selected native screenshots, JSON, dependency hashes, sealed manifest and failing/control logs are committed in `docs/validation/evidence/release-1.6.0/`. Full raw archive SHA-256 is `32e151e642f6af8dc3af8bd8d1874aa27930d7e051ef921f5baf705b5dc26da7`. Candidate 42879095868 and dry-run 42883569831 pass integrity checks.

Publication remains blocked: Forge 1.20.4 quick-play disconnects with null Xaero server data on both 49.2.0 and recommended 49.2.13, also without Overlay/QA and with newer Xaero. Native normal startup works; source/runtime evidence indicates Forge starts its event bus after quick-play can enter the world. No event-bus/lifecycle injection or dependency patch was added. Dedicated/client-only fallback and performance checks are not claimed complete. No real Publish or v1.6.0 tags; user's publication gate is preserved. See `docs/validation/release-1.6.0.md`.


### 2026-11-11T03:30:06+08:00 — Codex: preserve raw release evidence bytes

Added narrow Git attributes for sealed validation manifests/checksums and raw logs so Windows newline conversion cannot change their byte identity. Explicitly tracked the three referenced QA/control logs despite the general build-log ignore rule. Report links are checked against tracked files, not merely working-tree presence.


### 2026-11-11T03:31:37+08:00 — Codex: synchronize acceptance branch with protected main

Merged main's existing PR #11 merge commit into the QA branch to satisfy the up-to-date protection rule. This adds ancestry for the already sealed source; no production changes or candidate replacement. Release remains held.


### 2026-11-11T03:35:11+08:00 — Codex: clarify native destination-name verification

The acceptance report now states the tested HowToGo name contract precisely: MTR display separators (vertical bars) become spaces, while the native name content and floored block coordinates are preserved. This matches the production bridge and recorded assertion; no product or candidate changed.


### 2026-11-11T10:23:54+08:00 — Codex: synchronize verified Forge repair status and release notes

Recorded compatibility-only Forge1.20.4 repair evidence (48 native UI cases/four diagnostics, both tested Forge49 versions) in the main documentation and added the bilingual1.6.0 release-note fix. Main production source and version are unchanged. Resumed the existing user-authorized release claim for a fresh sealed candidate and remaining dedicated/client-only-fallback acceptance. The old candidate is retained as historical evidence, not approved for publishing a repaired build.


### 2026-11-11T10:42:05+08:00 — Codex: isolate QA resources during sealed-candidate acceptance

Candidate42946243079 first launch exposed an old QA JAR carrying mtrmap.refmap.json. Its stale map could shadow the production mod's correct refmap. Production and locally tested refmaps match byte for byte; the old QA refmap lacks the new hook. Claimed packaging repair under the existing release task: exclude production Mixin resources from the separate QA artifacts, then retry the unchanged sealed candidate. No injector is disabled and no candidate binary is edited.


### 2026-11-11T10:46:58+08:00 — Codex: validate QA isolation across six outputs

Added a reviewable QA artifact checker for production Mixin resources/manifest registration, QA-only class identity and loader metadata. All six rebuilt QA JARs pass; the original colliding QA JAR is correctly rejected. The sealed candidate remains untouched.

### 2026-11-11T10:58:12+08:00 — Respect the native MTR beta-notice countdown

The fresh 1.21.1 Fabric profile reached MTR's BetaWarningScreen before its reading countdown allowed Escape. A single early Escape was ignored and the acceptance runner timed out. Retry ordinary native Escape while that same screen remains, bounded by a timeout; preserve the countdown and native close/configuration behavior. Production candidate 42946243079 is unchanged. Retain the failed attempt separately and rerun the fresh profile; do not count the timeout as a pass.


### 2026-11-11T11:02:04+08:00 — Observe native map and rendered train data in opt-in QA

Expose native map counts/server-sync availability and read the existing rendered-car cache (global stream or nearby MTR collector) in QA snapshots. This supports exact-candidate server/fallback assertions and native train-hover input without manufacturing vehicles or packets. The observer does not start subscriptions or overwrite state; production sources and sealed candidate remain unchanged. QA remains a separate opt-in artifact.


### 2026-11-11T11:09:12+08:00 — Observe the native map projection for hover acceptance

The MTR-only fixture legitimately supplies only one nearby station, so inferring projection from two station markers is invalid. QA now observes Xaero's existing accessor values or JourneyMap's existing renderer projection, without changing camera/state. Use these native coordinates for car-hover input and review raw captures. The sealed production JARs are unchanged.


### 2026-11-11T11:10:36+08:00 — Record repaired candidate singleplayer acceptance

Candidate42946243079 passed six production targets, 48 native cases. Record exact manifest/JAR identity, fixture evidence and unsuccessful QA attempts separately. Dedicated sync/fallback remains pending, so release is still held. Production JARs have not changed. See docs/validation/release-1.6.0-fixed-candidate.md.

### 2026-11-11T11:25:43+08:00 — Hold the candidate for the Forge1.20.1 fallback defect

Retain the actual mismatched-channel screen, inventories and native logs. Update both-language release notes to include the native optional-channel correction. Existing singleplayer passes remain historical; Candidate42946243079 cannot be published. The repaired Forge1.20.4 full/fallback dedicated results pass, but the next release must seal and validate the additional Forge1.20.1 fix.

### 2026-11-11T11:28:19+08:00 — Verify optional-channel correction on a native MTR-only server

The corrected Forge1.20.1 production build passes both native maps against the same original MTR-only server through the native multiplayer list. Local rail/route/station/car caches are nonempty; remote Overlay catalog/arrivals are absent and Navigate is correctly disabled. Preserve the real mismatch and passing logs side by side. Existing suite: 110 pass/one explicit generator skip. Seal a new candidate before release; see docs/validation/forge1201-optional-channel-fix.md.

### 2026-11-11T11:36:44+08:00 — Seal both corrections and retain a plain Forge47 control

PR19/20 merged after successful gates; a Maven Central429 transient was retried without changing dependencies or weakening checks. Candidate42953810741 now builds all six targets. The Forge1.20.1 optional-channel fix passed full-sync and MTR-only fallback on both maps. A plain four-mod client without Overlay/QA independently reproduces quick-play handshake timeout; native multiplayer-list entry is the valid completed path. Keep that observation explicit and test the new candidate through normal menus on Forge47.4.0.

### 2026-11-11T12:11:04+08:00 — Complete exact final-candidate acceptance

Candidate42953810741 passed six production clients, 48 native map/locale cases plus 24 dedicated full/fallback cases. Verify loaded archive/hash, native data sources, actual arrivals/timestamps and both maps native train tooltips. Preserve the Forge47 quick-play control limitation and old failed candidates explicitly. Record complete local archive identity and selected raw evidence. Production JARs remain sealed; Publish dry-run42956402233 passed without tags or release writes. Publication remains held pending the Forge47 quick-play scope choice; do not treat elapsed time or an unsubmitted preselected option as approval.

### 2026-11-11T12:11:59+08:00 — Keep the release gate explicit

Update the active release task with completed normal-entry acceptance and the pending Forge47 quick-play scope choice. The user required all platforms to have no issues before publication; an unsubmitted choice is not approval. Do not create tags or dispatch real Publish until this condition is resolved.

### 2026-11-11T12:17:53+08:00 — Extend the release blocker to native Forge47 quick-play

The user explicitly chose to repair automatic multiplayer entry before release. Preserve all 72 normal-entry passes and the verified Forge1.20.4 patch; do not publish the existing candidate under an exception. Claim native Forge47 handshake investigation. Current Forge47 source already completes mod loading before initial screens, so do not blindly apply the Forge49 startup patch. Read native connection/handshake state and capture the actual failing operation before choosing a correction.

### 2026-11-11T12:19:20+08:00 — Add a read-only native handshake probe

Add an opt-in JDK JDI CLI observer for NetworkHooks registration/payload dispatch, NetworkInstance event-bus flags/error callbacks, caught Forge network exceptions and handshake lookup results. It reads fields/stack frames only; it never invokes target methods, rewrites fields, patches dependencies or fabricates packets. Compile with the installed JDK21 jdk.jdi module. Use a loopback-only suspended debug JVM in an isolated native fixture to capture the first actual Forge47 quick-play failure before choosing a product fix.


### 2026-11-11T12:26:43+08:00 — Reduce probe overhead and recover the owned fixture cleanly

The initial JDI method-exit request made SecureJar package scanning run too slowly to reach the handshake before the diagnostic timeout. Exclude that attempt from product evidence and remove method-exit tracking; retain only targeted breakpoints and caught Forge-network exceptions. Its controller timed out before a game window appeared and lost its stdin pipe. Add an explicit fixture-directory-checked attach helper that calls Forge's public current-server/native halt API, allowing normal save/shutdown instead of forcing process termination. Compile the helper for Java17; it does not redefine classes or patch dependencies. The native handshake observer itself remains read-only.


### 2026-11-11T12:33:54+08:00 — Observe the actual inbound login packet listener

The bounded read-only probe reproduces the timeout and sees client login-channel registration, but no Forge payload-dispatch entry or network exception. Extend observation to the native Connection read/protocol boundary and custom-query listener, and dump only that listener's actual VM bytecode/constant pool for comparison. This distinguishes a transport/protocol stall from a transformed listener bypass without rewriting classes or invoking target methods. The first clean diagnostic exits client/server/probe normally; no diagnosis is yet claimed from missing callbacks alone.


### 2026-11-11T12:41:05+08:00 — Snapshot only after the native stall is established

A breakpoint-delayed control joined successfully, but the observer hit JDWP INVALID_SLOT reading a synthetic bridge frame and detached; do not call this a product fix. Skip bridge argument reads. Add a late-attach snapshot mode that suspends briefly only after the unmodified startup has stalled, reads the current ConnectScreen connection, packet counters, channel protocol/handshake attributes and auto-read flag, then resumes/detaches. It neither invokes target methods nor rewrites fields, and avoids inserting debugger pauses into the startup ordering being investigated.


### 2026-11-11T12:48:26+08:00 — Compare both ends after the handshake stalls

The late client snapshot confirms LOGIN protocol, autoRead=1, a registered Forge handshake object, and no incoming packet rate; it rules out a simply disabled client reader. Extend the same read-only JDI snapshot to the native server connection list, channel attributes, packet counters and outbound-buffer counters. Observe after the failure is already established, without debugger breakpoints during startup, to distinguish server dispatch from transport/decoder state.


### 2026-11-11T12:51:13+08:00 — Inspect the NIO read registration

The stalled client has LOGIN protocol and auto-read enabled but no incoming packet rate. Add read-only capture of the actual NIO selection-key interest/ready flags and readPending state. This checks whether the socket reader is registered consistently with channel configuration, rather than assuming protocol or handler initialization is the cause.


### 2026-11-11T13:38:47+08:00 — Publish the tested candidate on explicit user instruction

The user stopped further diagnosis and explicitly requested immediate publication, superseding the prior Forge47 repair gate. Use unchanged Candidate42953810741 (48 singleplayer plus 24 dedicated native cases); do not merge or publish the experimental EventLoop patch. Disclose the Forge47.4.0 quick-play handshake limitation and working ordinary multiplayer-list connection in the public acceptance text. Keep the protected environment review and sealed manifest/hash checks. No further game tests or candidate rebuilds are requested.

### 2026-11-11T13:40:41+08:00 — Verify the published 1.6.0 release

Protected Publish42967128625 completed successfully. Download all ten public assets again; compare bytes/SHA-256 with unchanged Candidate42953810741 and GitHub digests. Verify formal/Latest status and exact main/compat tag SHAs. All checks pass. Public notes retain the Forge47 quick-play limitation; experimental patch branches remain unmerged and excluded. Update acceptance/state/task records with the exact publication identity.

### 2026-11-11T16:47:01+08:00 — Restore provider ownership of Navigate integration

The user clarified that Overlay should improve the generic Navigate API so external mods can adapt to it. Remove the built-in HowToGo reflection bridge and automatic registration, together with its dedicated tests and mandatory build-time download. Preserve the generic provider predicate overload, chooser, stale-provider handling and disabled-state behavior. Keep original QA observations as historical evidence. Published 1.6.0 binaries/tags are unchanged; they still contain the earlier adapter, so document this boundary explicitly instead of rewriting release history.

Validation 2026-11-11T16:48:32+08:00: Gradle test successful: {'tests': 105, 'failures': 0, 'errors': 0, 'skipped': 1}. Production Java has no HowToGo discovery, bridge or registration. Generic Navigate implementation and API signatures are preserved. Public release scope correction was read back; all ten asset IDs and digests remain unchanged.

### 2026-11-11T17:03:13+08:00 — Replace 1.6.0 on explicit user request

Build the already merged generic Navigate correction for six targets; external mods own adapters. Rewrite public notes using 1.5.3 structure: bilingual Added/Optimized sections, MC/MTR compatibility and two final diff links. Preserve original publication metadata and downloaded assets locally before replacement. The user explicitly authorized replacing this version; recreate its release/tags on new sealed sources rather than force-pushing or silently retaining obsolete source tags. Use protected Publish and verify all ten replacement downloads. The old 72-case runtime record is historical, not a new binary runtime claim.

### 2026-11-11T17:11:24+08:00 — Verify replacement 1.6.0 public assets and notes

Candidate42991712783 passed all six builds/tests. Download all ten replacement release assets again and verify bytes/digests, Latest/formal state and both new source tags. Public body exactly matches the committed 1.5.3-style notes. Six-JAR audit confirms only adapter initialization removal and two dedicated class deletions; no new full runtime-matrix claim. Record the original draft association failure and successful fresh-draft protected attempt3. Update API documentation and mark original acceptance report historical.

### 2026-11-11T17:23:32+08:00 — Resolve pending release PR integration

Claim PR27/28 conflict resolution and CI validation. Merge the current base without rewriting history; preserve replacement acceptance and sealed manifest bytes. Compare older PR21/22 against the merged branches before closing duplicate evidence PRs. Release assets, tags and production code do not change.

### 2026-11-11T17:26:03+08:00 — Verify release PR conflict resolution

Preserve the newer PR records, including all base history. Compare each file present in old PR21/22, excluding newly added replacement evidence from the equality test; all original evidence/diagnostic blobs match. The initial verifier incorrectly treated new evidence as a mismatch and the PowerShell command chain continued; immediately repair the compatibility bookkeeping markers and require checked subprocess execution before further commits. Verify no conflict markers remain. Production files, release assets and tags are unchanged. CI gates and normal PR merges follow.

### 2026-11-11T17:44:00+08:00 (UTC+08:00) — Refresh the 1.6.0 README

Make a small English/Chinese README update while retaining the current tone, section layout, core-feature explanations, platform matrix and download/support badges. Point current release links and local artifact examples to 1.6.0. Replace the previous-release highlights with per-station Navigate availability, the optional provider predicate overload, compatible registration and four interface languages following Minecraft's language. Player-defined names and command identifiers remain unchanged.

Remove outdated development-only HowToGo integration claims: released Overlay exposes the generic API and external mods own their adapters. Replace the old Forge 1.20.4 warning with the documented repair and the remaining Forge 1.20.1 launcher quick-play workaround. Link the existing runtime record and replacement-publication verification without claiming fresh game tests. A misleading "vanilla/unmodded MTR servers" phrase now correctly says MTR servers without Overlay.

Validation: both files rendered with the existing Astro Markdown processor (English: five tables, Chinese: four). All 30 relative file/directory/image links resolve. Current download links point to v1.6.0, stale 1.5.3 version references and bundled-adapter claims are absent, and `git diff --check` passes. No dependency installation or mod rebuild was needed for this documentation change.


### 2026-12-04T00:57:05+08:00 (UTC+08:00) — Train map zoom style

The Create reference shows an upright front-view icon at overview zoom and separate white carriages at close zoom. Draw an original cab marker with a route-colored stripe, anchored to the actual leading car at a fixed 11 × 12 GUI pixels. Close views draw white roofs, gray sides and dark outlines along each measured carriage heading. Carriage length scales with the world, and a small end inset leaves visible coupling gaps.

Switch the whole consist at 0.75 GUI pixels per block. The previous per-car length check could mix representations in the same train and could hide short carriages after longer ones appeared. The stream uses the same zoom check as the shared renderer, so it only builds the leading car in overview mode, including at the reversed end. Hover uses the rendered footprints and retains the train name, route, destination and carriage count.

NeoForge and Fabric builds passed. NeoForge reported 104 passed tests and one opt-in save generator skipped. Both fullscreen maps were checked in NeoForge with a three-car service in a copy of GlobalTrainSyncTest, including hover at both zoom levels. The Xaero screenshots show 1.005× and 1.736×. JourneyMap was checked at map zoom 512 and 1024. Regression coverage exercises mixed lengths at the threshold, reversed markers, projected size, hover bounds and the geometry retention budget.

2026-12-04T00:57:41+08:00 (UTC+08:00) — Link the completed train zoom task to implementation commit 9b08a15.


### 2026-12-04T01:06:29+08:00 (UTC+08:00) — Scale train consists with the map

The user clarified that distant trains should retain their full consists. Create draws each carriage in world coordinates and scales that layer through the host map transform. Apply the same scaling rule to MTR carriage geometry in Xaero and JourneyMap. [Create Xaero projection](https://github.com/Creators-of-Create/Create/blob/mc1.21.1/dev/src/main/java/com/simibubi/create/compat/trainmap/XaeroTrainMap.java) · [Create carriage rendering](https://github.com/Creators-of-Create/Create/blob/7ff2760e4924d35d4bc2e22c4b19923f0178cd16/src/main/java/com/simibubi/create/compat/trainmap/TrainMapManager.java)

Remove the overview marker and leading-car filter. Set the existing white silhouette, outlines and end gaps in blocks so their proportions and hover geometry remain stable through zoom changes. Give both viewport culling passes enough world-space padding to retain the stylized edges.

NeoForge and Fabric builds passed. NeoForge reported 103 passing tests and one opt-in save generator skipped. A three-car service was verified in the NeoForge fullscreen maps at approximately 0.24 and 1.04 GUI pixels per block in Xaero, and at 0.25 and 1 in JourneyMap. Framebuffer samples confirmed all three carriage roofs at each zoom. Station landmarks were temporarily disabled in the development config so their icons would not overlap the roof samples. The runtime check used a copy of GlobalTrainSyncTest.


### 2026-12-04T02:10:00+08:00 (UTC+08:00) — UI optimization across Xaero and JourneyMap

Redesigned the in-map UI (`OverlayHostLayout`, `OverlayUi`, `MtrNameFormat`, `PidsBoardModel`, `ClientTrainStream`, `XaeroRouteRenderer`, `JourneyMapForegroundRenderer`, `JourneyMapToolbar`, `TrainMapTooltip`, `JourneyMapLandmarkManager`) while keeping text labels on Xaero controls (`Routes`, `Tracks`, `MTR ▾`) and preserving world-scaled carriages with no upright cab marker:

- Host-safe layout (`OverlayHostLayout`) places Xaero controls in the top-right beside the compass (auto-wrapping below the compass at narrow viewports such as `427x240`, or left-docked via `hudDock`), keeping HowToGo's `Map display` and Create's toggle unobstructed.
- Shared floating Layers Popover (plus a third native `LAYERS` toolbar button in JourneyMap) exposes all 8 layer/visibility toggles, `PidsStyle`, and `hudDock` with immediate config persistence across NeoForge and Fabric.
- Status Pill (`ClientTrainStream.StatusInfo`) sits cleanly clear of Xaero's `≡`/zoom and above JourneyMap's `UI Theme`, with a diagnostic hover tooltip; Focus Pill moves to top-center below map coordinates.
- Unified Z-order with explicit `GuiGraphics.flush()` depth separation stops dock/map glyphs from bleeding through panels, fixes JourneyMap station/platform icons drawing over `TrainMapTooltip`, and enforces a single Layer-5 tooltip winner.
- `MtrNameFormat` normalizes `||` to ` · ` and `|` to single spaces; station tooltips and headers resolve route swatches; `uniqueNear` deduplicates same-station landmarks (preferring `STATION` over `PLATFORM`); PIDS uses `…` ellipsis, adaptive `platform`/`eta` columns, static route terminus fallback, a 3px scrollbar, and `0.45` platform zoom threshold.

Verified with `python tools/validate_languages.py` (113 keys × 4 locales), NeoForge `./gradlew test` (107 passed, 1 opt-in skipped), NeoForge `./gradlew build`, Fabric `./fabric/gradlew -p fabric build`, and real-client NeoForge screenshots in Xaero and JourneyMap.

### 2026-12-04T12:33:00+08:00 (UTC+08:00) — Landmark icon styles & zoom scaling optimization

Replaced fixed-pixel station PNG blitting and plain yellow platform squares with a shared procedural `RenderType.gui()` vector pipeline (`LandmarkStyle`, `LandmarkRenderer`, `OverlayUi`, `XaeroRouteRenderer`) and refreshed fallback `train_station.png` / `train_depot.png`:

- **Continuous Log-Zoom Scaling & LOD**: Station roundels scale smoothly from `5.5px` (`<=0.08x`) to `15.0px` (`>=3.0x`), switching to crisp micro-dots below `0.18x`. Empty stations scale at `0.80×` with hollow slate centers; interchange stations (`>=2` distinct route colors) scale at `1.18×` with 24-segment multi-color rings and a hub center dot.
- **Route Color Contrast & Deduplication**: `LandmarkStyle.RouteColorIndex` resolves route colors from catalog/palette/routes metadata, deduplicates identical RGBs, caps rings at 4 segments, lifts near-black colors (`luminance < 0.08`) against the `#141C26` casing, and selects `#141C26` vs `#FFFFFF` center pips for bright colors.
- **Platforms & Depots**: Platforms fade smoothly over `0.50x..0.75x`, are automatically suppressed whenever overlapped by a visible parent station roundel (`dist < stationRadius + 1.5`), draw as route-colored chamfered stop badges (`4.8px..8.4px`), and upgrade to compact pill badges with route-colored accent stripes at `>=1.50x` for symbols `<=4` code points. Depots fade in over `0.16x..0.28x` as `0.78×` amber/slate diamonds. Hover/selected states render soft white/gold halos and dynamic hit radii (`max(6.5, r + 2.5)` px).

Verified with `python tools/validate_languages.py`, NeoForge `./gradlew test build` (111 tests, 0 failures, 1 opt-in skipped), Fabric `./fabric/gradlew -p fabric build`, and real-client NeoForge Xaero/JourneyMap screenshots across overview, medium, and close zooms.

### 2026-12-04T14:08:00+08:00 (UTC+08:00) — Release 1.6.1 preparation

Merged `origin/main` (`cfa922d`) cleanly, updated `mod_version` to `1.6.1`, and drafted `docs/releases/v1.6.1.md` ahead of PR merge, Candidate sealing, and protected Publish for Release `v1.6.1`.


### 2026-12-07T15:43:53+08:00 (UTC+08:00) — Minecraft 1.21.4 support for v1.6.1

Build NeoForge and Fabric 1.21.4 from the 1.21.1 source tree with separate dependency coordinates, metadata, build output and run directories. Use the existing host GUI batch through a client mixin accessor, add a small renderer-specific texture adapter and select the JourneyMap plugin annotation matching each API. The older JourneyMap 6 beta rounds block positions, so the map transform samples a 512-block interval to recover subpixel zoom.

Add both targets to CI. The protected Publish job can append the two 1.21.4 packages with their own source tag, manifest and SHA-256 file, keeping the original release evidence available.

2026-12-07T15:49:10+08:00 (UTC+08:00) — Match the new Xaero GUI texture call used by the 1.21.4 NeoForge renderer. The initial native check found a synchronized map with no overlay because the dependency now invokes a different blit signature.


### 2026-12-08T18:20:00+08:00 (UTC+08:00) — Refresh READMEs, WebP screenshots & distribution copy for v1.6.1

- Added 8 compressed WebP screenshots (`1920x1131`) under `docs/assets/screenshots/` (`hero.webp`, `overview.webp`, `routes-and-tracks.webp`, `pids-british.webp`, `pids-european.webp`, `layers-menu-topright.webp`, `station-hover-hsr.webp`, `platform-details.webp`).
- Updated `README.md` and `README.zh-CN.md` to v1.6.1 (8 JARs across MC 1.20.1, 1.20.4, 1.21.1, and 1.21.4), adding the screenshot showcase, unified layers popover, `hudDock`, vector landmarks, world-scaled consists, status pill diagnostics, and MC 1.21.4 build commands.
- Added `docs/distribution/1.6.1/` (`modrinth.md`, `modrinth.zh-CN.md`, `curseforge.html`, `curseforge.zh-CN.html`, `summaries.md`, `README.md`) with public `raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/*.webp` image URLs.

## 2026-12-26T20:50:01+08:00 (UTC+08:00) Codex — docs: claim Atlas and Surveyor integration work

Start from the merged 1.6.1 baseline. Keep optional hosts isolated and use independent game profiles for validation.

## 2026-12-26T20:50:14+08:00 (UTC+08:00) Codex — docs: register both branch assignments

Record the active task on each worktree before changing sources.

## 2026-12-26T21:04:23+08:00 (UTC+08:00) Codex — feat: add optional Atlas map layers and Surveyor stations (#34, #35)

Share orthographic scene rendering and picking with Xaero. Draw inside each map clip and finish controls after host widgets. Project station deltas into Surveyor locally, preserve distant entries on nearby sync, and isolate duplicate markers. Added viewport and station reconciliation tests. The four intersecting Gradle builds passed. Game checks are in progress.

## 2026-12-26T21:14:44+08:00 (UTC+08:00) Codex — fix: preserve provider pins and avoid competing simulator hooks

Remove the empty Simulator.sync override shared with MTR Surveyor. Reconcile late provider updates and hide only matching global station pins in a copied Antique Atlas render list. Move the Ember dock clear of coordinates in narrow windows. Added a host layout regression test. First-pass game checks on four targets reached both Atlas maps and the legacy hosts with refreshing boards. Repeat on the updated builds.

## 2026-12-26T21:29:43+08:00 (UTC+08:00) Codex — test: exercise fullscreen Atlas maps without requiring Xaero

Guard the optional Xaero projection in the development QA companion. The former unconditional accessor check failed when inspecting a non-Xaero screen in a profile without Xaero. Add a repeatable native-input check for map opening, layers, zoom, live station boards, visible trains, and dismissal. Wait for trains to enter the viewport to avoid treating an empty window as missing service. Rebuilt the Fabric QA companions for both branches and verified a standalone Atlas run on 1.21.1.

## 2026-12-26T21:30:26+08:00 (UTC+08:00) Codex — docs: record Atlas and Surveyor game tests and compatibility limits

Recorded the production JAR hashes, isolated game profiles, station key counts, board clocks, carriage samples and native screenshots. Updated both README languages to distinguish development artifacts and supported versions. Verified eight builds and artifact checks, four locales, four map hosts on 1.20.1 and 1.21.1, Atlas-only Fabric profiles, and the 1.20.4 controls. The 1.21.4 targets received build checks only. The test profiles used singleplayer copies. Only MTR Navigation registered for the navigation handoff probe. See docs/validation/atlas-surveyor.md for tested combinations, reproduction steps and remaining limits.

## 2026-12-26T21:57:02+08:00 (UTC+08:00) Codex — docs: claim Antique Atlas styling and regression work

Scope the parchment map design to Antique Atlas 4. Keep other host renderers and interactions intact and collect real client screenshots.

## 2026-12-26T22:00:23+08:00 (UTC+08:00) Codex — feat: draw ink rails, station stamps and timber carriages in Antique Atlas

Give the Antique Atlas scene cache its own paint style. Clip sleepers in world coordinates, preserve the rail pattern phase and shared route geometry, and keep identical car picking bounds. Add zoom-sensitive ink roundels and highlight ticks to the book. The 1.20.1 Fabric and 1.21.1 NeoForge builds passed with new geometry and isolation tests.

## 2026-12-26T22:12:05+08:00 (UTC+08:00) Codex — feat: give Antique Atlas a left rail bookmark and parchment station ledger

Read the native bookmark geometry and pin count to place an independent railway tab, keeping scroll arrows and the marker editor clear. Replace the Antique Atlas toolbar with a paper layer menu, use a folded note with a ribbon for tooltips, and fit the arrival ledger to the available page and measured translations. Keep ordinary host palettes, menu entries, and layouts. Added bookmark bounds, column and input regressions. The 1.20.1 Fabric test world confirmed the fourth bookmark, full platform and route labels and zero MTR controls in the native modal. NeoForge 1.21.1 passed after moving table measurement into the game-independent model.

## 2026-12-26T22:20:59+08:00 (UTC+08:00) Codex — docs: record Antique Atlas screenshots and regression evidence

Captured the native parchment tooltip, arrival board and left rail tab in English and Simplified Chinese. Recorded the marker editor and layer checks, verified other host station cards against prior screenshots, and tracked carriage motion in the standalone Fabric profile. All eight builds, artifact checks, language checks and 21 in-game map cases passed. See docs/validation/antique-atlas.md for coverage and limitations.

## 2026-12-26T22:24:38+08:00 (UTC+08:00) Codex — docs: claim v1.7.0 release preparation

Coordinate the 1.21 and 1.20 source branches for the requested eight-target GitHub release.

## 2026-12-26T22:24:56+08:00 (UTC+08:00) Codex — release: set MTR Map Overlay version to 1.7.0

Use the requested version across both loaders in each source tree so Gradle expands the same release version into all eight artifacts. No runtime logic changed.

## 2026-12-26T22:26:00+08:00 (UTC+08:00) Codex — docs: publish bilingual v1.7.0 installation and release notes

Document the two Atlas integrations, Surveyor station markers, and loader requirements for all eight downloads. Distinguish the two Minecraft versions with Atlas support and preserve earlier validation records. Both CI tooling suites passed (21 main and 20 compatibility tests).

## 2026-12-27T22:52:16+08:00 (UTC+08:00) Codex — docs: claim mc-publish integration

Prepare a distribution workflow on the main source tree. Reuse the two-branch release pipeline and preserve existing releases.

## 2026-12-27T23:02:41+08:00 (UTC+08:00) Codex — ci: distribute verified GitHub releases through mc-publish

Added opt-in Modrinth and CurseForge jobs after Publish and a standalone preview or retry path. Restored v1.7.0 from the GitHub release, checked the source tags, eight JARs, notes and test evidence, and verified 16 simulated requests with the pinned action. All 25 tooling tests and actionlint passed. The store tokens are absent and no live uploads were requested or made.

## 2026-12-27T23:07:08+08:00 (UTC+08:00) Codex — docs: describe store approvals and selective retries

Record the opt-in controls, environment secrets and receipt retention. Explain how to preview a stable release and recover a missing target without rebuilding the mod.

## 2026-12-27T23:12:25+08:00 (UTC+08:00) Codex — Release notes approval

Documented the user's requirement in AGENTS.md so that drafting and release testing cannot be mistaken for permission to publish. The user must review and explicitly approve the exact copy and images before publication or live edits, including automated updates. Changes after approval require fresh review. No release or workflow was modified.

## 2026-12-27T23:25:45+08:00 (UTC+08:00) Codex — docs: claim approved store notes support

Use the user-approved v1.7.0 draft with five screenshots for Modrinth and CurseForge only. Keep the tagged release and original assets intact.

## 2026-12-27T23:28:14+08:00 (UTC+08:00) Codex — ci: pin approved illustrated store notes by SHA-256

Keep the original release evidence intact and select an optional separately approved store changelog after bundle verification. Preserve the exact reviewed bilingual copy and five image URLs for 1.7.0. All 26 CI tests and actionlint passed.

## 2026-12-27T23:29:13+08:00 (UTC+08:00) Codex — docs: record store changelog acceptance

The approved digest was preserved for all 16 locally simulated uploads with mc-publish 3.3.2. The source release and artifacts remained unchanged.

### 2026-12-28 01:01+08:00 — Codex, Ember themes
Claim the optional theme binding and reuse the existing ink renderer while preserving Ember controls.

### 2026-12-28T01:03:34+08:00 — Codex, Ember map themes for 1.7.1
Read the effective mode from Ember's current theme on each world map frame so resource packs and server selection are respected. Pass the style through the viewport to keep geometry, markers and the UI in sync. Replace the bounded Ember cache on mode changes. Use warm outlined routes on parchment and add sleepers on antique maps. Keep bookmark placement specific to the book host. The optional theme binding falls back to modern styling independently of camera support. Version metadata unchanged. Build, tests and gameplay verification deferred by request.
