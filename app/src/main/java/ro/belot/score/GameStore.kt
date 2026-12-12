package ro.belot.score

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Game(
    val id: Long,
    val names: List<String>,
    val rules: Rules,
    val rounds: List<Round> = emptyList(),
) {
    val sides: Int get() = names.size
    val results: List<RoundResult> get() = scoreGame(rounds, rules)
    val totals: List<Int> get() = totals(results, sides)
    /** The target now: 151 once the leaders were level above 100. */
    val target: Int get() = currentTarget(results, sides, rules.target)
    val winner: Int? get() = gameWinner(rounds, totals, target)
}

/** Saves the games on the phone so nothing is lost if the app is closed. */
class GameStore(context: Context) {
    private val prefs = context.getSharedPreferences("belot", Context.MODE_PRIVATE)

    var language: String
        get() = prefs.getString("lang", "ro") ?: "ro"
        set(v) = prefs.edit().putString("lang", v).apply()

    fun load(): List<Game> {
        val raw = prefs.getString("games", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { gameFromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(games: List<Game>) {
        val arr = JSONArray()
        games.forEach { arr.put(gameToJson(it)) }
        prefs.edit().putString("games", arr.toString()).apply()
    }

    private fun gameToJson(g: Game) = JSONObject().apply {
        put("id", g.id)
        put("names", JSONArray(g.names))
        put("target", g.rules.target)
        put("tieHangs", g.rules.tieHangs)
        put("rounds", JSONArray().apply {
            g.rounds.forEach { r ->
                put(JSONObject().apply {
                    put("taker", r.taker ?: -1)
                    put("points", JSONArray(r.points))
                    r.cards?.let { put("cards", JSONArray(it)) }
                    if (r.penalty) put("penalty", true)
                    if (r.doubled) put("doubled", true)
                    r.bolts?.let { put("bolts", JSONArray(it)) }
                    put("combos", JSONArray().apply {
                        r.combos.forEach { side -> put(JSONArray(side.map { it.name })) }
                    })
                    r.manual?.let { put("manual", JSONArray(it)) }
                })
            }
        })
    }

    private fun gameFromJson(o: JSONObject): Game {
        val names = o.getJSONArray("names").let { a -> (0 until a.length()).map { a.getString(it) } }
        val rules = Rules(
            target = o.optInt("target", 101),
            tieHangs = o.optBoolean("tieHangs", true),
        )
        val ra = o.getJSONArray("rounds")
        val rounds = (0 until ra.length()).map { i ->
            val r = ra.getJSONObject(i)
            val pa = r.getJSONArray("points")
            Round(
                points = (0 until pa.length()).map { pa.getInt(it) },
                taker = r.getInt("taker").takeIf { it >= 0 },
                manual = r.optJSONArray("manual")?.let { m -> (0 until m.length()).map { m.getInt(it) } },
                penalty = r.optBoolean("penalty", false),
                doubled = r.optBoolean("doubled", false),
                bolts = r.optJSONArray("bolts")?.let { b -> (0 until b.length()).map { b.getInt(it) } },
                cards = r.optJSONArray("cards")?.let { c -> (0 until c.length()).map { c.getInt(it) } },
                combos = r.optJSONArray("combos")?.let { ca ->
                    (0 until ca.length()).map { j ->
                        val side = ca.getJSONArray(j)
                        (0 until side.length()).mapNotNull { k ->
                            Combo.entries.firstOrNull { it.name == side.getString(k) }
                        }
                    }
                } ?: emptyList(),
            )
        }
        return Game(o.getLong("id"), names, rules, rounds)
    }
}
