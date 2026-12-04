package ro.belot.score

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val HEARTS = "♥"
private const val DIAMONDS = "♦"
private const val SPADES = "♠"
private const val CLUBS = "♣"

/** Example cards that make up each combination, as (rank, suit). */
fun comboCards(c: Combo): List<Pair<String, String>> = when (c) {
    Combo.TERTA -> listOf("7", "8", "9").map { it to HEARTS }
    Combo.CINQUANTE -> listOf("7", "8", "9", "10").map { it to SPADES }
    Combo.SUTA -> listOf("10", "J", "Q", "K", "A").map { it to DIAMONDS }
    Combo.BELOT -> listOf("Q" to HEARTS, "K" to HEARTS)
    Combo.CAREU -> listOf(SPADES, HEARTS, DIAMONDS, CLUBS).map { "A" to it }
    Combo.CAREU_9 -> listOf(SPADES, HEARTS, DIAMONDS, CLUBS).map { "9" to it }
    Combo.CAREU_J -> listOf(SPADES, HEARTS, DIAMONDS, CLUBS).map { "J" to it }
}

private val CardRed = Color(0xFFC62828)
private val CardBlack = Color(0xFF1A1A1A)

/** One small playing card: rank over suit, red for hearts/diamonds. */
@Composable
fun MiniCard(rank: String, suit: String, width: Dp = 22.dp) {
    val color = if (suit == HEARTS || suit == DIAMONDS) CardRed else CardBlack
    Box(
        Modifier
            .size(width, width * 1.4f)
            .background(Color.White, RoundedCornerShape(3.dp))
            .border(1.dp, Color(0xFFBDBDBD), RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(rank, color = color, fontSize = (width.value * 0.45f).sp, fontWeight = FontWeight.Bold, lineHeight = (width.value * 0.5f).sp)
            Text(suit, color = color, fontSize = (width.value * 0.5f).sp, lineHeight = (width.value * 0.55f).sp)
        }
    }
}

/** The cards of a combination, slightly overlapping like a hand of cards. */
@Composable
fun ComboCards(c: Combo, cardWidth: Dp = 22.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        comboCards(c).forEach { (rank, suit) -> MiniCard(rank, suit, cardWidth) }
    }
}
