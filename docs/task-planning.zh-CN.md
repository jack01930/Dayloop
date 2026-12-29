# DayLoop 任务规划开发与分支管理

**最后更新** 2026-12-29 · **当前进度** 分阶段功能场景累计通过 30/30 项，[第五轮专项联合验收](#第五轮专项联合验收)通过。六个阶段均已向源仓库提交 PR。A 待审核，B～F 均为 Draft，关联的 Issue 保持开放。**下一步** 等待 [#6](https://github.com/jack01930/Dayloop/pull/6) 合并，随后核对 [#8](https://github.com/jack01930/Dayloop/pull/8) 的差异并复测，再转为正式评审。

[开发分工](#开发分工) · [分支与交付](#分支与交付) · [验收清单](#验收清单) · [构建与回归](#构建与回归) · [进度日志](#进度日志)

## 进度总览

按 [#2 任务体系][i2] → [#5 任务管理][i5] → [#3 日历规划][i3] → [#4 快捷添加][i4] 的顺序推进。可并行预审，按 [#6](https://github.com/jack01930/Dayloop/pull/6) → [#8](https://github.com/jack01930/Dayloop/pull/8) → [#9](https://github.com/jack01930/Dayloop/pull/9) → [#10](https://github.com/jack01930/Dayloop/pull/10) → [#11](https://github.com/jack01930/Dayloop/pull/11) → [#12](https://github.com/jack01930/Dayloop/pull/12) 的顺序合并。

| 阶段 | Issue | 交付内容 | 计划分支 | 人日 | 状态 | PR 或验收记录 |
| --- | --- | --- | --- | ---: | --- | --- |
| A | [#2][i2] | 数据库升级与迁移 | `feat/2-task-schema-zsj` | 1～2 | 待审核 | [PR #6](https://github.com/jack01930/Dayloop/pull/6) · [验证记录](#进度日志) |
| B | [#2][i2] | 排期与完成规则 | `feat/2-task-scheduling-zsj` | 2～3 | Draft，依赖 [#6](https://github.com/jack01930/Dayloop/pull/6) | [PR #8](https://github.com/jack01930/Dayloop/pull/8) · [阶段差异与验证](#阶段-b-的-pr-草稿) |
| C | [#2][i2] | 任务表单与双环 | `feat/2-task-form-zsj` | 1～2 | Draft，依赖 [#8](https://github.com/jack01930/Dayloop/pull/8) | [PR #9](https://github.com/jack01930/Dayloop/pull/9) · [阶段差异与验证](#阶段-c-的-pr-草稿) |
| D | [#5][i5] | 任务管理与范围编辑 | `feat/5-task-management-zsj` | 2～3 | Draft，依赖 [#9](https://github.com/jack01930/Dayloop/pull/9) | [PR #10](https://github.com/jack01930/Dayloop/pull/10) · [阶段差异与验证](#阶段-d-的-pr-草稿) |
| E | [#3][i3] | 日历与未来规划 | `feat/3-calendar-planning-zsj` | 2～3 | Draft，依赖 [#10](https://github.com/jack01930/Dayloop/pull/10) | [PR #11](https://github.com/jack01930/Dayloop/pull/11) · [阶段差异与验证](#阶段-e-的-pr-草稿) |
| F | [#4][i4] | 快捷添加与连续创建 | `feat/4-quick-add-zsj` | 1～2 | Draft，依赖 [#11](https://github.com/jack01930/Dayloop/pull/11) | [PR #12](https://github.com/jack01930/Dayloop/pull/12) · [阶段差异与验证](#阶段-f-的-pr-草稿) |
| 联合验收 | 全部 | 30 项场景与专项回归 | `feat/4-quick-add-zsj` | 1～2 | 已验收 | [第五轮记录](#第五轮专项联合验收) · 模拟器 Debug 冷启动 16/16 无 ANR |

预计 **10～17 人日**，不含等待上游审核的时间。功能可作为 1.4.0 候选范围，版本号和发布安排由维护者决定。

**更新方法**

1. 开始或交付某个阶段时，更新表中的状态、PR 链接和文首的当前进度、下一步及日期。可用状态为待开发、开发中、Draft、待审核、待合并、已合并、受阻、已验收。
2. 每条验收场景有独立编号。实测通过后将 `[ ]` 改为 `[x]`，在[进度日志](#进度日志)记录编号、验证版本和证据。未执行或受阻的场景保留为空，写明原因。
3. PR 合并和功能验收分别跟踪。后续阶段才能验证的场景继续保留，回归失败时重新打开对应勾选项。

## 开发分工

### A · 数据库升级与迁移

**目标** 让全新安装和从 1.3.0 升级的用户都能继续使用现有功能。先保留旧界面的读写能力，等 B、C 完成后再开放新功能。

- 以 [Room v1 结构](../dayloop/schemas/io.github.jack01930.dayloop.PlanDb/1.json) 为基线，设计 v2，导出新结构并保留 v1。在 `MainActivity.kt` 的数据库构建处注册显式迁移，添加真实旧库升级测试。禁止用清库方式处理迁移失败。
- 原日常习惯迁为每日重复。原阶段目标迁为无结束日期的自定义任务，期间完成一次。保留原有任务标识、逐日记录、当前勾选、排序、分类、归档和媒体关联，不用今天的状态覆盖历史。
- 核对 `Language.kt` 和首次启动示例。旧版示例仍能随语言切换，用户自定义内容保持原样。

[Room v2 结构](../dayloop/schemas/io.github.jack01930.dayloop.PlanDb/2.json) 保留了原有四张表，新增下列排期、指定日期、例外和完成记录表。[迁移脚本](../dayloop/src/main/java/io/github/jack01930/dayloop/Migration1To2.kt) 保留历史快照及附件所用的日期和任务 ID。

| 数据对象 | 保存内容 |
| --- | --- |
| `Task`、`Category` | 基本资料、分类、顺序、归档状态 |
| `TaskSchedule`、`TaskDate` | 执行方式、开始日、可选结束日、离散日期、完成方式 |
| `TaskException` | 单日取消、单日修改等例外 |
| `TaskCompletion` | 完成生效日、实际操作时间及撤销所需的原记录 |
| `PlanDay`、`Entry` | 已发生的每日记录、历史快照、备注和媒体关联 |

**通过条件** 全新安装和旧库升级均通过。旧界面可增改任务、跨天打卡、归档和恢复。升级前后核对含备注和附件的样本。

**交给 B 的兼容约定**

- A 保留现有界面和 `Task.daily`、`Task.carry`。新建、打卡和切换类型时，仓库在同一事务内维护新表。B 接入排期查询时，继续以原始 `Entry` 为已发生日期的历史依据，保留用户单独修正过的记录。
- 旧版没有保存切换类型的时间或实际打卡时间。迁移按最近一次类型切换后的首条同类型快照确定当前计划起点。每日打卡逐日迁移，仍保持完成的阶段目标以最后一段连续完成记录的起点作为生效日。旧记录的 `completedAtMillis` 留空。
- [升级测试](../dayloop/src/androidTest/java/io/github/jack01930/dayloop/MigrationChecks.kt) 用已发布的 v1 结构创建独立磁盘库，验证迁移、关闭重开、跨日及日期回拨。新日期选择、未来排期与共享完成撤销留待 B、C。

### B · 排期与完成规则

**目标** 给定任意日期，统一计算可见任务、完成状态、统计值和操作影响范围。先用固定日期的测试验证，再接入界面。

- 建议由 `ScheduleResolver` 处理每日重复、单日、连续、离散和不限结束日期的安排。起止日均包含在内，先应用单日例外，支持跨月、跨年和闰日。
- `CompletionPolicy` 区分每日独立完成和期间完成一次。后者只从完成生效日向后续执行日传递。撤销前返回原生效日和影响范围，确认后撤销原记录。备注和媒体不传播。
- `ProgressCalculator` 统一计算双环、历史综合完成率和未来自定义任务数。每项任务在每个执行日只计一次。
- `PlanRepository` 负责事务及日期范围查询。分开处理未来计划与真实换日，按需计算未来清单。提前规划一年不生成沿途全部每日快照，也不触发系统日期回拨保护。

**通过条件** 通过 [#2 验收](#任务体系) 中的日期与状态测试。验证 25 日提前勾选 28 日、从后续日期撤销、漏开应用数天后再进入、真实系统日期回拨四种情况。

**交给 C、D、E 的接入约定**

- [排期与完成规则](../dayloop/src/main/java/io/github/jack01930/dayloop/Scheduling.kt) 使用本地自然日的 epoch day。C 通过 `createScheduled(task, spec, completedDay)` 原子写入计划、指定日期和可选的初始完成记录。单日和离散日期用 `ScheduleSpec.selected`，连续日期与每日重复的结束日可为空。
- [日期范围查询](../dayloop/src/main/java/io/github/jack01930/dayloop/PlanWindow.kt) 按需合并排期、单日例外和完成记录。D 负责例外编辑和主动结束的交互。E 使用 `read(selected)` 在同一事务内获取所选日清单和可见日期的统计数据，测试与 `progress(start, end)` 交叉核对。查看未来日期不写入 `PlanDay`。
- [仓库](../dayloop/src/main/java/io/github/jack01930/dayloop/Plan.kt) 的 `setCompleted` 返回空值表示操作已处理。返回 `UndoPreview` 时，原记录尚未撤销。E 展示原生效日、结束日和例外或离散日期。取消时丢弃预览，确认时调用 `confirmUndo`，范围已变化则重新获取预览。日历中的历史记录保留单日修正行为。
- [SchedulingChecks](../dayloop/src/androidTest/java/io/github/jack01930/dayloop/SchedulingChecks.kt) 已接入 `PlanChecks`。本阶段验证数据层与规则，未开放新建表单、日历翻至未来或撤销弹窗。

### C · 任务表单与双环

**目标** 通过「管理」完成新任务的创建与编辑，提取可供 F 复用的表单内容。

- 在 `Manage.kt`、`Dayloop.kt`、`MainActivity.kt` 接入统一表单。每日重复可设置结束日期。自定义日期支持单日、连续多日、离散多日及明确选定的「不限」。
- 仅自定义时间覆盖多个执行日时显示完成方式。切回单日或每日重复时清理不适用的状态。支持指定完成生效日。
- 在 `Home.kt` 更新卡片与双环。珊瑚红外环统计每日重复，紫色内环统计自定义任务。统一概览、筛选和表单用词，更新中英文资源、说明和截图。

**通过条件** 从管理页可创建各类计划，测试覆盖日期切换与进度变化。与 D 有关的结束操作在 D 再验收。

**已实现与后续接入**

- 「管理」右上角的「＋」默认每日重复。在任务管理中筛选「自定义时间」后新增，默认选中今天单日。[TaskFields](../dayloop/src/main/java/io/github/jack01930/dayloop/Manage.kt) 与 [ScheduleFields](../dayloop/src/main/java/io/github/jack01930/dayloop/ScheduleFields.kt) 只负责表单内容，F 可用所选日期初始化 [TaskDraft](../dayloop/src/main/java/io/github/jack01930/dayloop/TaskDraft.kt)，自行处理保存后的导航。
- 自定义连续日期默认两天，可明确选择结束日期「不限」。仅多个执行日显示完成方式，默认每天独立完成。新建单日或期间完成一次的任务可直接勾选已完成，后者必须从执行日期中选择生效日。
- 编辑时读取完整排期。新增的过去日期补建记录，已有历史快照保持原样。可能移除今日备注、附件或影响现有打卡的改动会被拦截。D 继续实现按范围修改与主动结束，E 接入日历和撤销确认。
- [TaskFormChecks](../dayloop/src/androidTest/java/io/github/jack01930/dayloop/TaskFormChecks.kt) 接入 `PlanChecks`。中英文说明与截图已同步，可查看[中文表单](images/zh-edit.png)和[今日双环](images/zh-today.png)。

### D · 任务管理与范围编辑

**目标** 按计划管理任务，保留历史信息。向 E 提供可从选中日期发起的编辑和取消操作。

- 管理页按「进行中、未开始、已结束、已归档」筛选，支持名称搜索及执行时间过滤。每个计划只列一次。到期与完成分别判断，离散日期的空档不视为结束。
- 单日直接编辑。每日重复及独立打卡的多日任务提供「仅当天」「当天及之后」。共享一次完成记录的计划按整体编辑。修改前预览影响日期，保留历史和单日例外。
- 区分移除某次安排、指定最后执行日、归档和恢复。只有尚未开始且无完成记录、备注或附件的计划才能在确认后删除。涉及撤销共享完成记录时另行确认。

**通过条件** 管理页和数据层覆盖范围编辑、归档恢复、删除保护。E 已验证日历入口与计数，F 已补验连续创建后自动归类。

**已实现与后续接入**

- [管理列表](../dayloop/src/main/java/io/github/jack01930/dayloop/Manage.kt) 支持按状态、任务名称和执行时间组合筛选。离散日期的空档保持进行中，完成记录不改变计划状态。已结束和已归档的计划可回看记录。参见[任务筛选](images/zh-tasks.png)和[范围编辑](images/zh-edit.png)。
- [Room v3](../dayloop/schemas/io.github.jack01930.dayloop.PlanDb/3.json) 从 v2 自动迁移，新增 `TaskRevision` 按任务和生效日保存名称、描述、分类与图标。仅当天仍用 `TaskException`。未来范围修改只写一个生效点，不预生成未来打卡记录。v1 升级仍先执行原有的 v1 → v2 迁移。
- [编辑页](../dayloop/src/main/java/io/github/jack01930/dayloop/EditPlan.kt) 默认选择今天或下一执行日。E 可传入 `selectedDay` 指定今天或未来的执行日。共享完成计划按整体编辑。调整排期时若会改变生效日前的安排，保存预览会提示先保留此前日期或改选生效日。
- [变更预览](../dayloop/src/main/java/io/github/jack01930/dayloop/PlanManagement.kt) 列出日期、例外和冲突。保存时重新检查计划、打卡与附件，拒绝过期预览或会丢失记录的操作。共享撤销需要单独确认，和计划修改在同一事务内完成。结束日仍执行，缩短到已完成的首日时保留原勾选和操作时间。
- [ManagementChecks](../dayloop/src/androidTest/java/io/github/jack01930/dayloop/ManagementChecks.kt) 已接入 `PlanChecks`。5-01、5-02 已测执行日范围、单次移除和计数归零，E 已从日历入口补验，并核对零值留空。5-05 已测到期归类、搜索和筛选，F 已补验快捷入口连续创建。

### E · 日历与未来规划

**目标** 将「历史」升级为「日历」，使过去、今天和未来共用同一套日期详情。

- 在 `PlanningCalendar.kt`、`Home.kt`、`Dayloop.kt` 实现左右箭头、滑动翻月、年月跳转、相邻月日期和「回到今天」。切换日期时同步更新清单、双环和操作目标。
- 过去日期显示当日全部任务的综合完成率，无任务时留空。今天描边，选中日实心高亮。未来仅显示自定义任务总数，提前完成后仍计数，零项留空。
- 接入补录、提前完成、范围编辑、移除单次安排和撤销提示。午夜更新今天的标记，保留用户选中的日期。进程恢复后核对选中日、归档详情和清单。
- 周视图和实际完成时间展示保留为可选增强。

**通过条件** 月历与详情统计一致，跨年、闰日、换日和进程恢复正常。依赖快捷添加的检查在 F 完成后补验。

**已实现与后续接入**

- [日历组件](../dayloop/src/main/java/io/github/jack01930/dayloop/PlanningCalendar.kt) 支持跨月、跨年和闰日。翻月优先保留原日号，超出目标月时选中月末。[日历截图](images/zh-history.png) 展示历史完成环、今天描边、选中日和未来计数。
- [日期详情](../dayloop/src/main/java/io/github/jack01930/dayloop/Dayloop.kt) 在 E 中从所选日期旁的「新增任务」打开完整表单。`calendarDraft(day, now)` 默认安排所选单日，过去日期默认勾选完成，允许取消。F 已改用底部快捷入口并复用该默认值。
- 今天和未来的任务可从卡片进入范围编辑。提前完成按执行日记录，共享撤销须确认影响范围。查看未来日期不会提前生成执行日快照，备注与附件入口从执行日开放。
- [页面状态](../dayloop/src/main/java/io/github/jack01930/dayloop/MainActivity.kt) 通过 `SavedStateHandle` 保存选中日期和归档任务 ID。当前基线尚未包含 PR #1，后续整理基线时核对 `selected`、`archivedId` 的恢复逻辑，避免重复引入。
- [CalendarChecks](../dayloop/src/androidTest/java/io/github/jack01930/dayloop/CalendarChecks.kt) 已接入 `PlanChecks`。3-08 的闰日与进程恢复已通过，实际午夜刷新与快捷按钮日期已在 F 补验。周视图和实际完成时间展示暂缓。

### F · 快捷添加与连续创建

**目标** 今日和日历共用 C 的表单，保留原页面、日期和已保存的任务。

- 在导航栏上方放置珊瑚红按钮。首次进入、切日、到顶、到底或不足一屏时显示。向下浏览时隐藏，向上时恢复，设置滚动阈值和动画，确保最后一项不被遮挡。
- 使用 `ModalBottomSheet` 打开表单，聚焦名称，折叠图标与描述，适配软键盘。今日和日历默认选中对应单日，管理入口默认每日重复。
- 过去单日默认已完成，可取消。改成多日后清除原勾选。独立打卡任务不批量勾选，期间完成一次时由用户选择生效日。
- 「保存并继续」保留分类、执行时间、日期和完成方式。清空名称与描述，重置图标，重新计算默认完成状态，不继承生效日。保存失败保留输入。
- 改期后留在原页面，提示保存日期并提供「查看」。取消只丢弃未保存输入。防止快速点击、午夜切换和进程恢复导致日期变化或重复创建。

**通过条件** 验证三个入口的默认值，完成连续添加、补录和恢复测试，补验 D、E 中依赖此阶段的场景。

**实现与验证**

- [底部入口与弹出表单](../dayloop/src/main/java/io/github/jack01930/dayloop/QuickAdd.kt) 由「今日」和「日历」共用，取代 E 的日期行按钮。单向滚动累计 24 dp 后切换显隐。滚动区域为按钮预留空间，清单为空、不满一屏或已到边界时显示。
- [共用表单](../dayloop/src/main/java/io/github/jack01930/dayloop/Manage.kt) 在快捷入口默认使用当天或日历选中日，管理页右上角仍默认从今天开始每日重复。见[今日](images/zh-today.png)、[日历](images/zh-history.png)和[快捷表单](images/zh-quick.png)。名称自动聚焦，图标和描述收在「更多设置」。改期保存后可从提示跳到新日期，原日期不会自动改变。
- [连续创建](../dayloop/src/main/java/io/github/jack01930/dayloop/TaskDraft.kt) 每次成功后保留分类与排期，重置为分类默认图标，清空标题和描述，重新计算完成状态。补录过去单日时允许取消默认勾选。多日共用完成记录时须单独选定生效日，表单列出影响范围。
- [Room v4](../dayloop/schemas/io.github.jack01930.dayloop.PlanDb/4.json) 从 v3 自动迁移，新增 `TaskCreation` 表。每份新建草稿有独立请求 ID，新任务和请求 ID 在同一事务内写入。恢复旧草稿或重试时复用已写入的结果，同名同日的不同任务仍可分别保存。删除任务时一并删除对应记录。
- [页面状态](../dayloop/src/main/java/io/github/jack01930/dayloop/MainActivity.kt) 用 `SavedStateHandle` 保存快捷草稿。跨午夜保留所选日期、输入和勾选。提交中阻止再次保存与关闭，失败后保留输入。[QuickAddChecks](../dayloop/src/androidTest/java/io/github/jack01930/dayloop/QuickAddChecks.kt) 已接入 `PlanChecks`。

## 分支与交付

### 仓库与基线

| 角色 | 位置 | 约定 |
| --- | --- | --- |
| 源仓库 | [jack01930/Dayloop](https://github.com/jack01930/Dayloop) | `upstream/main` 是开发基线和最终 PR 目标 |
| 个人 Fork | [luke01930/Dayloop](https://github.com/luke01930/Dayloop) | 推送功能分支至 `origin`，主分支跟随上游 |
| 已有修复 | [PR #1](https://github.com/jack01930/Dayloop/pull/1) | `fix/restore-plan-state` 独立维护，只包含进程恢复修复 |

制定计划时上游为 [1.3.0 · 9ed9fa0](https://github.com/jack01930/Dayloop/commit/9ed9fa082f67b86bae75cf81b4151afded18a553)，PR #1 尚未合并。开工时重新核对最新基线。若该修复随后合入，重点复查 `MainActivity.kt` 中保存选中日期、归档任务 ID 的逻辑，避免重复移植。计划文档的提交也应与 PR #1 分开。

### 并行预审与串行合并

B～F 均从个人 Fork 的阶段分支向 `jack01930/Dayloop:main` 发起 Draft PR。前置阶段尚未合并时，GitHub 的 Files changed 会包含前置改动。预审请使用各 PR 顶部的单阶段对比链接。这些链接固定在提交时的版本，调整基线后同步更新。

1. **开分支**。从最新 `upstream/main` 创建 A。后续阶段若前置 PR 已合并，同样从最新上游开始。若仍在评审，可从前一阶段分支继续开发，在日志记录分叉时的父分支、提交 SHA 和依赖 PR。
2. **开发**。遵循 `feat/<编号>-<功能>-zsj`，独立缺陷使用 `fix/<描述>`。按逻辑提交，沿用英文 `feat:`、`fix:`、`test:`、`docs:` 前缀。每个阶段都应能独立构建、运行和评审。
3. **整理依赖**。前置 PR 合并后，获取最新上游。尤其在 squash 合并后，先保留旧分支尖端和分叉点，再用 `git rebase --onto upstream/main <原分叉点SHA> <当前功能分支>` 仅重放本阶段提交。若还有下游依赖，按父子顺序逐层更新基线。已发布分支改写历史前先核对协作者提交，必要时使用 `--force-with-lease`。
4. **转为正式评审**。前置 PR 合并后，检查 `git log --oneline upstream/main..HEAD` 和 `git diff --stat upstream/main...HEAD`，确认只剩本阶段改动。重新执行构建与相关回归，更新原 Draft PR 的差异链接、验证结果、未验证项和截图，再转为 Ready for review。
5. **合并与清理**。等待维护者批准。合并后同步主分支，确认下游分支已完成基线调整，再清理已合并且无依赖的功能分支。无需长期 `develop`。如需提前联测，使用临时 `test/task-planning-zsj`，不将其作为正式 PR 来源。

### PR 标题与 Issue 关联

| 阶段 | 建议标题 | 关联 |
| --- | --- | --- |
| A | `feat: introduce task scheduling schema and migrate existing plans` | `Refs #2` |
| B | `feat: implement date-based task scheduling and completion rules` | `Refs #2` |
| C | `feat: unify task creation and scheduling options` | `Refs #2`，保持开放 |
| D | `feat: manage task lifecycle and scoped schedule changes` | `Refs #5`，E、F 已补验 |
| E | `feat: support future planning and task history in calendar` | `Refs #3`，F 已补验 |
| F | `feat: add date-aware quick task creation and continuous entry` | `Refs #4`，保持开放 |

本轮所有 PR 均使用 `Refs` 引用源仓库 Issue。功能验收、PR 合并和 Issue 关闭分别跟踪，暂不关闭 Issue，也不设置合并时自动关闭。

### 阶段 B 的 PR 草稿

[Draft PR #8](https://github.com/jack01930/Dayloop/pull/8) 依赖 [#6](https://github.com/jack01930/Dayloop/pull/6)，原分叉点为 `964f711fa06eb80e06d267820a202c139f14f611`。[仅查看 B 的差异](https://github.com/luke01930/Dayloop/compare/964f711fa06eb80e06d267820a202c139f14f611...63036b700674131b355dad49dabb80352acd7f3b)。

**feat: implement date-based task scheduling and completion rules**

> Refs #2
>
> This builds on the Room v2 schema from #6. It resolves daily, ranged and explicitly selected dates, including single-day overrides. Reading future plans leaves the last recorded day unchanged.
>
> The repository supports independent check-ins and shared completion with an effective date. It previews the affected dates before undoing a shared completion and checks that the preview is still valid on confirmation. The existing rings use the same progress calculation. The date picker and calendar controls will follow separately.
>
> **Verification**
>
> - Built the debug and Android test APKs with JDK 21. Lint reported 0 errors and 10 existing warnings.
> - Ran PlanChecks on an Android 12 (API 31) emulator. The suite covers migration, future planning, date exceptions, backfill, shared undo, leap day, reopening the database and clock rollback.

### 阶段 C 的 PR 草稿

[Draft PR #9](https://github.com/jack01930/Dayloop/pull/9) 依赖 [#8](https://github.com/jack01930/Dayloop/pull/8)，原分叉点为 `63036b700674131b355dad49dabb80352acd7f3b`。[仅查看 C 的差异](https://github.com/luke01930/Dayloop/compare/63036b700674131b355dad49dabb80352acd7f3b...e01c6fd7db3d821bec193dd5e16e706f06c54dcf)。

**feat: unify task creation and scheduling options**

> Refs #2
>
> This change builds on the scheduling and completion rules from phase B. Manage now uses one form to create and edit daily tasks, single dates, ranges and individual dates across months. Only multi-day custom schedules offer a choice between independent check-ins and a single shared completion. A shared completion applies from the selected date forward.
>
> The form preserves historical entries and blocks edits that would discard check-ins or hide today's notes or attachments. The coral outer ring tracks daily tasks and the violet inner ring tracks tasks with custom dates. The task filters, overview, English and Chinese guides and screenshots use the same terms.
>
> **Verification**
>
> - Built both debug APKs with JDK 21. Lint reported 0 errors and 10 existing warnings.
> - Ran PlanChecks on Android 12 (API 31), including form transitions, progress totals, historical backfill, stale edits and record protection.
> - Checked the English and Chinese screens. Saved a custom task spanning December and January, reopened it and verified that removing its effective completion date was blocked.
> - Phase D covers end dates and scoped edits. Calendar navigation and quick entry are covered by phases E and F.
>
> **Screenshots** · [Task form](https://github.com/luke01930/Dayloop/blob/e01c6fd7db3d821bec193dd5e16e706f06c54dcf/docs/images/en-edit.png) · [Today](https://github.com/luke01930/Dayloop/blob/e01c6fd7db3d821bec193dd5e16e706f06c54dcf/docs/images/en-today.png) · [中文表单](https://github.com/luke01930/Dayloop/blob/e01c6fd7db3d821bec193dd5e16e706f06c54dcf/docs/images/zh-edit.png) · [今日双环](https://github.com/luke01930/Dayloop/blob/e01c6fd7db3d821bec193dd5e16e706f06c54dcf/docs/images/zh-today.png)

### 阶段 D 的 PR 草稿

[Draft PR #10](https://github.com/jack01930/Dayloop/pull/10) 依赖 [#9](https://github.com/jack01930/Dayloop/pull/9)，原分叉点为 `e01c6fd7db3d821bec193dd5e16e706f06c54dcf`。[仅查看 D 的差异](https://github.com/luke01930/Dayloop/compare/e01c6fd7db3d821bec193dd5e16e706f06c54dcf...b9aa078ae12725e19df907d499d8d6b2b4060261)。

**feat: manage task lifecycle and scoped schedule changes**

> Refs #5
>
> This change builds on the task form from phase C. Manage now filters plans by status, name and schedule. Users can edit one occurrence or apply changes from a selected day onward, skip a date, choose the last scheduled day, or archive and restore a plan. Only unstarted plans without records can be deleted.
>
> Room v3 adds TaskRevision to store changes by effective date. The editor previews affected dates, rechecks records before saving and asks for separate confirmation before undoing a shared completion.
>
> **Verification**
>
> - Built the debug and Android test APKs with JDK 21. Lint reported 0 errors and 10 existing warnings.
> - Ran PlanChecks on Android 12 (API 31). Coverage includes upgrades from Room v1 and v2, scoped edits, sparse schedules, inclusive end dates, archive and restore, deletion safeguards and preservation of notes and attachments.
> - Checked the English and Chinese management and editing screens. Phase E covers calendar entry and zero counts. Phase F covers continuous quick entry.
>
> **Screenshots** · [Task filters](https://github.com/luke01930/Dayloop/blob/b9aa078ae12725e19df907d499d8d6b2b4060261/docs/images/en-tasks.png) · [Edit scope](https://github.com/luke01930/Dayloop/blob/b9aa078ae12725e19df907d499d8d6b2b4060261/docs/images/en-edit.png) · [任务筛选](https://github.com/luke01930/Dayloop/blob/b9aa078ae12725e19df907d499d8d6b2b4060261/docs/images/zh-tasks.png) · [范围编辑](https://github.com/luke01930/Dayloop/blob/b9aa078ae12725e19df907d499d8d6b2b4060261/docs/images/zh-edit.png)

### 阶段 E 的 PR 草稿

[Draft PR #11](https://github.com/jack01930/Dayloop/pull/11) 依赖 [#10](https://github.com/jack01930/Dayloop/pull/10)，原分叉点为 `b9aa078ae12725e19df907d499d8d6b2b4060261`。[仅查看 E 的差异](https://github.com/luke01930/Dayloop/compare/b9aa078ae12725e19df907d499d8d6b2b4060261...b24a8b904dd59173058ab68c53b76a9e7de7dcfd)。核对 [#1](https://github.com/jack01930/Dayloop/pull/1) 的合并情况，避免重复引入日期与归档任务恢复逻辑。

**feat: support future planning and task history in calendar**

> Refs #3
>
> This change builds on the scoped task editor from phase D. Calendar replaces History. Users can swipe between months, jump to a year and month, select an adjacent date or return to today. Past dates show overall progress. Future dates show the number of custom tasks, including tasks completed early. Dates with no custom tasks have no count.
>
> The selected date opens the corresponding task list and progress rings. Users can add a past task, check off a future task, edit an occurrence or remove it. Undoing a shared completion requires confirmation of the affected dates. The selected day and archived task survive process recreation.
>
> **Verification**
>
> - Built the debug and Android test APKs with JDK 21. Lint reported 0 errors and 10 existing warnings.
> - Ran PlanChecks on Android 12 (API 31). Calendar checks cover year boundaries, leap day, past progress, early completion, scoped edits, zero counts, shared undo and simulated date changes.
> - Checked both languages, created and edited a January task from December, and verified that the selected leap day and archived task details were restored after process death.
> - Phase F covers the quick-entry button, midnight rollover and process recreation.
>
> **Screenshots** · [Calendar](https://github.com/luke01930/Dayloop/blob/b24a8b904dd59173058ab68c53b76a9e7de7dcfd/docs/images/en-history.png) · [Today](https://github.com/luke01930/Dayloop/blob/b24a8b904dd59173058ab68c53b76a9e7de7dcfd/docs/images/en-today.png) · [日历](https://github.com/luke01930/Dayloop/blob/b24a8b904dd59173058ab68c53b76a9e7de7dcfd/docs/images/zh-history.png) · [今日双环](https://github.com/luke01930/Dayloop/blob/b24a8b904dd59173058ab68c53b76a9e7de7dcfd/docs/images/zh-today.png)

### 阶段 F 的 PR 草稿

[Draft PR #12](https://github.com/jack01930/Dayloop/pull/12) 依赖 [#11](https://github.com/jack01930/Dayloop/pull/11)，原分叉点为 `b24a8b904dd59173058ab68c53b76a9e7de7dcfd`。[F 功能与修复](https://github.com/luke01930/Dayloop/compare/b24a8b904dd59173058ab68c53b76a9e7de7dcfd...7b7b891824e917022d0402b73244bb6e48a82939) · [创建 PR 时的完整差异](https://github.com/luke01930/Dayloop/compare/b24a8b904dd59173058ab68c53b76a9e7de7dcfd...7d93d0f1062d1cfd1717823aa09e0e74e171b1fa) · [验收证据](#第五轮专项联合验收)。

**feat: add date-aware quick task creation and continuous entry**

> Refs #4
>
> This change builds on the calendar from phase E. Today and Calendar now open the same task form from a button above the navigation bar. The button follows the selected date and hides while scrolling down. A past single day starts checked. Changing to a multi-day schedule clears that check and lets the user choose an effective date for a shared completion.
>
> Save and continue keeps the category, schedule and completion rule. It resets the name, description, icon and completion state for the next task. Changing the date leaves the original day selected and offers a View action. Room v4 records a request ID in the same transaction as task creation so retries and restored drafts cannot create a second copy.
>
> The quick entry form keeps the focused field visible when the keyboard opens in landscape. Task filters, search and date options adapt to large fonts. The app now attaches a lightweight window before loading the task screen, restores saved drafts and reports when the screen is fully drawn. Debug APKs store DEX files uncompressed to reduce cold-start work. Release packaging is unchanged.
>
> **Verification**
>
> - Built both debug APKs with JDK 21. Lint reported 0 errors and 10 existing warnings.
> - Ran PlanChecks on Android 12 (API 31), covering upgrades from Room v1, v2 and v3, backfill, shared completion, expired task filters and retries. Creating 50 tasks with identical names and dates and retrying each request produced 50 tasks.
> - Checked both languages, the keyboard and list boundaries. Verified the selected date across midnight and restored a leap-day draft after process death.
> - Integrated tests covered cross-year edits, draft recovery, large histories and 50 consecutive saves. Storing Debug DEX files uncompressed eliminated focus timeouts in all three repeat runs of the single-core CPU stress case. All 16 Debug cold starts completed without an ANR on API 31 emulators.
>
> - Under single-core CPU load, median time to window focus fell from 8,926 to 4,287 ms with early input. The home screen still took about 10 seconds to finish drawing. The debug APK grew from 17.3 to 55.2 MiB. Testing was limited to emulators. The restored large-font form can partially clip the floating label while the keyboard is open.
>
> **Screenshots** · [Landscape quick add](https://github.com/luke01930/Dayloop/blob/c2c8a76437e375232b0226e1c434a4b4097fe23e/docs/acceptance/round-5/draftLand.png) · [Restored draft](https://github.com/luke01930/Dayloop/blob/c2c8a76437e375232b0226e1c434a4b4097fe23e/docs/acceptance/round-5/restore2.png) · [Task search](https://github.com/luke01930/Dayloop/blob/c2c8a76437e375232b0226e1c434a4b4097fe23e/docs/acceptance/round-5/found.png) · [跨年录入](https://github.com/luke01930/Dayloop/blob/c2c8a76437e375232b0226e1c434a4b4097fe23e/docs/acceptance/round-5/zhKey.png) · [连续保存](https://github.com/luke01930/Dayloop/blob/c2c8a76437e375232b0226e1c434a4b4097fe23e/docs/acceptance/round-5/zhSaved.png) · [日历](https://github.com/luke01930/Dayloop/blob/c2c8a76437e375232b0226e1c434a4b4097fe23e/docs/acceptance/round-5/zhEnd.png)
>
> **Startup measurements** · [Samples](https://github.com/luke01930/Dayloop/blob/c2c8a76437e375232b0226e1c434a4b4097fe23e/docs/acceptance/round-5/startup.csv) · [Perfetto SQL](https://github.com/luke01930/Dayloop/blob/c2c8a76437e375232b0226e1c434a4b4097fe23e/docs/acceptance/round-5/startup.sql)

## 验收清单

共 30 项，按源仓库各 Issue 制定计划时的顺序编号。编号前半部分是 Issue 号，后半部分为场景序号。以下记录产品验收结果，不以代码完成或 PR 合并代替实测。

### 任务体系

[#2 · 8 项][i2] · A～C 主验，D 补验主动结束。

- [x] **2-01** 今日进度 2/2。创建明天的单日任务后今天不变，明天出现，后天消失。
- [x] **2-02** 从下月 1 日开始每日重复。开始前不计入外环，1 日打卡后 2 日重置。
- [x] **2-03** 从单日切多日再切回单日，完成方式依次隐藏、显示、隐藏。每日重复也隐藏。
- [x] **2-04** 连续和离散多日均支持独立完成或期间完成一次。28 日完成后，更早日期不变，只有共享模式向后续执行日传递。
- [x] **2-05** 每日重复限定 1 月 1～30 日，仅这 30 天计入外环。无结束日期的自定义任务跨年仍计入内环，直到主动结束。
- [x] **2-06** 在继承完成状态的日期发起撤销。取消确认后保持原状，确认后只重算关联日期，备注与附件保留。
- [x] **2-07** 提前一年安排任务仍能在今天打卡。跨午夜或间隔多天打开应用，提前完成记录仍存在。
- [x] **2-08** 从 1.3.0 升级后，已完成和未完成目标、归档、逐日记录和附件均正确，真实日期回拨保护仍有效。

### 任务管理

[#5 · 5 项][i5] · D 主验，E 补验 5-01、5-02，F 补验 5-05。

- [x] **5-01** 25 日从日历编辑 28 日的阅读计划。「仅当天」只改 28 日，「当天及之后」从 28 日起生效，25～27 日均不变。
- [x] **5-02** 从 26、28、30 日的独立任务移除 28 日，另两日不变。28 日自定义计数减一，减至零时留空。
- [x] **5-03** 无结束日期的任务补设最后执行日，该日仍显示，次日归入已结束，历史勾选、备注和附件可查。
- [x] **5-04** 已提前完成的未来任务不可直接删除，归档再恢复后记录完整。
- [x] **5-05** 快捷连续创建多个单日任务，到期后进入已结束，可按名称或执行时间找到。

### 日历规划

[#3 · 8 项][i3] · E 主验，F 补验快捷补录及按钮日期。

- [x] **3-01** 从 12 月进入次年 1 月，新增并编辑 1 月 25 日任务，切月返回后内容正确。「回到今天」恢复正确月份和清单。
- [x] **3-02** 未来只有每日重复任务时不显示数字。增加 3 项自定义任务后显示 3，提前完成一项后仍显示 3，详情双环同步更新。
- [x] **3-03** 补录并完成昨天的单日任务，昨天的清单和进度更新，今天不受影响。
- [x] **3-04** 提前完成未来单日任务，到了执行日仍为已完成。取消后清单和进度同步更新。
- [x] **3-05** 过去某日有 4 项每日重复和 2 项自定义任务，共完成 5 项。月历显示约 83%，详情双环分别按类型统计。
- [x] **3-06** 修改未来重复任务可选仅当天或当天及之后。移除单次安排仅更新对应日期。
- [x] **3-07** 26、28、30 日共用一次完成记录。28 日勾选，从 30 日确认撤销后仅 28、30 日恢复未完成。
- [x] **3-08** 可跨月选中闰年 2 月 29 日。午夜刷新或进程恢复后，所选日期、清单、双环和快捷按钮日期一致。

### 快捷添加

[#4 · 9 项][i4] · F 主验。

- [x] **4-01** 从今日打开表单默认选中今天，保存后任务出现在今日清单。
- [x] **4-02** 在下周一连续添加两项。第二项沿用日期及分类，名称和描述为空。两项均出现在下周一，今天不变。
- [x] **4-03** 选中昨天补录时默认已完成。取消勾选后保存，昨天显示未完成。
- [x] **4-04** 长列表向下浏览时按钮隐藏，向上或到底时恢复，空列表也能直接添加。
- [x] **4-05** 跨年日期的按钮与表单日期一致，取消后仍停留在原日期。
- [x] **4-06** 昨天的单日补录改为多日后清除默认勾选。期间完成一次时可指定生效日，之前的记录不变。
- [x] **4-07** 保存并继续保留分类、执行时间、日期和完成方式。图标与完成状态重置，取消下一项不撤销上一项。
- [x] **4-08** 从 26 日进入表单，改到 28 日保存。26 日不显示该任务，点「查看」跳到 28 日。
- [x] **4-09** 跨午夜保留已选日期。快速重复点击或进程恢复后只保存一份。

## 构建与回归

### 每个 PR

按[贡献指南](../CONTRIBUTING.md)、[构建说明](../README.zh-CN.md)和 [Android CI](../.github/workflows/android.yml)执行。当前基线使用 JDK 21、Android SDK 36、Build Tools 35.0.0。以下是后续开发时在项目根目录运行的 PowerShell 命令。

```powershell
.\gradlew.bat --no-daemon :dayloop:assembleDebug :dayloop:assembleDebugAndroidTest :dayloop:lintDebug
```

当前 CI 编译两个 APK 并检查 Lint。设备测试需要另外运行。在专用模拟器或测试设备上验证 Room 回归，升级测试另准备含历史记录的旧版测试库。

```powershell
adb install -r dayloop/build/outputs/apk/debug/dayloop-debug.apk
adb install -r dayloop/build/outputs/apk/androidTest/debug/dayloop-debug-androidTest.apk
adb shell am instrument -w io.github.jack01930.dayloop.dev.test/io.github.jack01930.dayloop.PlanChecks
```

- 两个 APK 构建通过，Lint 无新增错误和警告。记录设备、系统版本、[PlanChecks](../dayloop/src/androidTest/java/io/github/jack01930/dayloop/PlanChecks.kt) 结果及新增测试结果。
- 界面变动同步更新中英文资源，提供脱敏截图。检查提交范围，排除本地配置、签名、数据库及 APK。
- 明确未执行的检查、原因和补验阶段。测试记录只使用虚构任务和媒体，不上传私人数据。

### 联合验收与交付

#### 第五轮专项联合验收

**2026-12-29 · 通过（模拟器范围）。** 修复前在单核高负载下 3 次均出现[窗口焦点超时](acceptance/round-5/load14pre1.png)，修复后相同条件 3 次均[正常显示首页](acceptance/round-5/load14post1.png)。修复版 Debug 共 16 次冷启动，未记录 ANR 或按键丢弃。第五轮复验了专项场景，30/30 是分阶段累计结果。

**Perfetto 定位与修复**

第四轮的慢实例已退出。本轮使用同一 AVD 的两个全新 Android 12 API 31 x86_64 后台实例（SwiftShader，4 核与 1 核）。两个 Debug 实例从同一份 34 项任务的测试库开始，在各自实例上先测旧包，再覆盖安装新包。未使用真机。以下结果说明可以复现并消除本轮的焦点超时，无法反推第四轮每一段耗时的来源。

- 在 `load14pre1` 中，系统于 09:31:24.977 开始等待 DayLoop 窗口，29.992 丢弃按键，30.519 记录 ANR，31.028 才记录完成创建 Activity，33.414 获得焦点。主线程 `bindApplication` 用时 5,511 ms，其中打开 4 个压缩 DEX 耗时 4,559 ms，实际占用 CPU 约 275 ms。CPU 竞争放大了启动前解压的耗时。此时还没开始首页读库和 Compose 绘制。
- 仅改动 [Debug 打包配置](../dayloop/build.gradle.kts)，将 `packaging.dex.useLegacyPackaging` 设为 `false`。每次跟踪中 4 个 DEX 均由 `Mapped=false Extracted=true` 变为 `Mapped=true Extracted=false`。两包逐个 DEX 校验 SHA-256 一致，Release 配置、业务逻辑和系统超时阈值均未改动。代价是 Debug APK 从 17.3 MiB 增至 55.2 MiB。
- 单核高负载、0.1 秒按键时，打开 DEX 的中位耗时从 4,559 ms 降为 1,425 ms。修复前每次都丢弃一个按键事件，修复后每条跟踪均看到两个 `deliverInputEvent`。该组修复后完整绘制仍需 10.1～10.4 秒，获得焦点只代表窗口可以接收输入。

| Debug 场景及样本前缀 | 原版焦点耗时（ms） | 修复后焦点耗时（ms） | 修复后无 ANR |
| --- | --- | --- | --- |
| 4 核，横屏，1 秒（pre / post） | 765 / 709 / 659 | 568 / 534 / 516 | 3/3 |
| 1 核，横屏，1 秒（corepre / corepost） | 1,853 / 725 / 931 | 482 / 496 / 463 | 3/3 |
| 1 核加负载，横屏，0.1 秒（load14pre / load14post） | 8,926 / 9,185 / 8,214 | 4,594 / 3,692 / 4,287 | 3/3 |
| 1 核加负载，横屏，1 秒（delay） | 未测 | 4,549 / 3,845 / 4,826 | 3/3 |
| 4 核，横屏，0.1 秒（fast） | 未测 | 504 / 527 / 467 | 3/3 |
| 4 核，固定竖屏，0.1 秒（port） | 未测 | 486 | 1/1 |

**复测方法与证据** 每次强停进程，先设 640 × 1143、250 dpi、1.0 倍字体竖屏，横屏组再切至 854 × 480、240 dpi、1.5 倍字体。等 2 秒后开始采集，约 750 ms 后启动，在 `am start` 返回后按表中延时发送 A 键。压力组在启动前仅在单核测试实例内同时启动 14 个限时 10 秒的 CPU 负载进程。fast 和 port 仅采集系统日志。焦点取 `am_proc_start` 至 `Focus entering`，完整绘制取 Android 的 `Fully drawn`，两者计时起点不同。

使用 Perfetto 48 MiB 缓冲区，采集 `sched am wm gfx view input dalvik binder_driver database freq` 和应用跟踪，普通组 6 秒、单核组 8 秒、压力组 14 秒。用 Trace Processor v60.0 运行[分析 SQL](acceptance/round-5/startup.sql)，在 [CSV](acceptance/round-5/startup.csv) 和[系统事件节选](acceptance/round-5/events.txt)中按样本名核对。原始跟踪仅保留在本地 `build/joint-5/*.pftrace`。旧包 SHA-256 见第四轮，修复版为 `09635A79308EF0E9F3E9BDF567117DA2F4EEC60194D2068F21B21E898041B618`。

**补充对照** 复用第四轮的独立 R8 优化测试包和独立库，在相同的单核压力设置下提前至 0.1 秒按键。[三次启动](acceptance/round-5/r8.txt)均无 ANR，获得焦点用时 1,633 / 1,286 / 3,383 ms。该组不计入 Debug 的 16 次样本。

**功能与性能回归**

- JDK 21 下 Debug、AndroidTest 构建通过，Lint 0 错误、10 条既有警告。标准 PlanChecks 在专项测试前和还原测试包后均通过。隔离库验证范围编辑、提前共享完成、撤销、结束、归档恢复、媒体与回滚，通过完整性、外键及未来快照检查。
- 英文 1.5 倍字体下[横屏录入 TraceA](acceptance/round-5/draftLand.png)，转竖屏后退到后台，结束进程并重新打开原任务。[草稿内容恢复](acceptance/round-5/restore2.png)，键盘打开时输入框上沿的浮动标签部分移出可视区域，输入内容和保存操作可见。保存并继续创建 TraceB，[搜索结果](acceptance/round-5/found.png)及数据库对应两个不同 ID，可进入[离散日期编辑](acceptance/round-5/multi.png)。
- 中文日历从 2026 年 12 月切至 2027 年 1 月 19 日，[输入首项](acceptance/round-5/zhKey.png)并[连续保存两项](acceptance/round-5/zhSaved.png)，[确认编辑生效日](acceptance/round-5/zhUpdated.png)后[仍选中 19 日](acceptance/round-5/zhEnd.png)。数据库核实 YearAEdit 和 YearB 均为该日。中文界面观察结束后手动强停临时测试进程，按截图和数据库判定。
- 109,575 条历史记录下，界面连续保存 Batch1～Batch50，取消第 51 份空草稿，核实 50 行、50 个不同任务 ID。界面保存并继续 P50 / P95 / 最大值为 408 / 685 / 754 ms。首次隔离库测试跨十年查询和创建刷新出现耗时波动，复跑结果一并保留。

| 操作 | 每轮次数 | 首测 P50 / P95 / 最大值（ms） | 复测 P50 / P95 / 最大值（ms） |
| --- | ---: | ---: | ---: |
| 历史查询 | 30 | 2.8 / 3.6 / 4.8 | 2.7 / 4.4 / 5.0 |
| 跨年查询 | 30 | 3.1 / 8.0 / 10.8 | 2.7 / 4.1 / 4.3 |
| 跨十年查询 | 30 | 2.9 / 68.2 / 77.7 | 2.4 / 3.7 / 3.8 |
| 创建并刷新日历 | 50 | 15.5 / 40.4 / 64.1 | 4.5 / 7.2 / 10.1 |

#### 第四轮专项联合验收

**2026-12-28 · 未通过。** 新模拟器上的修复版 Debug 共 5 次冷启动均未出现 ANR。原模拟器上的修复版 Debug 有 1/3 次按键等待窗口焦点超时。两个实例上的 R8 优化测试版合计 6/6 次未出现 ANR。按照本轮约定只使用模拟器，不推断真机表现。30/30 为分阶段累计结果，本轮针对启动、草稿恢复和跨阶段流程复验。

**启动改动** 以 `feat/4-quick-add-zsj` 的 `a6b9018` 和本地修改为基础。先显示原生加载视图，普通窗口获得焦点后在下一帧启动监听和首次读取，多窗口允许在可见时加载。合并重复刷新，保留草稿请求 ID 校验。首次读取成功或失败后均进入 Compose，失败时可重试。首页就绪后通过 `ReportDrawnWhen` 报告完整绘制。由 Activity 处理方向和屏幕尺寸变化，锁定方向时读取系统设定，避免继承启动器的临时竖屏。

**冷启动对照** 两个 Android 12 API 31 x86_64 实例使用相同 AVD 和 SwiftShader。新实例交替安装第三轮和本轮 Debug，沿用复制的 34 项测试任务。R8 版使用独立包名、测试库和调试签名，仅用于对照。每次强停，先设为 640 × 1143、250 dpi、1.0 倍字体竖屏，再切至 854 × 480、240 dpi、1.5 倍字体横屏，等待 2 秒，启动命令返回后约 1 秒发送 A 键。焦点耗时取 `am_proc_start` 至首个 `input_focus`，完整绘制取系统 `Fully drawn` 报告，二者计时起点不同。

| 实例及构建（日志组） | 首次获得焦点（ms） | 首页完整绘制（ms） | 无 ANR 次数 |
| --- | --- | --- | --- |
| 新 · 第三轮 Debug（prior） | 862 / 869 / 1,326 | 旧包未报告 | 3/3 |
| 新 · 修复版 Debug（fixed） | 765 / 1,087 / 759 | 1,294 / 1,548 / 1,289 | 3/3 |
| 新 · R8（optimized） | 406 / 342 / 327 | 639 / 821 / 517 | 3/3 |
| 原 · 修复版 Debug（stress） | 5,339 / 8,593 / 8,008 | 12,407 / 18,559 / 14,557 | **2/3，第二次超时** |
| 原 · R8（optOld） | 3,190 / 5,341 / 3,124 | 5,767 / 8,829 / 5,437 | 3/3 |

新实例同场景焦点耗时中位数从 869 ms 降到 765 ms。另测固定竖屏（portrait4）为 641 ms，[横屏提前至 0.1 秒按键](acceptance/round-4/fast4.png)（fast4）为 703 ms，均未超时。样本较少，旧版在新实例也未复现，无法据此确认修复有效。原实例重启时曾发生系统界面 ANR，独立原生空白页（empty）两次获得焦点也耗时 2,796 / 4,137 ms。两项均未计入 DayLoop 样本。

**剩余阻塞** [启动日志](acceptance/round-4/startup.txt) 中的 stress2 在 17:14:06.242 启动进程，07.263 开始等待焦点，10.695 记录完成 onCreate，12.284 丢弃按键，14.146 记录 ANR，14.835 窗口才获得焦点，26.003 报告完整绘制。[恢复后的首页](acceptance/round-4/stress2.png)不能抵消这次超时。普通窗口首次读库和挂载 Compose 已移至获得焦点之后。后续线程采样无法确定此前的耗时来源。下一轮在模拟器复现时采集系统跟踪，分别核对进程调度、Activity 初始化、首帧提交与窗口焦点分发，再按相同条件复测。

**功能与性能回归**

- JDK 21 下 Debug 和 AndroidTest 构建通过，Lint 0 错误、10 条既有警告，PlanChecks 通过。隔离测试覆盖范围编辑、提前共享完成、取消与撤销、结束、归档、重新打开、恢复、媒体和回滚，外键与完整性检查通过，未生成未来快照。
- 英文 1.5 倍字体下[横屏输入](acceptance/round-4/quickLand.png)后[转至竖屏](acceptance/round-4/quickPort.png)，退到后台结束进程，再从原任务[恢复 ColdA 草稿](acceptance/round-4/reopened.png)。保存并继续创建 ColdB，[搜索结果](acceptance/round-4/coldFind.png)及数据库均确认两个独立任务，可打开[多选日期编辑](acceptance/round-4/coldEdit.png)。
- 中文跨年至 2027 年 1 月 19 日，[打开键盘录入](acceptance/round-4/r4zhkey.png) JanTest、JanTwo，[核对列表](acceptance/round-4/r4zhend.png)并进入[多选日期编辑](acceptance/round-4/r4zhedit.png)。
- 临时库含 7,305 天 × 15 项，共 109,575 条历史记录。界面连续保存 Batch1～Batch50，取消第 51 份空草稿，核对 50 条创建记录及 50 个不同任务 ID。界面计时包含自动化查询开销，各轮模拟器负载不同。

| 操作 | 次数 | P50（ms） | P95（ms） | 最大值（ms） |
| --- | ---: | ---: | ---: | ---: |
| 历史查询 | 30 | 2.7 | 4.6 | 4.7 |
| 跨年查询 | 30 | 3.3 | 5.4 | 6.1 |
| 跨十年查询 | 30 | 2.7 | 6.4 | 6.6 |
| 创建并刷新日历 | 50 | 3.7 | 8.9 | 9.5 |
| 界面保存并继续 | 50 | 437 | 724 | 2,004 |

本轮 Debug APK SHA-256 为 `67B9D27C9C4272E3792F81A75B60D471CDFB15A4CC08BDFAA5EDC46EF5A8B165`，临时 R8 测试包为 `FE378B09D80EB11220F017284225E87802477E4896DB61D59879516A3D0EE3FE`。

#### 第三轮专项联合验收

**2026-12-28 · 未通过。** 英文独立编辑页的大字体断词已修复。小屏横屏冷启动期间提前按键，第三轮再次出现无响应（ANR），保留为阻塞项。分阶段清单累计 30/30，未逐项手动重演 30 个场景。

本轮在 `feat/4-quick-add-zsj` 的 `a6b9018` 加本地修改上测试，包含第二轮界面修复。使用 JDK 21、Android 12（API 31）后台模拟器和同一份 Debug 应用 APK，SHA-256 为 `A2EB6EF695E21EC4473B14E70BB14B79CB7354DB27EBC0610C652FB1A84CBE4B`。测试任务和附件均为虚构数据。

**界面复验**

- [日期选项](../dayloop/src/main/java/io/github/jack01930/dayloop/ScheduleFields.kt) 按选中时的实际文字宽度决定每行能放几个选项。空间不足时整项换行，日期字段也可将日期移至标签下方。英文 480 × 854 px、240 dpi、1.5 倍字体，打开与[第二轮](acceptance/round-2/enLastOpen.png)相同的 `LargeTwo`。依次确认[单日](acceptance/round-3/r3editSingle.png)、[连续日期](acceptance/round-3/r3editRange.png)和[离散日期](acceptance/round-3/r3editMulti.png)，`Multi-select` 和年份均完整显示。
- 同尺寸横屏，等待首页就绪后，在[键盘上方编辑](acceptance/round-3/r3enInput150.png)，用「保存并继续」创建两项，[末项可见](acceptance/round-3/r3enSaved150.png)。搜索 `Bridge`，打开匹配任务并[返回列表](acceptance/round-3/r3enBackLand.png)，[旋转后](acceptance/round-3/r3enSearchPort.png)搜索词与 Upcoming 状态保留。
- 中文 320 dp 宽、1.5 倍字体，从日历跨年到 2027 年 1 月 12 日。确认[快捷表单](acceptance/round-3/r3zhMulti.png)的离散日期和选中日期完整，切回单日后[保存至所选日期](acceptance/round-3/r3zhSaved.png)，从末项[重新进入编辑并切换离散日期](acceptance/round-3/r3zhReopen.png)。

**冷启动无响应排查**

复现条件为强制停止测试应用，从 640 × 1143 px、250 dpi、默认字体的竖屏切换至 854 × 480 px、240 dpi、1.5 倍字体的横屏。调整配置后等待约 2 秒，启动 MainActivity，启动命令返回后延时 1 秒，在测试模拟器发送一次 A 键。对照组分别保持普通竖屏或在相同切换后等待首页就绪再按键。下表时间取自[设备事件日志及线程栈摘录](acceptance/round-3/startup.txt)，每种条件各一次。

| 场景 | 进程启动 | 首次获得窗口焦点 | 间隔 | 结果 |
| --- | --- | --- | ---: | --- |
| 固定普通竖屏，提前按键 | 15:50:33.579 | 15:50:38.622 | 5.043 秒 | 系统等待焦点约 4 秒，未触发 ANR |
| 切换横屏后提前按键 | 15:51:03.156 | 15:51:20.419 | 17.263 秒 | 15:51:15.875 记录[无响应](acceptance/round-3/r3switchEarly.png) |
| 同样切换横屏，首页就绪后按键 | 15:52:05.082 | 15:52:24.214 | 19.132 秒 | 15:52:40.724 发送按键，未触发 ANR，可连续录入 |

第二轮原始日志显示，启动期间屏幕方向改变，系统请求重建 Activity。15:37:30.440 的点击因没有可接收触摸的窗口被丢弃。15:37:38.073 输入分发器开始等待焦点，限时 5 秒。15:37:43.090 丢弃按键，15:37:43.673 记录 ANR，15:37:43.767 窗口才获得焦点。第三轮同样记录了 `Application does not have a focused window`，从最后一次等待开始到获得焦点约 9.9 秒。

两次 ANR 的主线程采样均为 Runnable。第二轮采样位于 Compose 底栏图标绘制准备阶段，第三轮在 AndroidComposeView 初始化阶段。没有看到主线程等待 Room 锁的证据。**已确认直接触发条件为按键等待窗口焦点超时**。这两次采样无法确定首次显示慢的唯一原因。等待首页就绪可避免本次输入超时，启动仍慢。本轮没有改动启动逻辑。后续需在真机对照稳定方向与旋转、Debug 与发布构建，采集启动跟踪后定位耗时，再复测提前输入。

**自动化与性能回归**

双 APK 构建和 [PlanChecks](../dayloop/src/androidTest/java/io/github/jack01930/dayloop/PlanChecks.kt) 通过，Lint 0 错误、10 条既有警告。新库和 v1～v3 升级、日期回拨与解除锁定、双环、日历和快捷录入通过。独立库复测跨年范围编辑、共享完成只向后生效、撤销确认与取消、结束、归档、重开与恢复，备注和附件保留。外键和完整性检查通过，读取远期计划未创建未来快照。午夜和进程回收沿用 E、F 的实测记录。

每个性能测试库预置 7,305 天、109,575 条历史记录。单位为毫秒。首次数据层测试与日志提取重叠，保留原始结果并在停止提取后用新库独立重测。

| 仓库操作 | 每轮样本数 | 首测 P50 / P95 / 最大值 | 独立重测 P50 / P95 / 最大值 |
| --- | ---: | ---: | ---: |
| 读取历史月份与所选日 | 30 | 30.9 / 101.2 / 107.3 | 19.7 / 42.6 / 59.1 |
| 切换跨年日期 | 30 | 42.8 / 83.1 / 123.9 | 20.8 / 63.4 / 83.6 |
| 读取十年后的计划 | 30 | 39.2 / 112.1 / 144.5 | 17.3 / 43.0 / 48.9 |
| 新建并重读日历 | 50 | 66.5 / 117.9 / 210.2 | 39.7 / 107.2 / 115.1 |

普通英文竖屏下，界面自动化连续创建 **50/50** 项。每次均检查任务已添加，下一项名称清空并获得焦点。取消空草稿后末项可见，数据库复核 50 条创建记录、50 个不同任务 ID。从点击「保存并继续」到可继续输入的 P50 为 1,513 ms，P95 为 2,066 ms，最大 2,446 ms。P50 高于第二轮的 967 ms。该计时含界面自动化开销，计划未设耗时阈值，需在稳定设备上进一步比较。

临时测试 APK 用于独立数据库测试、界面自动化和中文配置。中文界面按截图核验，采集完毕后主动停止临时测试进程，未将该会话计作自动化通过。测试后还原标准测试 APK 与模拟器设置，清除本轮临时数据库。

#### 第二轮专项联合验收

**2026-12-28 · 首轮两处问题复验通过，冷启动稳定性待确认。** 在 `feat/4-quick-add-zsj` 的 [a6b9018](https://github.com/luke01930/Dayloop/commit/a6b9018e128737704eb6ad7ab9a619d5bc14836a) 基础上加入本地界面修复。使用 JDK 21 构建 Debug 和 AndroidTest，Lint 0 错误、10 条既有警告。以下检查都使用同一份应用 APK，SHA-256 为 `BD2B73FCCB99BFF4260FAFDE671EBA902954CD0C5788CAF5B3CC2638A8B0518B`。

**首轮问题复验** 使用 Android 12（API 31）后台模拟器，480 × 854 px、240 dpi，横屏时宽高互换。所有任务和附件均为测试样本。

| 场景 | 修复与实测 |
| --- | --- |
| #4 横屏快捷输入 | [快捷表单](../dayloop/src/main/java/io/github/jack01930/dayloop/QuickAdd.kt) 根据键盘上方的可用空间排列控件。低矮横屏将日期并入名称标签，操作移到右侧。英文[默认字体](acceptance/round-2/enInput100.png)和[1.5 倍字体](acceptance/round-2/enInput150.png)均可在键盘打开时修改名称、[保存并继续](acceptance/round-2/enContinue150.png)，再保存第二项。[两项均在清单末尾](acceptance/round-2/enSaved150.png)。 |
| #5 横屏查找与返回 | [管理页](../dayloop/src/main/java/io/github/jack01930/dayloop/Manage.kt) 在低高度下把返回、搜索、筛选和新增放在同一行。英文 1.5 倍字体下选择 Upcoming，搜索 `Bridge` 并收起键盘，[结果显示完整名称和日期](acceptance/round-2/enSearchLand.png)。首次打开任务再返回，搜索词和筛选状态保留。[列表状态](../dayloop/src/main/java/io/github/jack01930/dayloop/Dayloop.kt) 按页面保存，避免随编辑的任务 ID 重置。 |
| #5 窄屏与大字体 | 窄屏用可横向滚动的状态栏和筛选图标。[转回竖屏](acceptance/round-2/enSearchPort.png)后能读出完整搜索词和当前状态，按执行时间筛选后可[打开匹配任务](acceptance/round-2/enEditPort.png)。 |
| 跨模块与末项 | 英文按自定义时间筛选后能滚到[列表末项](acceptance/round-2/enListEnd.png)并[打开编辑](acceptance/round-2/enLastOpen.png)。中文 1.5 倍字体下，从 2026 年 12 月跨到次年 1 月 19 日，[打开快捷表单](acceptance/round-2/zhInput.png)连续创建两项。[清单末项与底部按钮](acceptance/round-2/zhLast.png)互不遮挡。在管理页搜索 `JanQ`，[两项均可见](acceptance/round-2/zhSearch.png)，[横滑可访问已归档](acceptance/round-2/zhTabs.png)。 |

**跨模块回归** [PlanChecks](../dayloop/src/androidTest/java/io/github/jack01930/dayloop/PlanChecks.kt) 通过，覆盖新库、v1～v3 升级、排期、任务表单、管理、完成规则、双环、日历和快捷添加。临时测试 APK 在独立数据库中复测跨年计划，包括仅当天和当天及之后编辑、提前完成只向后传递、取消与确认撤销、设置最后执行日、归档、重开数据库和恢复。原日备注与附件内容保留。过期归类、日期回拨禁写、解除回拨锁定、外键和完整性检查均通过。

**性能与可靠性** 每个测试库预置 7,305 天、109,575 条历史记录。沿用首轮口径，单位为毫秒。前四行只计仓库操作，最后一行包含界面绘制和自动化查询时间。

| 操作 | 样本数 | P50 | P95 | 最大值 |
| --- | ---: | ---: | ---: | ---: |
| 读取历史月份与所选日 | 30 | 25.4 | 47.9 | 62.8 |
| 在 12 月末与 1 月初切换 | 30 | 18.2 | 41.8 | 44.0 |
| 读取十年后的计划 | 30 | 14.4 | 38.7 | 47.6 |
| 新建一项并重新读取日历 | 50 | 32.3 | 104.7 | 160.3 |
| 从点击「保存并继续」到下一项可输入 | 50 | 967 | 1,447 | 1,674 |

在普通英文竖屏（640 × 1143 px、250 dpi、默认字体）中，从 `Batch1` 连续录入至 `Batch50`。每次都核对列表新增一项，名称清空且恢复焦点。取消第 51 份空草稿后能找到末项，数据库复核 50 条创建记录和 50 个不同任务 ID。独立的数据层测试也创建了 50 项，没有生成未来快照。计划未设响应时间阈值，模拟器数据仅作对照。

**验收边界** 30/30 为 A～F 的累计场景记录。第二轮重跑自动化、跨模块和界面专项，未逐项手动重演全部 30 项。系统跨午夜与进程回收沿用 E、F 记录。临时测试 APK 用于独立库和界面自动操作，结束后已还原标准测试 APK。

**待跟踪的问题**

- 切换分辨率、方向和字体后冷启动，在窗口获得焦点前发送输入时出现 1 次无响应（ANR），系统记录为 `Input dispatching timed out (Application does not have a focused window)`。等待首页就绪后，两个字体档位的横屏操作均通过。还原普通竖屏配置后额外冷启动 3 次，系统记录为 13,298、5,171、5,079 ms。第一次超出 `am start -W` 的等待时间，三次最终都获得焦点，未再次出现 ANR。尚未确定原因，建议用真机复测冷启动期间立即输入的场景，再确认发布风险。
- 320 dp 英文竖屏、1.5 倍字体下，独立编辑页的 [Multi-select](acceptance/round-2/enLastOpen.png) 仍会在单词内换行。本轮修复范围为快捷输入和管理列表，编辑页排版单独跟踪。

#### 第一轮专项联合验收

**2026-12-28 · 首轮联合验收未通过。** 本轮使用 [a6b9018](https://github.com/luke01930/Dayloop/commit/a6b9018e128737704eb6ad7ab9a619d5bc14836a) 的同一份 Debug APK，在 Android 12（API 31）后台模拟器上测试。JDK 21 构建两个 APK 成功，Lint 0 错误、10 条既有警告，逐条与基线一致。应用 APK 的 SHA-256 为 `2D11BFEB3C0FC2A7E99A1863F0867C8E299390224D145DFD9C43BBCBDF594A65`。

核对方式为重跑 [PlanChecks](../dayloop/src/androidTest/java/io/github/jack01930/dayloop/PlanChecks.kt)，结合 A～F 的场景记录，补测跨模块流程和界面边界。30/30 是分阶段清单的累计结果。本轮没有逐项手动重演 30 个场景。额外测试只在临时测试 APK 中执行，未改应用源码。测试中的任务、备注和媒体样本均为虚构数据。

| 专项 | 核验内容 | 结果或证据 |
| --- | --- | --- |
| 数据兼容 | #2、#5 · 新库和旧库 | 通过。重跑 v1、v2、v3 到 v4 的升级和新库检查。共享撤销、结束、归档、关库重开和恢复后，原日期的备注及附件文件内容保留。完整性和外键检查通过。 |
| 日期与恢复 | #2、#3、#4 · 选日、换日与回拨 | 通过。固定日期测试覆盖跨年、闰日、跳过多日、关库重开、回拨禁止写入及恢复。系统跨午夜和回收进程沿用 E、F 的实测记录，见[进度日志](#进度日志)。 |
| 端到端操作 | #2～#5 · 跨年任务全流程 | 通过。中文小屏下从日历连贯操作至恢复，逐步核对同一任务的状态。另用独立测试库验证单日例外、范围修改、结束日及历史记录，详见下文。 |
| 性能与可靠性 | 109,575 条历史记录、跨年、十年后、连续 50 项 | 数据校验通过。下表分别记录数据层和界面观测。计划未指定耗时阈值，保留实测值供复测对比。 |
| 界面适配 | 中文、英文、小屏、横屏、大字体、软键盘、导航栏和末项 | **未通过**。中文竖屏 320 dp 宽、1.5 倍字体时可完成任务流程，[快捷表单](acceptance/a6b9018/zhKey.png)和[末项](acceptance/a6b9018/zh20.png)可操作。英文横屏发现输入与搜索结果显示问题，英文竖屏大字体也有截断。 |

#### 同一任务的操作与结果

1. 从 2026 年 12 月进入 2027 年 1 月 19 日，快捷创建 19～20 日的连续任务。按「当天及之后」改名为 `BridgeQA`，切换为期间完成一次，[确认修改范围](acceptance/a6b9018/zhReview.png)。
2. 在 19 日提前完成，20 日[继承勾选](acceptance/a6b9018/zh20.png)。从 20 日发起[共享撤销](acceptance/a6b9018/zhUndo.png)，取消时原记录仍在，确认后[勾选清除](acceptance/a6b9018/zhDoneUndo.png)。数据库只在 19 日保存过一条共享完成记录。
3. 在编辑页[归档](acceptance/a6b9018/zharch.png)，再从管理页恢复。核对同一任务 ID 的归档标记依次为 0、1、0，日期与共享方式保留，撤销记录没有重现。旋转后仍可[按名称找到任务](acceptance/a6b9018/enPortSearch.png)。
4. 独立测试库先在每天独立完成的计划上分别应用「仅当天」和「当天及之后」，再从首日切为共享模式。跨年撤销后核对最后执行日仍有任务、次日无任务，归档重开后恢复，过期自动归类，回拨时写入被拒绝。

#### 性能与可靠性实测

测试库含 7,305 天、每天 15 条历史记录。先预热读取，再计时。单位为毫秒，P50 和 P95 分别为第 50 和第 95 百分位。模拟器使用软件渲染，数据仅供相同环境对比。

| 操作 | 样本数 | P50 | P95 | 最大值 |
| --- | ---: | ---: | ---: | ---: |
| 读取历史月份与所选日 | 30 | 18.0 | 66.6 | 69.4 |
| 在 12 月末与 1 月初切换 | 30 | 15.2 | 52.6 | 62.6 |
| 读取十年后的计划 | 30 | 17.8 | 46.9 | 60.1 |
| 新建一项并重新读取日历 | 50 | 39.5 | 106.3 | 113.8 |

以上四行统计 Room 仓库调用，不含界面绘制。历史库连续新增 50 项，任务 ID 均不同，读取远期计划未新增未来快照。另由 `QuickAddChecks` 对同名同日的 50 项逐项重复提交，最终只有 50 项。

**界面连续创建** 使用另一份含 109,575 条历史记录的临时库。在 640 × 1143 px、250 dpi 竖屏中，自动操作「今日」快捷表单，逐项输入 `Batch1` 至 `Batch50` 并点击「保存并继续」。每次从点击计时，直到清单增加一项、下一项名称输入框清空并重新获得焦点。中位数为 **1,116 ms**，P95 为 **1,739 ms**，最慢 **2,050 ms**。取消第 51 份空草稿后可见最后一项。复核数据库有 50 条创建记录、50 个不同任务 ID，完整性正常。耗时包含界面自动化查询开销，建议在真机复测连续录入的等待时间。

#### 界面问题与复验步骤

以下保留首轮复现条件和对照截图，两项均已在[第二轮](#第二轮专项联合验收)复验通过。未单独创建 GitHub Issue。

1. **#4 快捷输入区被挤出屏幕，第二轮已通过。** 英文，854 × 480 px、240 dpi 横屏。从「今日」打开快捷表单并输入名称。键盘出现后，标题和保存栏之间几乎没有可用空间，[默认字体](acceptance/a6b9018/enLandTyping.png)和[1.5 倍字体](acceptance/a6b9018/enLand150Key.png)均看不到输入内容。[收起键盘](acceptance/a6b9018/enLand150Back.png)后可见。复验时要求键盘保持打开，能看清输入、修改名称并完成保存和连续添加。排查 [QuickForm](../dayloop/src/main/java/io/github/jack01930/dayloop/QuickAdd.kt) 的可用高度。
2. **#5 管理页搜索结果不可读，第二轮已通过。** 英文，同一横屏尺寸、1.5 倍字体。打开「管理 → 任务」，选择未开始并搜索 `Bridge`。键盘关闭后[结果区只显示卡片上边缘](acceptance/a6b9018/enLandManageSearch.png)。[转回竖屏](acceptance/a6b9018/enPortSearch.png)可看到匹配项，但搜索词仅露出一个字符，状态名拆行。复验时要求横竖屏均能核对搜索词、读出匹配项并打开，滚动至末项时操作可达。排查 [TaskList](../dayloop/src/main/java/io/github/jack01930/dayloop/Manage.kt) 的固定控件与列表布局。

联合验收以同一集成版本为准。核对 30 项场景及上述专项结果，记录剩余风险、缺陷链接和复验结果，再交维护者确认。测试结果与版本发布决定分开记录。

## 进度日志

每次更新追加一行。若需在前置 PR 合并前继续开发，记录父分支和分叉点 SHA，便于后续整理提交。

| 日期 | 阶段 | 分支、基线或 PR | 进展与验证证据 | 阻塞或下一步 |
| --- | --- | --- | --- | --- |
| 2026-12-25 | 规划 | `upstream/main@9ed9fa0` | 已整理 4 个 Issue、6 个阶段、30 项验收场景。尚未执行开发或产品验收 | A 开始前同步上游，核对 PR #1 并准备旧库升级样本 |
| 2026-12-28 | A · 2-08 | `feat/2-task-schema-zsj`，基于 `upstream/main@9ed9fa0` | Android 12（API 31）后台模拟器，1.3.0 Debug APK 覆盖升级至 Room v2。原四表 51 行样本逐行一致，附件路径可读，完整性和外键检查通过 | 未合并 PR #1 的改动 |
| 2026-12-28 | A · 回归 | JDK 21，Room 2.7.2 | Debug 和 AndroidTest 构建及 PlanChecks 通过。覆盖示例语言、类型切换、历史补勾、归档恢复、附件文件关联与注入日期回拨。Lint 0 错误、10 条警告，与本次上游基线一致 | 后续按 B 验证日期计算 |
| 2026-12-28 | A · 提交 | [964f711](https://github.com/luke01930/Dayloop/commit/964f711fa06eb80e06d267820a202c139f14f611) · [PR #6](https://github.com/jack01930/Dayloop/pull/6) | 本地复测通过，已推送至个人 Fork 并向上游 `main` 发起 PR。使用 `Refs #2` 保持 Issue 开放 | [Android checks](https://github.com/jack01930/Dayloop/actions/runs/52214056233) 等待上游批准运行。若 B 在合并前启动，记录 A 的实际分叉点 |
| 2026-12-28 | B · 分支 | `feat/2-task-scheduling-zsj` | 父分支 `feat/2-task-schema-zsj`，分叉点 `964f711fa06eb80e06d267820a202c139f14f611`，依赖 [PR #6](https://github.com/jack01930/Dayloop/pull/6) | A 合并后，按实际合并方式整理 B 的提交 |
| 2026-12-28 | B · 2-01、2-02、2-04、2-06、2-07 | Android 12（API 31）后台模拟器，JDK 21，Room v2 | 两个 Debug APK 构建及 PlanChecks 通过。验证未来一年、连续和离散日期、跨年闰日、单日例外、撤销范围失效、历史补录、重开数据库与回拨保护。Lint 0 错误，10 条既有警告 | B 本地待审核。2-03 等待 C 表单，2-05 已测有限和无限日期，等待 D 主动结束 |
| 2026-12-28 | B · 提交 | [63036b7](https://github.com/luke01930/Dayloop/commit/63036b700674131b355dad49dabb80352acd7f3b) | 提交前构建、Lint 和 PlanChecks 复测通过，已核对远端 SHA。提交信息用 `Refs jack01930/Dayloop#2` 引用源仓库 Issue，未关闭 | 相对 A 为 1 个提交、6 个文件。相对上游仍含 A，共 2 个提交、12 个文件。等待 #6 合并后再发 B 的 PR |
| 2026-12-28 | C · 分支 | `feat/2-task-form-zsj` | 从 `feat/2-task-scheduling-zsj` 的 `63036b700674131b355dad49dabb80352acd7f3b` 创建。完成统一任务表单、排期编辑、卡片、双环、管理筛选及双语说明和截图 | 本地待审核，未提交或推送。B 合并后再整理 C 的基线 |
| 2026-12-28 | C · 2-03 | Android 12（API 31）后台模拟器，JDK 21，Room v2 | 两个 Debug APK 和 PlanChecks 通过，Lint 0 错误、10 条既有警告。实测单日、多日、每日重复切换，跨年选择 12 月 28、30 日及 1 月 1 日，指定 30 日完成后保存并重开，确认改期保护。回归覆盖双环计数、历史补录、旧表单冲突及备注和附件保护 | 2-05 等待 D 的主动结束操作。未来日历与快捷添加分别留到 E、F |
| 2026-12-28 | C · 提交 | [e01c6fd](https://github.com/luke01930/Dayloop/commit/e01c6fd7db3d821bec193dd5e16e706f06c54dcf) | 两个 Debug APK、Lint 和 PlanChecks 复测通过。已推送到个人 Fork 并核对远端 SHA，用 `Refs jack01930/Dayloop#2` 关联源仓库 Issue，未关闭 | 相对 B 为 1 个提交、28 个文件。相对上游仍含 A、B，共 3 个提交、36 个文件。已准备本地 PR 草稿，等待 B 合并 |
| 2026-12-28 | D · 分支 | `feat/5-task-management-zsj` | 从 `feat/2-task-form-zsj` 的 `e01c6fd7db3d821bec193dd5e16e706f06c54dcf` 创建。完成管理筛选、范围编辑、单次移除、结束、归档恢复及删除保护，更新中英文说明与截图 | 本地待审核，未提交或推送。等待 C 合并后整理独立 PR |
| 2026-12-28 | D · 2-05、5-03、5-04 | Android 12（API 31）后台模拟器，JDK 21，Room v3 | 两个 Debug APK 及 PlanChecks 通过，Lint 0 错误、10 条既有警告。核对 v1、v2 升级、1 月 1～30 日外环、跨年主动结束、历史备注与附件、提前完成后删除拦截及归档恢复。界面核对中英文筛选与范围编辑、单日和最后执行日预览 | 5-01、5-02 等待 E，5-05 等待 F。保留相关验收框未勾选 |
| 2026-12-28 | D · 提交 | [b9aa078](https://github.com/luke01930/Dayloop/commit/b9aa078ae12725e19df907d499d8d6b2b4060261) | 两个 Debug APK、Lint 和 PlanChecks 复测通过。已推送到个人 Fork 并核对远端 SHA，提交用 `Refs jack01930/Dayloop#5` 关联源仓库 Issue，未关闭 | 相对 C 为 1 个提交、23 个文件。相对上游仍含 A、B、C，共 4 个提交、41 个文件。已准备本地 PR 草稿，等待 C 合并 |
| 2026-12-28 | E · 分支 | `feat/3-calendar-planning-zsj` | 从 `feat/5-task-management-zsj` 的 `b9aa078ae12725e19df907d499d8d6b2b4060261` 创建。完成日历导航、日期详情、补录、未来规划、编辑和撤销确认，更新中英文说明及截图 | 本地待审核，尚未提交或推送。依赖 D，后续 PR 使用 `Refs #3` |
| 2026-12-28 | E · 5-01、5-02、3-01～3-07 | Android 12（API 31）后台模拟器，JDK 21，Room v3 | Debug 与 AndroidTest 构建、PlanChecks 通过，Lint 0 错误、10 条既有警告。跨年新增、编辑并提前完成 1 月 25 日的任务，切月返回和回到今天均正确。实测补录昨天、两种范围编辑、移除单次安排、取消及确认共享撤销。自动检查覆盖未来计数 0 和 3、历史 5/6、离散日期移除、换日后完成状态和双环一致性 | F 补验快捷入口和连续创建 |
| 2026-12-28 | E · 3-08 部分通过 | 2028 年 2 月 29 日、归档任务详情 | 分别在后台回收进程后重启，核对闰日所选月份、清单、双环和归档详情。固定日期测试已验证换日后保留所选日 | 实际午夜和底部快捷按钮联动待 F，暂不勾选 |
| 2026-12-28 | E · 提交 | [b24a8b9](https://github.com/luke01930/Dayloop/commit/b24a8b904dd59173058ab68c53b76a9e7de7dcfd) | 两个 Debug APK、Lint 和 PlanChecks 复测通过。已推送到个人 Fork 并核对远端 SHA。提交用 `Refs jack01930/Dayloop#3` 关联源仓库 Issue，未关闭 | 相对 D 为 1 个提交、22 个文件。相对上游仍含 A～D，共 5 个提交、43 个文件。已准备本地 PR 草稿，等待 D 合并 |
| 2026-12-28 | F · 分支 | `feat/4-quick-add-zsj` | 从 `feat/3-calendar-planning-zsj` 的 `b24a8b904dd59173058ab68c53b76a9e7de7dcfd` 创建。完成底部快捷入口、共用表单、连续创建、改期查看和重复提交保护，更新中英文说明与截图 | 本地待审核，未提交或推送。后续 PR 依赖 E |
| 2026-12-28 | F · 4-01～4-05、5-05 | Android 12（API 31）后台模拟器 | 今日新增后核对清单，管理页默认每日重复。从空清单进入补录，昨天取消勾选后记录为未完成。下周一（2027 年 1 月 4 日）连续新增两项，分类一致，今日无新增。检查长列表向下收起、向上和到底恢复、末项可见。固定日期测试验证过期归类、按名称与排期筛选 | 入口、日期、分类和列表检查通过 |
| 2026-12-28 | F · 4-06～4-08 | 日历补录与连续创建 | 27 日单日改成 27～28 日后清除原勾选，指定 28 日生效，数据库中 27 日未完成、28 日已完成。下一项沿用日期与完成方式，完成选项重置。取消下一项后前一项保留。另从 26 日改到 28 日，保存仍停留在 26 日，点「查看」跳到 28 日 | 自动检查补充图标、描述、离散日期、无限范围和重试 |
| 2026-12-28 | F · 3-08、4-09 | 独立调试包跨午夜、后台进程回收 | 模拟器 23:59 打开 12 月 28 日表单，次日 00:00 保留日期和勾选，连点保存仅写一份，清单与按钮均为 28 日。恢复模拟器时间。另在 2028 年 2 月 29 日输入草稿后回收进程，重启恢复草稿，保存并继续后取消第二项，日期、清单、双环和按钮一致，首项仅一份 | 通过。模拟器分辨率与自动校时设置已恢复 |
| 2026-12-28 | F · 回归 | JDK 21，Room v4，API 31 | Debug 与 AndroidTest 构建及 PlanChecks 通过。验证 v1、v2、v3 升级、关库重开、失败重试、同名同日创建 50 项且每项重试一次，最终 50 项。Lint 0 错误、10 条既有警告 | 分阶段场景累计 30/30。端到端、性能、横屏与大字体等专项仍需联合验收 |
| 2026-12-28 | F · 提交 | [a6b9018](https://github.com/luke01930/Dayloop/commit/a6b9018e128737704eb6ad7ab9a619d5bc14836a) | Debug 与 AndroidTest 构建、Lint 和 PlanChecks 复测通过，Lint 0 错误、10 条既有警告。已推送至个人 Fork 并核对远端 SHA。提交用 `Refs jack01930/Dayloop#4` 关联源仓库 Issue，未关闭 | 相对 E 为 1 个提交、26 个文件。相对上游仍含 A～E，共 6 个提交、48 个文件。已准备本地 PR 草稿，等待 E 合并 |
| 2026-12-28 | 联合验收 · 第一轮 | [a6b9018](https://github.com/luke01930/Dayloop/commit/a6b9018e128737704eb6ad7ab9a619d5bc14836a) · API 31 | 两个 APK 构建成功，PlanChecks 通过，Lint 无新增警告。完成数据兼容、日期恢复、跨模块流程、性能与可靠性、界面适配五项检查。大历史库上连续操作表单 50 次，核对 50 个独立任务 | **未通过**。[界面问题与复验步骤](#界面问题与复验步骤)记录横屏快捷输入区、管理页结果区及竖屏搜索框问题。修复后重新验收，暂不作发布结论 |
| 2026-12-28 | F、D · 界面修复 | `feat/4-quick-add-zsj` · a6b9018 + 本地修改 | 快捷表单按剩余空间调整操作区，任务列表适配横屏和大字体，修复首次编辑返回后丢失搜索和筛选条件 | 首轮两处问题均通过[同尺寸复验](#第二轮专项联合验收)，未提交或推送 |
| 2026-12-28 | 联合验收 · 第二轮 | Debug APK `BD2B73FCCB99…` · API 31 | 双 APK 构建和 PlanChecks 通过，Lint 0 错误、10 条既有警告。复测跨年流程、109,575 条历史记录和连续创建 50 项，核对中英文横竖屏 | [结果及截图](#第二轮专项联合验收)已记录。冷启动期间出现一次窗口焦点超时，待真机复核。英文独立编辑页大字体断词待跟踪 |
| 2026-12-28 | C、D · 大字体适配 | `feat/4-quick-add-zsj` · a6b9018 + 本地修改 | 选项按文字实测宽度分行，日期字段宽度不足时上下排列。中英文 320 dp 宽、1.5 倍字体实测通过 | [英文复验截图](acceptance/round-3/r3editMulti.png) · 未提交或推送 |
| 2026-12-28 | 联合验收 · 第三轮 | Debug APK `A2EB6EF695E2…` · API 31 | 构建、Lint、PlanChecks、跨年流程、界面适配及 50 项连续创建通过。切换显示配置后提前按键再次触发 ANR | **未通过**。[第三轮结果](#第三轮专项联合验收)和[诊断证据](acceptance/round-3/startup.txt)已记录，需继续定位冷启动耗时 |
| 2026-12-28 | F · 冷启动专项 | 本地工作区 | 延后首次读取与 Compose 挂载，合并刷新，处理横竖屏切换并报告首页完整绘制 | [对照日志](acceptance/round-4/startup.txt) · 尚未消除焦点超时 |
| 2026-12-28 | 联合验收 · 第四轮 | Debug APK `67B9D27C9C42…` · API 31 | 双实例启动对照、草稿恢复、跨年编辑及大库连续创建 50 项 | **未通过**。[第四轮结果](#第四轮专项联合验收) · 原模拟器 Debug 复现一次 ANR |
| 2026-12-29 | F · Perfetto 冷启动排查 | 本地工作区 | 单核加压复现 3/3 次焦点超时，改为直接映射 Debug DEX 后同条件 0/3 次超时 | [逐次指标](acceptance/round-5/startup.csv) · Release 配置未变 |
| 2026-12-29 | 联合验收 · 第五轮 | Debug APK `09635A79308E…` · API 31 | 16 次冷启动无 ANR。构建、Lint、PlanChecks、草稿恢复、跨年编辑、大库与连续创建通过 | **通过（模拟器）**。[第五轮记录](#第五轮专项联合验收) · 关注高负载下完整绘制耗时 |
| 2026-12-29 | F · 联合验收修复与交付 | 界面 [a2c01bd](https://github.com/luke01930/Dayloop/commit/a2c01bd3b82969dd9db58a06b58932471080f2bc) · 启动 [03eaa75](https://github.com/luke01930/Dayloop/commit/03eaa75adc547adfb12e0819bca1b5e78adc2d58) · Debug DEX [7b7b891](https://github.com/luke01930/Dayloop/commit/7b7b891824e917022d0402b73244bb6e48a82939) · 验收证据 [c2c8a76](https://github.com/luke01930/Dayloop/commit/c2c8a76437e375232b0226e1c434a4b4097fe23e) | 在 `a6b9018` 上按逻辑拆分提交。交付前重跑两个 APK 构建及 Lint，0 错误、10 条既有警告。Debug APK 哈希与第五轮一致，沿用该轮 PlanChecks 和模拟器结果 | 上游 `main` 仍为 `9ed9fa0`，PR #6 未合并。已更新 [F 草稿](#阶段-f-的-pr-草稿)，等待 E 合并后再提交上游 |
| 2026-12-29 | B～F · 提交 Draft PR | [#6](https://github.com/jack01930/Dayloop/pull/6) → [#8](https://github.com/jack01930/Dayloop/pull/8) → [#9](https://github.com/jack01930/Dayloop/pull/9) → [#10](https://github.com/jack01930/Dayloop/pull/10) → [#11](https://github.com/jack01930/Dayloop/pull/11) → [#12](https://github.com/jack01930/Dayloop/pull/12) | 向源仓库 `main` 提交 5 个 Draft PR。B、C 关联 [#2][i2]，D 关联 [#5][i5]，E 关联 [#3][i3]，F 关联 [#4][i4]。逐项核对分支、依赖和单阶段对比链接 | 可并行预审，按依赖逐个整理基线、复测并转为正式评审。Issue 均保持开放 |

[i2]: https://github.com/jack01930/Dayloop/issues/2
[i5]: https://github.com/jack01930/Dayloop/issues/5
[i3]: https://github.com/jack01930/Dayloop/issues/3
[i4]: https://github.com/jack01930/Dayloop/issues/4
