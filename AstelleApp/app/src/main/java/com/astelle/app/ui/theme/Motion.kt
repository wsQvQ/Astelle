package com.astelle.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing

/**
 * 品牌缓动曲线（快起慢收）：`cubic-bezier(0.22, 1, 0.36, 1)`。
 *
 * 原先在 `DrawerSheet` 里是私有的，`HomeScreen` 又手写了一份一模一样的 ——
 * 转场动画（设置 ⇄ 回收站）也要用它，索性收到主题层，以后改一处就够。
 *
 * 用它的场景：所有「有位移或颜色渐变」的动效（选中色条、卡片底色、二级屏滑动）。
 * **不要**用在纯淡入淡出上 —— 那样会显得前半段走太快。
 */
val BrandCurve = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
