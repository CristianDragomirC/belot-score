package ro.belot.score

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Look of the combinations list on belot.md/reguli: dark rows, white overlapping cards,
// bold white name, grey description, yellow points. Cards are drawn here, not copied.
val ComboBg = Color(0xFF232833)
val ComboDivider = Color(0xFF353B48)
val ComboName = Color.White
val ComboDesc = Color(0xFF9AA3B2)
val ComboYellow = Color(0xFFF5C518)
private val PillBg = Color(0xFF3A4252)
private val CardRed = Color(0xFFD32F2F)
private val CardBlack = Color(0xFF151515)

private const val H = "♥"
private const val D = "♦"
private const val S = "♠"
private const val C = "♣"

/** Example cards for each combination, as on the rules page. */
fun comboCards(c: Combo): List<Pair<String, String>> = when (c) {
    Combo.BELOT -> listOf("Q" to H, "K" to H)
    Combo.TERTA -> listOf("9", "10", "J").map { it to C }
    Combo.CINQUANTE -> listOf("9", "10", "J", "Q").map { it to S }
    Combo.SUTA -> listOf("9", "10", "J", "Q", "K").map { it to D }
    Combo.CAREU -> listOf(D, H, C, S).map { "A" to it }
    Combo.CAREU_9 -> listOf(D, H, C, S).map { "9" to it }
    Combo.CAREU_J -> listOf(D, H, C, S).map { "J" to it }
    Combo.ALL_TRUMPS -> listOf("7", "8", "9", "10", "J", "Q", "K", "A").map { it to H }
    Combo.FOUR_8 -> listOf(D, H, C, S).map { "8" to it }
    Combo.FOUR_7 -> listOf(D, H, C, S).map { "7" to it }
}

/** A playing card: rank and suit in the top-left corner, a big suit at the bottom right. */
@Composable
private fun PlayingCard(rank: String, suit: String, width: Dp, modifier: Modifier = Modifier) {
    val color = if (suit == H || suit == D) CardRed else CardBlack
    val shape = RoundedCornerShape(width * 0.08f)
    Box(
        modifier
            .size(width, width * 1.4f)
            .shadow(2.dp, shape)
            .background(Color.White, shape)
            .border(0.5.dp, Color(0xFFCCCCCC), shape),
    ) {
        Column(
            Modifier.padding(start = width * 0.07f, top = width * 0.04f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(rank, color = color, fontSize = (width.value * 0.34f).sp, lineHeight = (width.value * 0.38f).sp, fontWeight = FontWeight.Medium)
            Text(suit, color = color, fontSize = (width.value * 0.32f).sp, lineHeight = (width.value * 0.36f).sp)
        }
        Text(
            suit,
            Modifier.align(Alignment.BottomEnd).padding(end = width * 0.1f, bottom = width * 0.02f),
            color = color,
            fontSize = (width.value * 0.6f).sp,
            lineHeight = (width.value * 0.66f).sp,
        )
    }
}

/** The cards of a combination, overlapping so each card's corner shows, like a hand of cards. */
@Composable
fun ComboFan(c: Combo, cardWidth: Dp = 44.dp) {
    val cards = comboCards(c)
    val step = if (cards.size > 5) cardWidth * 0.36f else cardWidth * 0.5f
    Box(Modifier.size(step * (cards.size - 1) + cardWidth + 2.dp, cardWidth * 1.4f + 2.dp)) {
        cards.forEachIndexed { i, (rank, suit) ->
            PlayingCard(rank, suit, cardWidth, Modifier.offset(x = step * i))
        }
    }
}

/** One row of the list: cards on the left; name, description and points (or effect) on the right. */
@Composable
fun ComboRow(c: Combo, str: Strings, onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(130.dp)) { ComboFan(c, if (c == Combo.ALL_TRUMPS) 30.dp else 38.dp) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(c.title.get(str.code), color = ComboName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            if (c.special) {
                Text(
                    str.onlyFor4,
                    Modifier.padding(vertical = 2.dp).background(PillBg, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 1.dp),
                    color = ComboDesc,
                    fontSize = 12.sp,
                )
            }
            c.description?.let { Text(it.get(str.code), color = ComboDesc, fontSize = 14.sp) }
            Text(c.effect?.get(str.code) ?: str.pointsLabel(c.value), color = ComboYellow, fontSize = 15.sp)
        }
        trailing?.invoke()
    }
}

/** Bottom sheet listing the combinations; tapping one adds it. Specials only with 4 players. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComboPicker(title: String, str: Strings, fourPlayers: Boolean, onPick: (Combo) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ComboBg,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Text(
                title,
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = ComboName,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
            Combo.entries.filter { !it.special || fourPlayers }.forEachIndexed { i, c ->
                if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = ComboDivider)
                ComboRow(c, str, onClick = { onPick(c) })
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
