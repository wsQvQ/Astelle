# Astelle

> 打开就能写字的 Android 笔记应用。
> 纸感米色 + 暖橙强调，不跟随系统动态取色 —— 它想有自己的一张脸。

<p align="center">
  <img src="docs/screenshots/tablet-editor.png" width="48%" alt="编辑器与常驻侧栏">
  <img src="docs/screenshots/tablet-plans.png" width="48%" alt="计划页">
</p>
<p align="center">
  <img src="docs/screenshots/tablet-settings.png" width="48%" alt="设置页">
  <img src="docs/screenshots/phone-trash.png" width="22%" alt="回收站">
  <img src="docs/screenshots/drawer.png" width="22%" alt="手机端抽屉">
</p>

_平板上是深色（可选皮肤，默认仍是纸感浅色）；手机是浅色。_

---

## 它是什么

不是又一个「记一下」的工具。核心只有一句：**冷启动直接进编辑器，光标已经在那儿了。**

没有首页列表，没有「新建笔记」按钮，没有启动引导。你打开它，就是打开一张纸。

侧边栏是索引而不是主界面：搜索、筛选、分类。分类的条目**装在一个容器里**，
展开时组头下缘切直角、和内容拼成一张卡；折叠时收成一行 —— 一眼扫过去知道有什么，
点一下看到里面有什么。

## 现状

**1.20.1 · 开发中** — 可编译、可运行、真机验证过，`133` 个单元测试全绿。

| 模块 | 状态 |
|---|---|
| 首页编辑器（打开即写 / 自动保存 / 撤销重做） | ✅ |
| 侧边栏抽屉 + 分类 + 置顶/收藏 | ✅ |
| 常驻侧栏（大屏：宽 > 高 且 ≥ 1100dp） | ✅ |
| Markdown 预览 · 编辑/分栏/预览 三态 | ✅ |
| 格式工具栏（含列表续号、任务打勾、缩进、表格模板） | ✅ |
| 导入 / 导出 Markdown · 导出长图 | ✅ |
| 图片管道（选图 / 压缩 / 私有目录 / 渲染） | ✅ |
| 计划页：待办 + 历史（滑动切页、快记框、母子项） | ✅ |
| 设置页（颜色模式 / 动态取色 / 密度 / 图片档位 / 关于） | ✅ |
| 深色模式（浅色 / 深色 / 跟随系统） | ✅ |
| 回收站（软删除 · 30 天 · 设置页内二级屏） | ✅ |
| **日记页** | 🟡 日历态已做（月历热力图 + 月报 + 翻月）；列表 / 阅读 / 编辑态待接 |
| **AI 页** | ⬜ 未开始 |
| **发布套件**（签名 / proguard / 正式版本） | ⬜ 未开始 |

完整的欠账清单在 **[docs/07-master-plan.md](docs/07-master-plan.md)**；
接手开发请先读 **[docs/00-resume-handbook.md](docs/00-resume-handbook.md)**（架构速记 + 32 条坑账）。

### 已经能用的

- **打开即写** —— 冷启动直接进编辑器，空白草稿立即可输入
- **自动保存** —— 标题 / 正文变更去抖 500ms 落库，保存胶囊三态（未保存 / 保存中 / 已保存）
- **撤销 / 重做** —— 独立的内存历史栈，容量 100，切换笔记时重置
- **Markdown 渲染** —— `compose-markdown`（fork 已烤入 Coil 图片插件），表格行高单独修过
- **导入 `.md`** —— 文件名优先作标题，回退到首个 ATX 标题；单文件上限 512 KB
- **导出** —— `.md` 只导文本（图片换 `[图片]` 占位）；「导出为图片」抓 1440px 长图，分片渲染绕开 GPU 纹理上限
- **笔记管理** —— 新建 / 置顶 / 收藏 / 删除（二次确认）/ 长按菜单
- **分类** —— 抽屉内联新建、重命名、删除、置顶；长按卡片「移动到分类」；删分类时笔记自动回到未分类
- **搜索** —— 下推到 SQL，只读摘要投影（见下方「为什么列表不读全文」）
- **计划页** —— 待办 / 历史双区左右滑，底部胶囊骑 pager 进度，加号球随当前区直达新建；
  快记框（回车连续换行、多行自动成清单）、母子项级联勾选、历史长按拖拽排序
- **设置页** —— 颜色模式选完即换；卡片密度、图片压缩档位持久化
- **回收站** —— 删除先进回收站（`deletedAt` 软删除），保留 30 天；
  设置 › 编辑与数据 › 回收站，点行恢复（回原分类、不动 `updatedAt`），右缘彻底删除；
  到期自动清理连带清图片副本；**空白草稿的自动清理走真删**，不进回收站
- **系统适配** —— 状态栏 / 导航栏 / 输入法避让；抽屉开着时返回键先关抽屉；预测性返回 1:1 跟手

### 几处刻意的取舍

| 取舍 | 为什么 |
|---|---|
| 抽屉**不做**吸顶组头 | 分类是一张完整的卡，「组头停在眼前、内容滑走」会把这层关系拆散 |
| 列表**不读正文全文** | 正文可能几十万字。整行读进 SQLite 的 CursorWindow（约 2 MB）会抛 `SQLiteBlobTooBigException`，**打开应用即崩**。列表只取 `substr(content, 1, 280)` 和 `length(content)`，全文只在真正打开某篇时才取 |
| 搜索时**压平**列表 | 搜索是「我要那一篇」，此时还按分类铺开会把结果埋在一串组头里 |
| 未分类**不套容器** | 它是收件箱，不是你建的分组，给它套个文件夹壳反而像多了一层组织 |
| 分类**默认展开** | 打开抽屉是为了看笔记，不是先看目录 |
| 导航**不用 NavHost** | 首页永远活着，日记/计划/设置是叠在上面的浮层卡。回首页是「收起一张卡」而不是「重建一个页面」，滚动位置和草稿状态天然不丢 |
| 数据库**不做破坏性迁移** | v5 起升版本一律写真 `Migration`（建新表 → 搬数据 → 换名）。数据是用户的，宁可多写 30 行 SQL |

## 技术栈

| | |
|---|---|
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose · Material 3（BOM 2024.10.00） |
| 架构 | MVVM / UDF，单模块 `:app` |
| 依赖注入 | Hilt 2.52（KSP） |
| 数据库 | Room 2.6.1（`astelle.db`，**version 8**） |
| 构建 | AGP 8.13.2 · Gradle 8.13 · KSP |
| 最低 / 目标版本 | Android 8.0（API 26） / API 36 |
| 偏好存储 | `SharedPreferences`（零新依赖，构建离线可跑） |

## 构建

需要 **JDK 17+**（Android Studio 自带的 JBR 即可）和 **Android SDK**（`compileSdk 36`）。

```bash
cd AstelleApp
./gradlew :app:testDebugUnitTest :app:assembleDebug --offline --console=plain
```

产物：`AstelleApp/app/build/outputs/apk/debug/app-debug.apk`

> `local.properties` 中的 `sdk.dir` 需指向你本机的 Android SDK，该文件不入版本库。
> 装到真机请先 `adb uninstall com.astelle.app` 再 `adb install` —— `install -r` 在部分机型上会跑旧码。

## 数据与迁移

数据库 `astelle.db` 当前 **version 8**，五张表：`notes` / `folders` / `todos` / `histories` / `diary_entries`。

| 迁移 | 内容 |
|---|---|
| `MIGRATION_4_5` | `folders.isPinned` —— 文件夹置顶 |
| `MIGRATION_5_6` | `todos` 换代表（去 `planDayId` 外键、加 `note` / `parentId` 母子项）+ 新建 `histories`；顺手清掉从未有 UI 的 `plan_days` |
| `MIGRATION_6_7` | `notes.deletedAt` —— 回收站软删除（只加一列，老笔记自动为 NULL = 全部存活） |
| `MIGRATION_7_8` | 新建 `diary_entries`（日记，一天一页）+ `epochDay` 唯一索引（只建表，不碰现有四表） |

均为**真迁移**，老数据零损失。`DatabaseModule` 只保留了 `fallbackToDestructiveMigrationOnDowngrade()`
（仅降级时生效，正常升级不受影响）。

删除笔记是**软删除**：行留着、`deletedAt` 打时间戳、**图片副本不动**（清了图恢复回来就是坏链）。
30 天后（或手动彻底删除）才真的删行 + 清 `files/images/` 里的副本。空白草稿的自动清理是唯一走硬删的路径。

## 设计资料

视觉以可点原型为准，代码实现应与之一致。

| 资源 | 说明 |
|---|---|
| [`index.html`](index.html) | **可点样式原型**（3 套首页方案 + 侧边栏）· 权威视觉 |
| [docs/ui/01-home-screen.md](docs/ui/01-home-screen.md) | 首页 + 抽屉完整规格（设计 Token、动效、摆位） |
| [docs/ui/06-format-toolbar.md](docs/ui/06-format-toolbar.md) | 格式工具栏设计稿与拍板记录 |
| [docs/ui/09-split-view.md](docs/ui/09-split-view.md) | 分栏视图规格 |
| [docs/ui/12-live-backdrop-plan.md](docs/ui/12-live-backdrop-plan.md) | 浮层卡导航架构（当前实现） |
| [docs/design/14-代办页-plan.md](docs/design/14-代办页-plan.md) | 计划页设计 + 交互定稿 |

设计上有两条不肯让步的规矩：

1. **颜色只表达状态。** 工具栏图标一律 `Muted`，不拿颜色做装饰。
2. **手机没有 hover。** 所有 hover 态一律改写为 press / selected。

## 目录结构

```
Astelle/
├── AstelleApp/                  # Android 工程
│   └── app/src/
│       ├── main/java/com/astelle/app/
│       │   ├── data/            # Room 实体 / DAO / Repository / 导入导出 / 图片管道 / 偏好
│       │   ├── domain/          # 模型 + Repository 接口 + TaskLogic 纯逻辑核
│       │   ├── di/              # Hilt 模块
│       │   └── ui/
│       │       ├── navigation/  # 首页永生 + 浮层卡栈（OverlayLayer）
│       │       ├── home/        # 编辑器 / 抽屉 / 格式工具栏 / 长图导出
│       │       ├── plans/       # 计划页（待办 + 历史）
│       │       ├── diary/       # 日记页（占位）
│       │       ├── settings/    # 设置页
│       │       ├── components/  # AstelleSwitch / 图标 / 菜单壳
│       │       └── theme/       # 色板 token 桥 + 字体
│       └── test/                # 单元测试（133 条：逻辑核 / 分组 / 导入 / 搜索转义 / 历史栈…）
├── docs/
│   ├── 00-resume-handbook.md    # 接手就吃这份（架构 + 坑账 + 状态）
│   ├── 07-master-plan.md        # 全量欠账
│   ├── ui/ design/              # 设计规格与原型
│   └── screenshots/             # README 用图
├── index.html                   # 可点原型
└── 图标/                        # 应用图标素材
```

## 许可

尚未指定。在此之前保留所有权利。
