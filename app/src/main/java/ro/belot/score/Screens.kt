package ro.belot.score

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// ---------------------------------------------------------------- shared pieces

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    titleColor: Color = palette.text,
    actions: @Composable () -> Unit = {},
) {
    val str = LocalStrings.current
    CenterAlignedTopAppBar(
        title = {
            Text(title, fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 19.sp, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = { if (onBack != null) BackButton(onBack, str.back) },
        actions = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { actions() }
            Spacer(Modifier.width(10.dp))
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = palette.bg, scrolledContainerColor = palette.bg),
    )
}

/** Screen body with the action bar floating at the bottom. */
@Composable
private fun WithActionBar(
    pad: PaddingValues,
    barVisible: Boolean = true,
    bar: (@Composable () -> Unit)?,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) {
        content()
        if (bar != null) {
            AnimatedVisibility(
                visible = barVisible,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) { bar() }
        }
    }
}

@Composable
private fun CardBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth().background(palette.card, RoundedCornerShape(18.dp)).padding(14.dp)) { content() }
}

@Composable
private fun fieldColors(accent: Color = palette.go) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    focusedLabelColor = accent,
    cursorColor = accent,
    unfocusedBorderColor = Color.Transparent,
    focusedContainerColor = palette.fill,
    unfocusedContainerColor = palette.fill,
)

// ---------------------------------------------------------------- Home

@OptIn(ExperimentalLayoutApi::class)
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
    val p = palette
    var toDelete by remember { mutableStateOf<Game?>(null) }
    val homeList = rememberLazyListState()
    val homeFab = rememberFabVisibility(homeList)
    Scaffold(
        modifier = Modifier.nestedScroll(homeFab.connection),
        containerColor = p.bg,
        topBar = {
            TopBar(title = "", actions = {
                Row(Modifier.background(p.tool, RoundedCornerShape(50)).padding(3.dp)) {
                    listOf("ro", "en", "ru").forEach { code ->
                        val on = language == code
                        Text(
                            code.uppercase(),
                            Modifier
                                .bounceClick(RoundedCornerShape(50)) { onLanguage(code) }
                                .background(if (on) p.card else Color.Transparent)
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = if (on) p.text else p.sub,
                        )
                    }
                }
            })
        },
    ) { pad ->
        WithActionBar(pad, homeFab.visible, bar = {
            ActionBar { GoButton(str.newGame, onNewGame, Modifier.weight(1f), plus = true) }
        }) {
            val fmt = remember(language) { SimpleDateFormat("d MMM yyyy, HH:mm", Locale(language)) }
            LazyColumn(
                Modifier.fillMaxSize(),
                state = homeList,
                contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                        Text("♠️♥️", fontSize = 22.sp)
                        Spacer(Modifier.width(10.dp))
                        Text(str.appTitle, fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 32.sp, color = p.text)
                    }
                }
                if (games.isEmpty()) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🃏", fontSize = 56.sp)
                            Spacer(Modifier.height(12.dp))
                            Text(str.noGames, textAlign = TextAlign.Center, color = p.sub, fontSize = 18.sp)
                        }
                    }
                }
                itemsIndexed(games.reversed()) { _, g ->
                    val totals = g.totals
                    val w = g.winner
                    Row(
                        Modifier.fillMaxWidth().bounceClick(RoundedCornerShape(18.dp)) { onOpen(g) }
                            .background(p.card).padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                g.names.forEachIndexed { i, name ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Dot(playerColor(i))
                                        Spacer(Modifier.width(6.dp))
                                        Text(name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = p.text)
                                        Spacer(Modifier.width(5.dp))
                                        Text("${totals[i]}", fontWeight = FontWeight.Black, fontSize = 19.sp, color = playerColor(i))
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (w != null) ToneBadge("🏆 ${g.names[w]}", p.crownSoft, p.crownInk)
                                else ToneBadge("▶ ${str.inProgress}", p.goSoft, p.go)
                                Spacer(Modifier.width(8.dp))
                                Text("🎯 ${g.target} · " + fmt.format(Date(g.id)), fontSize = 13.sp, color = p.sub)
                            }
                        }
                        IconButton(onClick = { toDelete = g }) { Icon(Icons.Filled.Delete, str.delete, tint = p.sub) }
                    }
                }
            }
        }
    }
    toDelete?.let { g ->
        ConfirmDialog(
            emoji = "🗑️",
            title = str.deleteGameQ,
            body = g.names.joinToString(" vs "),
            confirm = str.delete,
            dismiss = str.cancel,
            danger = true,
            onConfirm = { onDelete(g); toDelete = null },
            onDismiss = { toDelete = null },
        )
    }
}

@Composable
private fun ConfirmDialog(
    emoji: String,
    title: String,
    body: String?,
    confirm: String,
    dismiss: String,
    danger: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    content: (@Composable () -> Unit)? = null,
) {
    val p = palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        icon = { Text(emoji, fontSize = 34.sp) },
        title = { Text(title, fontFamily = Nunito, fontWeight = FontWeight.Black, textAlign = TextAlign.Center) },
        text = content ?: body?.let { b -> @Composable { Text(b, color = p.sub, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) } },
        confirmButton = {
            Text(
                confirm,
                Modifier.bounceClick(RoundedCornerShape(14.dp), onClick = onConfirm)
                    .background(if (danger) p.red else p.go).padding(horizontal = 20.dp, vertical = 11.dp),
                color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp,
            )
        },
        dismissButton = {
            Text(
                dismiss,
                Modifier.bounceClick(RoundedCornerShape(14.dp), onClick = onDismiss)
                    .background(p.tool).padding(horizontal = 20.dp, vertical = 11.dp),
                color = p.toolInk, fontWeight = FontWeight.Bold, fontSize = 16.sp,
            )
        },
    )
}

// ---------------------------------------------------------------- New game

@Composable
fun NewGameScreen(
    lastNames: List<String>?,
    onBack: () -> Unit,
    onStart: (List<String>, Rules) -> Unit,
) {
    val str = LocalStrings.current
    val p = palette
    var players by remember { mutableStateOf(if (lastNames?.size == 3) 3 else 4) }
    val names3 = remember {
        mutableStateListOf(*(lastNames?.takeIf { it.size == 3 } ?: (1..3).map { str.player(it) }).toTypedArray())
    }
    val names4 = remember {
        mutableStateListOf(*(lastNames?.takeIf { it.size == 2 } ?: str.defaultTeams).toTypedArray())
    }
    var targetText by remember { mutableStateOf("101") }
    var tieHangs by remember { mutableStateOf(true) }
    val list = if (players == 3) names3 else names4
    val target = targetText.toIntOrNull() ?: 0

    Scaffold(containerColor = p.bg, topBar = { TopBar(str.newGame, onBack) }) { pad ->
        WithActionBar(pad, bar = {
            ActionBar {
                GoButton(
                    str.startGame,
                    onClick = {
                        val names = list.mapIndexed { i, n ->
                            n.trim().ifEmpty { if (players == 3) str.player(i + 1) else str.team(i + 1) }
                        }
                        onStart(names, Rules(target = target, tieHangs = tieHangs))
                    },
                    modifier = Modifier.weight(1f),
                    emoji = "▶️",
                    enabled = target > 0,
                )
            }
        }) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SectionHeader("🎲", str.howManyPlayers, p.goSoft)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChoiceTile("👤👤👤", str.threePlayers, players == 3, Modifier.weight(1f)) { players = 3 }
                    ChoiceTile("👥👥", str.fourPlayers, players == 4, Modifier.weight(1f)) { players = 4 }
                }

                SectionHeader("✏️", if (players == 3) str.playerNames else str.teamNames, p.tool)
                list.indices.forEach { i ->
                    OutlinedTextField(
                        value = list[i],
                        onValueChange = { list[i] = it },
                        label = { Text(if (players == 3) str.player(i + 1) else str.team(i + 1)) },
                        leadingIcon = { Dot(playerColor(i), 12) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors(playerColor(i)),
                        textStyle = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = p.text),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                SectionHeader("🎯", str.playTo, p.goSoft)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("51", "101", "151").forEach { t ->
                        val on = targetText == t
                        Box(
                            Modifier.heightIn(min = 50.dp).width(66.dp)
                                .bounceClick(RoundedCornerShape(14.dp)) { targetText = t }
                                .background(if (on) p.goSoft else p.card)
                                .border(2.5.dp, if (on) p.go else Color.Transparent, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(t, fontWeight = FontWeight.Black, fontSize = 18.sp, color = if (on) p.go else p.text)
                        }
                    }
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { v -> targetText = v.filter { it.isDigit() }.take(5) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors(),
                        textStyle = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 18.sp, textAlign = TextAlign.Center, color = p.text),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(96.dp),
                    )
                }

                SectionHeader("📜", str.rules, p.tool)
                CardBox { SwitchRow(str.tieHangsRule, tieHangs) { tieHangs = it } }
                Spacer(Modifier.height(110.dp))
            }
        }
    }
}

@Composable
private fun ChoiceTile(emoji: String, text: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = palette
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.bounceClick(shape, onClick = onClick)
            .background(if (on) p.goSoft else p.card)
            .border(2.5.dp, if (on) p.go else Color.Transparent, shape)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, fontSize = 24.sp, letterSpacing = (-3).sp)
        Spacer(Modifier.height(4.dp))
        Text(text, fontWeight = FontWeight.Black, fontSize = 15.sp, textAlign = TextAlign.Center, color = p.text)
    }
}

@Composable
internal fun SwitchRow(text: String, checked: Boolean, emoji: String? = null, onChange: (Boolean) -> Unit) {
    val p = palette
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (emoji != null) {
            Text(emoji, fontSize = 19.sp)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, Modifier.weight(1f).padding(end = 12.dp), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = p.text)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = p.go, checkedThumbColor = Color.White, checkedBorderColor = p.go),
        )
    }
}

// ---------------------------------------------------------------- Game

/** What the score screen showed last, so new points can count up and the new hand can slide in. */
private object LastSeen {
    var id = 0L
    var totals: List<Int> = emptyList()
    var hands = 0
}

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
    val p = palette
    val results = game.results
    val totals = totals(results, game.sides)
    val target = currentTarget(results, game.sides, game.rules.target)
    val winner = gameWinner(game.rounds, totals, target)
    val hanging = results.lastOrNull()?.hangingAfter ?: 0
    var confirmUndo by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf(false) }
    val handList = rememberLazyListState()
    val gameFab = rememberFabVisibility(handList)
    val seen = remember(game.id) { if (LastSeen.id == game.id) LastSeen.totals to LastSeen.hands else null }
    SideEffect {
        LastSeen.id = game.id
        LastSeen.totals = totals
        LastSeen.hands = game.rounds.size
    }

    Scaffold(
        modifier = Modifier.nestedScroll(gameFab.connection),
        containerColor = p.bg,
        topBar = {
            TopBar(str.gameTo(target), onBack) {
                ToolPill(onClick = { editTarget = true }, text = str.target, emoji = "🎯")
                if (game.rounds.isNotEmpty()) {
                    ToolPill(onClick = { confirmUndo = true }, icon = {
                        Icon(Icons.Filled.Refresh, str.undoLastQ, tint = p.toolInk, modifier = Modifier.size(20.dp).graphicsLayer { scaleX = -1f })
                    })
                }
            }
        },
    ) { pad ->
        val bar: (@Composable () -> Unit)? = if (winner != null) null else @Composable {
            ActionBar {
                WarnButton(str.penalty, onAddPenalty)
                GoButton(str.newHand, onAddRound, Modifier.weight(1f), plus = true)
            }
        }
        WithActionBar(pad, winner == null && gameFab.visible, bar = bar) {
            LazyColumn(
                Modifier.fillMaxSize(),
                state = handList,
                contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 130.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        game.names.forEachIndexed { i, name ->
                            TotalCard(
                                name = name,
                                color = playerColor(i),
                                total = totals[i],
                                from = seen?.first?.getOrNull(i) ?: totals[i],
                                target = target,
                                bolts = results.lastOrNull()?.boltCounts?.getOrNull(i) ?: 0,
                                isWinner = winner == i,
                                left = str.left(target - totals[i]),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                if (winner != null) {
                    item { WinnerCard(str.won(game.names[winner]).removePrefix("🏆").trim(), str.rematch, onRematch) }
                } else if (target <= totals.max()) {
                    item { Banner("⚖️", str.levelAboveTarget, p.redSoft, p.red) }
                } else if (target > game.rules.target) {
                    item { Banner("⚖️", str.extendedTarget(game.rules.target - 1, target), p.redSoft, p.red) }
                }
                if (hanging > 0) item { Banner("📌", str.hangingInfo(hanging), p.crownSoft, p.crownInk) }

                item {
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("#", Modifier.width(46.dp), fontWeight = FontWeight.Black, color = p.sub, fontSize = 13.sp)
                        game.names.forEachIndexed { i, n ->
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Dot(playerColor(i), 8)
                                Spacer(Modifier.width(5.dp))
                                Text(n, fontWeight = FontWeight.Black, color = p.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (game.rounds.isEmpty()) {
                    item {
                        CardBox {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("👇", fontSize = 40.sp)
                                Text(str.emptyHands, textAlign = TextAlign.Center, color = p.sub)
                            }
                        }
                    }
                }
                itemsIndexed(game.rounds) { i, round ->
                    val fresh = seen != null && i == game.rounds.lastIndex && game.rounds.size > seen.second
                    HandRow(i, round, results[i], fresh) { onEditRound(i) }
                }
            }
        }
    }

    if (confirmUndo) {
        ConfirmDialog(
            emoji = "↩️", title = str.undoLastQ, body = null, confirm = str.yes, dismiss = str.no, danger = true,
            onConfirm = { onUndo(); confirmUndo = false }, onDismiss = { confirmUndo = false },
        )
    }
    if (editTarget) {
        var t by remember { mutableStateOf(game.rules.target.toString()) }
        ConfirmDialog(
            emoji = "🎯", title = str.playTo, body = null, confirm = str.save, dismiss = str.cancel, danger = false,
            onConfirm = { t.toIntOrNull()?.takeIf { it > 0 }?.let(onChangeTarget); editTarget = false },
            onDismiss = { editTarget = false },
        ) {
            OutlinedTextField(
                value = t,
                onValueChange = { v -> t = v.filter { it.isDigit() }.take(5) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors(),
                textStyle = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 24.sp, textAlign = TextAlign.Center, color = p.text),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }
    }
}

/** A player's total: counts up and bounces when it changes; the bar fills in the player's colour. */
@Composable
private fun TotalCard(
    name: String,
    color: Color,
    total: Int,
    from: Int,
    target: Int,
    bolts: Int,
    isWinner: Boolean,
    left: String,
    modifier: Modifier,
) {
    val p = palette
    val shown = remember { Animatable(from.toFloat()) }
    val bump = remember { Animatable(1f) }
    LaunchedEffect(total) {
        if (shown.value.roundToInt() != total) {
            bump.animateTo(1.2f, tween(140))
            bump.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow))
        }
    }
    LaunchedEffect(total) { shown.animateTo(total.toFloat(), tween(700)) }
    val progress by animateFloatAsState((total.toFloat() / target).coerceIn(0f, 1f), tween(700), label = "progress")
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .then(if (isWinner) Modifier.border(2.5.dp, p.crown, shape) else Modifier)
            .background(if (isWinner) p.crownSoft else p.card, shape)
            .padding(bottom = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(5.dp).background(color, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)))
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            Dot(color, 9)
            Spacer(Modifier.width(5.dp))
            Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Black, fontSize = 15.sp, color = p.text)
        }
        Text(
            "${shown.value.roundToInt()}",
            Modifier.graphicsLayer { scaleX = bump.value; scaleY = bump.value },
            fontSize = 42.sp,
            lineHeight = 46.sp,
            fontWeight = FontWeight.Black,
            color = if (bump.value > 1.01f) color else p.text,
        )
        if (bolts > 0) ToneBadge("⚡ B$bolts", p.redSoft, p.red)
        Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp).fillMaxWidth().height(6.dp).background(p.fill, CircleShape)) {
            Box(Modifier.fillMaxWidth(progress).height(6.dp).background(color, CircleShape))
        }
        Text(if (target - total > 0) left else "🏆", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.sub)
    }
}

@Composable
private fun WinnerCard(text: String, rematch: String, onRematch: () -> Unit) {
    val p = palette
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow)) }
    Column(
        Modifier.fillMaxWidth()
            .border(2.dp, p.crown, RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(p.crownSoft, p.card)), RoundedCornerShape(20.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("🏆", fontSize = 54.sp, modifier = Modifier.graphicsLayer {
            scaleX = pop.value; scaleY = pop.value; rotationZ = (1f - pop.value) * -30f
        })
        Text(text, fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 22.sp, color = p.text, textAlign = TextAlign.Center)
        GoButton(rematch, onRematch, Modifier.fillMaxWidth(), emoji = "🔁")
    }
}

@Composable
private fun HandRow(i: Int, round: Round, r: RoundResult, fresh: Boolean, onClick: () -> Unit) {
    val str = LocalStrings.current
    val p = palette
    val enter = remember { Animatable(if (fresh) 0f else 1f) }
    LaunchedEffect(Unit) { if (fresh) enter.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow)) }
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * -40f }
            .then(if (fresh) Modifier.border(2.5.dp, p.go.copy(alpha = 1f - enter.value * 0.7f), RoundedCornerShape(16.dp)) else Modifier)
            .bounceClick(RoundedCornerShape(16.dp), onClick = onClick)
            .background(p.card)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.width(46.dp)) {
            Box(Modifier.size(28.dp).background(p.tool, CircleShape), contentAlignment = Alignment.Center) {
                Text("${i + 1}", fontSize = 13.sp, fontWeight = FontWeight.Black, color = p.toolInk)
            }
            if (round.multiplier == 2) ToneBadge("🔥${str.tagDouble}", p.dbl, Color.White)
            round.outOf?.let { Text(str.outOfShort(it), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.sub) }
        }
        r.points.forEachIndexed { side, pts ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                val isTaker = round.taker == side && !round.penalty
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isTaker) Text("👑", fontSize = 13.sp)
                    Text(
                        "$pts",
                        fontSize = 21.sp,
                        fontWeight = if (isTaker) FontWeight.Black else FontWeight.Bold,
                        color = if (pts < 0) p.red else p.text,
                    )
                }
                when {
                    round.penalty -> if (pts != 0) ToneBadge("⚠️ ${str.tagPenalty}", p.redSoft, p.red)
                    r.outcome == Outcome.MANUAL -> if (side == 0) ToneBadge("✍️ ${str.tagManual}", p.tool, p.toolInk)
                    round.taker != side -> {}
                    r.outcome == Outcome.MADE -> ToneBadge(str.tagMade, p.goSoft, p.go)
                    r.outcome == Outcome.INSIDE -> ToneBadge(str.tagInside, p.redSoft, p.red)
                    r.outcome == Outcome.TIE -> ToneBadge(str.tagTie, p.crownSoft, p.crownInk)
                    else -> {}
                }
                if (r.releasedTo == side) ToneBadge("📌 ${str.tagHanging(r.releasedHanging)}", p.crownSoft, p.crownInk)
                r.bolts[side]?.let { b ->
                    ToneBadge(if (b >= BOLTS_FOR_PENALTY) "⚡B$b -$BOLT_PENALTY" else "⚡B$b", p.redSoft, p.red)
                }
                val sideCombos = round.combos.getOrNull(side).orEmpty()
                if (sideCombos.isNotEmpty()) {
                    Text(
                        "🃏 " + sideCombos.joinToString(", ") { str.combo(it) },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.sub,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Hand entry

@OptIn(ExperimentalLayoutApi::class)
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
    val p = palette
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
    var confirmDelete by remember { mutableStateOf(false) }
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
    val allCombos = combos.flatMap { it.toList() }
    val redeal = Combo.FOUR_7 in allCombos

    Scaffold(
        containerColor = p.bg,
        topBar = {
            TopBar(str.hand(roundNumber), onCancel) {
                if (onDelete != null) {
                    ToolPill(onClick = { confirmDelete = true }, danger = true, icon = {
                        Icon(Icons.Filled.Delete, str.deleteHand, tint = p.red, modifier = Modifier.size(20.dp))
                    })
                }
            }
        },
    ) { pad ->
        WithActionBar(pad, bar = {
            ActionBar {
                if (redeal) {
                    // Four 7s: the hand is cancelled and dealt again, so nothing is saved.
                    GoButton(str.redeal, onCancel, Modifier.weight(1f), emoji = "🔄", red = true)
                } else {
                    GoButton(str.saveHand, { onSave(round) }, Modifier.weight(1f), emoji = "✅")
                }
            }
        }) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 1. Who played: big tiles, the chosen one turns gold and gets the crown.
                SectionHeader("👑", str.whoTook, p.crownSoft) {
                    val on = taker == null
                    Text(
                        str.nobody,
                        Modifier.bounceClick(RoundedCornerShape(50)) { taker = null }
                            .background(if (on) p.text else p.tool).padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 13.sp, fontWeight = FontWeight.Black, color = if (on) p.bg else p.toolInk,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    game.names.forEachIndexed { i, name ->
                        TakerTile(name, playerColor(i), taker == i, Modifier.weight(1f)) { taker = if (taker == i) null else i }
                    }
                }

                // 2. Double: a big orange switch with a flame.
                DoubleTile(str.playDouble, str.tagDouble, doubled) { doubled = !doubled }
                AnimatedVisibility(doubled) { Banner("🔥", str.doubleHelp, p.dblSoft, p.dblDeep) }

                // 3. Points and combinations, one card per player/team in their colour.
                SectionHeader("🃏", str.cardPoints + " · " + str.combinations, ComboBg)
                game.names.forEachIndexed { i, name ->
                    val color = playerColor(i)
                    Row(
                        Modifier.fillMaxWidth()
                            .then(if (taker == i) Modifier.border(2.5.dp, p.crown, RoundedCornerShape(18.dp)) else Modifier)
                            .clip(RoundedCornerShape(18.dp))
                            .background(p.card)
                            .drawBehind { drawRect(color, size = Size(6.dp.toPx(), size.height)) },
                    ) {
                        Column(
                            Modifier.weight(1f).padding(start = 18.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Dot(color, 12)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    name + if (taker == i) " 👑" else "",
                                    Modifier.weight(1f),
                                    fontWeight = FontWeight.Black, fontSize = 19.sp, color = p.text,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    str.total(round.points[i]),
                                    Modifier.background(color.copy(alpha = 0.14f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
                                    fontSize = 15.sp, fontWeight = FontWeight.Black, color = color,
                                )
                            }
                            OutlinedTextField(
                                value = typed[i],
                                onValueChange = { v -> onCardsTyped(i, v) },
                                label = { Text(str.cardPoints) },
                                trailingIcon = { SignButton { onCardsTyped(i, flipSign(typed[i])) } },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors(color),
                                textStyle = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 28.sp, color = p.text),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (combos[i].isNotEmpty()) {
                                Column(Modifier.fillMaxWidth().background(ComboBg, RoundedCornerShape(14.dp))) {
                                    combos[i].forEachIndexed { k, c ->
                                        if (k > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = ComboDivider)
                                        ComboRow(c, str, trailing = {
                                            IconButton(onClick = { combos[i].removeAt(k) }) {
                                                Icon(Icons.Filled.Close, str.delete, tint = Color(0xFFFFB4AE))
                                            }
                                        })
                                    }
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 46.dp)
                                    .bounceClick(RoundedCornerShape(14.dp)) { pickerFor = i }
                                    .background(ComboBg),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("🃏", fontSize = 18.sp)
                                Spacer(Modifier.width(8.dp))
                                Text(str.addCombination, color = ComboYellow, fontWeight = FontWeight.Black, fontSize = 15.sp)
                            }
                        }
                    }
                }
                val okSum = cardSum == HAND_POINTS
                Banner(
                    if (okSum) "✅" else "⚠️",
                    str.cardSum(cardSum, HAND_POINTS),
                    if (okSum) p.goSoft else p.redSoft,
                    if (okSum) p.go else p.red,
                )
                val comboSum = combos.sumOf { side -> side.sumOf { it.value } }
                Banner("🎴", str.playedOutOf(HAND_POINTS + comboSum, comboSum), p.crownSoft, p.crownInk)

                // 4. Bolt: red chips with a lightning bolt.
                SectionHeader("⚡", str.bolt, p.redSoft)
                val effectiveBolts = boltSides(round, preview.outcome)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    game.names.forEachIndexed { i, name ->
                        val on = i in effectiveBolts
                        val boltScale by animateFloatAsState(if (on) 1f else 0.7f, spring(dampingRatio = 0.4f), label = "bolt")
                        Row(
                            Modifier.heightIn(min = 42.dp)
                                .bounceClick(RoundedCornerShape(50)) {
                                    boltChoice = if (on) effectiveBolts - i else effectiveBolts + i
                                }
                                .background(if (on) p.red else p.card)
                                .border(2.dp, if (on) p.red else p.fill, RoundedCornerShape(50))
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("⚡", fontSize = 15.sp, modifier = Modifier.graphicsLayer {
                                scaleX = boltScale; scaleY = boltScale; alpha = if (on) 1f else 0.3f
                            })
                            Spacer(Modifier.width(6.dp))
                            Text(name, fontWeight = FontWeight.Black, fontSize = 15.sp, color = if (on) Color.White else p.text)
                        }
                    }
                }
                Text(str.boltHelp, fontSize = 14.sp, color = p.sub)
                preview.bolts.forEach { (side, b) ->
                    Text("⚡ " + str.boltInfo(game.names[side], b), color = p.red, fontWeight = FontWeight.Black)
                }

                // 5. Result preview.
                SectionHeader("📊", str.result, p.goSoft)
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
                    Text(label + if (round.multiplier == 2) "\n🔥 " + str.resDoubled else "", fontSize = 15.sp, color = p.text)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        preview.points.forEachIndexed { i, pts ->
                            Column(
                                Modifier.weight(1f).background(p.card, RoundedCornerShape(16.dp)),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(game.names[i], Modifier.padding(top = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.sub)
                                Text(if (pts >= 0) "+$pts" else "$pts", fontSize = 26.sp, fontWeight = FontWeight.Black, color = playerColor(i))
                                Spacer(Modifier.height(6.dp))
                                Box(Modifier.fillMaxWidth().height(4.dp).background(playerColor(i), RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)))
                            }
                        }
                    }
                }
                CardBox {
                    SwitchRow(str.manualEntry, manualOn, emoji = "✍️") { on ->
                        if (on) preview.points.forEachIndexed { i, pt -> manual[i] = pt.toString() }
                        manualOn = on
                    }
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
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors(playerColor(i)),
                                textStyle = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 20.sp, color = p.text),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                val allTrumpsSide = combos.indexOfFirst { Combo.ALL_TRUMPS in it }
                if (allTrumpsSide >= 0) Banner("🏆", str.instantWinInfo(game.names[allTrumpsSide]), p.goSoft, p.go)
                if (redeal) Banner("🔄", str.redealInfo, p.redSoft, p.red)
                Spacer(Modifier.height(110.dp))
            }
        }
    }
    pickerFor?.let { side ->
        ComboPicker(
            title = "🃏 ${str.addCombination}: ${game.names[side]}",
            str = str,
            fourPlayers = game.sides == 2,
            onPick = { c -> combos[side].add(c); pickerFor = null },
            onDismiss = { pickerFor = null },
        )
    }
    if (confirmDelete && onDelete != null) {
        ConfirmDialog(
            emoji = "🗑️", title = str.deleteHand + "?", body = null, confirm = str.delete, dismiss = str.cancel, danger = true,
            onConfirm = { confirmDelete = false; onDelete() }, onDismiss = { confirmDelete = false },
        )
    }
}

/** A player's tile for "who played": gold with a crown that pops in when chosen. */
@Composable
private fun TakerTile(name: String, color: Color, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = palette
    val shape = RoundedCornerShape(18.dp)
    val crown by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium), label = "crown")
    Column(
        modifier
            .heightIn(min = 76.dp)
            .then(if (on) Modifier.shadow(8.dp, shape, ambientColor = p.crown, spotColor = p.crown) else Modifier)
            .bounceClick(shape, onClick = onClick)
            .background(if (on) Brush.verticalGradient(listOf(p.crownLight, p.crown)) else Brush.verticalGradient(listOf(p.card, p.card)))
            .border(2.5.dp, if (on) p.crownDeep else color.copy(alpha = 0.35f), shape)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("👑", fontSize = 18.sp, modifier = Modifier.graphicsLayer {
            val s = 0.6f + 0.4f * crown
            scaleX = s; scaleY = s; alpha = 0.18f + 0.82f * crown; rotationZ = (1f - crown) * -25f
        })
        Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Black, fontSize = 16.sp, color = if (on) Color(0xFF3B2800) else p.text)
    }
}

/** The double switch: grey and dashed when off, orange with a jumping flame when on. */
@Composable
private fun DoubleTile(text: String, x2: String, on: Boolean, onClick: () -> Unit) {
    val p = palette
    val shape = RoundedCornerShape(18.dp)
    val flame = remember { Animatable(1f) }
    LaunchedEffect(on) {
        if (on) {
            flame.snapTo(0.4f)
            flame.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessMediumLow))
        }
    }
    Row(
        Modifier.fillMaxWidth()
            .then(if (on) Modifier.shadow(8.dp, shape, ambientColor = p.dbl, spotColor = p.dbl) else Modifier)
            .bounceClick(shape, onClick = onClick)
            .background(if (on) Brush.linearGradient(listOf(p.dblLight, p.dblDeep)) else Brush.linearGradient(listOf(p.card, p.card)))
            .border(2.5.dp, if (on) p.dblDeep else p.dbl.copy(alpha = 0.45f), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🔥", fontSize = 26.sp, modifier = Modifier.graphicsLayer {
            scaleX = flame.value; scaleY = flame.value; alpha = if (on) 1f else 0.35f
        })
        Spacer(Modifier.width(12.dp))
        Text(text, Modifier.weight(1f), fontWeight = FontWeight.Black, fontSize = 16.sp, color = if (on) Color.White else p.text)
        Box(
            Modifier.width(58.dp).height(42.dp).background(if (on) Color.White else p.tool, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(x2, fontWeight = FontWeight.Black, fontSize = 22.sp, color = if (on) p.dblDeep else p.sub)
        }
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
    val p = palette
    Box(
        Modifier.padding(end = 6.dp).size(44.dp, 40.dp).bounceClick(RoundedCornerShape(10.dp), onClick = onClick).background(p.tool),
        contentAlignment = Alignment.Center,
    ) { Text("±", fontSize = 22.sp, fontWeight = FontWeight.Black, color = p.toolInk) }
}

/** A penalty for a mistake: each side's points typed as-is (can be minus), no 16 auto-fill, no rules. */
@Composable
private fun PenaltyScreen(
    game: Game,
    existing: Round?,
    onCancel: () -> Unit,
    onSave: (Round) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val str = LocalStrings.current
    val p = palette
    var confirmDelete by remember { mutableStateOf(false) }
    val values = remember {
        mutableStateListOf(*List(game.sides) { existing?.points?.getOrNull(it)?.takeIf { v -> v != 0 }?.toString() ?: "" }.toTypedArray())
    }
    Scaffold(
        containerColor = p.bg,
        topBar = {
            TopBar("⚠️ " + str.penalty, onCancel, titleColor = p.red) {
                if (onDelete != null) {
                    ToolPill(onClick = { confirmDelete = true }, danger = true, icon = {
                        Icon(Icons.Filled.Delete, str.deleteHand, tint = p.red, modifier = Modifier.size(20.dp))
                    })
                }
            }
        },
    ) { pad ->
        WithActionBar(pad, bar = {
            ActionBar {
                GoButton(str.save, { onSave(penaltyHand(values.map { it.toIntOrNull() ?: 0 })) }, Modifier.weight(1f), emoji = "💾", red = true)
            }
        }) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Banner("⚠️", str.penaltyHelp, p.redSoft, p.red)
                CardBox {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        game.names.forEachIndexed { i, name ->
                            OutlinedTextField(
                                value = values[i],
                                onValueChange = { v -> values[i] = signedInput(v, 4) },
                                label = { Text(name) },
                                leadingIcon = { Dot(playerColor(i), 12) },
                                placeholder = { Text("0") },
                                trailingIcon = { SignButton { values[i] = flipSign(values[i]) } },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors(playerColor(i)),
                                textStyle = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 26.sp, color = p.text),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(-10, -20).forEach { v ->
                        Box(
                            Modifier.heightIn(min = 46.dp).width(76.dp)
                                .bounceClick(RoundedCornerShape(14.dp)) {
                                    // Quick fill: first empty side gets the penalty.
                                    val i = values.indexOfFirst { it.isEmpty() }.takeIf { it >= 0 } ?: 0
                                    values[i] = v.toString()
                                }
                                .background(p.redSoft),
                            contentAlignment = Alignment.Center,
                        ) { Text("$v", fontWeight = FontWeight.Black, fontSize = 17.sp, color = p.red) }
                    }
                }
                Spacer(Modifier.height(110.dp))
            }
        }
    }
    if (confirmDelete && onDelete != null) {
        ConfirmDialog(
            emoji = "🗑️", title = str.deleteHand + "?", body = null, confirm = str.delete, dismiss = str.cancel, danger = true,
            onConfirm = { confirmDelete = false; onDelete() }, onDismiss = { confirmDelete = false },
        )
    }
}

/** Hides the bottom buttons while scrolling down; shows them on scrolling up or at the end of the list. */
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
