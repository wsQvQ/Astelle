<p align="center">
  <img src="docs/brand/icon.png" width="84" alt="Astelle" />
</p>

<h1 align="center">Astelle</h1>

<p align="center">
  A native Android note-taking client
</p>

<p align="center">
  Capture ideas, organize knowledge.
</p>

<p align="center">
  <a href="https://github.com/wsQvQ/Astelle/releases/latest">下载</a> ·
  <a href="CHANGELOG.md">更新记录</a>
</p>

---

![Astelle](docs/brand/promo.png)

---

## 它能做什么

### 笔记

- 打开就能写：新建后直接进入编辑，停笔半秒自动保存，不需要点保存。
- 不用背 Markdown 语法：标题、加粗、斜体、下划线、删除线、列表、任务框、引用和缩进都有按钮。在列表里按回车会自动接上编号；空项再按回车就会结束列表。
- 写完可以切到预览看排版；平板横屏时支持分栏，一边写一边看。
- 写错了可以撤销、重做。
- 从相册选图插入，图片会自动压缩到合适大小，压缩档位可在设置里调整。

### 整理

- 可以用文件夹给笔记分类；单篇笔记可以置顶、收藏。
- 侧栏里能搜索标题和正文，也能按“全部、文件夹、收藏”筛选。
- 删除的笔记不会立刻消失：它们会先进回收站，保留 30 天，期间可以恢复；到期自动清理。只有彻底删除或清空回收站，才会连同图片一起删掉。

### 导入与导出

- 已有的 `.md` 文件可以直接导入成笔记。
- 笔记可以导出为 `.md` 文件，也可以导出成一张长图。

### 日记

- 一天一页。点开今天就能写，正文同样支持 Markdown。
- 日历页用热力图按天显示记录情况，也可以切到列表查看全部日记。
- 每篇日记可以选当天的心情：开心、还行、平静、难过、生气。
- 日记可以分享成长图、Markdown 文件，或复制为纯文本；长图自带日期抬头和 `Astelle` 落款。

### 待办与历史

- 待办可以设截止日期，按“全部、今天、已过期”筛选，过期任务会用颜色标出。
- 一条待办可以拆成清单加子项，勾选后自动计算进度，子项全部勾完自动完成。
- 历史项目可以置顶，也可以长按拖动调整顺序。
- 底部的快记框一次能记多条：第一行是标题，下面几行是子项。

### 外观

- 浅色、深色、跟随系统随时切换；默认纸感配色，另有 6 套预设主题。
- Android 12 及以上支持动态取色，默认关闭。
- 列表卡片密度、图片压缩档位可调。
- 手机上侧栏是收起的，平板横屏时会变成常驻侧栏。

### 数据存在哪

- 内容只保存在这台设备上。应用没有申请联网权限，也不需要注册账号。
- 目前没有整库备份：换机或卸载前，请先把重要的笔记导出为 `.md`。

---

## 下载

- 直接下载最新版：[app-release.apk](https://github.com/wsQvQ/Astelle/releases/latest/download/app-release.apk)
- 系统要求：Android 8.0 及以上（minSdk 26）
- 安装包使用固定签名，后续版本可以直接覆盖升级，数据不受影响
- 历史版本在 [Releases](https://github.com/wsQvQ/Astelle/releases) 里

---

## 构建

```bash
git clone https://github.com/wsQvQ/Astelle.git
cd Astelle/AstelleApp
./gradlew assembleDebug
```

需要 JDK 21（Android Studio 自带的 JBR 即可）与 Android SDK 36。

## 技术栈

Kotlin · Jetpack Compose · Room · Hilt · Markwon · Coil

## 许可

本项目以 [MIT 协议](LICENSE) 开源。
