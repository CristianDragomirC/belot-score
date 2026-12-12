package ro.belot.score

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

sealed interface Screen {
    data object Home : Screen
    data object NewGame : Screen
    data class Play(val gameId: Long) : Screen
    data class EditRound(val gameId: Long, val index: Int?, val penalty: Boolean = false) : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = GameStore(applicationContext)
        setContent {
            BelotTheme { App(store) }
        }
    }
}

@Composable
fun BelotTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = p.go, onPrimary = Color.White, secondary = p.crownDeep, error = p.red, errorContainer = p.redSoft,
            background = p.bg, onBackground = p.text, surface = p.bg, onSurface = p.text,
            surfaceVariant = p.card, onSurfaceVariant = p.sub, surfaceContainerHigh = p.card, surfaceContainerHighest = p.card,
        )
    } else {
        lightColorScheme(
            primary = p.go, onPrimary = Color.White, secondary = p.crownDeep, error = p.red, errorContainer = p.redSoft,
            background = p.bg, onBackground = p.text, surface = p.bg, onSurface = p.text,
            surfaceVariant = p.card, onSurfaceVariant = p.sub, surfaceContainerHigh = p.card, surfaceContainerHighest = p.card,
        )
    }
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = BelotTypography, content = content)
    }
}

@Composable
fun App(store: GameStore) {
    var games by remember { mutableStateOf(store.load()) }
    var lang by remember { mutableStateOf(store.language) }
    var screen by remember {
        mutableStateOf<Screen>(
            games.lastOrNull()?.takeIf { it.winner == null }?.let { Screen.Play(it.id) } ?: Screen.Home
        )
    }

    fun update(newGames: List<Game>) {
        games = newGames
        store.save(newGames)
    }

    fun replace(game: Game) = update(games.map { if (it.id == game.id) game else it })

    CompositionLocalProvider(LocalStrings provides when (lang) { "en" -> En; "ru" -> Ru; else -> Ro }) {
    when (val s = screen) {
        Screen.Home -> HomeScreen(
            games = games,
            onNewGame = { screen = Screen.NewGame },
            onOpen = { screen = Screen.Play(it.id) },
            onDelete = { g -> update(games.filter { it.id != g.id }) },
            language = lang,
            onLanguage = { lang = it; store.language = it },
        )

        Screen.NewGame -> {
            BackHandler { screen = Screen.Home }
            NewGameScreen(
                lastNames = games.lastOrNull()?.names,
                onBack = { screen = Screen.Home },
                onStart = { names, rules ->
                    val g = Game(System.currentTimeMillis(), names, rules)
                    update(games + g)
                    screen = Screen.Play(g.id)
                },
            )
        }

        is Screen.Play -> {
            val game = games.firstOrNull { it.id == s.gameId }
            if (game == null) {
                screen = Screen.Home
            } else {
                BackHandler { screen = Screen.Home }
                GameScreen(
                    game = game,
                    onBack = { screen = Screen.Home },
                    onAddRound = { screen = Screen.EditRound(game.id, null) },
                    onAddPenalty = { screen = Screen.EditRound(game.id, null, penalty = true) },
                    onEditRound = { screen = Screen.EditRound(game.id, it) },
                    onUndo = { replace(game.copy(rounds = game.rounds.dropLast(1))) },
                    onChangeTarget = { t -> replace(game.copy(rules = game.rules.copy(target = t))) },
                    onRematch = {
                        val g = Game(System.currentTimeMillis(), game.names, game.rules)
                        update(games + g)
                        screen = Screen.Play(g.id)
                    },
                )
            }
        }

        is Screen.EditRound -> {
            val game = games.firstOrNull { it.id == s.gameId }
            if (game == null) {
                screen = Screen.Home
            } else {
                val back = { screen = Screen.Play(game.id) }
                BackHandler { back() }
                RoundScreen(
                    game = game,
                    existing = s.index?.let { game.rounds.getOrNull(it) },
                    roundNumber = (s.index ?: game.rounds.size) + 1,
                    penalty = s.penalty || (s.index?.let { game.rounds.getOrNull(it)?.penalty } ?: false),
                    onCancel = back,
                    onSave = { round ->
                        val rounds = game.rounds.toMutableList()
                        if (s.index == null) rounds.add(round) else rounds[s.index] = round
                        replace(game.copy(rounds = rounds))
                        back()
                    },
                    onDelete = s.index?.let { idx ->
                        {
                            replace(game.copy(rounds = game.rounds.filterIndexed { i, _ -> i != idx }))
                            back()
                        }
                    },
                )
            }
        }
    }
}
}
