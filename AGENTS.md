# AGENTS.md — 多 Agent 协作协议（必读，优先级最高）

> **任何 AI agent（Claude Code / Codex / ZCode / 人类协作者）在本仓库开始工作前，必须完整阅读本文件。**
> 本文件的存在原因：2026-09-16 发生过一起事故——某个 agent 按过时认知把仓库暂存区整体回退到已废弃的
> Forge 1.20.1 架构（丢弃了整个 NeoForge 移植），险些毁掉两周的工作。以下规则是为了让这种情况不再发生。

## 当前兼容分支例外（2026-09-30，Codex）

本 worktree 为用户明确要求的 `compat/mtr-4.0-mc-1.20` 分支：**Forge/Fabric MC 1.20.1 / 1.20.4 + MTR 4.0.5，当前开发 mod/pack/metadata 为用户指定 v1.6.0（六目标候选验证后发布）**。用户于2026-10-22明确要求移植最新功能后测试所有平台。禁止将这里的 Forge 代码覆盖回 main。下文的 NeoForge 1.21.1 平台约束适用于 main；本分支遵循上面的兼容目标。构建 Gradle 用 JDK 21，产物为 Java 17；`gradlew build` 与 `fabric/gradlew -p fabric build` 均运行共用测试；加 `-Pminecraft_version=1.20.4` 构建独立 1.20.4 目标。权威状态见 STATE.md，构建/功能说明以本分支 README 为准。

## 0. 三条铁律（违反 = 事故重演）

1. **平台已定，禁止回退**：本项目须持续支持 **NeoForge 1.21.1 + MTR 4.1.0-beta.2**；另有并行的 Fabric 1.21.1 构建，不能以移植为由移除 NeoForge。
   main 分支上不存在 Forge 1.20.1 代码（旧代码只存在于 git 历史 `77121f5` 之前）。
   如果你发现工作区/代码"看起来像 Forge 1.20.1"或与你记忆中的项目不符——**是你的认知过时了**，
   请先读 `docs/agents/STATE.md` 和 `walkthrough.md`，而不是"修复"它。
2. **版本号由用户决定**：用户于2026-11-11指定1.6.0并要求六目标测试通过后发布，本兼容移植的开发版本为 `mod_version=1.6.0`；禁止自动递增。
   版本号会自动展开进 `META-INF/neoforge.mods.toml` 和 `pack.mcmeta` 的 description
   （`pack.mcmeta` 用 `${version}` 占位符，不要手写死版本号）。
3. **禁止破坏性 git 操作**：不得执行 `git reset --hard`、`git checkout <ref> -- .`、`git push --force`、
   `git clean -fd`、`git branch -D`。工作区与 HEAD 不一致时，用 `git stash`（加说明）或先 diff 确认再逐文件处理。
4. **先领任务，再动代码**：任何非 trivial 修改，必须先在 `docs/agents/TASKS.md` 认领（claim），
   完成后释放。两个 agent 不要同时改同一批文件。

5. **所有 Release Notes 必须由用户本人先审稿、再明确授权**。首次发布或修改任何平台上已发布的内容前，必须将本次完整定稿（含各语言版本、截图和链接）交给用户人工审阅。只有用户明确同意按该稿发布或修改后，才能执行获准的操作，包括触发会同步线上内容的自动化流程。
   未获明确同意时只能准备草稿。要求撰写或修改草稿、测试通过、版本确认、历史授权或用户未回复均不代表同意上线。定稿有任何改动，必须重新提交用户审阅并取得明确同意。

## 1. 工作流程（每个 agent 每次会话执行）

```
① 读 docs/agents/STATE.md        ← 项目当前权威状态（版本/平台/已验证功能/已知问题）
② 读 docs/agents/TASKS.md        ← 任务看板：认领空闲任务，或在 MESSAGES.md 提案新任务
③ 开始工作前：在 TASKS.md 把任务标为 [进行中，操作者=你的名字，时间]
④ 工作（小步提交：每完成一个逻辑步骤 commit & push 一次）
⑤ 完成后：
   - 更新 STATE.md（若改变了项目状态：版本/依赖/架构/验证结果）
   - 在 TASKS.md 标记任务完成
   - 在 MESSAGES.md 追加一条消息告知其他 agent（格式见文件头）
   - commit & push
```

## 2. 消息与状态文件的写法约定

- `STATE.md` / `TASKS.md`：**就地编辑**（它们是"最新状态"，不是日志）。
- `MESSAGES.md`：**只追加，不修改、不删除**他人消息（它是交流记录）。新消息加在最上面。
- 每条状态/消息必须带：操作者标识 + 日期时间（`YYYY-MM-DD HH:MM`）。
- 冲突处理：push 被拒（远端有新提交）时 `git pull --rebase` 解决后再推；不得强推。

## 3. 项目速览（详情见 walkthrough.md，速览可能滞后，以 STATE.md 为准）

- **是什么**：独立的 MTR 地图叠加 mod，直接读取 MTR 网络数据并绘制到 Xaero's World Map / JourneyMap；不集成 MTR Surveyor 的地图。
- **当前标识**：mod ID `mtrmap`，Java 包 `io.github.teamcreating.mtrmap`，客户端命令 `/mtrmap`。
- **平台**：NeoForge 21.1.249 或 Fabric（MC 1.21.1）/ MTR 4.1.0-beta.2 / Xaero World Map 1.45.0 / Minimap 26.4.2。
- **构建**：JDK 21，NeoForge `./gradlew build`，Fabric `./fabric/gradlew -p fabric build`（详见 walkthrough.md §6）。
- **测试**：`./gradlew runClient -Pquickplay=TestWorld`，日志检查清单见 walkthrough.md §7。

## 4. 事故记录（为什么有这份协议）

- **2026-09-16 回退事故**：某 agent 将工作区+暂存区整体回退为已废弃的 Forge 1.20.1 代码
  （删除 network/ 包、neoforge.mods.toml、路径层渲染器，共 -1574 行），随后自行 `git reset` 丢弃。
  HEAD 未受损，但暴露了"agent 凭过时记忆行动"的风险。此后任何 agent 若认为项目"坏了/回退了"，
  第一反应应是核对 `STATE.md` 与 `git log`，而不是动手恢复。
