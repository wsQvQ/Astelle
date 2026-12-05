package com.astelle.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.astelle.app.domain.logic.TrashLogic
import com.astelle.app.domain.model.TrashSummary
import com.astelle.app.ui.components.GlassAlertDialog
import com.astelle.app.ui.theme.CenteredLineHeight
import com.astelle.app.ui.theme.Danger
import com.astelle.app.ui.theme.Divider
import com.astelle.app.ui.theme.Ink
import com.astelle.app.ui.theme.InkSoft
import com.astelle.app.ui.theme.LocalAstelleColors
import java.time.Instant
import java.time.ZoneId

/**
 * 回收站（2026-12-05，设置页内的二级屏）。
 *
 * 为什么不占一个独立目的地：回收站是低频、就近处理的工具，不值得挤进抽屉坞，
 * 也不该让「首页永生 + 浮层卡」那套导航为它多开一层。做成设置页里的一段，
 * 返回钮回**设置**而不是回首页 —— 用户的心理位置还在设置里。
 *
 * 视觉沿用设置页：同一套收缩顶栏（34→18sp + 自绘柔洗底）、同一种纸卡、同一套按压反馈。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashPage(
    onBack: () -> Unit,
    viewModel: TrashViewModel = hiltViewModel(),
) {
    val colors = LocalAstelleColors.current
    val context = LocalContext.current
    val items by viewModel.items.collectAsState()

    // 弹层开着时不能抢返回（坑 24：AlertDialog 的返回要先关它自己）
    var pendingPurge by remember { mutableStateOf<TrashSummary?>(null) }
    var clearAllOpen by remember { mutableStateOf(false) }

    // 进页面再扫一次到期条目（App 启动时已经扫过一遍，这里兜住「App 开了很久」的情况）
    LaunchedEffect(Unit) { viewModel.purgeExpired() }

    BackHandler(enabled = pendingPurge == null && !clearAllOpen) { onBack() }

    val scrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.paperWarm)
            .navigationBarsPadding()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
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
                    Text(
                        "回收站",
                        style = TextStyle(
                            fontSize = (34f - 16f * scrollBehavior.state.collapsedFraction).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink,
                            lineHeightStyle = CenteredLineHeight,
                        ),
                        modifier = Modifier.padding(start = 2.dp),
                    )
                },
                navigationIcon = {
                    QuietIconBtn(Icons.AutoMirrored.Outlined.ArrowBack, "返回", onBack)
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = Ink,
                    navigationIconContentColor = InkSoft,
                ),
                scrollBehavior = scrollBehavior,
            )
        }

        if (items.isEmpty()) {
            EmptyTrash(Modifier.fillMaxSize())
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 32.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    TrashRow(
                        item = item,
                        onRestore = {
                            viewModel.restore(item.id)
                            toast(context, "已恢复「${item.displayTitle}」")
                        },
                        onPurge = { pendingPurge = item },
                    )
                }
                item {
                    ClearAllRow(count = items.size) { clearAllOpen = true }
                }
            }
        }
    }

    // 彻底删除单条
    pendingPurge?.let { target ->
        GlassAlertDialog(
            onDismissRequest = { pendingPurge = null },
            title = { Text("彻底删除这篇笔记？", fontSize = 16.sp) },
            text = { Text("删了就从这台设备上消失了，照片副本也一起清掉。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.purge(target.id)
                    pendingPurge = null
                    toast(context, "已彻底删除")
                }) {
                    Text("彻底删除", color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPurge = null }) {
                    Text("取消", color = com.astelle.app.ui.theme.Muted)
                }
            },
        )
    }

    // 清空
    if (clearAllOpen) {
        GlassAlertDialog(
            onDismissRequest = { clearAllOpen = false },
            title = { Text("清空回收站？", fontSize = 16.sp) },
            text = { Text("里面的 ${items.size} 篇会全部彻底删除，不能撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.purgeAll()
                    clearAllOpen = false
                    toast(context, "回收站已清空")
                }) {
                    Text("清空", color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { clearAllOpen = false }) {
                    Text("取消", color = com.astelle.app.ui.theme.Muted)
                }
            },
        )
    }
}

/**
 * 一张回收站卡片：**整行不可点**，动作全交给右缘两枚按钮（2026-12-05 用户反馈：
 * 点一下就恢复太容易误触）。
 *
 * 为什么连整行的按压反馈也一起删掉：留着暖色渐变却不响应点击，等于暗示"这里能点"。
 * 只留两枚按钮各自的手感，反而把「哪两个动作能用」说得更清楚。
 */
@Composable
internal fun TrashRow(
    item: TrashSummary,
    onRestore: () -> Unit,
    onPurge: () -> Unit,
) {
    val colors = LocalAstelleColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.paper)
            .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                item.displayTitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val preview = item.preview
            if (preview.isNotBlank() && preview != item.displayTitle) {
                Text(
                    preview,
                    fontSize = 12.sp,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            Text(
                // 「10月12日删除 · 还有 27 天」—— 到期信息必须露出来，
                // 不然用户不知道它什么时候会自己没
                "${deletedOnLabel(item.deletedAt)} · ${TrashLogic.remainingLabel(item.deletedAt, System.currentTimeMillis())}",
                fontSize = 12.sp,
                color = colors.muted,
                modifier = Modifier.padding(top = 4.dp),
                style = TextStyle(lineHeightStyle = CenteredLineHeight),
            )
        }
        Spacer(Modifier.width(8.dp))
        // 恢复：安静色（不是状态，不抢危险色的戏），和删除并排等距
        IconButton(onClick = onRestore) {
            Icon(
                Icons.Outlined.RestoreFromTrash,
                contentDescription = "恢复",
                tint = colors.inkSoft,
                modifier = Modifier.size(20.dp),
            )
        }
        IconButton(onClick = onPurge) {
            Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = "彻底删除",
                tint = Danger,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ClearAllRow(count: Int, onClick: () -> Unit) {
    val colors = LocalAstelleColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val wash by animateFloatAsState(if (pressed) 1f else 0f, tween(120), label = "clearAllPress")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.paper)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .background(colors.paperWarm.copy(alpha = wash))
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Outlined.DeleteOutline,
            contentDescription = null,
            tint = Danger,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text("清空回收站（$count 篇）", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Danger)
    }
}

@Composable
private fun EmptyTrash(modifier: Modifier = Modifier) {
    val colors = LocalAstelleColors.current
    Column(
        modifier = modifier.padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Outlined.RestoreFromTrash,
            contentDescription = null,
            tint = colors.ghost,
            modifier = Modifier.size(28.dp),
        )
        Text(
            "回收站是空的",
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = colors.inkSoft,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "删除的笔记会在这里放 ${TrashLogic.RETENTION_DAYS} 天，到期才真删。",
            fontSize = 12.sp,
            color = colors.muted,
            modifier = Modifier.padding(top = 6.dp),
            style = TextStyle(lineHeightStyle = CenteredLineHeight),
        )
    }
}

/** 「10月12日删除」。跨年了就把年份带上，否则去年的和今年的分不清 */
private fun deletedOnLabel(deletedAt: Long): String {
    val dt = Instant.ofEpochMilli(deletedAt).atZone(ZoneId.systemDefault())
    val thisYear = java.time.LocalDate.now().year
    val date = if (dt.year == thisYear) {
        "${dt.monthValue}月${dt.dayOfMonth}日"
    } else {
        "${dt.year}年${dt.monthValue}月${dt.dayOfMonth}日"
    }
    return "$date 删除"
}

private fun toast(context: android.content.Context, text: String) {
    android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show()
}
