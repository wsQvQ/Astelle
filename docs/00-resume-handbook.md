# 00 · 恢复工作手册（压缩后第一口吃这份）

> 2026-10-12 大更新版（待办页战役收官时重写）。目的：压缩后 **5 分钟**摸清项目、
> 环境、架构、全部的坑，直接进入工作状态。读序：本手册 → 07 总账 → 相关细案。
> 配套：`07-master-plan.md`（总账）、`06-work-plan.md`（古代坑册 29 条）、
> `ui/10~12`（设置/玻璃/浮层架构）、`design/13~16`（待办页设计+审计单）。

## 1. 项目与协作风格

**Astelle** = Android 纸感 Markdown 笔记（Kotlin 2.0.21 / Compose BOM 2024.10 / Hilt / Room / 单 :app 模块）。
产品红线（**别改坏**）：打开就写 · 颜色只表达状态 · 无 hover · 边界靠描边 · 浅底从 Accent lerp ·
`updatedAt`=内容最后修改（置顶/收藏/移动分类不许碰）· 置顶只属单篇和文件夹 ·
**软件不改系统里的任何东西**（删图只删 app 副本）。

用户（理工男）：快迭代 · **真机验证**（「没跑过没看过就别说结论」）· **有歧义必须指出** ·
诚实报错 · 每轮 commit+push（断电教训）· 汇报用表格 · 结尾给「验收清单+装包路径」 ·
审美他自己拍板但常授权（「你觉得好看就行」）· 命名要标准不浪漫（待办/历史/设置截止）·
术语不上生产文案（「母项」只活在代码注释）· 验收他自己来，「每次做完把验收清单发给我」。

**恢复口令**：读 00 手册 → 看「当前状态」→ 开工；具体设计先看 design/14~16。

## 2. 环境与命令

- 构建：`$env:JAVA_HOME='E:\Android\android-studio-2025.1.3.7-windows\android-studio\jbr'; .\gradlew :app:testDebugUnitTest :app:assembleDebug --offline --console=plain`
  ⚠️ **workdir 必须 = `E:\AIstudio\Astelle\AstelleApp`**；离线禁新依赖（查 `~/.gradle/caches/modules-2`）
- 真机：平板 `7b819b63`（USB）/手机 `ea71b5ff`；adb = `$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe`；
  **换包 uninstall+install**（`install -r` 跑旧码）；设备不在线时别硬试，报告里说明让用户自装
- git：仓库级代理 `127.0.0.1:10809`；push 成功标志 = 输出含 `-> main`；**干完就推**
- 搜索：web_search 工具没 key 用不了；Exa 直连（pwsh `Invoke-RestMethod`，key 见 07，不进 git）
- 读写规矩：read 工具读、edit/write 改；**每个工作段内文件要先 read 才能 edit**（FS 守卫，例行重读别嫌烦）；
  grep 不算 read；删文件前 `Resolve-Path` 核对
- 真机截图：`shell screencap -p /sdcard/x.png` + `pull`（PowerShell `>` 会毁二进制！）；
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

### 3.6 数据层（Room v6，真迁移红线）
- `todos`（id/title/note/isDone/dueEpochDay/**parentId**/createdAt/doneAt/sortOrder）
- `histories`（id/title/note/startEpochDay/isPinned/sortOrder）
- `notes`/`folders` 不动；「计划日」旧概念已删（plan_days 随 MIGRATION_5_6 退场）
- `TaskLogic`（domain/logic）= 纯逻辑核：天数口径（当天=0/过期=负）、母子级联（全勾→母自动勾、
  母勾→全跟）、排序（过期→今天→未来→无截止沉底；历史=置顶→sortOrder→天数）、周年滚动。
  **133 测全绿**（TaskLogicTest 12 条是本场加的）

## 4. 本场战役年表（10-10 ~ 10-12）

10 号计划（设置 RikkaHub 化 + 预测返回）✅ → 玻璃材质 v1~v3 反复 → 用户叫停**归档** ✅ →
12 号「Live Backdrop」A 方案（首页永生+1:1 跟手）✅ → 14 号待办页（数据层/TaskLogic/UI）✅ →
15 号快记框（用户亲设交互）✅ → 16 号审计 11 项细修 ✅（慢半拍/壳统一/动效/细节）。
期间回滚：抽屉预测返回（用户撤回）；玻璃按钮改停用+Toast。

## 5. 坑账（32 条血泪，压缩后最贵的资产）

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

## 6. 当前状态（2026-10-12）

**待用户验收**：11 项细修（commit `49d5279`）——重点=慢半拍根治/三表单统一/清单弹簧/打勾动效/
拖拽排序/键盘不顶页。验收清单见上一轮汇报。
**在逃**：① 玻璃材质（归档分支，有空修 blur+bleed 两坑）② 发布套件（签名/proguard/1.21.0/
README 截图/长图压测，07 号 #2，一直没做）③ ⑪v3（拍照/音频/网址卡片）与讨论 A/C 挂起
④ 待办页 v2 口袋：周年重复、Markdown `- [ ]` 联动、照片封面/分享海报/里程碑徽章（讨论过未采纳）
**数据安全**：DB v6 真迁移已上，用户老数据零损失红线守着。

## 7. 命令速查

```
构建: JAVA_HOME=…jbr; .\gradlew :app:testDebugUnitTest :app:assembleDebug --offline  (workdir=…\AstelleApp)
装机: adb -s 7b819b63 uninstall com.astelle.app; … install -r app\build\outputs\apk\debug\app-debug.apk
截图: shell screencap -p /sdcard/x.png  →  pull  （绝不 PowerShell 直接重定向）
推库: git add -A; git commit -m "…"; git push   （看 -> main）
```
