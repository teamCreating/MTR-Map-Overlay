# STATE.md — 项目权威状态

- Codex, 2027-01-01 01:47 +08:00. PR #43 at 1e15a62. Drag the navigation title bar on the open map. Verified dragging on NeoForge 1.21.1 with Xaero and the built-in terrain map, including folded movement, tab switching and picking another journey after moving right. Java tests passed (270 passed, one skipped).

- Codex, 2026-12-31 21:10 +08:00. PR #43 at 145b5da. The navigation sidebar now keeps the same bounds across results, details and tabs. Buttons and fields have persistent borders. Checked 12 captures at 1440 x 900 on NeoForge 1.21.1, including Xaero and terrain at GUI scales 2 (both) and 3 (terrain). Local tests passed (267 Java, one skipped). Both local Fabric builds passed.

- Codex, 2026-12-31 20:46 +08:00. PR #43 at 5c9fda8. Map and navigation labels use spacing between fields. Branch color tests passed. Refreshed four game captures on NeoForge 1.21.1. Local JUnit results were 265 passed and one skipped.

- Codex, 2026-12-31 17:07 +08:00. PR #43 now shares the station-card action renderer with navigation. Route choices open details directly. Field validation and confirmations replace persistent rule text. Refreshed in-game captures from NeoForge 1.21.1.

- Codex, 2026-12-31 16:39 +08:00. Draft PR #43, feat/builtin-navigation at 2092ca0. N opens the preferred map with a shared planner panel, falling back to Nav terrain. NeoForge 1.21.1 in-game checks covered Xaero and standalone. Local tests passed (264 Java, one skipped, 28 Python). Both Fabric builds passed locally. JourneyMap, Ember, Antique and multiplayer game checks remain open. No release or 1.20.x changes.

- Gemini, 2026-12-27T23:33:00+08:00 (UTC+08:00): Added 4 compressed v1.7.0 WebP screenshots under `docs/assets/screenshots/` (`antique-atlas-board.webp`, `antique-atlas-layers.webp`, `embers-atlas-board.webp`, `surveyor-hoofprint.webp`), refreshed bilingual `README.md` / `README.zh-CN.md`, and created `docs/distribution/1.7.0/` (`modrinth.md`, `modrinth.zh-CN.md`, `curseforge.html`, `curseforge.zh-CN.html`, `summaries.md`, `README.md`) with EML §8 AI disclosure and public `raw.githubusercontent.com` image URLs on branch `docs/v1.7.0-refresh`. Docs/assets only; no mod code, version, or live release/store listings changed.

- Codex, 2026-12-27T23:29:12+08:00 (UTC+08:00). Distribute accepts notes_sha256 to select separately reviewed store copy after candidate verification. The GitHub release and tags stay unchanged.

- Codex, 2026-12-27T23:06:52+08:00 (UTC+08:00). Publish defaults to GitHub only. Distribute previews existing stable tags and can upload verified files to Modrinth or CurseForge after environment approval. [Distribution guide](../CI-CD.md).

- Codex, 2026-12-26T22:25:53+08:00 (UTC+08:00). The approved version is 1.7.0 (9055734). [Release notes](../releases/v1.7.0.md) cover all eight builds. Atlas support applies to Minecraft 1.20.1 and 1.21.1. Earlier in-game captures used the development version before the metadata change.

- 2026-12-26T22:20:50+08:00 (UTC+08:00), Codex. Antique Atlas 4 alone uses ink rails, stamped station marks, woodcut cars, folded paper tooltips, a parchment arrival ledger and a left rail bookmark. Verified the four supported map hosts on 1.20.1 and 1.21.1, plus Xaero and JourneyMap on 1.20.4. The 1.21.4 targets received build and artifact checks only. [Game captures and test results](../validation/antique-atlas.md).

- 2026-12-26T21:30:12+08:00 (UTC+08:00), Codex, `feat/atlas-surveyor`. Optional Ember’s Atlas and Antique Atlas 4 fullscreen hosts share the MTR overlay. Surveyor exposes station landmarks and preserves other providers. Verified 1.21.1 Fabric and NeoForge with all four maps, Hoofprint and peer coexistence on Fabric, and MTR Navigation on NeoForge. 1.21.4 received build and artifact checks only. [Validation and limitations](../validation/atlas-surveyor.md).

- 2026-12-08T18:20:00+08:00 (UTC+08:00), Gemini 4 Neon: Refreshed bilingual `README.md` / `README.zh-CN.md`, added 8 compressed WebP screenshots under `docs/assets/screenshots/`, and created `docs/distribution/1.6.1/` (Modrinth Markdown, CurseForge HTML fragments, and short summaries using public `raw.githubusercontent.com` image URLs) for Release `v1.6.1` (including the MC 1.21.4 supplement, 8 JARs total) on branch `docs/v1.6.1-refresh`. Documentation/assets only; no mod code, version, or published binaries changed.

- 2026-12-04T14:08:00+08:00 (UTC+08:00), Gemini 4 Neon: Merged `origin/main` (`cfa922d`), bumped `mod_version` to `1.6.1`, and prepared bilingual release notes at `docs/releases/v1.6.1.md` on `feat/ui-optimization` in preparation for Release `v1.6.1`.

- 2026-12-04T12:33:00+08:00 (UTC+08:00), Gemini 4 Neon: Redesigned station, platform, and depot landmark styles and zoom scaling logic on `feat/ui-optimization`: added `LandmarkStyle` (logarithmic zoom curves `0.08..3.0`, micro-dot LOD `<0.18`, platform alpha fade `0.50..0.75` and numbered pill badges `>=1.50` for short symbols `<=4` code points, depot fade `0.16..0.28`, parent-station overlap suppression, dynamic `hitRadius >= 6.5`, contrast-safe `RouteColorIndex`, and deterministic painter's order), unified procedural `RenderType.gui()` `LandmarkRenderer` across both Xaero and JourneyMap (with hover/selected halos), wired `OverlayUi`/`XaeroRouteRenderer`, refreshed static fallback `train_station.png`/`train_depot.png`, and added `LandmarkStyleTest`. Verified `validate_languages.py` (113 keys × 4 locales), NeoForge `test build` (`111` tests, `0` failures, `0` errors, `1` opt-in skipped), Fabric 1.21.1 `build`, and real-client NeoForge Xaero + JourneyMap screenshots across far/medium/close zooms and separated platforms.

- 2026-12-04T02:10:00+08:00 (UTC+08:00), Gemini 4 Neon: Completed comprehensive UI optimization on `feat/ui-optimization`: host-safe `OverlayHostLayout` preserving localized text labels (`Routes`, `Tracks`, `MTR ▾`) without overlapping HowToGo `Map display` or Create controls; shared floating Layers Popover (plus JourneyMap native `LAYERS` toolbar button) with `hudDock` and `PidsStyle` persistence; dark `StatusInfo` pill with diagnostic tooltip and top-center `Focus` pill; unified Z-order and single Layer-5 tooltip arbitration fixing JourneyMap train hover icon occlusion and Xaero dual tooltips; `MtrNameFormat` pipe normalization + colored route swatches; `uniqueNear` same-station deduplication preferring `STATION` over `PLATFORM`; ellipsis truncation, adaptive `PidsBoardModel` columns, static route terminus fallback, 3px scrollbar, and `0.45` platform zoom threshold. Validated 113-key 4-language parity, NeoForge 107 tests (1 opt-in skipped), NeoForge & Fabric 1.21.1 builds, and real-client Xaero/JourneyMap screenshots.

- 2026-12-04T01:06:29+08:00 (UTC+08:00), Codex: The 1.21.1 train layer keeps every visible carriage at all zoom levels. Carriage dimensions, details and coupling gaps are defined in world units and projected by the host map. NeoForge and Fabric builds passed. NeoForge reported 103 passing tests and one opt-in save generator skipped. A three-car service was verified in the NeoForge fullscreen maps at approximately 0.24 and 1.04 GUI pixels per block in Xaero, and at 0.25 and 1 in JourneyMap.

- 2026-11-11T17:44:00+08:00 (UTC+08:00), Codex: English/Chinese README refreshed for the published 1.6.0 release, generic provider-owned Navigate and four-language interface. Existing features/requirements/badges retained; stale development adapter claims and Forge49 warning corrected. Markdown and relative-link checks passed. Documentation only; no new game-runtime validation claimed.

- 2026-11-11T17:26:03+08:00, Codex: PR integration conflicts resolved; old PR21/22 evidence and diagnostics are all preserved byte-for-byte. New replacement evidence is additional. Close superseded old PRs; merge refreshed PR27/28 after CI. Release assets, tags and production code remain unchanged.

- 2026-11-11T17:11:24+08:00, Codex: Replaced [v1.6.0](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.6.0) on explicit user instruction. Candidate42991712783 / protected Publish42992406825 attempt3 passed. Ten replacement public downloads match candidate/digests; both tags match new sealed sources. Six-JAR audit confirms only adapter removal; generic API and Forge49 guard preserved. Public notes exactly match the requested 1.5.3 structure. See [replacement verification](../validation/release-1.6.0-replacement.md).

- 2026-11-11T17:03:13+08:00, Codex: User explicitly authorized replacing v1.6.0. Candidate42991712783 builds merged provider-boundary fixes (main af08a84 / compat3adc8ce). No experimental Forge47 patch. Release notes follow 1.5.3 bilingual Added/Optimized structure and two comparison links, with generic Navigate scope. Archive old release identity before replacing old release/tags; no force push.

- 2026-11-11T16:47:01+08:00, Codex: User corrected scope to generic Navigate API with provider-owned adapters. Remove production HowToGo discovery/registration and its dedicated mandatory tests/download from builds. Preserve public API overloads, availability, chooser and dimming. Published v1.6.0 assets/tags remain unchanged and still contain the earlier adapter; this correction is development source only.

- 2026-11-11T13:40:41+08:00, Codex: Published [v1.6.0](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.6.0) as formal Latest under the user’s immediate-publication instruction. Protected Publish42967128625 succeeded; all ten public assets were downloaded and exactly match Candidate42953810741 and remote digests; both tags match sealed source SHAs. Forge47 quick-play limitation is disclosed; experimental EventLoop changes are excluded. No further game investigation.

- 2026-11-11T13:38:47+08:00, Codex: User explicitly instructed immediate publication and stopped further investigation, superseding the previous Forge47 quick-play repair prerequisite. Publish unchanged sealed Candidate42953810741 through the protected workflow; disclose the native Forge47.4.0 quick-play timeout and working multiplayer-list path. Experimental EventLoop fix remains unmerged and excluded.

- 2026-11-11T12:17:53+08:00, Codex: User explicitly chose to fix Forge47.4.0 quick-play multiplayer before publishing. Candidate42953810741 has 72 passing normal-entry cases but is not approved for release. Investigate the native handshake without modifying dependencies or fabricating state; Forge1.20.4 remains verified.

- 2026-11-11T12:11:04+08:00, Codex: Final Candidate42953810741 passed 48 singleplayer and 24 dedicated native map cases across six targets; 12 full-server train hovers reviewed. Native Forge47 quick-play base-control limitation remains explicit. Both Overlay corrections are present. Normal-entry matrix passed; publication held pending scope choice unless explicitly accepted. No tags/release written. See [final acceptance](../validation/release-1.6.0.md).

- 2026-11-11T11:36:44+08:00, Codex: Both fixes merged. New Candidate42953810741 is building main0e65abde / compat5e758c8. Forge1.20.1 full/fallback local production checks pass; quick-play handshake timeout also reproduces without Overlay/QA, while native multiplayer-list entry passes. Retain this base-control observation; publication remains pending exact new-candidate checks.

- 2026-11-11T11:25:43+08:00, Codex: Candidate42946243079 is held after a real Forge1.20.1 MTR-only server failure. NetworkRegistry.ABSENT is ChannelData; object/String equality rejects all three optional channels. Compat source now uses native acceptMissingOr; local build/tests passed and native fallback verification is running. Forge1.20.4 server full-sync/fallback already passed; a fresh candidate is required.

- 2026-11-11T11:10:36+08:00, Codex: Repaired sealed Candidate42946243079 passed six production singleplayer targets (48 native cases, including Forge1.20.4 quick-play and real NeoForge HowToGo handoff). Dedicated sync/fallback remains in progress; no release yet. See [current acceptance](../validation/release-1.6.0-fixed-candidate.md).

- 2026-11-11T10:23:54+08:00, Codex: Forge1.20.4 startup repair verified on49.2.0/49.2.13 (48 native UI cases, four warning/error guards). It is isolated to the compatibility Forge1.20.4 build; main platforms are unchanged. See [repair](../validation/forge1204-startup-fix.md). Release1.6.0 resumes fresh-candidate acceptance; old Candidate42879095868 lacks the repair and is not approved for publication.

- 2026-11-11T03:28:46+08:00, Codex: **1.6.0 is held, not published.** Sealed Candidate 42879095868 passed six-target CI; exact candidate production clients passed 48 normal singleplayer cases (both maps × four languages), including NeoForge real HowToGo handoff/two-provider chooser. Publish dry-run 42883569831 passed. Forge 1.20.4 quick-play still disconnects on 49.2.0/49.2.13 and in a control without Overlay/QA. No v1.6.0 tags or real Publish run; dedicated/client-only fallback and performance checklist items remain unvalidated for this candidate. See [release validation](../validation/release-1.6.0.md).

- 2026-11-11T02:13:51+08:00, Codex: User-authorized release target is **1.6.0**, not yet published. Integration/localization ports build on all six supported targets; compatibility tests report 110 pass/1 generator skip each, main 107 pass/1 skip. Preparing exact-candidate production-runtime acceptance, including the known Forge49 singleplayer issue. Publication remains conditional on all required runtime checks.

- 2026-10-26 14:18，Codex-Release：按用户提供的1.5.2内容与形式精简1.5.3公开release note，保留中英文新增/优化、MC/MTR说明及末尾双分支diff，并按用户明确要求移除Forge1.20.4限制段。已更新GitHub正文并回读比对；十附件ID/名称/大小/SHA256/时间戳及正式版标记保持。只改说明，未更改tag、版本、二进制或已封存Candidate。
- 2026-10-26 14:07，Codex-Release：按用户授权发布GitHub [v1.5.3](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.5.3)，正式版/Latest。Candidate 40276489811、Publish 40277036324通过；锁定main 29ab1e17b3496da2899cc0a6740de8afbd5e7faf / compat e272b35534ab726ea0364a2d38aca9ebe007c655，双tag未移动。六JAR和四验证附件全部重新下载，与候选及远端SHA256相同；完整文件名无自定义label。中英文说明标明MC/MTR/loader、功能/优化、Forge49单人失败及上次release diff。见[发布验收](../validation/release-1.5.3.md)。版本继续1.5.3，旧1.5.2附件保持。
> 每次改变项目状态（版本、依赖、架构、验证结果、重大决策）后**必须**更新本文件。
> 就地编辑本文件（它反映"当前状态"，历史去看 git log 和 RELEASE_NOTES.md）。

- 2026-11-11T01:46:08+08:00, Codex: Development branch `feat/howtogo-navigation-i18n` adds optional HowToGo handoff, per-station Navigate availability and complete en_us/zh_cn/zh_tw/ja_jp resources. NeoForge singleplayer: 16 cases (two maps × four languages × absent/two real providers) passed; published HowToGo 0.2.1 receives the exact native station target. No HowToGo road graph was constructed, so road routing/guidance is not claimed. NeoForge/Fabric builds, 108 Java tests (107 pass/1 opt-in skip), 100-key locale parity and clean production JAR checks passed. Version remains 1.5.3; no release/legacy target changed. See [verification](../validation/howtogo-navigation-i18n-2026-11-11.md).

## 当前版本

- **v1.5.3**：原生站点预测、英式/欧式PIDS与统一导航视图/dimmed API，保留全图列车和纯2D绘制。2026-10-31核对GitHub API，当前为预发布（`prerelease=true`），`releases/latest`为v1.5.2；此前正式发布/Latest描述保留为历史记录。Forge49单人启动失败和验证边界见下。
- 项目标识：MTR Map Overlay；mod ID `mtrmap`；Java 包 `io.github.teamcreating.mtrmap`；客户端命令 `/mtrmap`
- 最后更新：2026-11-11T01:46:08+08:00，操作者：Codex
- 中英文README及`docs/distribution/1.5.3/`分发平台文案已同步1.5.3功能与实时发布状态；官网位于独立目录`../mtrsurveyor-site`，首页、六个新指南页面、现有文档、SEO与changelog已更新，构建及1440/390px检查通过。官网尚未部署，平台简介仅准备未发布；本轮未修改功能代码、版本、tag或附件。
- 2026-10-26 13:32，Codex：补齐Fabric1.21.1和四旧目标的computer-use实机回归，六平台双地图均完成站点折叠/展开、原生ETA和英式/欧式样式检查；各loader滚轮和悬停检查通过。Forge1.20.4单人quick-play遇到Xaero serverData为空而断线，独立本地服务器连接后的双地图通过，单人问题保留待查。未改生产代码，功能源码仍main c1e0314 / compat e041b0a；未发布。详见[验证](../validation/pids-and-dimmed-1.5.3.md)。真实导航provider端到端和大网性能仍未测。
- 版本管理：用户指定1.5.3并授权实施；主线开发版本现为1.5.3，正式版已发布1.5.3，兼容实施分支四目标亦为1.5.3。禁止自行递增其他版本。
- main 保留 NeoForge/Fabric MC 1.21.1；`compat/mtr-4.0-mc-1.20` 另提供 MC 1.20.1/1.20.4 Forge/Fabric + MTR 4.0.5 构建。v1.5.2 发布包含六个 JAR，按精确 Minecraft 版本及加载器选择。
- 中英文 README 已同步六个附件的依赖矩阵、官网文档及 Modrinth/CurseForge、Ko-fi/爱发电入口；仅修改文档及 badge 资产。

## 1.5.3功能与验证记录

- 2026-10-26 10:36，Codex：按用户审阅稿实现旧式默认折叠站点框、英式/欧式PIDS（默认british，`/mtrmap config pidsStyle british|european`持久切换）、精确区段dimmed及统一Navigate provider入口；完成Java17 API、站点原生快照和四旧目标移植。六构建/产物校验、主线101和兼容各104单测、20项CI工具回归、六份API内嵌/独立公开签名及Java17消费者编译通过。NeoForge两地图实测两主题/指令/重启保存/原版信息/折叠展开，修复JM深度及Xaero玩家箭头穿板；最后post-render修复已重启复查。此处10:36的验收尚未包含其他五平台实机；后续补测及Forge49单人限制见上方最新QA记录。真实第三方导航联动和大网/多玩家性能仍未测。详见[验证](../validation/pids-and-dimmed-1.5.3.md)与[API](../api/overlay-api-v1.md)。保留1.5.3，未发布。


- 2026-10-25 22:14，Codex：主线已实现纯Java17公共API产物、Core原生停站/Depot路径目录、区段解析/独立会话/样式、按需共享原生ArrivalsRequest快照、独立可选overlay-1通道、租约/限额/分片与后台编解码。现有单测通过，NeoForge/Fabric1.21.1初版构建通过；NeoForge两地图点击/固定站点板显示原生预测、折叠/滚动/关闭已用computer-use检查。首版UI暴露边缘按钮重叠/JM深度问题，已修复，尚未复查最终UI。用户已审阅图片并要求恢复旧信息框、默认折叠与Expand/Navigate、英式/欧式PIDS及导航区段dimmed，正在实施；六平台移植/最终构建与完整API验收尚未完成，无发布。

- 2026-10-25 17:52，Codex：新增[MTR4.1内部UI研究](../plans/mtr-4.1-ui-research.md)，远端stonecutter HEAD仍f05d99e/4.1.0-beta.2；新Elementa+UniversalCraft与旧Screen并存。借鉴约束式布局、稳定键保留展开、释放时点击/拖动判定、候选列表及父页/保存逻辑；不直接套管理列表的颜色名称分组、移出关闭、全行遍历或WindowScreen根节点。NF重定位gg.essential/Kotlin而Fabric include，直接调用内部控件须实际依赖和旧4.0验证；公共API不泄漏这些类型。UI设计补拖出再拖回不点击、刷新保持展开/焦点、展开站点后各线ETA默认可见。文档/固定源码路径/版本检查通过；本轮无实现/依赖变更、构建或实机测试，更新PR #1。

- 2026-10-25 17:43，Codex：补充[游戏内UI调查与设计](../plans/v1.5.3-ingame-ui.md)：共享图层菜单、固定站点卡片、单一悬停/GUIpx命中、候选消歧、三语言/键盘/小屏布局、分层数据状态及外部聚焦提示/暂时全图覆盖。源码发现Xaero隐藏按钮点击/双提示路径、仅车层维持单机运行、JM查看维度与地标集合差异；属于源码调查，未本轮实机复现。新增U0–U4验收，尤其车层关闭仍需本站ETA推进与JM5/6输入桥。API草案补所有者显示与用户覆盖状态，无特定模组适配或任意UI注入接口。已核对现有双分支源码和固定JM公开API；文档/引用/语言键核对通过，未改生产代码/版本/发布，也没有新UI的构建或游戏测试。更新同一PR #1。

- 2026-10-25 17:34，Codex：新增[站点到站板/扩展API计划](../plans/v1.5.3-station-board-extension-api.md)与[公共API v1草案](../api/overlay-api-v1-draft.md)。单击站点展开固定面板、默认折叠/按需订阅；各线路按方向/目的地和站台区分，复用MTR/TSC给PIDS的原生预测，不新增模拟。站点ETA纳入1.5.3；列车悬停ETA/下一站距离仍暂停。
- 统一MapReadApi/MapViewApi/StationBoardApi：稳定只读目录、精确区段和声明式样式、独立可关闭会话；不主动适配MTR-Navigation/howtogo。当前去重绘制缓存不足以表达有序乘车区段，须新增原生ID/停站occurrence/路径能力并验证歧义；保留静态v8/车辆v1，新增可选能力。
- P0必须核对实际4.1.0-beta.2/4.0.5依赖、原生PIDS对照及重复平台/多路径夹具；源码Core主线不能等同已发布MTR内嵌版本。原生到站候选限额不保证每线路完整，必须显式LIMITED；目标维度查询由服务端原生操作完成。
- 本轮只验证文档UTF-8/相对链接/源码固定SHA和文件路径及git diff --check。没有新功能、API产物、构建或游戏实测，也未发布；下一步见任务看板P0实施项。

## 平台与依赖

| 项 | 值 |
|---|---|
| 目标平台 | NeoForge 21.1.249 或 Fabric Loader 0.16.14 + Fabric API 0.116.17 / Minecraft 1.21.1 |
| MTR | 4.1.0-beta.2（NEOFORGE-4.1.0-beta.2+1.21.1） |
| Xaero's World Map | 1.45.0+（neoforge-1.21.1） |
| Xaero's Minimap | 26.4.2+（neoforge-1.21.1） |
| JourneyMap | 1.21.1-6.0.8+（可选；v2 API 2.0.0-1.21.1） |
| 构建 | NeoForge：ModDevGradle 2.0.146 / Gradle 8.8；Fabric：Loom 1.16.3 / Gradle 9.4.1；JDK 21 |

## 架构现状

- 2026-10-22 22:22，Codex-CI：接入新命名空间双分支CI及稳定CI Gate、参数化产物校验；main新增自动Snapshot、按双SHA跳过的Nightly、固定六包Candidate及手动审批Publish。18项CI工具回归测试、既有六包校验和候选封装/篡改拒绝本地通过；GitHub Runner六目标及CI Gate、远端产物复核、Candidate、Nightly完整/跳过、Snapshot六包及Publish dry-run验收通过；Environment已设，维护分支规则在验收提交推送后启用。RELEASE_TOKEN按用户选择稍后配置，详见docs/validation/ci-cd.md。当前不发布正式版、不改版本或已发布产物。说明见docs/CI-CD.md。

- 2026-10-22 18:21，Codex-Release：按用户明确要求，GitHub v1.5.2的六个旧JAR已替换为新命名空间io.github.teamcreating.mtrmap构建，SHA256SUMS和中英文说明同步。重新下载七附件核对哈希/新类路径/LICENSE通过，完整文件名显示无自定义label，保持正式版/Latest。当前附件源码main959b7e4、compat54a0acd，正文包含精确源码链接和与v1.5.1的更新diff；原tag保留未强推。版本继续1.5.2。

- 2026-10-22 18:11，Codex：用户指定Java包迁移为 `io.github.teamcreating.mtrmap`，maven_group=`io.github.teamcreating`；双分支源码/入口/Mixin/反射/构建/验证脚本及当前源码链接同步，原始LICENSE随六包分发。mod ID、配置名、资源/网络标识和协议保持，107/111个Java文件反向替换核对仅包名差异；六构建和各86/89项测试、产物无旧类/入口与许可证检查通过。NeoForge/Fabric1.21.1两地图已加载验证，Fabric1.20.4/JourneyMap5已通过，详见docs/validation/namespace-migration.md。版本固定1.5.2；已发布tag和附件保留原样，当时新包名构建未发布；现已按用户要求替换正式附件。

- 2026-10-22 15:01，Codex：用户授权后正式发布GitHub v1.5.2（Latest），六包及SHA256SUMS已核对远端哈希/大小；文件名和标签包含精确MC、MTR、loader及Java。发布标签v1.5.2→32e024c，兼容标签v1.5.2-mc1.20→13b48e0；较测试源码仅文档差异。中英文说明见docs/releases/v1.5.2.md，末尾含v1.5.1...v1.5.2 diff。固定mod_version=1.5.2，不自动递增。

- 2026-10-22 10:00，Codex：完成最新1.5.2向兼容分支四目标移植，以及六平台构建/两地图实机回归；四兼容目标各89项测试，主线86项共用测试。新增六包检查脚本；修复Fabric1.21.1 JourneyMap插件入口，补齐可选开发运行依赖和XaeroLib编译层级。全图远处车辆native nearby=0已在四兼容目标/Fabric1.21.1验证，NeoForge沿用前次证据并复查两地图。Forge1.20.4首轮glfw.dll原生崩溃，单客户端重试通过，根因未定。详情见docs/validation/platform-matrix-1.5.2.md。版本仍1.5.2，纯2D/TSC唯一模拟/距离ETA暂停不变。测试包../test-builds/v1.5.2-platform-matrix；production JAR整合包启动、跨机器联机及大车队性能未验证。

- 2026-10-22 00:34，Codex：**Create 参考车辆显示优化**。完整帧安装建立双帧扫掠包围盒层级索引，动画查询仅处理候选列车；全图成员和网络覆盖不变。共用缩放阈值：远景单列方向符号、中景简化车厢、近景倒角/端窗，修复缩放切换长度反跳；小图标9→5 quads、中景三节25→13。86测试通过/1生成用例跳过，双平台构建通过；NeoForge Xaero native nearby=0下全图三节过弯/缩放/悬停，以及JourneyMap近处三节/远景/悬停检查通过。2000列×8节合成局部查询0.289～0.306→约0.002ms，完整帧安装0.423～0.453→1.273～1.766ms；不是游戏FPS。全网视口仍需处理所有可见车，真实大网/Fabric实机未测。详见docs/validation/train-display-optimization.md；测试包../test-builds/v1.5.2-train-display。1.5.2/静态v8/动态v1/纯2D/TSC唯一模拟保持，距离/ETA暂停。

- 2026-10-21 20:09，Codex：**实现全图简化列车流**。Simulator线程通过公开iterateVehicles/getVehicleCarsAndPositions采全部TRAIN，双bogie取中点、单bogie保留两方向点，24B/节局部XYZ+24B/列double原点。4Hz目标、共享采集/编码、变化定义、独立动态v1能力/租约、完整帧分片、错代/未知定义/大小校验、限流/过期/撤销/清理；静态v8不变。客户端只两点插值和抽象2D绘制，无TSC Vehicle/路径求解/光照。双地图共用控制器及Create参考悬停，车型/线路缺失不猜；缩远跳过尾车绘制分配。修复Xaero单机暂停导致收不到首帧，开启车辆层时保持集成服运行。81项测试通过、1生成用例跳过，NeoForge/Fabric构建通过；NeoForge独立测试副本玩家(2000,2000)、native nearby=0仍显示1列3节运行/过弯，125B位置正文；专服仅装MTR成功启动，无客户端类错误。1000列8节codec正文220899B，非游戏性能成绩。大车队/多人FPS、复杂网络、跨维度及Fabric实机未测。详见docs/validation/global-trains.md；测试包../test-builds/v1.5.2-global-trains。版本1.5.2，距离/ETA暂停，未恢复stash。

- 2026-10-21 17:30，Codex：按用户要求高铁宽度权重 1.4→1.0，与普通 Rail 等宽；轻铁仍 0.7，高铁彩白块保留。现有共线几何测试检查等宽及白块边界，68 普通测试与双构建通过；本次参数调整未重新启动游戏。版本 1.5.2 / 协议 v8 保持，测试包 ../test-builds/v1.5.2-highspeed-standard-width。

- 2026-10-21 14:39，Codex：修复共线→单线结束色带方形台阶及彩色→灰轨底衬叠加宽度楔形；两侧共享实际截面，结束色带在本轨道内 smoothstep 收束，白块 inset 随窄带钳制。参考 Create 世界空间缩放，轨道和总色带随地图缩小，仅整束保留 0.3 GUIpx 半宽下限，肩部/边缘同步收细；轻铁/普通/高铁权重和四线路宽度上限保持。68 普通测试、双构建和 NeoForge Xaero 3×/1.403×、JourneyMap 实机复查通过。详见 `docs/validation/route-joins-zoom.md`；1.5.2 / 静态 v8 / 纯 2D 保持，无网络改动。

- 2026-10-21 14:08，Codex：参考 Create 车厢图标改为最小 7 GUIpx 车宽、白色倒角轮廓/深色框、线路色侧边、浅色车顶及端窗；金色车头箭头读取实际 reversed，缩远为 12×7 定向图标。真实 XYZ/朝向保持，单符号单 hover target，视口含额外显示边距。每节 8/9 quads、三节 25（旧 12），增加为常数绘制成本，静态缓存/网络不增加；未测大车队 FPS。65 普通测试与双平台构建通过，NeoForge Xaero 三节弯道/缩远及 JourneyMap 悬停实测通过；详见 `docs/validation/train-style.md`。版本仍 1.5.2、协议 v8、纯 2D；全图动态流/ETA 仍待实现。

- 2026-10-21 13:34，Codex：修复细线曲线仍为 8 格折线的问题，新增 NativeRailCurve 原生参数导出/解析求值、按 GUI 屏幕误差细分及原生切向，底衬两侧逐顶点 alpha 过渡。Native 曲线 LOD 在每 host 缓存，仅当前视口、最多 maxQuads 个点，车辆更新复用；Core 初始化包围盒扫描有界。**静态协议现为 v8 / `_v8`，两端需一起更新，mod 仍 1.5.2、纯 2D。** 61 普通测试通过，生成用例跳过，双平台构建通过；NeoForge 已在约 34× 地图缩放查看绿色轻铁弯道。数值/成本/限制见 `docs/validation/native-curves.md`。以下 v7 记录为历史状态。

- 2026-10-21 12:53，Codex：实际启动 NeoForge 1.21.1，两个地图均验证 3 节待发车厢及悬停真实 XYZ；移除误用的 getIsOnRoute 过滤、加入限频采集诊断/中性色及缩远标记对比轮廓。曲线端点归一/共享截面、岔口主走廊延续、共线宽度渐变、同色往返去重、Depot 未实际染色线路恢复回退；53 普通测试通过（生成用例显式跳过），双平台构建通过。生成测试存档改为 -PgenerateTestWorld 显式触发。纯 2D / 1.5.2 / 静态 v7 保持。**全网动态流和 ETA 仍未实现，实机车辆为停放状态，未验证长时间营运移动。** 详见 `docs/validation/runtime-trains-routes.md`。

- 2026-10-21，Codex：落实 Create 式静态/动态分离缓存。两个地图各自使用 PlanarMapCache，snapshot identity/scale/开关/视口 guard 失效；静态 quad list 共享，姿态不变整场景复用，pose 更新仅重建车厢。每 host 最多保留 100000 总 quads，超限正确无缓存绘制，源 identity 弱引用，连接清理释放。48 测试和双平台构建通过；120 帧合成几何工作负载 static builds 120→1、线程分配约 674→14MiB，非游戏 FPS。详见 `docs/validation/planar-cache.md`。纯 2D、协议 v7、版本 1.5.2 保持；全网动态通信未实现。

- 2026-10-21，Codex：按用户要求改为纯 2D，PlanarMapScene 使用 primitive X/Z 四边形，移除所有高度细分/排序和轨道遮车判断；hover 只检查每个可见车厢/标记一个目标。原生 XYZ、协议 v7、样式、实际端点连接语义保持。39 测试和双平台构建通过，三种坡度数量场景均为 52000 quads，预览已检查，未游戏内实测。见 `docs/validation/planar-map.md`；以下历史高度记录已经被此项取代。

- 独立 MTR 地图叠加项目，直接读取 MTR 数据并绘制到 Xaero / JourneyMap；不集成 MTR Surveyor 地图。
- NeoForge 与 Fabric 使用各自入口、配置、客户端命令及网络适配，共用地图数据、渲染与协议 v8（轨道 double XYZ + 原生曲线，独立 `_v8` 通道，需匹配客户端和服务端）。双平台 v1.4.6 已正式发布，说明基于上一正式版 v1.4.4 的差异；误发的 v1.4.7 预发布和 tag 已删除。两平台构建及 NeoForge 单元测试通过。
- 旧 `mtrsurveyor.toml` 在新配置不存在时复制为 `mtrmap.toml`；全网同步需客户端和服务端都运行 `mtrmap` ID 版本。
- Xaero 地标图标（World Map overlay 直接绘制；不进入 waypoint/Minimap/HUD）——构建通过，待 Ben 实机验证
- Xaero 地标与轨道共用世界坐标变换，站点/站台拖动缩放不再按屏幕像素取整；Xaero/JourneyMap 站点纹理按实际 32×32 完整采样——构建/测试通过，待 Ben 实机验证
- 路径层（GuiMap mixin + XaeroRouteRenderer：路线层/轨道层/开关/悬停）——稳定
- 全网同步（C2S RequestNetworkSync → Simulator 线程采集 → 200KB 分块 S2C → MapDataCache）——稳定
- 纯客户端回退（无服务端组件时用 MTR 半径数据）——稳定
- JourneyMap 地标（v2 API MarkerOverlay，station/platform/depot，自动检测）——稳定（实机验证）
- 路线颜色染色（服务端 depot 真实路径 + 协议 v4；ROUTE/TRACK 共用 MapTrack 与 drawPolyline）——无头测试通过，待 Ben 实机验证
- 无 Depot 路径回退（铁路网最短路，直接返回 TRACK 层 MapTrack）——无头测试通过，待 Ben 实机验证
- 全图地图地标（协议 v5 服务端地标快照；Xaero 直接绘制，JourneyMap 仅 Fullscreen）——构建/测试通过，待 Ben 实机验证
- 共线彩虹带（唯一物理轨道一次绘制；route ID 稳定排序的横向色带；真实轨道悬停）——构建/测试通过，待 Ben 实机验证
- 轨道采样复用（服务端每个快照按物理轨道采样一次，客户端车辆路径复用 TRACK 几何；仅有回退路线时构建寻路图）——NeoForge/Fabric 构建及单测通过，待实机验证
- 渲染与同步边界检查（轨道包围盒用于 Xaero/JourneyMap 视口剔除；JourneyMap 图标按纹理/颜色/透明度合批；分块重组限制大小并校验元数据；切服清理客户端回退缓存）——NeoForge/Fabric 构建及单测通过，待实机验证

- 2026-10-18 三种路线样式：Core RouteType 进入服务端、客户端车辆回退、路线 palette 和协议 v6；更改类型会触发哈希更新。轻铁 70%、普通 100%、高铁 140% 且彩白交替、连续色边。共线权重分配，四条以内保留单独宽度，更多路线限制总宽；物理连续链统一方向及累计相位，环线适配完整块对，低缩放/窄色带简化。
- 2026-10-18 验证：NeoForge 与 Fabric 构建通过，NeoForge 29 项测试通过；共用几何生成无头 PNG 预览并检查。未启动 Minecraft，尚未做游戏内视觉及新旧客户端混连验证。详见 `docs/validation/route-styles.md`。MC 1.20 兼容分支本次未改动，仍为 v1.5.1。

- 2026-10-19，Codex：MTR 原生车体/转向架姿态 → MapCar XYZ，两个地图共用 HeightMapScene，坡道片段按高度排序，上层轨道遮挡下穿车厢及其悬停；配置/命令 trainCars，默认开启。仅附近玩家维度数据，不含 ETA。轨道采样与静态快照保留原生 Y，协议 v7 double XYZ；负高度及远坐标精度已验证。
- 验证：37 项测试、NeoForge/Fabric 构建通过，实际共用几何的合成高度预览已检查；未启动 Minecraft，未做性能基准。完整限制和待验项目见 `docs/validation/train-height.md`。MC 1.20 兼容分支未改动。

## 已验证功能（最近一次实机测试）

- 2026-09-05，runClient + quickplay TestWorld + MTR/Xaero 实装：
  - mixin 应用、渲染钩子激活（日志 `Path layer render hook`）、ROUTES/TRACKS 开关可见（截图确认）
  - 全网同步全链路（三个维度快照 请求→发送→应用）
  - 会话无 mod 相关报错
- 回归测试清单：见 `walkthrough.md` §7

## 设计基线与后续验证

- 2026-10-21 20:09，Codex：`docs/plans/global-train-sync.md` 的简化锚点主线已落地，实际协议和证据见 `docs/validation/global-trains.md`。六平台小网格实机矩阵已在2026-10-22完成；仍待真实大车队/多人性能与复杂网络；不恢复旧full-bogie/进度/客户端模拟方案。距离/ETA继续暂停。

- 下列 2026-10-19/20/21 早期设计记录为历史；其中路径进度客户端求解、视口细节订阅、下穿和 PIDS 实施顺序已被最新要求取代。

- 2026-10-21，Codex：下穿时空复杂度见 `docs/plans/underpass-complexity.md`。当前细分画家每帧 O(R+A+P+H+C+Q log Q)、工作空间 O(Q)，不做车厢/轨道全对全相交。数量 probe 确认 10000 段/4 线路/500 车厢的合成场景平地 52000、坡道最高 209000 quads；未做帧时间或实际内存测量。优先静态缓存/对象复用、段级索引，严格局部遮挡另评估独立深度；保持 1.5.2。

- 2026-10-21，Codex：Create 源码研究见 `docs/plans/create-train-map-research.md`，固定 `mc1.21.1/dev` 的 `7ff2760e4924d35d4bc2e22c4b19923f0178cd16`。确认独立地图订阅、全网车厢两点 float 流、定义独立同步、到包插值与静态纹理缓存；light codec 仍含文本，高度为近似。调整 G0 先做全网原生姿态端到端原型，进度优化按实测决定，静态缓存前移。仅研究/文档，当前功能与 1.5.2 不变。

- 2026-10-20，Codex：用户明确要求全图列车。详细通信方案见 `docs/plans/global-train-sync.md`：服务端全网概要 2Hz＋任意地图视口完整车厢进度 4Hz、共享定义/采集、能力/租约、原子分片、修订/删除/过期与预算；当前仅规划，尚未实现，频率和性能均为待测目标。正式验收必须包含远离所有玩家/未加载区块中的实际列车及其完整车厢。版本保持 1.5.2。

- 2026-10-19，Codex：列车车厢/位置/所属线路/ETA 规划见 `docs/plans/train-map-design.md`，按实际 Core 4.1 API 核验，分 P0–P4 验收。后续按用户要求先实现附近车厢 XYZ 和高度绘制；全网动态流及 ETA 仍待实现。

## 已知限制

- 只渲染 TRAIN 模式轨道（路径层；JourneyMap 地标不受限）
- 全网动态列车需两端更新到支持动态v1的构建；无此能力仅附近回退。真实XYZ参考点投影为抽象2D，离散插值可能切弯，无侧倾/高度遮挡；距离/ETA暂停。原生元数据可能为空，显示“—”；真实大车队/多人性能未验证；六平台小网格功能实机回归已完成。
- 洞穴图层下路径线悬浮（与 Create 行为一致）

## 历史要点

- 2026-09-23：v1.4.5 撤销将全量地标写入 Xaero waypoint 的方案。Xaero 改为在 `GuiMap`
  直接绘制固定像素小图标；JourneyMap `MarkerOverlay` 限定 `Fullscreen`，不在 Minimap 显示。
  旧 `[MTR]` Xaero waypoint 首次进入世界时自动清理。

- 2026-09-22：v1.4.4 协议升级 v5，完整快照新增站点/站台/车辆段；路线改为引用唯一 rail ID。
  Xaero 对全维度地标做增量对账，附近客户端回退不再清除远处持久航点。共享物理轨道沿 TRACK
  原几何只绘制一次，并按稳定路线顺序横向分成多色 ribbon。

- 2026-09-20：v1.4.3 删除独立路线折线绘制模型；ROUTE 改为物理轨道 `MapTrack` 列表，
  与 TRACK 共用同一 `drawPolyline`、线宽、透明度和视口裁剪。快照协议升级 v4。

- 2026-09-20：v1.4.2 修复无 Depot 路径时的站点直线回退；回退路径必须来自铁路网且逐点复用
  轨道层采样，断路时不绘制伪造直线。无头测试通过，未由 agent 启动 Minecraft。

- 2026-09-20：v1.4.1 路线颜色改用 MTR 真实寻路结果（Depot.getPath）+ 哈希探测热更（协议 v3）；
  Dijkstra 自研寻路移除。

- 2026-09-20：v1.4.0 路线寻路吸附上线（RoutePathfinder + 协议 v2 + 车道偏移），实机截图验证三线并行。

- 2026-09-16：v1.3.0 统一版——JourneyMap 集成并入主 mod（v2 API），实机验证通过。

- 2026-09-05：v1.2.0 完成 Forge 1.20.1 → NeoForge 1.21.1 整体移植并实机验证（commit fa8ff07）。
- 2026-09-16：回退事故（某 agent 按过时认知暂存了旧 Forge 架构，后自行 reset 丢弃；HEAD 无损）。
  详见 AGENTS.md §4。
