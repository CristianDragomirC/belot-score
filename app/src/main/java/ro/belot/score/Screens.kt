package ro.belot.score

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------- Home

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    games: List<Game>,
    onNewGame: () -> Unit,
    onOpen: (Game) -> Unit,
    onDelete: (Game) -> Unit,
    language: String,
    onLanguage: (String) -> Unit,
) {
    val str = LocalStrings.current
    var toDelete by remember { mutableStateOf<Game?>(null) }
    val homeList = rememberLazyListState()
    val homeFab = rememberFabVisibility(homeList)
    Scaffold(
        modifier = Modifier.nestedScroll(homeFab.connection),
        topBar = {
            TopAppBar(
                title = { Text(str.appTitle) },
                actions = {
                    FilterChip(selected = language == "ro", onClick = { onLanguage("ro") }, label = { Text("RO") })
                    Spacer(Modifier.width(6.dp))
                    FilterChip(selected = language == "en", onClick = { onLanguage("en") }, label = { Text("EN") })
                    Spacer(Modifier.width(6.dp))
                    FilterChip(selected = language == "ru", onClick = { onLanguage("ru") }, label = { Text("RU") })
                    Spacer(Modifier.width(8.dp))
                },
            )
        },
        floatingActionButton = {
            HidingFab(homeFab.visible) {
                ExtendedFloatingActionButton(
                    onClick = onNewGame,
                    icon = { Icon(Icons.Filled.Add, null) },
                    text = { Text(str.newGame) },
                )
            }
        },
    ) { pad ->
        if (games.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(pad).padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    str.noGames,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        } else {
            val fmt = remember { SimpleDateFormat("d MMM yyyy, HH:mm", Locale(language)) }
            LazyColumn(
                Modifier.fillMaxSize().padding(pad),
                state = homeList,
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(games.reversed()) { _, g ->
                    val totals = g.totals
                    val w = g.winner
                    Card(Modifier.fillMaxWidth().clickable { onOpen(g) }) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    g.names.indices.joinToString("  ·  ") { "${g.names[it]} ${totals[it]}" },
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    fmt.format(Date(g.id)) + "  ·  " +
                                        (if (w != null) str.winnerIs(g.names[w]) else str.inProgress) +
                                        "  ·  " + str.toTarget(g.target),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            IconButton(onClick = { toDelete = g }) { Icon(Icons.Filled.Delete, str.delete) }
                        }
                    }
                }
            }
        }
    }
    toDelete?.let { g ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(str.deleteGameQ) },
            text = { Text(g.names.joinToString(" vs ")) },
            confirmButton = { TextButton(onClick = { onDelete(g); toDelete = null }) { Text(str.delete) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(str.cancel) } },
        )
    }
}

// ---------------------------------------------------------------- New game

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewGameScreen(
    lastNames: List<String>?,
    onBack: () -> Unit,
    onStart: (List<String>, Rules) -> Unit,
) {
    val str = LocalStrings.current
    var players by remember { mutableStateOf(if (lastNames?.size == 3) 3 else 4) }
    val names3 = remember {
        mutableStateListOf(*(lastNames?.takeIf { it.size == 3 } ?: (1..3).map { str.player(it) }).toTypedArray())
    }
    val names4 = remember {
        mutableStateListOf(*(lastNames?.takeIf { it.size == 2 } ?: str.defaultTeams).toTypedArray())
    }
    var targetText by remember { mutableStateOf("101") }
    var tieHangs by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(str.newGame) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, str.back) } },
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(str.howManyPlayers, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = players == 3, onClick = { players = 3 }, label = { Text(str.threePlayers) })
                FilterChip(selected = players == 4, onClick = { players = 4 }, label = { Text(str.fourPlayers) })
            }

            Text(if (players == 3) str.playerNames else str.teamNames, style = MaterialTheme.typography.titleMedium)
            val list = if (players == 3) names3 else names4
            list.indices.forEach { i ->
                OutlinedTextField(
                    value = list[i],
                    onValueChange = { list[i] = it },
                    label = { Text(if (players == 3) str.player(i + 1) else str.team(i + 1)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Text(str.playTo, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("51", "101", "151").forEach { t ->
                    FilterChip(selected = targetText == t, onClick = { targetText = t }, label = { Text(t) })
                }
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { v -> targetText = v.filter { it.isDigit() }.take(5) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(100.dp),
                )
            }

            HorizontalDivider()
            Text(str.rules, style = MaterialTheme.typography.titleMedium)
            SwitchRow(str.tieHangsRule, tieHangs) { tieHangs = it }

            Spacer(Modifier.height(8.dp))
            val target = targetText.toIntOrNull() ?: 0
            Button(
                onClick = {
                    val names = list.mapIndexed { i, n ->
                        n.trim().ifEmpty { if (players == 3) str.player(i + 1) else str.team(i + 1) }
                    }
                    onStart(names, Rules(target = target, tieHangs = tieHangs))
                },
                enabled = target > 0,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(str.startGame, fontSize = 18.sp) }
        }
    }
}

@Composable
internal fun SwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ---------------------------------------------------------------- Game

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    game: Game,
    onBack: () -> Unit,
    onAddRound: () -> Unit,
    onAddPenalty: () -> Unit,
    onEditRound: (Int) -> Unit,
    onUndo: () -> Unit,
    onChangeTarget: (Int) -> Unit,
    onRematch: () -> Unit,
) {
    val str = LocalStrings.current
    val results = game.results
    val totals = totals(results, game.sides)
    val target = currentTarget(results, game.sides, game.rules.target)
    val winner = gameWinner(game.rounds, totals, target)
    val hanging = results.lastOrNull()?.hangingAfter ?: 0
    var confirmUndo by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf(false) }
    val handList = rememberLazyListState()
    val gameFab = rememberFabVisibility(handList)

    Scaffold(
        modifier = Modifier.nestedScroll(gameFab.connection),
        topBar = {
            TopAppBar(
                title = { Text(str.gameTo(target)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, str.back) } },
                actions = {
                    TextButton(onClick = { editTarget = true }) { Text(str.target) }
                    if (game.rounds.isNotEmpty()) {
                        IconButton(onClick = { confirmUndo = true }) { Icon(Icons.Filled.Refresh, str.undoLastQ) }
                    }
                },
            )
        },
        floatingActionButton = {
            HidingFab(winner == null && gameFab.visible) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExtendedFloatingActionButton(
                        onClick = onAddPenalty,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        icon = { Icon(Icons.Filled.Warning, null) },
                        text = { Text(str.penalty) },
                    )
                    ExtendedFloatingActionButton(
                        onClick = onAddRound,
                        icon = { Icon(Icons.Filled.Add, null) },
                        text = { Text(str.newHand) },
                    )
                }
            }
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            // Totals
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                game.names.forEachIndexed { i, name ->
                    val isWinner = winner == i
                    Card(
                        Modifier.weight(1f),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isWinner) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                            Text("${totals[i]}", fontSize = 34.sp, fontWeight = FontWeight.Bold)
                            val b = results.lastOrNull()?.boltCounts?.getOrNull(i) ?: 0
                            if (b > 0) Badge("B$b", true)
                            LinearProgressIndicator(
                                progress = { (totals[i].toFloat() / target).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            )
                            val left = target - totals[i]
                            Text(
                                if (left > 0) str.left(left) else "🏆",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            if (winner != null) {
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                ) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(str.won(game.names[winner]), style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onRematch) { Text(str.rematch) }
                    }
                }
            } else if (target <= totals.max() && winner == null) {
                Text(
                    str.levelAboveTarget,
                    Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.error,
                )
            } else if (target > game.rules.target) {
                Text(
                    str.extendedTarget(game.rules.target - 1, target),
                    Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (hanging > 0) {
                Text(
                    str.hangingInfo(hanging),
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            // Round table header
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("#", Modifier.width(48.dp), style = MaterialTheme.typography.labelLarge)
                game.names.forEach {
                    Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider()

            if (game.rounds.isEmpty()) {
                Text(
                    str.emptyHands,
                    Modifier.fillMaxWidth().padding(24.dp),
                    textAlign = TextAlign.Center,
                )
            }
            LazyColumn(Modifier.weight(1f), state = handList, contentPadding = PaddingValues(bottom = 170.dp)) {
                itemsIndexed(game.rounds) { i, round ->
                    val r = results[i]
                    Row(
                        Modifier.fillMaxWidth().clickable { onEditRound(i) }.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.width(48.dp)) {
                            Text("${i + 1}", style = MaterialTheme.typography.bodySmall)
                            if (round.multiplier == 2) Badge(str.tagDouble, false)
                            round.outOf?.let {
                                Text(str.outOfShort(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        r.points.forEachIndexed { side, p ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$p", fontSize = 18.sp, fontWeight = if (round.taker == side) FontWeight.Bold else FontWeight.Normal)
                                val tag = when {
                                    round.penalty -> if (p != 0) str.tagPenalty else null
                                    r.outcome == Outcome.MANUAL -> if (side == 0) str.tagManual else null
                                    round.taker != side -> null
                                    r.outcome == Outcome.MADE -> str.tagMade
                                    r.outcome == Outcome.INSIDE -> str.tagInside
                                    r.outcome == Outcome.TIE -> str.tagTie
                                    else -> null
                                }
                                if (tag != null) Badge(tag, r.outcome == Outcome.INSIDE || round.penalty)
                                if (r.releasedTo == side) Badge(str.tagHanging(r.releasedHanging), false)
                                r.bolts[side]?.let { b ->
                                    Badge(if (b >= BOLTS_FOR_PENALTY) "B$b  -$BOLT_PENALTY" else "B$b", true)
                                }
                                val sideCombos = round.combos.getOrNull(side).orEmpty()
                                if (sideCombos.isNotEmpty()) {
                                    Text(
                                        sideCombos.joinToString(", ") { str.combo(it) },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    if (confirmUndo) {
        AlertDialog(
            onDismissRequest = { confirmUndo = false },
            title = { Text(str.undoLastQ) },
            confirmButton = { TextButton(onClick = { onUndo(); confirmUndo = false }) { Text(str.yes) } },
            dismissButton = { TextButton(onClick = { confirmUndo = false }) { Text(str.no) } },
        )
    }
    if (editTarget) {
        var t by remember { mutableStateOf(game.rules.target.toString()) }
        AlertDialog(
            onDismissRequest = { editTarget = false },
            title = { Text(str.playTo) },
            text = {
                OutlinedTextField(
                    value = t,
                    onValueChange = { v -> t = v.filter { it.isDigit() }.take(5) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { t.toIntOrNull()?.takeIf { it > 0 }?.let(onChangeTarget); editTarget = false },
                ) { Text(str.save) }
            },
            dismissButton = { TextButton(onClick = { editTarget = false }) { Text(str.cancel) } },
        )
    }
}

@Composable
private fun Badge(text: String, error: Boolean) {
    Text(
        text,
        Modifier
            .padding(top = 2.dp)
            .background(
                if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                RoundedCornerShape(6.dp),
            )
            .padding(horizontal = 6.dp, vertical = 1.dp),
        style = MaterialTheme.typography.labelSmall,
    )
}

// ---------------------------------------------------------------- Hand entry

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoundScreen(
    game: Game,
    existing: Round?,
    roundNumber: Int,
    penalty: Boolean,
    onCancel: () -> Unit,
    onSave: (Round) -> Unit,
    onDelete: (() -> Unit)?,
) {
    if (penalty) {
        PenaltyScreen(game, existing, onCancel, onSave, onDelete)
        return
    }
    val str = LocalStrings.current
    val n = game.sides
    val initialCards = existing?.cards ?: existing?.points
    val typed = remember {
        mutableStateListOf(*List(n) { initialCards?.getOrNull(it)?.toString() ?: "" }.toTypedArray())
    }
    // Sides whose card points the user typed; the one left over is filled in to make 16.
    val touched = remember { mutableStateListOf(*List(n) { existing != null }.toTypedArray()) }
    val combos = remember {
        List(n) { i -> mutableStateListOf(*(existing?.combos?.getOrNull(i) ?: emptyList()).toTypedArray()) }
    }

    fun onCardsTyped(i: Int, v: String) {
        typed[i] = signedInput(v, 3)
        if (n == 2) {
            // Two teams: whatever is typed for one, the other gets the rest of 16.
            touched[i] = true
            touched[1 - i] = false
        } else {
            touched[i] = typed[i].isNotEmpty()
        }
        val filled = autoFillCards(typed.indices.map { if (touched[it]) typed[it].toIntOrNull() ?: 0 else null })
        filled?.forEachIndexed { j, c -> if (!touched[j]) typed[j] = c.toString() }
    }
    var taker by remember { mutableStateOf(existing?.taker) }
    var manualOn by remember { mutableStateOf(existing?.manual != null) }
    var doubled by remember { mutableStateOf(existing?.doubled ?: false) }
    // Null = automatic bolt (taker who falls inside); otherwise the sides chosen by hand.
    var boltChoice by remember { mutableStateOf(existing?.bolts) }
    var pickerFor by remember { mutableStateOf<Int?>(null) }
    val manual = remember {
        mutableStateListOf(*(existing?.manual ?: List(n) { 0 }).map { it.toString() }.toTypedArray())
    }

    val round = handFrom(
        cards = typed.map { it.toIntOrNull() ?: 0 },
        combos = combos.map { it.toList() },
        taker = taker,
        manual = if (manualOn) manual.map { it.toIntOrNull() ?: 0 } else null,
        bolts = boltChoice,
        doubled = doubled,
    )
    val cardSum = typed.sumOf { it.toIntOrNull() ?: 0 }
    // Score the game up to and including this hand, so held (tie) points show correctly.
    val idx = existing?.let { e -> game.rounds.indexOfFirst { it === e } } ?: -1
    val upTo = if (idx >= 0) game.rounds.take(idx) + round else game.rounds + round
    val preview = scoreGame(upTo, game.rules).last()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(str.hand(roundNumber)) },
                navigationIcon = { IconButton(onClick = onCancel) { Icon(Icons.AutoMirrored.Filled.ArrowBack, str.back) } },
                actions = {
                    if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, str.deleteHand) }
                },
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(str.whoTook, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                game.names.forEachIndexed { i, name ->
                    FilterChip(selected = taker == i, onClick = { taker = i }, label = { Text(name) })
                }
                FilterChip(selected = taker == null, onClick = { taker = null }, label = { Text(str.nobody) })
            }
            SwitchRow(str.playDouble, doubled) { doubled = it }
            if (doubled) Text(str.doubleHelp, style = MaterialTheme.typography.bodySmall)

            game.names.forEachIndexed { i, name ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                name + if (taker == i) " ★" else "",
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(str.total(round.points[i]), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedTextField(
                            value = typed[i],
                            onValueChange = { v -> onCardsTyped(i, v) },
                            label = { Text(str.cardPoints) },
                            trailingIcon = { SignButton { onCardsTyped(i, flipSign(typed[i])) } },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.headlineSmall,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(str.combinations, style = MaterialTheme.typography.labelLarge)
                        if (combos[i].isNotEmpty()) {
                            Column(
                                Modifier.fillMaxWidth().background(ComboBg, RoundedCornerShape(12.dp)),
                            ) {
                                combos[i].forEachIndexed { k, c ->
                                    if (k > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = ComboDivider)
                                    ComboRow(c, str, trailing = {
                                        IconButton(onClick = { combos[i].removeAt(k) }) {
                                            Icon(Icons.Filled.Close, str.delete, tint = ComboDesc)
                                        }
                                    })
                                }
                            }
                        }
                        OutlinedButton(onClick = { pickerFor = i }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(str.addCombination)
                        }
                    }
                }
            }
            val okSum = cardSum == HAND_POINTS
            Text(
                str.cardSum(cardSum, HAND_POINTS) + if (okSum) " ✓" else "",
                color = if (okSum) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
            val comboSum = combos.sumOf { side -> side.sumOf { it.value } }
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Text(
                    str.playedOutOf(HAND_POINTS + comboSum, comboSum),
                    Modifier.padding(12.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            HorizontalDivider()
            Text(str.bolt, style = MaterialTheme.typography.titleMedium)
            val effectiveBolts = boltSides(round, preview.outcome)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                game.names.forEachIndexed { i, name ->
                    FilterChip(
                        selected = i in effectiveBolts,
                        onClick = {
                            boltChoice = if (i in effectiveBolts) effectiveBolts - i else effectiveBolts + i
                        },
                        label = { Text(name) },
                    )
                }
            }
            Text(str.boltHelp, style = MaterialTheme.typography.bodySmall)
            preview.bolts.forEach { (side, b) ->
                Text(
                    str.boltInfo(game.names[side], b),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            HorizontalDivider()
            Text(str.result, style = MaterialTheme.typography.titleMedium)
            if (!manualOn) {
                val t = taker
                val label = when {
                    t == null || preview.outcome == Outcome.NO_TAKER -> str.resNoTaker
                    preview.outcome == Outcome.MADE ->
                        str.resMade(game.names[t], round.points[t], round.points.filterIndexed { i, _ -> i != t }.max())
                    preview.outcome == Outcome.INSIDE -> str.resInside(
                        game.names[t],
                        round.points[t],
                        preview.insideTo.joinToString(str.and) { game.names[it] },
                        round.points[preview.insideTo.first()],
                        round.points[t] + preview.insideTo.sumOf { round.points[it] },
                    )
                    else -> str.resTie(game.names[t])
                }
                Text(label + if (round.multiplier == 2) "\n" + str.resDoubled else "")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    preview.points.forEachIndexed { i, p ->
                        Card(Modifier.weight(1f)) {
                            Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(game.names[i], maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                                Text("+$p", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            SwitchRow(str.manualEntry, manualOn) { on ->
                if (on) preview.points.forEachIndexed { i, p -> manual[i] = p.toString() }
                manualOn = on
            }
            if (manualOn) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    manual.indices.forEach { i ->
                        OutlinedTextField(
                            value = manual[i],
                            onValueChange = { v -> manual[i] = signedInput(v, 5) },
                            label = { Text(game.names[i], maxLines = 1) },
                            trailingIcon = { SignButton { manual[i] = flipSign(manual[i]) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            val allCombos = combos.flatMap { it.toList() }
            val allTrumpsSide = combos.indexOfFirst { Combo.ALL_TRUMPS in it }
            if (allTrumpsSide >= 0) {
                Text(str.instantWinInfo(game.names[allTrumpsSide]), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
            if (Combo.FOUR_7 in allCombos) {
                // Four 7s: the hand is cancelled and dealt again, so nothing is saved.
                Text(str.redealInfo, color = MaterialTheme.colorScheme.error)
                Button(onClick = onCancel, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text(str.redeal, fontSize = 16.sp)
                }
            } else {
                Button(onClick = { onSave(round) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text(str.saveHand, fontSize = 18.sp)
                }
            }
            Spacer(Modifier.size(24.dp))
        }
    }
    pickerFor?.let { side ->
        ComboPicker(
            title = "${str.addCombination}: ${game.names[side]}",
            str = str,
            fourPlayers = game.sides == 2,
            onPick = { c -> combos[side].add(c); pickerFor = null },
            onDismiss = { pickerFor = null },
        )
    }
}

/** Keeps digits and an optional leading minus sign. */
internal fun signedInput(v: String, maxDigits: Int): String {
    val digits = v.filter { it.isDigit() }.take(maxDigits)
    return if (v.trimStart().startsWith("-")) "-$digits" else digits
}

internal fun flipSign(v: String): String = if (v.startsWith("-")) v.removePrefix("-") else "-$v"

/** Number keyboards often have no minus key, so this button switches the sign. */
@Composable
private fun SignButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text("±", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}

/** A penalty for a mistake: each side's points typed as-is (can be minus), no 16 auto-fill, no rules. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PenaltyScreen(
    game: Game,
    existing: Round?,
    onCancel: () -> Unit,
    onSave: (Round) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val str = LocalStrings.current
    val values = remember {
        mutableStateListOf(*List(game.sides) { existing?.points?.getOrNull(it)?.takeIf { p -> p != 0 }?.toString() ?: "" }.toTypedArray())
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(str.penalty) },
                navigationIcon = { IconButton(onClick = onCancel) { Icon(Icons.AutoMirrored.Filled.ArrowBack, str.back) } },
                actions = {
                    if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, str.deleteHand) }
                },
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(str.penaltyHelp)
            game.names.forEachIndexed { i, name ->
                OutlinedTextField(
                    value = values[i],
                    onValueChange = { v -> values[i] = signedInput(v, 4) },
                    label = { Text(name) },
                    placeholder = { Text("0") },
                    trailingIcon = { SignButton { values[i] = flipSign(values[i]) } },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineSmall,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(-10, -20).forEach { v ->
                    OutlinedButton(onClick = {
                        // Quick fill: first empty side gets the penalty.
                        val i = values.indexOfFirst { it.isEmpty() }.takeIf { it >= 0 } ?: 0
                        values[i] = v.toString()
                    }) { Text("$v") }
                }
            }
            Button(
                onClick = { onSave(penaltyHand(values.map { it.toIntOrNull() ?: 0 })) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(str.save, fontSize = 18.sp) }
        }
    }
}

/** Hides the floating buttons while scrolling down; shows them on scrolling up or at the end of the list. */
class FabVisibility(private val list: LazyListState) {
    private var scrolledDown by mutableStateOf(false)
    val visible: Boolean get() = !scrolledDown || !list.canScrollForward
    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y < -1f) scrolledDown = true
            else if (available.y > 1f) scrolledDown = false
            return Offset.Zero
        }
    }
}

@Composable
fun rememberFabVisibility(list: LazyListState) = remember(list) { FabVisibility(list) }

@Composable
private fun HidingFab(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
    ) { content() }
}
