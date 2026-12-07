# 00 · 恢复工作手册（压缩后第一口吃这份）

> 2026-12-05 校订版（在 10-12 版基础上，把「深色模式 / 分栏 / 常驻侧栏 / 文件夹置顶 / 设置项」
> 这些 10-12 之后落地的内容补进架构，并把 README 与 04 缺口清单按代码实测重写）。
> 2026-10-12 版：（待办页战役收官时重写）。目的：压缩后 **5 分钟**摸清项目、
> 环境、架构、全部的坑，直接进入工作状态。读序：本手册 → 07 总账 → 相关细案。
> 配套：`07-master-plan.md`（总账）、`06-work-plan.md`（古代坑册 29 条）、
> `ui/10~12`（设置/玻璃/浮层架构）、`design/13~15`（待办页设计+快记框）。
> ⚠️ `07` 与 `06` 是 10 月上中旬的定格稿，**功能状态以本手册 §6 与 `04-dev-gaps.md` 为准**。

## 1. 项目与协作风格

**Astelle** = Android 纸感 Markdown 笔记（Kotlin 2.0.21 / Compose BOM 2024.10 / Hilt / Room / 单 :app 模块）。
产品红线（**别改坏**）：打开就写 · 颜色只表达状态 · 无 hover · 边界靠描边 · 浅底从 Accent lerp ·
`updatedAt`=内容最后修改（置顶/收藏/移动分类不许碰）· 置顶只属单篇和文件夹 ·
**软件不改系统里的任何东西**（删图只删 app 副本）。

用户（理工男）：快迭代 · **真机验证**（「没跑过没看过就别说结论」）· **有歧义必须指出** ·
诚实报错 · 每轮 commit+push（断电教训）· 汇报用表格 · 结尾给「验收清单+装包路径」 ·
审美他自己拍板但常授权（「你觉得好看就行」）· 命名要标准不浪漫（待办/历史/设置截止）·
术语不上生产文案（「母项」只活在代码注释）· 验收他自己来，「每次做完把验收清单发给我」。

**恢复口令**：读 00 手册 → 看「当前状态」→ 开工；具体设计先看 `design/13~15`、`ui/01~12`。

## 2. 环境与命令

- 构建（PowerShell）：`$env:JAVA_HOME='E:\Android\android-studio-2025.1.3.7-windows\android-studio\jbr'; .\gradlew :app:testDebugUnitTest :app:assembleDebug --offline --console=plain`
- 构建（Git Bash / 本机 2026-12-05 实测 19s 通过）：
  `cd AstelleApp && export JAVA_HOME="E:/Android/android-studio-2025.1.3.7-windows/android-studio/jbr" && ./gradlew :app:testDebugUnitTest :app:assembleDebug --offline --console=plain`
  ⚠️ **workdir 必须 = `E:\AIstudio\Astelle\AstelleApp`**；离线禁新依赖（查 `~/.gradle/caches/modules-2`）
- 真机：平板 `7b819b63`（USB，小米平板 6 Pro，**2880×1800**，density 334）/
  手机 `5b177f6`（小米 11，**1080×2400**，density 420，Android 12）/ 手机 `ea71b5ff`（旧）；
  adb = `C:\Users\wsQ\AppData\Local\Android\Sdk\platform-tools\adb.exe`
  （Git Bash 下 `$env:LOCALAPPDATA` 不存在，用上面对应的绝对路径）；
  **换包 uninstall+install**（`install -r` 跑旧码）—— **但验证数据库迁移时必须 `install -r`**，
  卸载会把要迁移的数据一起清掉，那就等于没测；
  设备不在线时别硬试，报告里说明让用户自装
- git：仓库级代理 `127.0.0.1:10809`；push 成功标志 = 输出含 `-> main`；**干完就推**
- 搜索：web_search 工具没 key 用不了；Exa 直连（pwsh `Invoke-RestMethod`，key 见 07，不进 git）
- 读写规矩：read 工具读、edit/write 改；**每个工作段内文件要先 read 才能 edit**（FS 守卫，例行重读别嫌烦）；
  grep 不算 read；删文件前 `Resolve-Path` 核对
- 真机截图：`shell screencap -p /sdcard/x.png` + `pull`（PowerShell `>` 会毁二进制！）；
  **Git Bash 铁律：`/sdcard/` 会被 MSYS 改写成 Windows 路径**，adb 命令前必加 `MSYS_NO_PATHCONV=1`，
  本地落盘目标用 `E:/AIstudio/...` 正斜杠绝对路径（别用 `/e/...`，加了上面那个变量就不认了）；
  uiautomator dump 抓的是**活跃窗口**（弹层开着时=弹层那棵小树，~4KB vs 全页 12KB）；
  MIUI 合成点击偶发吞点 → `input touchscreen tap` 或 `motionevent DOWN/UP`

## 3. 架构现状（压缩后最容易忘的，重点）

### 3.1 导航 = 12 号终局架构「首页永生 + 浮层卡」
- `ui/navigation/AstelleRoot.kt`：**首页永远活着**（NavHost 已退役删除），日记/计划/设置是叠在
  上面的浮层卡（`OverlayState` 栈，rememberSaveable 扛旋转）；`AstelleDestination` 四对象不变
- `ui/navigation/OverlayLayer.kt`：浮层卡本体。`slide∈[0,1]`；预测返回 **1:1 跟手**
  （左缘 touchX / 右缘镜像）；**指尖末速度喂弹簧**（治"松手顿一下"）；取消=UNDISPATCHED 活弹回；
  提交=带速收尾→onGone；clip 下限 0.03（零半径 AA 白线）
- AstelleRoot 背后层：视差（上层 slide 推导）+ 压暗 `ink@0.10*(1-s)` + 卡缘柔影带
  ⚠️ **阴影必须恒黑**（ink 暗色下=白，曾画出"左边半透明白线"，用户实拍）
- 手势三链路：浮层（OverlayLayer 的 PredictiveBackHandler，注册最晚）> 抽屉（HomeRoute 的
  BackHandler）> 系统退出，天然成立；**抽屉预测返回做过又回滚**（用户撤回，实验在 73207cf，别重做）

### 3.2 颜色 = token 桥（Color.kt，绝对别拆）
静态 token 全是**三级计算属性**：动态覆盖槽（莫奈）→ 明暗双列 → lerp 推导；`AstelleTheme`
喂 `setPaletteDark/setDynamicPalette`。产品词表：Paper/PaperWarm/Ink/InkSoft/Muted/Ghost/
Accent/AccentMist/PressGlow/SurfaceFloat/Danger/DangerBg/Divider。`LocalAstelleColors` 字段
= 同名小写（danger 是 val 不是函数！）。

### 3.3 设置页（ui/settings/）
LargeTopAppBar + exitUntilCollapsed：标题 34→18sp 收缩 + **自绘柔洗底**（平方缓入/底缘 28dp
渐隐/45% 发丝线）；返回圆钮常驻；行=SettingRow（整行点击+按压淡入）；下拉=GlassMenu 壳
（ExpandMore 旋转 180°）；开关=AstelleSwitch 自绘（弹簧滑行+pop+按压微缩）；
「玻璃质感」行**停用态**：点击弹「开发者还在制作中，请耐心等待」（Toast）。

- **现有设置项**（`SettingsScreen.kt`）：通用设置 = 颜色模式（浅色/深色/跟随系统）· 动态取色（默认关，
  API 31+ 才生效）· 玻璃质感（停用）· 卡片默认密度；编辑与数据 = 图片压缩档位（标准 1600px/85% ·
  高质量 · 省空间）；关于 = 版本 · 数据说明 · 开源许可
- ⚠️ **设置页没有内容限宽**：大屏（2880px 宽）里 SettingRow 铺满全宽，标题与右侧控件相隔约 2500px。
  编辑器有 `widthIn(max=880.dp)`（`HomeScreen.kt:524`），设置页/计划页都没有 —— 待统一（见 `04` §4）

### 3.4 玻璃材质 = 已归档（`archive/glass-material-20261011` 分支）
自研轻玻璃全链（快照/图层+模糊+噪点+透镜缘）**还有 bug**，用户叫停归档。产品只剩原纸感
（GlassMenu/GlassAlertDialog = 同名壳子，内里是原 DropdownMenu/AlertDialog）。已知坑：
① `Modifier.blur` 的 Unbounded=TileMode.Decal 在 Adreno 上变恒等 ② 铺满容器只能**画笔越界**，
不能布局撑高（matchParentSize 吃掉负位放置）。将来接回从分支拿。

### 3.5 待办页（ui/plans/，14 号计划实装，v5 定稿）
- `PlansScreen.kt`（~1500 行）：顶栏同设置页；**待办/历史双区 = HorizontalPager 左右滑**；
  底部双件套 = TaskPill（胶囊**骑 pager 实时进度**，注意别用 settledPage=慢半拍）+ Ball（加号，
  随当前区直达新建）；筛选 chips（全部/今天/已过期）
- **TaskSheetShell**：加待办/编待办/编历史**同一张卡同一套按钮位**（左副右主）+ imePadding
  （只让对话框让键盘）；**QuickAddDialog**（用户亲自设计）：回车连续换行、第二行弹
  「✎ 待办清单」（默认可改/弹簧展开/不抢焦点）、勾选框=纯图标、设置截止开日历；
  1 行=独立待办，多行=清单+子项（**子项从卡片派生**：长按→添加子项，表单零选择器零行话）
- 交互补充：打勾=animateItem 划线淡出沉入「已完成」折叠；历史**长按出 ≡ 汉堡手柄**拖拽排序
  （跨组橡皮筋限位、点行退出）；历史编辑表单管置顶/删除；母项勾选圈=**进度环**
- 数字美学：**轻量无衬线 + tabular-nums**（衬线标题 × 克制数字）；倒计时 24sp/子项17/历史32/头条68 Light

### 3.6 数据层（Room v8，真迁移红线）
- `notes`（…/isArchived/**deletedAt**/folderId）—— `deletedAt` 非 null = 在回收站里
- `todos`（id/title/note/isDone/dueEpochDay/**parentId**/createdAt/doneAt/sortOrder）
- `histories`（id/title/note/startEpochDay/isPinned/sortOrder）
- 「计划日」旧概念已删（plan_days 随 MIGRATION_5_6 退场）
- **v6→v7** = `MIGRATION_6_7`：`ALTER TABLE notes ADD COLUMN deletedAt INTEGER`（只加列）
- **v7→v8** = `MIGRATION_7_8`：建 `diary_entries` + `epochDay` 唯一索引（只建表；老数据一行不动）
- ⚠️ `notes.isArchived` 从建库起**没有任何代码用**（摘要查询里那句 `isArchived = 0` 只是在过滤
  一个永远是 0 的列）。**别拿它当回收站** —— 归档 ≠ 删除，将来真做归档还得用它
- **回收站的查询口径**：所有列表/搜索都必须带 `deletedAt IS NULL`
  （`NoteDao.observeSummaries` 已带；漏一处 = 删掉的笔记从抽屉里爬回来）
- **两条删除路径，别混**：`delete()` = 软删（打时间戳、**不清图**）；
  `deleteForever()` = 硬删（删行 + 清 `files/images/` 副本，只删 app 副本不动相册）。
  空白草稿的自动清理（`HomeViewModel.persist` 的 blank 分支）走**硬删**
- 图片清理时机：格式是「先算路径 → 再删行 → 再删图」，顺序反了图就成孤儿
- `TaskLogic`（domain/logic）= 纯逻辑核：天数口径（当天=0/过期=负）、母子级联（全勾→母自动勾、
  母勾→全跟）、排序（过期→今天→未来→无截止沉底；历史=置顶→sortOrder→天数）、周年滚动。
- `TrashLogic`（domain/logic）= 回收站保留期口径（30 天、cutoff、剩余天数），纯算术不吃时区
- **测力**：133 JVM 单测（+8 条 TrashLogic）+ **7 条真机插桩**（`androidTest/NoteTrashDaoTest`，
  钉住 `deletedAt IS NULL` 这些 SQL 口径 —— JVM 测不到 SQL，这条必须插桩）

### 3.7 皮肤与大屏（10-12 之后落地，10-12 的手册没写）

- **深色模式**（`SettingsStore.colorMode` + `ThemeModeHolder.mode`）：浅色 / 深色 / 跟随系统，
  **选完即换**（写 prefs 时同步 `ThemeModeHolder`，不用重启）；`MainActivity` 按 mode 推 darkTheme
- **动态取色**（`SettingsStore.dynamicColor` + `setDynamicPalette`）：默认关，关=品牌色原样；
  API 31+ 才真的换；**API<31 时开关没做置灰**（点了没反应）—— 小待办，别把它当 bug 查
- **常驻侧栏**：`isLargeScreen()` = 宽 > 高 且 ≥ 1100dp（`ui/home/ScreenLayout.kt`，改尺子只改这一处）；
  大屏时抽屉变成常驻栏，编辑区右侧限宽 880dp
- **编辑三态**：`EditorMode { Edit, Split, Preview }`（`HomeContract.kt`），顶栏胶囊切换；
  「分栏」只在大屏出现；分栏态放开 880dp 限宽（左右两栏各占一半）
- ⚠️ `AstelleDestination` 仍是四对象（Home/Diary/Plans/Settings）—— **没有 AI 目的地**，
  所以抽屉坞那个「AI」按钮是假的：点下去走的是 `AstelleDestination.Diary`（`DrawerSheet.kt:676` 漏改）。
  在 AI 页没做之前，正确做法是像「玻璃质感」一样弹「开发中」

### 3.8 交互动效三条铁律（12-05 定，别改回旧写法）

1. **按压 ≠ 选中，两条时间线**。按压 90ms（`tween` 独立叠层），选中 600ms（设计稿）。
   `DrawerSheet` 笔记卡原先一个 `rowBg` 用 600ms 管两件事 —— 长按弹菜单时焦点被 Popup 抢走，
   背景先暗下去再退回来、松手又补半轮，一次长按闪两次。
2. **菜单开着时按压一律归零**（`pressed && !menuOpen`），否则松手后会补第二轮。
3. **二级屏转场**：`AnimatedContent` + `slideInHorizontally(1/4 宽)` + `fadeIn`，260ms `BrandCurve`；
   外面必须套 `rememberSaveableStateHolder()`，不然回来时滚动位置弹回顶部。
4. **浮层菜单 `shadowElevation = 0.dp`**：展开动画每帧重算 elevation 阴影，低端机第一帧就掉
   （坑账 27）。菜单靠「纸白 + 1dp 描边」立起来，不靠阴影。
5. `BrandCurve` 已收到 `ui/theme/Motion.kt`（cubic-bezier(.22,1,.36,1)），别再各处手写副本。

## 4. 本场战役年表（10-10 ~ 10-12）

10 号计划（设置 RikkaHub 化 + 预测返回）✅ → 玻璃材质 v1~v3 反复 → 用户叫停**归档** ✅ →
12 号「Live Backdrop」A 方案（首页永生+1:1 跟手）✅ → 14 号待办页（数据层/TaskLogic/UI）✅ →
15 号快记框（用户亲设交互）✅ → 16 号审计 11 项细修 ✅（慢半拍/壳统一/动效/细节）。
期间回滚：抽屉预测返回（用户撤回）；玻璃按钮改停用+Toast。

**12-05 重开**：文档对齐 —— README 与 04 缺口清单按代码实测重写；本手册补 3.7（深色/动态取色/大屏）。
同时在真机上抓了新截图（`docs/screenshots/tablet-*.png`），并记下两个新发现：大屏限宽不统一、
抽屉坞「AI」按钮错跳日记页。

## 5. 坑账（36 条血泪，压缩后最贵的资产）

**渲染**：1 透明黑渐变穿灰（用色.copy(alpha=0)）· 2 token 桥别拆 · 3 中文行盒 CenteredLineHeight
（Type.kt）· 4 SurfaceFloat 浓度是试出来的
**布局手势**：5 Row 权重挤压（weight(fill=false)）· 6 MIUI ime 残留（imePadding 要 if(imeVisible)）·
7 悬浮条=Box 覆盖层+文末余量垫滚动内容 · 8 裸 BasicTextField 顶飞（光标 TextRange(0)）·
9 窄带吃横滑 detectHorizontalDragGestures · 10 弹层收起 250ms 闸门
**图片渲染**：11 Markwon 自愈 setText(getText())+等 hasResult · 12 compose-markdown fork 烤了
CoilImagesPlugin · 13 硬件位图 copy(RGB_565)+长图分片 2048 · 14 无界高度禁 fillMaxSize
**工程**：15 import 前缀陷阱（Ink/InkSoft）· 16 改枚举同步 Fakes · 17 干完就推+更新文档 ·
18 dump=活跃窗口（弹层判断看体积差）· 19 中文别走命令行参数 · 20 runCatching 别吞根因
**10-11 增补**：21 PowerShell `>` 毁二进制（截图走 sdcard+pull）· 22 MIUI 吞点（touchscreen tap/
motionevent）· 23 dump 抓活跃窗口反而是弹层铁证 · 24 弹层开着 PredictiveBackHandler 吃返回
（配 BackHandler(enabled=menuOpen)）· 25 读截图认真点（20KB 跳变=弹层指纹）· 26
animate() Float 重载第三参是**初速**（具名 animationSpec）；drawToBitmap 在 `androidx.core.view` ·
27 预测返回垫快照别实时组合；逐帧 shadowElevation=卡顿元凶 · 28 composable(enterTransition=)
要 **lambda** 不是值；popEnter 淡入接管不闪 · 29 12 号架构已换（Spring.StiffnessXxx 在对象里；
1:1 跟手用 touchX）· 30 取消=回弹丢外层 scope，提交=就地做，别写反 · 31 零初速弹簧=松手顿一下
（末速度继承+UNDISPATCHED）；Spring 只有 High/Medium/MediumLow/Low · 32 玻璃语法坑：
record 里 drawContent 要显式 receiver；withTransform 是双 lambda
**12-05 增补（Git Bash 环境）**：33 `adb shell/pull` 的 `/sdcard/xxx` 会被 MSYS 当成 Windows 路径
改写成 `<git安装目录>/sdcard/xxx` → 报 "failed to stat remote object"。加 `MSYS_NO_PATHCONV=1` 前缀，
但加了之后本地落盘目标不能用 `/e/...` 的 MSYS 写法，要写 `E:/...`（否则报 cannot create file）·
34 Git Bash 里 `$env:LOCALAPPDATA` / `$env:JAVA_HOME` 不生效（那是 PowerShell 语法），
用绝对路径；另外 `find … -exec/-print` 配 `xargs` 会报 "environment is too large for exec"，
用 `env -i PATH=/usr/bin:/bin bash -c '…'` 清环境跑，或者直接用 Grep/Glob 工具
**12-05 增补（小米 11 实测）**：35 **`INJECT_EVENTS` 被拒** —— 小米新机上「USB调试（安全设置）」
没开时，`input tap / input text / input keyevent` 全部抛 `SecurityException: Injecting to another
application requires INJECT_EVENTS permission`，但 `monkey` 启动应用、`adb install`、`screencap`
都正常。判断"能不能驱动 UI"先跑一次 `input touchscreen tap`，别等脚本写完才发现。
**没有注入权时怎么验 UI 逻辑**：走 `adb install` 测试 APK + `am instrument -e class …`
跑插桩测试（要真机真 SQLite 的口径全塞这里）；`connectedDebugAndroidTest` 任务在**离线**下会挂
（缺 `com.android.tools.utp:android-test-plugin-host-additional-test-output` 缓存），绕过它手动跑
**12-05 增补（Compose UI 测试）**：36 想在真机上用 `createComposeRule()` 点控件 —— **跑不通**。
测试能启动、`TestRunner started`，随后卡在 `Espresso.onIdle` 两分钟以上，进程被系统按崩溃处理。
所以「UI 行为」不要指望插桩 UI 测试，两条可行替代：
① **DAO/逻辑插桩**（真 SQLite、无 Activity，稳）；
② **临时改入口截图**：把 `AstelleRoot` 初始 overlays 塞一个 Settings、`showTrash` 初值改 true，
装包截完图**立刻还原**（本次就是这么看回收站排版的；记得 `git diff` 确认还原干净）。
截图只能看排版，点得对不对还是得用户点或开注入权限

## 6. 当前状态（2026-12-05 深夜）

**工程可跑**：`testDebugUnitTest + assembleDebug` 离线通过 · **141 JVM 单测全绿 0 失败**
（133 + 8 条 TrashLogic）· **7 条真机插桩全绿**（`NoteTrashDaoTest`）· APK 19.7 MB。
**数据库已是 v7**：在小米 11（`5b177f6`）上用**覆盖安装**实测过 v6→v7，三篇笔记 + 分类 +
置顶/收藏标记全部无损，`PRAGMA user_version = 7`、`notes.deletedAt` 列已就位。
**发布版本仍是 1.20.1（code 12001）**，release 无签名配置、`isMinifyEnabled=false` —— 打不出可发布包。

**本场交付（12-05）**：① 文档全量校订（README / 04 / 本手册）② **回收站**（软删除 + 30 天 + 设置页二级屏）。
回收站细节：入口只在 设置 › 编辑与数据 › 回收站；行尾显示「N 篇 · 30 天后自动清理」；
**卡片整行不可点，动作只有右缘两枚按钮**（恢复 / 彻底删除，2026-12-05 第二轮按用户反馈改的）；
底部 = 清空；到期清理在 App 启动与进页面时各扫一次。
③ 四条真机反馈修复：按压/选中拆两套（治长按闪两次）· 设置⇄回收站转场 · 菜单阴影归零。
**待用户验收**（我这台手机没开注入权限，点不了屏；排版靠临时改入口截图看过）。

**在逃（按建议顺序）**：
1. **菜单真正不卡又不漏点击** —— 现在只能二选一：`focusable = true` 拦截外面点击但弹出卡一下；
   `false` 流畅但让点击穿透。**唯一两全方案 = 窗口内浮层**（不用 Popup，自己画 + 全屏点击捕获），
   成本约 1.5h，还没做。别再试图调 Popup 的参数了（12-05 来回改了三轮）。
2. **抽屉收起时的尺寸跳变** —— 展开有 250ms 动画，收起时从完整卡瞬间变小标题。
   根因：切视图时 `FlatNote` 那个节点被整个换成了容器里的新节点（LazyColumn key 不同），
   `animateContentSize` 跨不了节点 —— 要做就得共享元素式的过渡，成本较高，用户同意"后续优化"。
3. **待办页子项折叠** —— 加了子待办后全部展开平铺，没有收起按钮，一屏塞满。需要「父项折叠/展开」
   交互（用户 12-05 提，可后续做）。
3.5 **平板日记分栏版式** —— 平板现在只是「限宽居中」，真正该做的是左日历右月报（用户 12-06 同意以后修）。

**已结案（别再查）**：日记页屏幕左缘那条短竖线，**是系统侧边栏的手势条**（用户 12-07 确认），
不是 App 画的。前两轮为它白查了两次，记在这儿。
4. **发布套件** —— signingConfig + proguard + 1.21.0 + 长图压测
5. **日记页** —— 设计已定稿（`docs/design/16` + 17 原型），代码零；DB 要 v7→v8
6. 大屏限宽统一 —— 设置页 / 计划页补内容限宽（编辑器已有 880dp）
7. 🐛 抽屉坞「AI」按钮错跳日记页（`DrawerSheet.kt:676`）
8. ⑪ v3 插入扩展：拍照 / 音频（现为假占位 `[音频]()`）/ 网址卡片
9. 三个巨型文件拆分（PlansScreen 1691 / DrawerSheet 1282 / HomeScreen 1148）
10. 玻璃材质归档分支（`archive/glass-material-20261011`，要接回先修 blur 与 bleed 两坑）
11. 待办页 v2 口袋：周年重复、Markdown `- [ ]` 联动、照片封面/分享海报/里程碑徽章（讨论过未采纳）

**数据安全红线**：DB v7 真迁移已上（4→5→6→7），用户老数据零损失；**别再引入任何 destructive 回退**。
删除一律先进回收站（除了空白草稿）。

## 7. 命令速查（Git Bash 版，2026-12-05 逐条跑通过）

```bash
ADB="C:/Users/wsQ/AppData/Local/Android/Sdk/platform-tools/adb.exe"

# 构建 + 单测（workdir 必须是 AstelleApp）
cd /e/AIstudio/Astelle/AstelleApp
export JAVA_HOME="E:/Android/android-studio-2025.1.3.7-windows/android-studio/jbr"
./gradlew :app:testDebugUnitTest :app:assembleDebug --offline --console=plain

# 装机（换包必须 uninstall + install）
MSYS_NO_PATHCONV=1 "$ADB" -s 7b819b63 uninstall com.astelle.app
MSYS_NO_PATHCONV=1 "$ADB" -s 7b819b63 install "E:/AIstudio/Astelle/AstelleApp/app/build/outputs/apk/debug/app-debug.apk"

# 截图（绝不重定向；MSYS_NO_PATHCONV 必须有）
MSYS_NO_PATHCONV=1 "$ADB" -s 7b819b63 shell "screencap -p /sdcard/x.png"
MSYS_NO_PATHCONV=1 "$ADB" -s 7b819b63 pull /sdcard/x.png "E:/AIstudio/Astelle/docs/screenshots/x.png"

# 定位控件坐标（抓活跃窗口，再 grep content-desc 的 bounds）
MSYS_NO_PATHCONV=1 "$ADB" -s 7b819b63 shell "uiautomator dump /sdcard/ui.xml"

# 推库（认准输出里的 "-> main"）
cd /e/AIstudio/Astelle && git add -A && git commit -m "…" && git push origin main
```
