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

## 关于

Astelle 不是待办清单式的效率工具，也不追求把人变自律。

它只想安静地待在桌面上——打开能写，写完收起来，顺眼。

纸感米色打底，暖橙只用来表达状态。不做社交，不做云同步，不做账号，数据只在这台设备上。

## 有什么

**笔记** — 真 Markdown 渲染（标题 / 强调 / 列表 / 任务 / 引用 / 代码块 / 表格 / 链接 / 图片），编辑与预览一键切换，大屏上并排显示。裸网址会转成短链接显示，源码不变。

**日记** — 一天一页。日历用底色表示写没写、表情表示心情；月报给篇数、字数、心情比例与连续天数；三种分享（长图 / Markdown 文件 / 纯文本）。

**外观** — 六套预设主题 + 默认纸感，深浅色可跟系统。每套主题只定义纸、墨、强调三个种子色，其余十一档推导出来。

**其他** — 回收站保留 30 天、图片本地压缩、全文搜索、分类与收藏。

## 下载

到 [Releases](https://github.com/wsQvQ/Astelle/releases) 下载 `app-release.apk`。

> 最低 Android 8.0（API 26）。从 1.22.0 起为正式签名版，覆盖安装旧测试包需先卸载。

## 构建

```bash
git clone https://github.com/wsQvQ/Astelle.git
cd Astelle/AstelleApp
./gradlew assembleDebug
```

需要 JDK 17 与 Android SDK 36。

## 技术栈

Kotlin · Jetpack Compose · Room · Hilt · Markwon · Coil

## 许可

个人项目，暂无开源协议。代码可读、可参考，请勿直接商用。
