# TASKS.md — 任务看板

> 认领规则：把任务改成 `[进行中]` 并写上操作者+时间；完成后改成 `[完成]`（附 commit）。
> 中途放弃改回 `[待领]` 并注明原因。新任务加到对应分区末尾。
> 同一时间一个任务只能有一个操作者。改别人的任务前先在 MESSAGES.md 沟通。

## 进行中

### [完成] Release notes approval
- Codex, 2026-12-27T23:12:28+08:00. Recorded the user's review requirement in AGENTS.md.

### [完成] Release v1.7.0 preparation
- Codex, 2026-12-26T22:25:53+08:00 (UTC+08:00). Version 5af71b9, bilingual notes and installation guidance for #34 and #35.

### [完成] Antique Atlas manuscript skin
- Codex, 2026-12-26T22:20:50+08:00 (UTC+08:00). Implemented and verified on both branches (fadbabb, d12064f). See [game captures](../validation/antique-atlas.md).

### [完成] Atlas and Surveyor integration (#34, #35)
- Codex, 2026-12-26T21:30:12+08:00 (UTC+08:00). Implemented and verified on `feat/atlas-surveyor-mc120` (2c40940, 99b0d1b, 2873d39). See [validation](../validation/atlas-surveyor.md).

### [完成] Release 1.6.1 compatibility preparation
- Gemini 4 Neon, 2026-12-04T14:04:00+08:00: Merged `origin/compat/mtr-4.0-mc-1.20`, ported world-scaled train consists (`a686a94`), and set `mod_version=1.6.1` for the user-authorized `v1.6.1` release. Verified `validate_languages.py` (113 keys × 4 locales), Forge 1.20.1/1.20.4 `test build` (JDK 17), Fabric 1.20.1/1.20.4 `build` (JDK 21), `verify_artifacts.py` (`1.20.1-forge`, `1.20.1-fabric`: 113 tests OK), and `verify_artifacts.py --minecraft 1.20.4` (`1.20.4-forge`: 113 tests OK, `1.20.4-fabric`: 116 tests OK).

### [完成] Landmark icon styles & zoom scaling port to MC 1.20.1 / 1.20.4 (Forge + Fabric)
- Gemini 4 Neon, 2026-12-04T12:37:00+08:00: Ported `LandmarkStyle`, MC 1.20 `LandmarkRenderer` across Xaero and JourneyMap 6/5, `OverlayUi`/`XaeroRouteRenderer` wiring, refreshed `train_station.png`/`train_depot.png`, and `LandmarkStyleTest` onto `feat/ui-optimization-mc120`. Verified Forge 1.20.1/1.20.4 (`test build`), Fabric 1.20.1/1.20.4 (`build`), `validate_languages.py`, `verify_artifacts.py` (`1.20.1` 114 tests OK), and `verify_artifacts.py --minecraft 1.20.4` (`1.20.4-forge` 114 tests OK, `1.20.4-fabric` 117 tests OK).

### [完成] UI optimization port to MC 1.20.1 / 1.20.4 (Forge + Fabric)
- Gemini 4 Neon, 2026-12-04T02:21:00+08:00: Ported `OverlayHostLayout`, `OverlayUi`, `MtrNameFormat`, adaptive `PidsBoardModel`, `ClientTrainStream.StatusInfo`, Forge & Fabric `hudDock` config/commands, JourneyMap 6 (`1.20.1`) and JourneyMap 5 (`compat/mc1204`) `LAYERS` toolbar button & Layer-5 tooltip fix, 7 GUI textures, 4-language parity (`113` keys), and unit tests on `feat/ui-optimization-mc120`. Verified Forge 1.20.1/1.20.4 (`test build`), Fabric 1.20.1/1.20.4 (`build`), `validate_languages.py`, and `verify_artifacts.py` for both `1.20.1` and `1.20.4`.

### [完成] Resolve release PR integration
- Codex, 2026-11-11T17:23:32+08:00: Inspect PR27/28 conflicts and merge current base normally; preserve sealed evidence bytes and published artifacts. Verify superseded PR21/22 contents before closing them.


### [完成] Replace release 1.6.0 with provider-owned Navigate builds
- 2026-11-11T17:11:24+08:00, Codex: Replaced [v1.6.0](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.6.0) on explicit user instruction. Candidate42991712783 / protected Publish42992406825 attempt3 passed. Ten replacement public downloads match candidate/digests; both tags match new sealed sources. Six-JAR audit confirms only adapter removal; generic API and Forge49 guard preserved. Public notes exactly match the requested 1.5.3 structure. See [replacement verification](../validation/release-1.6.0-replacement.md).

- Codex, 2026-11-11T17:03:13+08:00: User explicitly requests replacing release1.6.0 and matching the 1.5.3 note format. Build the merged provider-boundary correction on all six targets, retain the old publication metadata/downloads locally, replace release assets and version tags through normal protected publication, and verify public bytes.


### [完成] Provider-owned navigation boundary
- Codex, 2026-11-11T16:47:01+08:00: User clarified Overlay provides the generic Navigate API; external mods own adapters. Remove production HowToGo discovery/registration, preserve generic availability and chooser, and document the already published binary boundary.


### [完成] Forge 1.20.4 quick-play startup repair
- Codex, 2026-11-11T10:21:59+08:00: final boundary in ca3858b passes 48 native cases and four diagnostic guards on both Forge49 versions; final CI patch class matches runtime bytecode. Evidence: `docs/validation/forge1204-startup-fix.md`. Release gate is separate and requires a fresh candidate.
- Owner: Codex; claimed 2026-11-11T09:43:56+08:00. User explicitly asks to fix 1.20.4. Trace and correct the native initial-resource/Forge-completion ordering, preserve error/warning behavior, isolate from the other five targets, then test production JARs on Forge49.2.0/49.2.13 plus normal startup. No automatic version increment or publication.

### [完成] Release 1.6.0 six-platform acceptance and publication
- 2026-11-11T13:40:41+08:00, Codex: Published [v1.6.0](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.6.0) as formal Latest under the user’s immediate-publication instruction. Protected Publish42967128625 succeeded; all ten public assets were downloaded and exactly match Candidate42953810741 and remote digests; both tags match sealed source SHAs. Forge47 quick-play limitation is disclosed; experimental EventLoop changes are excluded. No further game investigation.
- 2026-11-11T13:38:47+08:00, Codex: User explicitly instructed immediate publication and stopped further investigation, superseding the previous Forge47 quick-play repair prerequisite. Publish unchanged sealed Candidate42953810741 through the protected workflow; disclose the native Forge47.4.0 quick-play timeout and working multiplayer-list path. Experimental EventLoop fix remains unmerged and excluded.
- Codex, 2026-11-11T12:17:53+08:00: User explicitly requires Forge1.20.1 quick-play multiplayer repaired before release. Claim its native handshake diagnosis/fix; keep the verified Forge1.20.4 repair and the 72-case normal-entry evidence. No limitation exception is approved; do not publish Candidate42953810741.
- Codex, 2026-11-11T12:11:59+08:00: Candidate42953810741 passed 72 normal-entry native cases, six-target CI and Publish dry-run42956402233. Forge1.20.4 is fixed and Forge1.20.1 optional-channel negotiation is fixed. Formal release remains held pending the user’s scope choice for the independently reproduced Forge47 quick-play handshake failure; no v1.6.0 tags exist. Final evidence: docs/validation/release-1.6.0.md.
- Codex, 2026-11-11T10:21:59+08:00: startup blocker repaired and verified. Resume fresh-candidate acceptance; do not publish the old candidate. Dedicated/client-only fallback checks remain pending.
- Codex, 2026-11-11T03:28:46+08:00: six builds and 48 normal-flow native cases passed; Candidate 42879095868 / dry-run 42883569831 retained. Publication is blocked by the reproduced Forge 1.20.4 quick-play failure (also without Overlay), plus incomplete remaining candidate checklist items. Resume after a proper loader-startup fix or an explicit revised acceptance scope; do not dispatch real Publish under the current condition. Evidence: `docs/validation/release-1.6.0.md`.
- Owner: Codex; claimed 2026-11-11T01:53:55+08:00. User authorizes version 1.6.0 and publication only after Forge/Fabric 1.20.1/1.20.4 and NeoForge/Fabric 1.21.1 pass. Port current integration/localization, fix failures, seal and test exact candidate JARs, then publish through the existing protected release workflow.




### [完成] Forge1.20.4单人quick-play的Xaero初始化失败
- Codex，2026-10-26 13:32：见验证文档的失败日志；独立服双地图PIDS通过，单人启动不算通过，需production/无Overlay对照定位。


### [功能] 非 TRAIN 轨道渲染开关
- `TrackSampler` 目前只采样 TRAIN 模式轨道。增加配置项按 TransportMode 过滤（BOAT/CABLE_CAR 可选）。
- 验收：配置切换后地图轨道层随之变化。

### [健壮性] Xaero mixin 未命中时显式提示
- `require = 0` 静默跳过导致用户不知道路径层失效。方案：MixinPlugin postApply 已有日志；
  补一个"应用了 mixin 但首帧日志 60 秒未出现"的启动后检查日志（或 README 已有说明，评估是否足够）。

### [文档] walkthrough.md 英文化（可选）
- 面向国际用户的英文版 walkthrough（当前为中文）。

## 完成

- [完成] 1.5.3公开发布说明按用户样例精简 — Codex-Release，2026-10-26 14:18，见本条所在提交。GitHub正文与中英文新增/优化、末尾diff已更新；按要求移除Forge49限制段。回读核对十附件身份/哈希/时间戳及正式标记保持。

- [完成] v1.5.3正式发布 — Codex-Release，2026-10-26 14:07，见本条所在提交。Candidate/Publish通过，六MC/MTR/loader命名JAR及四验证附件重新下载核对SHA256，Latest/双tag/正文diff检查通过；Forge49单人限制已公开，1.5.2未动。

- [完成] 1.5.3四兼容目标双地图基础实机回归 — Codex，2026-10-26 13:32，见本条所在提交。Core4.0.5原生预测、默认折叠/展开、两主题/持久命令、滚轮与悬停通过；Forge49以独立服方式通过，单人Xaero serverData为空的失败保留并待定位。未改生产代码、版本或发布。

- [完成] 1.5.3站点API、双样式PIDS和导航dimmed移植 — Codex，2026-10-26 10:36。四目标104测试/构建/产物及Java17消费者通过，Forge47/49独立可选overlay通道、滚轮API和JM5桥适配；主线NeoForge两地图已测。旧目标新UI实机/真实provider联动仍待发布前QA，详见docs/validation/pids-and-dimmed-1.5.3.md。未发布。

- [完成] GitHub Actions CI/CD — Codex-CI，2026-10-22 22:42。双分支六目标Runner构建与CI Gate、18项工具回归、远端产物复核、六包Candidate、Nightly完整验证/无变更跳过、Snapshot六包与Publish只读演练通过；Environment已配置，规则在本验收提交推送后启用。RELEASE_TOKEN按用户要求稍后配置，不触发正式发布。实现提交main 9ea00e9、compat 7f63367，证据见docs/validation/ci-cd.md。



- [完成] v1.5.2新命名空间正式附件替换 — Codex-Release，2026-10-22 18:21。用户明确授权将io.github.teamcreating.mtrmap构建视为1.5.2正式版；六个MC/MTR/loader命名JAR及SHA256SUMS原位替换，保留完整文件名显示。已从GitHub下载全部新附件，逐一核对SHA256/新包名/LICENSE，发布正文及源码diff同步，仍为Latest正式版。原发布tag保留，正文明确当前附件源码959b7e4/54a0acd。[Release](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.5.2)。

- [完成] 团队Java命名空间迁移 — Codex，2026-10-22 18:14。用户指定io.github.teamcreating.mtrmap，双分支源码/入口/Mixin/反射/构建和当前文档同步，六包均包含原始LICENSE；mod ID/配置/网络和1.5.2保持。六构建及主线86/兼容各89测试、无旧包与入口检查通过；NeoForge/Fabric1.21.1两地图、Fabric1.20.4独立服/JourneyMap5与悬停实机通过，另外三个旧目标本轮只做构建/产物验证。源码提交main b7f646e、compat 4005dd8，详见docs/validation/namespace-migration.md。新包位于../test-builds/v1.5.2-teamcreating-namespace；已发布tag/附件未替换。

- [完成] GitHub v1.5.2正式发布 — Codex，2026-10-22 15:01。用户明确授权发布；六个附件沿用版本-MC-MTR-loader命名，附SHA256SUMS.txt及下载环境标签，中英文说明覆盖相对v1.5.1新增/优化/修复，末尾附v1.5.1...v1.5.2 diff。已设Latest并核对远端7附件大小/哈希/正文；main tag v1.5.2，兼容tag v1.5.2-mc1.20。版本继续固定1.5.2。[Release](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.5.2)。

- [完成] 最新1.5.2移植及四兼容目标回归 — Codex，2026-10-22 10:00，见本条所在提交。纯2D/原生曲线/线路缩放/全图列车动态v1/三级车厢显示与视口索引完成移植；Java17、Core4.0只读车辆accessor、Forge47/49和Fabric通道适配。四目标各89测试、构建及生产产物结构检查通过；四独立服务端与Xaero/JourneyMap6/5实机回归通过。Forge1.20.4首轮原生GLFW崩溃，重试通过且保留未明原因记录。详见docs/validation/platform-matrix-1.5.2.md，版本固定1.5.2，距离/ETA暂停。

- [完成] 第二轮审查：轨道视口剔除、JourneyMap 图标批处理、分块重组校验及跨世界缓存清理 — Codex，2026-09-25 00:43，commit d63ea19；NeoForge/Fabric 构建和单测通过，待实机验证。
- [完成] 共用轨道采样缓存与寻路热路径优化 — Codex，2026-09-25 00:32，commit 78ae6fc；NeoForge/Fabric 构建与单测通过；仅改数据采集和寻路，不改协议格式。
- [完成] 双平台 v1.4.6 正式发布，发布说明按 v1.4.4 差异重写；误发的 v1.4.7 预发布及 tag 已删除 — Codex，2026-09-23 21:12，commit 8357133；NeoForge/Fabric 构建通过，MC 留给 Ben 手动验证。
- [完成] Fabric 1.21.1 并行构建与 NeoForge 双平台构建 — Codex，2026-09-23 15:36，commit f41e62e；源码保留，更正后以 v1.4.6 发布。
- [完成] Xaero 站点/站台图标与轨道共用地图变换，修复 Xaero/JourneyMap 站点纹理裁切 — Codex，2026-09-23 14:09，v1.4.6；`gradlew build` 通过，游戏由 Ben 手动验证。
- [完成] 地标改为地图内小图标，禁止写入普通路标系统 — Codex，2026-09-23 01:37，v1.4.5，commit 4b6146d；build/test 通过，MC 由 Ben 手动验证
- [完成] 全图站点/站台持久航点 + 共线轨道彩虹带 — Codex，2026-09-22，v1.4.4，commit 6a95614；build/test 通过，MC 由 Ben 手动验证
- [完成] ROUTE 直接复用 TRACK 的 MapTrack 数据、drawPolyline、线宽与透明度 — Codex，2026-09-20，v1.4.3，commit 46a87b9；build 通过，MC 由 Ben 手动验证
- [完成] 无 Depot 路径时严格贴轨回退（同 TrackSampler 采样；断路不画直线）— Codex，2026-09-20，v1.4.2，commit e436796；无头测试通过，MC 由 Ben 手动验证
- [完成] 版本哈希探测热更（协议 v3）+ 路线颜色改用 MTR 真实寻路结果（染色渲染） — ZCode，2026-09-20，v1.4.1
- [完成] 路线层沿轨道寻路吸附 + 共线车道偏移（协议 v2，实机验证） — ZCode，2026-09-20
- [完成] 统一版：JourneyMap 集成并入主 mod（v2 API，实机验证通过） — ZCode，2026-09-16
- [完成] NeoForge 1.21.1 移植 + 实机验证 — ZCode，2026-09-05，commit fa8ff07
- [完成] 全网同步（方案C）+ 轨道层 + 路径层重建 — ZCode，2026-09-05，commits 1e9ef5f..100bfab
- [完成] 回退事故排查与仓库健康验证 — ZCode，2026-09-16（HEAD 无损，详见 AGENTS.md §4）

## [完成] MTR 4.0.5 / MC 1.20.1 Forge + Fabric 兼容分支
- 操作者：Codex，2026-09-30 17:06。分支 compat/mtr-4.0-mc-1.20，独立 worktree；移植当前 v1.5.1 功能，保留 main 的 NeoForge/Fabric 1.21.1。
- 范围：构建、入口、网络、MTR 包名、地图渲染、依赖元数据、CI 与文档；无头构建/单测，游戏由 Ben 验证。

- 完成：Codex，2026-09-30 18:15。双构建及每平台 25 项测试、产物检查通过；实现 commit `4b3963e`。MC 1.20.4 尚未移植，实机验证待 Ben 完成。

## [完成] MC 1.20.4 Forge/Fabric 扩展
- 操作者：Codex，2026-09-30 18:58。代码 commit `5652056` 已推送兼容分支；保持 mod 版本 1.5.1，覆盖 MC 1.20.1 / 1.20.4、Forge/Fabric 四目标，各 25 项测试及产物检查通过。新增 Forge 49 / JourneyMap 5 适配，并修正 Fabric 两版本的 JourneyMap 插件入口；main 未改。实机检查由 Ben 手动完成。

## [完成] MC 1.20 实机与独立服务端检查、兼容 JAR 补发
- 操作者：Codex，2026-10-01 17:47。四目标独立服务端均完成开发环境启动；Xaero / JourneyMap 地图、四种图层状态、平移与缩放通过自动或用户手动验证。MTR 4.0.5 测试网格为 2 routes / 5 rails / 6 landmarks。
- MC 1.20.4 JourneyMap 5 工具栏 icon 参数修复初始化异常。四目标 build、每个 25 项测试与产物检查通过；mod、pack、metadata 均为 1.5.1。
- 代码/QA commit `4fce1a6` 已推送。本次打包的四个以 1.5.1 标注并包含 MC / MTR / loader 范围的 JAR 已加入 GitHub v1.5.1 release；保留原两个附件并更新中英文说明。production JAR 独立启动和跨机器联机未验证。

### [完成] Ember theme integration for 1.7.1 — Codex, 2026-12-28 01:01+08:00
- Codex, 2026-12-28T01:03:38+08:00 — Implemented Ember theme switching for the 1.7.1 plan. Parchment uses warm ink and Antique adds rail hatching. Both use paper UI with Ember's existing dock. Validation deferred by request. Claim 293f931, implementation in this commit.
