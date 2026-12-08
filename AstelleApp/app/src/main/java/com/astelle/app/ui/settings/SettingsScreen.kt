package com.astelle.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.astelle.app.BuildConfig
import com.astelle.app.data.settings.ColorMode
import com.astelle.app.data.settings.ImageQuality
import com.astelle.app.data.settings.SettingsStore
import com.astelle.app.data.settings.ThemeModeHolder
import com.astelle.app.ui.theme.PRESET_BRAND
import com.astelle.app.ui.theme.presetById
import com.astelle.app.ui.components.AstelleSwitch
import com.astelle.app.ui.components.GlassMenu
import com.astelle.app.ui.components.LiquidSelect
import com.astelle.app.ui.components.MenuRow
import com.astelle.app.ui.theme.CenteredLineHeight
import com.astelle.app.ui.theme.BrandCurve
import com.astelle.app.ui.theme.Divider
import com.astelle.app.ui.theme.Ink
import com.astelle.app.ui.theme.InkSoft
import com.astelle.app.ui.theme.LocalAstelleColors
import com.astelle.app.ui.theme.Muted
import com.astelle.app.ui.theme.Paper
import com.astelle.app.ui.theme.PaperWarm

/**
 * 设置页（10-10 用户指定里程碑：**可以打开、可以退出**；10 号计划 RikkaHub 化）。
 *
 * 顶栏 = M3 LargeTopAppBar + exitUntilCollapsed：大标题「设置」34sp 上滑平滑收缩为
 * 18sp 钉顶，返回钮常驻 navigationIcon 槽；收缩后落一层 paper + 发丝线。
 * 组件口径：下拉 = 胶囊 + ExpandMore（点开旋转 180°）；开关 = M3 Switch；
 * 可点行整行按压淡入 PaperWarm；菜单沿用 MenuChrome 语言。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
) {
    // 设置页内的二级屏：回收站（2026-12-05）。不占新的导航目的地，
    // 返回回「设置」而不是回首页 —— 用户的心理位置还在设置里。
    // 设置页内的二级屏：回收站 / 主题（不占新的导航目的地，返回回「设置」）
    // 用 remember（不是 rememberSaveable）：二级屏状态必须和叠加层同生共死。
    // 之前用 saveable，退出设置时叠加层关了但 pane 的值被存住 ——
    // 于是"返回回到抽屉""下次点设置直接进主题"两个 bug 一起出现（用户 2026-12-07）。
    // 滚动位置的保留由 SaveableStateHolder 负责，不依赖这里。
    var pane by remember { mutableStateOf(SETTINGS_ROOT) }


    // 二级屏转场：**新页不透明滑入、旧页原地不动不淡出**。
    //
    // 之前是「两页都做局部位移 + 交叉淡化」，中间帧必然出现两个页面的文字
    // 叠在对方身上（"设置"和"回收站"打架），同时位移让位的地方会露出下层背景
    // 一条灰带（用户 2026-12-05 实拍抓到）。改成 push 式覆盖：
    // 旧页全程不透明地待着，新页整块盖上去 —— 任何一帧都只有一层文字，
    // 也永远不会露出底色。位移只走 1/4 宽，够轻。
    // SaveableStateHolder 仍然必须有：不然从回收站回来时设置页滚动位置会归零。
    // 二级屏时，系统返回/手势返回先退一层，而不是直接把整个设置关闭
    BackHandler(enabled = pane != SETTINGS_ROOT) { pane = SETTINGS_ROOT }

    val stateHolder = rememberSaveableStateHolder()
    AnimatedContent(
        targetState = pane,
        // ⚠️ 这层不透明底色是必须的（2026-12-05 抓帧揪出）：
        // 新页只滑 1/4 宽，旧页在退出时并不会一直陪着（`ExitTransition.None` 下它早早退场），
        // 于是返回时屏幕右边那一条会露出**下面的编辑器**（压暗成灰色）——
        // 用户看到的就是「返回时最右边闪一下灰条」。刷一层纸色，露出来的地方就还是纸。
        modifier = Modifier.fillMaxSize().background(PaperWarm),
        transitionSpec = {
            val slide = tween<IntOffset>(280, easing = BrandCurve)
            if (targetState != SETTINGS_ROOT) {
                // 进：新页从右侧滑入盖住设置页
                slideInHorizontally(slide) { it / 4 } togetherWith ExitTransition.None
            } else {
                // 回：设置页从左侧滑回来（它在"下面"，所以从左边进来）
                slideInHorizontally(slide) { -it / 4 } togetherWith ExitTransition.None
            }
        },
        label = "settingsTrash",
    ) { currentPane ->
        stateHolder.SaveableStateProvider(currentPane) {
            when (currentPane) {
                SETTINGS_TRASH -> TrashPage(onBack = { pane = SETTINGS_ROOT })
                SETTINGS_THEME -> ThemeScreen(onBack = { pane = SETTINGS_ROOT })
                else -> SettingsRoot(
                    onBack = onBack,
                    onOpenDrawer = onOpenDrawer,
                    onOpenTrash = { pane = SETTINGS_TRASH },
                    onOpenTheme = { pane = SETTINGS_THEME },
                )
            }
        }
    }
}

/**
 * 设置页本体（从 [SettingsScreen] 里拆出来的，只为了给转场让路）。
 * 除了「回收站」那一行的 onClick 改走参数，其余一个字节没动。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsRoot(
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenTheme: () -> Unit,
) {
    // 和回收站二级屏共用同一个 ViewModel 实例，这里只要篇数当副标
    val trashViewModel: TrashViewModel = hiltViewModel()
    val trashCount by trashViewModel.count.collectAsState()

    val colors = LocalAstelleColors.current
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    // 本地镜像一份：选完立刻反映在副标上（持久化走 store）
    var mode by remember { mutableStateOf(store.colorMode) }
    // 主题副标跟着全局走（主题页改完回来，这里立刻是新名字）
    val presetId by ThemeModeHolder.themePreset
    var glass by remember { mutableStateOf(store.glassEffect) }
    var dynamic by remember { mutableStateOf(store.dynamicColor) }
    var compactDefault by remember { mutableStateOf(store.compactCardsDefault) }
    var imageQuality by remember { mutableStateOf(store.imageQuality) }
    // 下拉菜单开关（提出来给「整行点击」共用）
    var modeOpen by remember { mutableStateOf(false) }
    var densityOpen by remember { mutableStateOf(false) }
    var qualityOpen by remember { mutableStateOf(false) }
    // 10-11：玻璃材质归档（archive/glass-material-20261011）——
    // 按钮保留但**停用**：点击无效果，只弹「开发中」提示
    val glassToast: () -> Unit = {
        android.widget.Toast
            .makeText(context, "开发者还在制作中，请耐心等待", android.widget.Toast.LENGTH_SHORT)
            .show()
    }

    // ⚠️ 菜单开着时返回必须**只关菜单**（真机揪出的 bug：PredictiveBackHandler
    // 常开，把弹层的返回也吃了 → 直接退页）。本回调注册晚于它，dispatcher 里优先级更高。
    val anyMenuOpen = modeOpen || densityOpen || qualityOpen
    BackHandler(enabled = anyMenuOpen) {
        modeOpen = false
        densityOpen = false
        qualityOpen = false
    }

    // 1a：大标题上滑收缩（内容滚 → 顶栏折叠），返回钮常驻
    val scrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Column(
        Modifier
            .fillMaxSize()
            // ⚠️ 背景必须在 inset **外面**（10-10 修：状态栏那条露父级底色、和页面割裂）
            .background(colors.paperWarm)
            .navigationBarsPadding()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        // 顶栏外套（10-11 用户嫌整块变色丑 → 自绘柔和洗底）：
        // 收缩度**平方缓入**——大半程通透、收尾才落定；纸色洗底只在底缘 28dp 渐隐，
        // 边界交给 45% 克制发丝线。draw 里读状态，不脏 composition。
        Box(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val t = scrollBehavior.state.collapsedFraction
                    if (t > 0f) {
                        val eased = t * t
                        val fade = (28.dp.toPx() / size.height).coerceIn(0f, 1f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to colors.paper.copy(alpha = eased),
                                (1f - fade) to colors.paper.copy(alpha = eased),
                                1f to colors.paper.copy(alpha = 0f),
                                startY = 0f,
                                endY = size.height,
                            ),
                        )
                        val y = size.height - 0.5.dp.toPx()
                        drawLine(
                            color = Divider.copy(alpha = eased * 0.45f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                }
        ) {
            LargeTopAppBar(
                title = {
                    // 34sp 平滑收缩为 18sp（大小两行共用本 lambda、交叉淡入；
                    // 状态读在本 lambda 的重组域里，不牵连整页）
                    Text(
                        "设置",
                        style = TextStyle(
                            fontSize = (34f - 16f * scrollBehavior.state.collapsedFraction).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink,
                            lineHeightStyle = CenteredLineHeight,
                        ),
                        // M3 大标题基准 x=16dp，卡片沿在 18dp —— 补 2dp 对齐卡沿
                        modifier = Modifier.padding(start = 2.dp),
                    )
                },
                navigationIcon = {
                    // 1c：返回常驻（保留参考图的浅色圆钮口径，不裸奔）
                    QuietIconBtn(Icons.AutoMirrored.Outlined.ArrowBack, "返回", onBack)
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    // 底色全交给外层自绘洗底（M3 自己的整块变色已废，10-11）
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = Ink,
                    navigationIconContentColor = InkSoft,
                ),
                scrollBehavior = scrollBehavior,
            )
        }

        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            // ── 通用设置 ──
            SettingSection("通用设置") {
                // 顺序（2026-12-07 用户定）：主题在上（新入口、更常点），颜色模式在下
                SettingRow(
                    icon = Icons.Outlined.DarkMode,
                    title = "颜色模式",
                    subtitle = mode.label(),
                    onClick = { modeOpen = true },
                    trailing = {
                        // 液态选择器（2026-12-08）：取代原来的普通下拉。
                        // 「按钮和列表是一块液体」—— 中间拉出脖子、变细、断开
                        LiquidSelect(
                            label = mode.label(),
                            options = ColorMode.entries.map { it.label() },
                            onPick = { i ->
                                val picked = ColorMode.entries[i]
                                store.colorMode = picked
                                mode = picked
                            },
                        )
                    },
                )
                SettingRow(
                    icon = Icons.Outlined.Palette,
                    title = "主题",
                    subtitle = presetLabel(presetId),
                    onClick = onOpenTheme,
                    trailing = {
                        Icon(
                            Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
                val sdkOk = android.os.Build.VERSION.SDK_INT >= 31
                SettingRow(
                    icon = Icons.Outlined.Palette,
                    title = "动态取色",
                    subtitle = if (sdkOk) {
                        "跟随壁纸取色（Material You）"
                    } else {
                        "需要 Android 12+"
                    },
                    enabled = sdkOk,
                    onClick = {
                        store.dynamicColor = !dynamic
                        dynamic = !dynamic
                    },
                    trailing = {
                        SettingsSwitch(
                            on = dynamic,
                            enabled = sdkOk,
                        ) { checked ->
                            store.dynamicColor = checked
                            dynamic = checked
                        }
                    },
                )
                SettingRow(
                    icon = Icons.Outlined.Opacity,
                    title = "玻璃动效",
                    subtitle = "抽屉打开时，背后内容虚化（先试点这一处）",
                    onClick = {
                        store.glassEffect = !store.glassEffect
                        glass = !glass
                    },
                    trailing = {
                        SettingsSwitch(on = glass) {
                            store.glassEffect = !store.glassEffect
                            glass = !glass
                        }
                    },
                )
                SettingRow(
                    icon = Icons.AutoMirrored.Outlined.List,
                    title = "卡片默认密度",
                    subtitle = if (compactDefault) "收起（标题 + 日期）" else "展开（全卡）",
                    onClick = { densityOpen = true },
                    trailing = {
                        PillDropdown(
                            if (compactDefault) "收起" else "展开",
                            densityOpen,
                            { densityOpen = it },
                        ) {
                            listOf(
                                "展开" to {
                                    store.compactCardsDefault = false
                                    compactDefault = false
                                },
                                "收起" to {
                                    store.compactCardsDefault = true
                                    compactDefault = true
                                },
                            )
                        }
                    },
                )
            }

            // ── 编辑与数据 ──
            SettingSection("编辑与数据") {
                SettingRow(
                    icon = Icons.Outlined.Image,
                    title = "图片压缩档位",
                    subtitle = imageQuality.subtitle(),
                    onClick = { qualityOpen = true },
                    trailing = {
                        PillDropdown(imageQuality.label(), qualityOpen, { qualityOpen = it }) {
                            ImageQuality.entries.map { q ->
                                q.label() to {
                                    store.imageQuality = q
                                    imageQuality = q
                                }
                            }
                        }
                    },
                )
                // 回收站（2026-12-05）：删除的笔记先来这里放 30 天。
                // 入口只放设置页 —— 低频工具，不值得占抽屉坞或 chip 行
                SettingRow(
                    icon = Icons.Outlined.RestoreFromTrash,
                    title = "回收站",
                    subtitle = if (trashCount == 0) {
                        "暂无内容 · 删除的笔记在这里放 30 天"
                    } else {
                        "$trashCount 篇 · 30 天后自动清理"
                    },
                    onClick = onOpenTrash,
                    trailing = {
                        Icon(
                            Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }

            // ── 关于 ──
            SettingSection("关于") {
                SettingRow(
                    icon = Icons.Outlined.Info,
                    title = "版本",
                    subtitle = BuildConfig.VERSION_NAME,
                )
                SettingRow(
                    icon = Icons.Outlined.Lock,
                    title = "数据说明",
                    subtitle = "本地优先，数据都在你的设备里",
                )
                SettingRow(
                    icon = Icons.Outlined.Code,
                    title = "开源许可",
                    subtitle = "Markwon · Compose · Coil 等",
                )
            }

            Spacer(Modifier.size(32.dp))
        }
    }
}

private fun ColorMode.label(): String = when (this) {
    ColorMode.LIGHT -> "浅色"
    ColorMode.DARK -> "深色"
    ColorMode.SYSTEM -> "跟随系统"
}

private fun ImageQuality.label(): String = when (this) {
    ImageQuality.HIGH -> "高质量"
    ImageQuality.STANDARD -> "标准"
    ImageQuality.SAVING -> "省空间"
}

private fun ImageQuality.subtitle(): String = when (this) {
    ImageQuality.HIGH -> "2400px / 92%，几乎无损"
    ImageQuality.STANDARD -> "1600px / 85%，均衡（默认）"
    ImageQuality.SAVING -> "1280px / 78%，最省空间"
}

/** 无涟漪圆钮（和抽屉/工具栏同一手感口径），浅色圆钮不裸奔；按压 0.94 触觉微缩 */
@Composable
internal fun QuietIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .pressTactile(interaction)
            .size(44.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Paper)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = InkSoft)
    }
}

/** 尾部下拉胶囊的箭头：ExpandMore，展开时旋转 180°（150ms 缓动，10 号 1b） */
@Composable
private fun Chevron(open: Boolean) {
    val rotation by animateFloatAsState(
        if (open) 180f else 0f,
        tween(150),
        label = "chevron",
    )
    Icon(
        Icons.Outlined.ExpandMore,
        contentDescription = null,
        tint = Muted,
        modifier = Modifier
            .size(16.dp)
            .graphicsLayer { rotationZ = rotation },
    )
}

/** 尾部下拉胶囊（照参考图「浅色 ∨」的样式），菜单沿用 MenuChrome 语言 */
@Composable
private fun ModeDropdown(
    current: ColorMode,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onPick: (ColorMode) -> Unit,
) {
    Box {
        val interaction = remember { MutableInteractionSource() }
        Row(
            Modifier
                .pressTactile(interaction)
                .clip(RoundedCornerShape(999.dp))
                .background(PaperWarm)
                .clickable(interactionSource = interaction, indication = null) { onOpenChange(!open) }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                current.label(),
                fontSize = 13.sp,
                color = Ink,
                style = TextStyle(lineHeightStyle = CenteredLineHeight),
            )
            Spacer(Modifier.width(5.dp))
            Chevron(open)
        }
        GlassMenu(
            expanded = open,
            onDismissRequest = { onOpenChange(false) },
        ) {
            MenuRow(
                label = "浅色",
                icon = Icons.Outlined.LightMode,
                selected = current == ColorMode.LIGHT,
            ) {
                onOpenChange(false)
                onPick(ColorMode.LIGHT)
            }
            MenuRow(
                label = "深色",
                icon = Icons.Outlined.DarkMode,
                selected = current == ColorMode.DARK,
            ) {
                onOpenChange(false)
                onPick(ColorMode.DARK)
            }
            MenuRow(
                label = "跟随系统",
                icon = Icons.Outlined.BrightnessAuto,
                selected = current == ColorMode.SYSTEM,
            ) {
                onOpenChange(false)
                onPick(ColorMode.SYSTEM)
            }
        }
    }
}

/** 通用「胶囊 + 箭头下拉」：卡片密度、压缩档位等二/三选一都用它 */
@Composable
private fun PillDropdown(
    currentLabel: String,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    options: () -> List<Pair<String, () -> Unit>>,
) {
    Box {
        val interaction = remember { MutableInteractionSource() }
        Row(
            Modifier
                .pressTactile(interaction)
                .clip(RoundedCornerShape(999.dp))
                .background(PaperWarm)
                .clickable(interactionSource = interaction, indication = null) { onOpenChange(!open) }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                currentLabel,
                fontSize = 13.sp,
                color = Ink,
                style = TextStyle(lineHeightStyle = CenteredLineHeight),
            )
            Spacer(Modifier.width(5.dp))
            Chevron(open)
        }
        GlassMenu(
            expanded = open,
            onDismissRequest = { onOpenChange(false) },
        ) {
            options().forEach { (label, action) ->
                // 勾只标当前项（10-11：以前每项挂勾 = 误导成全都选了）
                MenuRow(label = label, selected = label == currentLabel) {
                    onOpenChange(false)
                    action()
                }
            }
        }
    }
}

/** 开关：Astelle 自绘灵动开关（弹簧滑行 + pop + 按压微缩；10-11 用户嫌 M3 默认生硬） */
@Composable
private fun SettingsSwitch(
    on: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    AstelleSwitch(on = on, enabled = enabled, onCheckedChange = onCheckedChange)
}

/** 按压触感（10-11：按钮/胶囊生硬 → 0.94 微缩 + 高频弹回；无涟漪口径不变） */
@Composable
private fun Modifier.pressTactile(interaction: MutableInteractionSource): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.94f else 1f,
        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessHigh),
        label = "pressTactile",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/* ---------------- 二级屏标识 ---------------- */

private const val SETTINGS_ROOT = "root"
private const val SETTINGS_TRASH = "trash"
private const val SETTINGS_THEME = "theme"

private fun presetLabel(id: String): String =
    if (id == PRESET_BRAND) "默认纸感" else presetById(id)?.name ?: "默认纸感"
