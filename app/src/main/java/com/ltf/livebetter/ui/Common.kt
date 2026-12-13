package com.ltf.livebetter.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ltf.livebetter.R
import com.ltf.livebetter.data.AppState
import com.ltf.livebetter.data.Content
import com.ltf.livebetter.data.Entry
import com.ltf.livebetter.data.Ref
import com.ltf.livebetter.data.Term
import com.ltf.livebetter.ui.theme.LocalPalette
import kotlin.math.roundToInt

val LocalApp = staticCompositionLocalOf<AppState> { error("AppState 未提供") }

@Composable
fun app(): AppState = LocalApp.current

@Composable
fun pw(): com.ltf.livebetter.ui.theme.Palette = LocalPalette.current

/** 正文样式跟随「字号」设置；标题不跟着放大。 */
@Composable
fun bodyStyle(scale: Float = app().fontScale): TextStyle {
    val base = MaterialTheme.typography.bodyLarge
    return base.copy(fontSize = (16f * scale).sp, lineHeight = (27f * scale).sp)
}

/** 按压缩放：按下收到 0.95 左右，松手用低阻尼弹簧弹回，带一点过冲。 */
@Composable
fun Modifier.pressScale(
    interaction: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
        label = "press-scale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    emphasis: Boolean = false,
    onClick: (() -> Unit)? = null,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = pw()
    val shape = RoundedCornerShape(if (emphasis) 24.dp else 20.dp)
    val interaction = remember { MutableInteractionSource() }
    var m = modifier
        .fillMaxWidth()
        .shadow(
            elevation = if (p.isDark) 0.dp else if (emphasis) 9.dp else 3.dp,
            shape = shape,
            ambientColor = p.seal.copy(alpha = if (p.isDark) 0f else 0.05f),
            spotColor = p.seal.copy(alpha = if (p.isDark) 0f else 0.08f),
        )
        .clip(shape)
        .background(
            if (emphasis) Brush.linearGradient(listOf(p.sealSoft, p.surface))
            else Brush.linearGradient(listOf(p.surface, p.surface))
        )
        .border(1.dp, p.line.copy(alpha = if (p.isDark) 0.9f else 0.55f), shape)
    if (onClick != null) {
        m = m
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.985f)
    }
    Column(m.padding(padding), content = content)
}

@Composable
fun HairLine(modifier: Modifier = Modifier, color: Color = pw().line) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        color = pw().muted,
        letterSpacing = 0.8.sp,
    )
}

@Composable
fun Tag(text: String, fg: Color, bg: Color? = null, border: Color? = null) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .then(if (bg != null) Modifier.background(bg) else Modifier)
            .then(if (border != null) Modifier.border(1.dp, border, RoundedCornerShape(50)) else Modifier)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
    }
}

@Composable
fun RatioTag(ratio: String) {
    val p = pw()
    when (ratio) {
        "极高" -> Tag("极高", Color.White, p.seal)
        "高" -> Tag("高", p.seal, p.sealSoft)
        else -> Tag("一般", p.ink2, p.line.copy(alpha = if (p.isDark) 0.35f else 0.55f))
    }
}

@Composable
fun GradeTag(grade: String) {
    val p = pw()
    val c = when (grade) { "A" -> p.seal; "B" -> p.warn; else -> p.muted }
    Tag("证据 $grade", c, c.copy(alpha = 0.12f))
}

/** 品牌标记：圆角方块 + 白叶，不含任何拟人元素。 */
@Composable
fun LogoMark(size: Dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(size * 0.28f)
    Box(
        modifier
            .size(size)
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = Color(0xFF12A06F).copy(alpha = 0.35f),
                spotColor = Color(0xFF12A06F).copy(alpha = 0.45f),
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF74E6BD), Color(0xFF2DC793), Color(0xFF0B9468)),
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_logo_leaf),
            contentDescription = "活得好",
            modifier = Modifier.fillMaxSize(0.92f),
        )
    }
}

/** 自绘线性图标，避免 Material 图标在不同页里粗细、圆角不一致。 */
@Composable
fun NavGlyph(kind: String, tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.088f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            "home" -> {
                val path = Path().apply {
                    moveTo(s * 0.17f, s * 0.46f)
                    lineTo(s * 0.50f, s * 0.17f)
                    lineTo(s * 0.83f, s * 0.46f)
                    lineTo(s * 0.83f, s * 0.82f)
                    lineTo(s * 0.60f, s * 0.82f)
                    lineTo(s * 0.60f, s * 0.58f)
                    lineTo(s * 0.40f, s * 0.58f)
                    lineTo(s * 0.40f, s * 0.82f)
                    lineTo(s * 0.17f, s * 0.82f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            "compass" -> {
                // 救生圈：出事了、有人拉一把的意思
                val c = Offset(s / 2, s / 2)
                drawCircle(tint, s * 0.34f, c, style = stroke)
                drawCircle(tint, s * 0.135f, c, style = stroke)
                for (k in 0..3) {
                    val a = (Math.PI / 4 + k * Math.PI / 2).toFloat()
                    val dx = kotlin.math.cos(a)
                    val dy = kotlin.math.sin(a)
                    drawLine(
                        tint,
                        Offset(s / 2 + dx * s * 0.135f, s / 2 + dy * s * 0.135f),
                        Offset(s / 2 + dx * s * 0.34f, s / 2 + dy * s * 0.34f),
                        strokeWidth = sw * 0.85f, cap = StrokeCap.Round,
                    )
                }
            }
            "search" -> {
                drawCircle(tint, s * 0.275f, Offset(s * 0.44f, s * 0.44f), style = stroke)
                drawLine(
                    tint, Offset(s * 0.645f, s * 0.645f), Offset(s * 0.845f, s * 0.845f),
                    strokeWidth = sw, cap = StrokeCap.Round,
                )
            }
            "pulse" -> {
                val path = Path().apply {
                    moveTo(s * 0.12f, s * 0.52f)
                    lineTo(s * 0.30f, s * 0.52f)
                    lineTo(s * 0.39f, s * 0.30f)
                    lineTo(s * 0.52f, s * 0.72f)
                    lineTo(s * 0.61f, s * 0.46f)
                    lineTo(s * 0.88f, s * 0.46f)
                }
                drawPath(path, tint, style = stroke)
            }
            "leaf" -> {
                val leaf = Path().apply {
                    moveTo(s * 0.24f, s * 0.76f)
                    cubicTo(s * 0.26f, s * 0.44f, s * 0.46f, s * 0.24f, s * 0.78f, s * 0.22f)
                    cubicTo(s * 0.76f, s * 0.54f, s * 0.56f, s * 0.74f, s * 0.24f, s * 0.76f)
                    close()
                }
                drawPath(leaf, tint, style = stroke)
            }
            "check" -> {
                val path = Path().apply {
                    moveTo(s * 0.22f, s * 0.53f)
                    lineTo(s * 0.42f, s * 0.73f)
                    lineTo(s * 0.80f, s * 0.29f)
                }
                drawPath(path, tint, style = stroke)
            }
            "chevron" -> {
                val path = Path().apply {
                    moveTo(s * 0.40f, s * 0.26f)
                    lineTo(s * 0.62f, s * 0.50f)
                    lineTo(s * 0.40f, s * 0.74f)
                }
                drawPath(path, tint, style = stroke)
            }
            "arrow" -> {
                drawLine(
                    tint, Offset(s * 0.16f, s * 0.5f), Offset(s * 0.84f, s * 0.5f),
                    strokeWidth = sw, cap = StrokeCap.Round,
                )
                val head = Path().apply {
                    moveTo(s * 0.62f, s * 0.28f)
                    lineTo(s * 0.84f, s * 0.5f)
                    lineTo(s * 0.62f, s * 0.72f)
                }
                drawPath(head, tint, style = stroke)
            }
            "back" -> {
                drawLine(
                    tint, Offset(s * 0.80f, s * 0.5f), Offset(s * 0.26f, s * 0.5f),
                    strokeWidth = sw * 0.92f, cap = StrokeCap.Round,
                )
                val head = Path().apply {
                    moveTo(s * 0.48f, s * 0.30f)
                    lineTo(s * 0.25f, s * 0.5f)
                    lineTo(s * 0.48f, s * 0.70f)
                }
                drawPath(head, tint, style = stroke)
            }
            "plus" -> {
                drawLine(tint, Offset(s * 0.5f, s * 0.24f), Offset(s * 0.5f, s * 0.76f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(s * 0.24f, s * 0.5f), Offset(s * 0.76f, s * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            "close" -> {
                drawLine(tint, Offset(s * 0.28f, s * 0.28f), Offset(s * 0.72f, s * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(s * 0.72f, s * 0.28f), Offset(s * 0.28f, s * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            "info" -> {
                drawCircle(tint, s * 0.35f, Offset(s / 2, s / 2), style = stroke)
                drawCircle(tint, radius = sw * 0.62f, center = Offset(s / 2, s * 0.31f))
                drawLine(
                    tint, Offset(s / 2, s * 0.45f), Offset(s / 2, s * 0.70f),
                    strokeWidth = sw, cap = StrokeCap.Round,
                )
            }
        }
    }
}

/** 空态/结果用的抽象图形：一枚叶子或一个对勾，用线条和淡绿光晕，不画人。 */
@Composable
fun EmptyArt(kind: String, size: Dp, modifier: Modifier = Modifier) {
    val p = pw()
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawCircle(
            brush = Brush.radialGradient(
                listOf(p.sealSoft, p.sealSoft.copy(alpha = 0f)),
                center = Offset(w / 2, h / 2),
                radius = w * 0.52f,
            ),
            radius = w * 0.52f,
        )
        if (kind == "done") {
            drawCircle(p.seal.copy(alpha = 0.14f), radius = w * 0.30f)
            val check = Path().apply {
                moveTo(w * 0.35f, h * 0.51f)
                lineTo(w * 0.46f, h * 0.63f)
                lineTo(w * 0.66f, h * 0.37f)
            }
            drawPath(
                check, p.seal,
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawCircle(p.seal.copy(alpha = 0.45f), radius = w * 0.018f, center = Offset(w * 0.75f, h * 0.30f))
            drawCircle(p.seal.copy(alpha = 0.30f), radius = w * 0.012f, center = Offset(w * 0.27f, h * 0.33f))
        } else {
            val leaf = Path().apply {
                moveTo(w * 0.35f, h * 0.63f)
                cubicTo(w * 0.37f, h * 0.45f, w * 0.49f, h * 0.35f, w * 0.65f, h * 0.34f)
                cubicTo(w * 0.63f, h * 0.52f, w * 0.51f, h * 0.63f, w * 0.35f, h * 0.63f)
                close()
            }
            drawPath(
                leaf, p.seal.copy(alpha = 0.75f),
                style = Stroke(width = w * 0.032f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val vein = Path().apply {
                moveTo(w * 0.40f, h * 0.58f)
                cubicTo(w * 0.46f, h * 0.52f, w * 0.53f, h * 0.46f, w * 0.59f, h * 0.40f)
            }
            drawPath(vein, p.seal.copy(alpha = 0.45f), style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))
        }
    }
}

/** 兼容旧调用点：原来的吉祥物换成了抽象图形。 */
@Composable
fun Mascot(which: String, size: Dp, modifier: Modifier = Modifier) {
    EmptyArt(if (which == "done") "done" else "empty", size, modifier)
}

@Composable
fun AnimatedCount(value: Int, style: TextStyle, color: Color) {
    val v by animateIntAsState(targetValue = value, label = "count")
    Text(
        "$v",
        style = style.copy(fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum"),
        color = color,
    )
}

@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val p = pw()
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            BackButton(onBack)
            Spacer(Modifier.width(12.dp))
        }
        Text(
            title,
            Modifier.weight(1f).padding(start = if (onBack == null) 4.dp else 0.dp),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
            color = p.ink,
            maxLines = 1,
        )
        trailing?.invoke()
    }
}

/**
 * 统一的圆形返回键：白底 + 细边 + 柔影，按下时底色转薄荷、箭头变主色，并缩到 0.9 回弹。
 * 页面顶栏都用它，保证每页返回的手感一致。
 */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = pw()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg by animateColorAsState(
        if (pressed) p.sealSoft else p.surface,
        animationSpec = tween(120), label = "back-bg",
    )
    val tint by animateColorAsState(
        if (pressed) p.seal else p.ink,
        animationSpec = tween(120), label = "back-tint",
    )
    // 按下时箭头再往左挪一点点，配合缩放，像真的把上一页推回去
    val shift by animateFloatAsState(
        targetValue = if (pressed) -1.6f else 0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "back-shift",
    )
    Box(
        modifier
            .size(42.dp)
            .shadow(
                elevation = if (p.isDark) 0.dp else 3.dp,
                shape = CircleShape,
                ambientColor = p.seal.copy(alpha = 0.10f),
                spotColor = p.seal.copy(alpha = 0.16f),
            )
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, p.line.copy(alpha = if (p.isDark) 0.9f else 0.6f), CircleShape)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.9f),
        contentAlignment = Alignment.Center,
    ) {
        NavGlyph("back", tint, 20.dp, Modifier.graphicsLayer { translationX = shift })
    }
}

/**
 * 三条成本滑轨：语义是「最多能接受到哪一档」，拖到哪档就只留下该档及以下。
 * 拖动时吸附三档并轻震一下，滑块用弹簧跟手。
 */
@Composable
fun RailSlider(
    label: String,
    options: List<String>,
    value: Int,
    onChange: (Int) -> Unit,
) {
    val p = pw()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var width by remember { mutableFloatStateOf(0f) }
    val pad = with(density) { 14.dp.toPx() }
    val pos by animateFloatAsState(
        targetValue = value / 2f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "rail",
    )

    fun pick(x: Float) {
        if (width <= 0f) return
        val w = width - pad * 2
        val idx = (((x - pad) / w) * 2f).roundToInt().coerceIn(0, 2)
        if (idx != value) {
            onChange(idx)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                Modifier.width(40.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (value > 0) p.seal else p.ink2,
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(34.dp)
                    .onSizeChanged { width = it.width.toFloat() }
                    .pointerInput(Unit) { detectTapGestures { o -> pick(o.x) } }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { o -> pick(o.x) },
                        ) { change, _ -> pick(change.position.x) }
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val y = size.height / 2
                    val w = size.width - pad * 2
                    drawLine(
                        p.line,
                        Offset(pad, y), Offset(pad + w, y),
                        strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round,
                    )
                    val x = pad + w * pos
                    if (pos > 0.001f) {
                        drawLine(
                            Brush.horizontalGradient(listOf(p.seal.copy(alpha = 0.55f), p.seal)),
                            Offset(pad, y), Offset(x, y),
                            strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round,
                        )
                    }
                    for (i in 0..2) {
                        if (i == value) continue
                        drawCircle(
                            if (i < value) p.surface else p.muted.copy(alpha = 0.55f),
                            radius = 2.5.dp.toPx(),
                            center = Offset(pad + w * (i / 2f), y),
                        )
                    }
                    drawCircle(p.surface, 10.dp.toPx(), Offset(x, y))
                    drawCircle(p.seal, 10.dp.toPx(), Offset(x, y), style = Stroke(2.5.dp.toPx()))
                    drawCircle(p.seal, 4.dp.toPx(), Offset(x, y))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 40.dp)) {
            options.forEachIndexed { i, s ->
                Text(
                    s,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (i == value) p.seal else p.muted,
                    fontWeight = if (i == value) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = when (i) { 0 -> TextAlign.Start; 2 -> TextAlign.End; else -> TextAlign.Center },
                )
            }
        }
    }
}

/** 富文本：{{r:8-17}} 变成可点的「第 8 节第 17 条」，术语加薄荷底并可点开解释。 */
@Composable
fun RichText(
    text: String,
    content: Content?,
    baseStyle: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    onRef: (Ref) -> Unit = {},
    onTerm: (Term) -> Unit = {},
) {
    val p = pw()
    val annotated = remember(text, content, p.seal, p.sealSoft, p.ink) {
        val used = mutableSetOf<String>()
        buildAnnotatedString {
            val regex = Regex("\\{\\{r:(\\d+)-(\\d+)\\}\\}")
            var last = 0
            for (m in regex.findAll(text)) {
                appendPlain(text.substring(last, m.range.first), content, used, p)
                val sec = m.groupValues[1].toInt()
                val n = m.groupValues[2].toInt()
                pushStringAnnotation("ref", "$sec-$n")
                withStyle(SpanStyle(color = p.seal, fontWeight = FontWeight.Medium)) {
                    append("第 $sec 节第 $n 条")
                }
                pop()
                last = m.range.last + 1
            }
            appendPlain(text.substring(last), content, used, p)
        }
    }
    ClickableText(
        text = annotated,
        style = baseStyle.copy(color = color),
        modifier = modifier,
        onClick = { offset ->
            annotated.getStringAnnotations("ref", offset, offset).firstOrNull()?.let { a ->
                val parts = a.item.split("-")
                onRef(Ref(parts[0].toInt(), parts[1].toInt()))
            }
            annotated.getStringAnnotations("term", offset, offset).firstOrNull()?.let { a ->
                content?.glossary?.firstOrNull { it.term == a.item }?.let(onTerm)
            }
        },
    )
}

private fun AnnotatedString.Builder.appendPlain(
    s: String,
    content: Content?,
    used: MutableSet<String>,
    p: com.ltf.livebetter.ui.theme.Palette,
) {
    if (content == null || s.isEmpty()) {
        append(s)
        return
    }
    var i = 0
    while (i < s.length) {
        val hit = content.glossary.firstOrNull {
            it.term.length >= 3 && it.term !in used && s.startsWith(it.term, i)
        }
        if (hit != null) {
            used.add(hit.term)
            pushStringAnnotation("term", hit.term)
            withStyle(SpanStyle(background = p.sealSoft, color = p.ink, fontWeight = FontWeight.Medium)) {
                append(hit.term)
            }
            pop()
            i += hit.term.length
        } else {
            append(s[i])
            i++
        }
    }
}

/** 列表项：编号 + 标题 + 一行成本标签。 */
@Composable
fun EntryRow(
    entry: Entry,
    index: Int? = null,
    onClick: () -> Unit,
) {
    val p = pw()
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.99f)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            if (index != null) "$index" else "${entry.sec}-${entry.n}",
            Modifier.width(36.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.SansSerif,
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.SemiBold,
            ),
            color = if (entry.ratio == "极高") p.seal else p.muted,
        )
        Column(Modifier.weight(1f)) {
            Text(
                entry.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = p.ink,
            )
            Spacer(Modifier.height(4.dp))
            Text(entry.metaLine, style = MaterialTheme.typography.labelSmall, color = p.ink2)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            RatioTag(entry.ratio)
            if (entry.id in app().done) {
                Spacer(Modifier.height(5.dp))
                Text("已做到", style = MaterialTheme.typography.labelSmall, color = p.good)
            }
        }
    }
}

@Composable
fun EmptyState(
    mascot: String,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val p = pw()
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val tight = maxHeight < 340.dp
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = if (tight) 10.dp else 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            EmptyArt(if (mascot == "done") "done" else "empty", if (tight) 84.dp else 140.dp)
            Spacer(Modifier.height(if (tight) 8.dp else 14.dp))
            Text(
                title,
                style = if (tight) MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp)
                else MaterialTheme.typography.headlineSmall,
                color = p.ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center)
            if (action != null) {
                Spacer(Modifier.height(if (tight) 12.dp else 22.dp))
                action()
            }
        }
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = pw()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .shadow(
                elevation = if (p.isDark) 0.dp else 10.dp,
                shape = shape,
                ambientColor = p.seal.copy(alpha = 0.24f),
                spotColor = p.seal.copy(alpha = 0.30f),
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (pressed) p.seal.copy(alpha = 0.86f) else lerp(p.seal, Color.White, 0.10f),
                        if (pressed) p.seal.copy(alpha = 0.80f) else p.seal,
                    )
                )
            )
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.94f)
            .padding(horizontal = 20.dp, vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
            color = Color.White,
        )
    }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = pw()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (pressed) p.sealSoft else p.surface)
            .border(1.dp, p.line, shape)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.94f)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = p.ink)
    }
}

@Composable
fun SearchBar(value: String, onChange: (String) -> Unit) {
    val p = pw()
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.surface)
            .border(1.dp, p.line, shape)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Search, null, tint = p.muted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text("搜「押金」「工伤」「熬夜」…", style = MaterialTheme.typography.bodyMedium, color = p.muted)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.ink),
                cursorBrush = SolidColor(p.seal),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                Icons.Filled.Close, "清空",
                tint = p.muted,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onChange("") },
            )
        }
    }
}