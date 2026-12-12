package ro.belot.score

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.NightMode
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pictures of each screen, for checking the look. Skipped in normal test runs;
 * `./gradlew recordPaparazziDebug -Pscreenshots=1` writes them to app/src/test/snapshots/images.
 */
abstract class ScreensBase(night: Boolean) {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(nightMode = if (night) NightMode.NIGHT else NightMode.NOTNIGHT),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    @Before
    fun onlyWhenAsked() = assumeTrue(System.getProperty("screenshots").orEmpty().isNotEmpty())

    private val rules = Rules(target = 101)
    private val three = Game(
        1_765_500_000_000L, listOf("Ion", "Maria", "Vasile"), rules,
        listOf(
            handFrom(listOf(8, 5, 3), listOf(listOf(Combo.TERTA), emptyList(), emptyList()), 0),
            handFrom(listOf(3, 10, 3), listOf(emptyList(), listOf(Combo.BELOT), emptyList()), 1, doubled = true),
            handFrom(listOf(4, 6, 6), listOf(emptyList(), emptyList(), emptyList()), 2),
            handFrom(listOf(10, 4, 2), listOf(listOf(Combo.CINQUANTE), emptyList(), emptyList()), 0),
            penaltyHand(listOf(0, -10, 0)),
        ),
    )
    private val teams = Game(
        1_765_400_000_000L, listOf("Noi", "Voi"), rules,
        List(12) { handFrom(listOf(9, 7), listOf(emptyList(), emptyList()), 0) },
    )

    private fun shot(content: @Composable () -> Unit) = paparazzi.snapshot {
        BelotTheme { CompositionLocalProvider(LocalStrings provides Ro) { content() } }
    }

    @Test fun home() = shot { HomeScreen(listOf(teams, three), {}, {}, {}, "ro", {}) }

    @Test fun newGame() = shot { NewGameScreen(listOf("Ion", "Maria", "Vasile"), {}, { _, _ -> }) }

    @Test fun game() = shot { GameScreen(three, {}, {}, {}, {}, {}, {}, {}) }

    @Test fun winner() = shot { GameScreen(teams, {}, {}, {}, {}, {}, {}, {}) }

    @Test fun hand() = shot {
        val r = handFrom(listOf(4, 9, 3), listOf(emptyList(), listOf(Combo.TERTA), emptyList()), 1, doubled = true)
        RoundScreen(three.copy(rounds = three.rounds + r), r, 6, false, {}, {}, {})
    }

    @Test fun penalty() = shot { RoundScreen(three, null, 6, true, {}, {}, null) }
}

class ScreensLight : ScreensBase(night = false)
class ScreensDark : ScreensBase(night = true)
