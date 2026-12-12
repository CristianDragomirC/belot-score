package ro.belot.score

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// One visual language, the same as the iPhone app:
//   green  = move the game forward (new hand, save, start)     – biggest buttons, at the bottom
//   gold   = who played the hand (👑)
//   orange = double game (🔥 ×2)
//   red    = mistakes, bolts and deleting (⚠️ ⚡ 🗑)
//   navy   = combinations (🃏), like belot.md
//   grey   = settings and corrections (🎯 target, ↩ undo, ✍️ manual, language) – small pills
// Every player or team keeps one colour on every screen.

val Nunito = FontFamily(
    Font(R.font.nunito_400, FontWeight.Normal),
    Font(R.font.nunito_700, FontWeight.Bold),
    Font(R.font.nunito_900, FontWeight.Black),
)

private val base = Typography()
val BelotTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Nunito),
    displayMedium = base.displayMedium.copy(fontFamily = Nunito),
    displaySmall = base.displaySmall.copy(fontFamily = Nunito),
    headlineLarge = base.headlineLarge.copy(fontFamily = Nunito, fontWeight = FontWeight.Black),
    headlineMedium = base.headlineMedium.copy(fontFamily = Nunito, fontWeight = FontWeight.Black),
    headlineSmall = base.headlineSmall.copy(fontFamily = Nunito, fontWeight = FontWeight.Black),
    titleLarge = base.titleLarge.copy(fontFamily = Nunito, fontWeight = FontWeight.Black),
    titleMedium = base.titleMedium.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
    titleSmall = base.titleSmall.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
    bodyLarge = base.bodyLarge.copy(fontFamily = Nunito),
    bodyMedium = base.bodyMedium.copy(fontFamily = Nunito),
    bodySmall = base.bodySmall.copy(fontFamily = Nunito),
    labelLarge = base.labelLarge.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
    labelMedium = base.labelMedium.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
    labelSmall = base.labelSmall.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
)

@Immutable
data class Palette(
    val bg: Color, val card: Color, val text: Color, val sub: Color, val fill: Color,
    val go: Color, val goDeep: Color, val goSoft: Color,
    val crown: Color, val crownLight: Color, val crownDeep: Color, val crownSoft: Color, val crownInk: Color,
    val dbl: Color, val dblLight: Color, val dblDeep: Color, val dblSoft: Color,
    val red: Color, val redDeep: Color, val redSoft: Color,
    val tool: Color, val toolInk: Color,
    val players: List<Color>,
)

val LightPalette = Palette(
    bg = Color(0xFFF4F2EC), card = Color.White, text = Color(0xFF1C1B18), sub = Color(0xFF6D6A62), fill = Color(0x1F6E685A),
    go = Color(0xFF1E8A4C), goDeep = Color(0xFF136B38), goSoft = Color(0xFFDCF2E3),
    crown = Color(0xFFE9A600), crownLight = Color(0xFFFFD45A), crownDeep = Color(0xFFB97F00), crownSoft = Color(0xFFFFF1C7), crownInk = Color(0xFF6B4A00),
    dbl = Color(0xFFF0641E), dblLight = Color(0xFFFF9A3D), dblDeep = Color(0xFFD4470A), dblSoft = Color(0xFFFFE6D6),
    red = Color(0xFFD8342B), redDeep = Color(0xFFB3221A), redSoft = Color(0xFFFFE3E0),
    tool = Color(0xFFE6E3DA), toolInk = Color(0xFF3F3C35),
    players = listOf(Color(0xFF2F6FED), Color(0xFF9B4DDB), Color(0xFF0E9AA7)),
)

val DarkPalette = Palette(
    bg = Color(0xFF0F1012), card = Color(0xFF1C1D21), text = Color(0xFFF4F3EF), sub = Color(0xFFA19E96), fill = Color(0x24C8C4BA),
    go = Color(0xFF2FB565), goDeep = Color(0xFF1F9150), goSoft = Color(0xFF173826),
    crown = Color(0xFFF2B928), crownLight = Color(0xFFFFD45A), crownDeep = Color(0xFFC99410), crownSoft = Color(0xFF3B3011), crownInk = Color(0xFFFFE08A),
    dbl = Color(0xFFFF7A36), dblLight = Color(0xFFFF9A3D), dblDeep = Color(0xFFE65E17), dblSoft = Color(0xFF43230F),
    red = Color(0xFFFF6B61), redDeep = Color(0xFFD8342B), redSoft = Color(0xFF431A18),
    tool = Color(0xFF2B2C31), toolInk = Color(0xFFDEDBD3),
    players = listOf(Color(0xFF5B8FF5), Color(0xFFB67CED), Color(0xFF2BBAC6)),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

val palette: Palette @Composable get() = LocalPalette.current

@Composable
fun playerColor(i: Int): Color = palette.players[i % palette.players.size]

/** Springy shrink while pressed, for everything tappable. Clips to [shape] so the ripple fits. */
fun Modifier.bounceClick(shape: Shape, enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.95f else 1f,
        spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(shape)
        .clickable(interactionSource = src, indication = LocalIndication.current, enabled = enabled, onClick = onClick)
}

/** The big green button: the main action of a screen. */
@Composable
fun GoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emoji: String? = null,
    plus: Boolean = false,
    red: Boolean = false,
    enabled: Boolean = true,
) {
    val p = palette
    val shape = RoundedCornerShape(18.dp)
    val top = if (red) p.red else p.go
    val bottom = if (red) p.redDeep else p.goDeep
    Row(
        modifier
            .heightIn(min = 58.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .shadow(if (enabled) 8.dp else 0.dp, shape, ambientColor = top, spotColor = top)
            .bounceClick(shape, enabled, onClick)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (plus) {
            Box(Modifier.size(30.dp).background(Color.White.copy(alpha = 0.22f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
        } else if (emoji != null) {
            Text(emoji, fontSize = 21.sp)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, color = Color.White, fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 19.sp, textAlign = TextAlign.Center)
    }
}

/** Soft red button for mistakes / penalties: next to the green one, but smaller and quieter. */
@Composable
fun WarnButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = palette
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .heightIn(min = 58.dp)
            .bounceClick(shape, onClick = onClick)
            .background(p.redSoft)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("⚠️", fontSize = 19.sp)
        Text(text, color = p.red, fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 13.sp)
    }
}

/** Small grey pill: settings and corrections (target, undo, language, delete). */
@Composable
fun ToolPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    emoji: String? = null,
    danger: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
) {
    val p = palette
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .heightIn(min = 40.dp)
            .bounceClick(shape, onClick = onClick)
            .background(if (danger) p.redSoft else p.tool)
            .padding(horizontal = if (text == null) 10.dp else 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (emoji != null) Text(emoji, fontSize = 16.sp)
        icon?.invoke()
        if (text != null) {
            if (emoji != null || icon != null) Spacer(Modifier.width(6.dp))
            Text(text, color = if (danger) p.red else p.toolInk, fontWeight = FontWeight.Bold, fontSize = 15.sp, fontFamily = Nunito)
        }
    }
}

@Composable
fun BackButton(onClick: () -> Unit, description: String) {
    val p = palette
    Box(
        Modifier.padding(start = 8.dp).size(42.dp).bounceClick(CircleShape, onClick = onClick).background(p.tool),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, description, tint = p.toolInk, modifier = Modifier.size(22.dp))
    }
}

/** Section header: emoji in a coloured bubble + bold label. The colour says what kind of thing is inside. */
@Composable
fun SectionHeader(emoji: String, title: String, bubble: Color, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).background(bubble, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 17.sp)
        }
        Spacer(Modifier.width(10.dp))
        Text(title, Modifier.weight(1f), fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 17.sp, color = palette.text)
        trailing?.invoke()
    }
}

/** Coloured message box with an emoji. */
@Composable
fun Banner(emoji: String, text: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().background(bg, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(emoji, fontSize = 18.sp)
        Spacer(Modifier.width(10.dp))
        Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 15.sp, fontFamily = Nunito)
    }
}

@Composable
fun Dot(color: Color, size: Int = 10) {
    Box(Modifier.size(size.dp).background(color, CircleShape))
}

@Composable
fun ToneBadge(text: String, bg: Color, fg: Color) {
    Text(
        text,
        Modifier.padding(top = 3.dp).background(bg, RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 1.dp),
        color = fg,
        fontSize = 11.sp,
        fontWeight = FontWeight.Black,
        fontFamily = Nunito,
        maxLines = 1,
    )
}

/** The bottom bar holding the main buttons, under the thumb, fading into the background. */
@Composable
fun ActionBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val p = palette
    Row(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to Color.Transparent, 0.3f to p.bg, 1f to p.bg))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
