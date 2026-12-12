package ro.belot.score

import androidx.compose.runtime.staticCompositionLocalOf

/** All on-screen text, in Romanian and English. */
interface Strings {
    val appTitle: String
    val newGame: String
    val noGames: String
    val winnerIs: (String) -> String
    val inProgress: String
    val toTarget: (Int) -> String
    val deleteGameQ: String
    val delete: String
    val cancel: String
    val back: String
    val yes: String
    val no: String
    val save: String
    val howManyPlayers: String
    val threePlayers: String
    val fourPlayers: String
    val playerNames: String
    val teamNames: String
    val player: (Int) -> String
    val team: (Int) -> String
    val defaultTeams: List<String>
    val playTo: String
    val rules: String
    val tieHangsRule: String
    val startGame: String
    val gameTo: (Int) -> String
    val target: String
    val undoLastQ: String
    val newHand: String
    val left: (Int) -> String
    val won: (String) -> String
    val rematch: String
    val levelAboveTarget: String
    /** Old target minus 1 (100), new target (151). */
    val extendedTarget: (Int, Int) -> String
    val playDouble: String
    val doubleHelp: String
    val resDoubled: String
    val tagDouble: String
    val hangingInfo: (Int) -> String
    val emptyHands: String
    val tagManual: String
    val tagMade: String
    val tagInside: String
    val tagTie: String
    val tagHanging: (Int) -> String
    val hand: (Int) -> String
    val deleteHand: String
    val whoTook: String
    val nobody: String
    val handTotal: String
    val result: String
    val resNoTaker: String
    /** Taker's name, taker's total, best opponent's total. */
    val resMade: (String, Int, Int) -> String
    /** Taker, taker's total, who gets the points, their total, all points they get. */
    val resInside: (String, Int, String, Int, Int) -> String
    val resTie: (String) -> String
    val manualEntry: String
    val saveHand: String
    val language: String
    val and: String
    val cardPoints: String
    val combinations: String
    val tapToRemove: String
    val total: (Int) -> String
    val cardSum: (Int, Int) -> String
    val code: String
    val combo: (Combo) -> String get() = { c: Combo -> c.title.get(code) }
    val addCombination: String
    val onlyFor4: String
    val pointsLabel: (Int) -> String
    val redealInfo: String
    val redeal: String
    val instantWinInfo: (String) -> String
    val penalty: String
    val penaltyHelp: String
    val tagPenalty: String
    val outOfShort: (Int) -> String
    val playedOutOf: (Int, Int) -> String
    val bolt: String
    val boltHelp: String
    val boltInfo: (String, Int) -> String
}

object Ro : Strings {
    override val appTitle = "Belot – Scor"
    override val newGame = "Joc nou"
    override val noGames = "Niciun joc încă.\nApasă „Joc nou” ca să începi."
    override val winnerIs = { n: String -> "Câștigător: $n" }
    override val inProgress = "În desfășurare"
    override val toTarget = { t: Int -> "până la $t" }
    override val deleteGameQ = "Ștergi jocul?"
    override val delete = "Șterge"
    override val cancel = "Anulează"
    override val back = "Înapoi"
    override val yes = "Da"
    override val no = "Nu"
    override val save = "Salvează"
    override val howManyPlayers = "Câți jucători?"
    override val threePlayers = "3 jucători"
    override val fourPlayers = "4 jucători (2 echipe)"
    override val playerNames = "Nume jucători"
    override val teamNames = "Nume echipe"
    override val player = { i: Int -> "Jucător $i" }
    override val team = { i: Int -> "Echipa $i" }
    override val defaultTeams = listOf("Noi", "Voi")
    override val playTo = "Se joacă până la"
    override val rules = "Reguli"
    override val tieHangsRule = "La egalitate (litigiu), punctele celui care a luat rămân „agățate” și le ia câștigătorul mâinii următoare"
    override val startGame = "Începe jocul"
    override val gameTo = { t: Int -> "Joc până la $t" }
    override val target = "Țintă"
    override val undoLastQ = "Anulezi ultima mână?"
    override val newHand = "Mână nouă"
    override val left = { n: Int -> "mai are $n" }
    override val won = { n: String -> "🏆 A câștigat $n!" }
    override val rematch = "Revanșă (aceiași jucători)"
    override val levelAboveTarget = "Egalitate peste țintă – mai jucați o mână."
    override val extendedTarget = { a: Int, t: Int -> "Egalitate peste $a – jocul merge până la $t." }
    override val playDouble = "Se joacă dublu (×2)"
    override val doubleHelp = "Toate punctele mâinii se dublează la sfârșit. Dacă cel care a jucat are mai puțin, ia bolt, iar ceilalți iau toate punctele, dublate."
    override val resDoubled = "Joc dublu: punctele sunt dublate (×2)."
    override val tagDouble = "×2"
    override val hangingInfo = { p: Int -> "Puncte agățate (litigiu): $p – le ia câștigătorul mâinii următoare." }
    override val emptyHands = "Apasă „Mână nouă” după fiecare mână jucată."
    override val tagManual = "manual"
    override val tagMade = "a luat ✓"
    override val tagInside = "căzut ✗"
    override val tagTie = "litigiu"
    override val tagHanging = { p: Int -> "+$p agățate" }
    override val hand = { i: Int -> "Mâna $i" }
    override val deleteHand = "Șterge mâna"
    override val whoTook = "Cine a jucat mâna (a luat)?"
    override val nobody = "Nimeni"
    override val handTotal = "Puncte în mâna asta"
    override val result = "Rezultat"
    override val resNoTaker = "Nu e ales cine a luat – se trec punctele așa cum sunt."
    override val resMade = { n: String, a: Int, b: Int -> "$n are $a față de $b – a făcut." }
    override val resInside = { n: String, a: Int, to: String, b: Int, all: Int ->
        "$n are $a, $to are $b – $n e căzut și ia bolt. $to ia toate punctele ($all), cu cărțile și combinațiile ambelor părți."
    }
    override val resTie = { n: String -> "Litigiu – punctele lui $n rămân agățate." }
    override val manualEntry = "Scriu scorul manual (fără reguli)"
    override val saveHand = "Salvează mâna"
    override val language = "Limba"
    override val and = " și "
    override val cardPoints = "Puncte din cărți"
    override val combinations = "Combinații"
    override val tapToRemove = "Apasă pe o combinație ca s-o ștergi"
    override val total = { p: Int -> "Total: $p" }
    override val cardSum = { s: Int, t: Int -> "Puncte din cărți: $s / $t" }
    override val code = "ro"
    override val addCombination = "Adaugă combinație"
    override val onlyFor4 = "doar la 4"
    override val pointsLabel = { p: Int -> if (p == 1) "+1 punct" else "+$p puncte" }
    override val redealInfo = "Patru de 7: runda se anulează și cărțile se împart din nou. Mâna asta nu se salvează."
    override val redeal = "Anulează runda (se împarte din nou)"
    override val instantWinInfo = { n: String -> "Combinația Belot: $n câștigă jocul pe loc." }
    override val penalty = "Greșeală"
    override val penaltyHelp = "Scrie punctele exact cum sunt (poți pune minus cu ±). Nu se completează automat la 16 și nu se aplică reguli. Ex.: -10 și 0."
    override val tagPenalty = "greșeală"
    override val outOfShort = { p: Int -> "din $p" }
    override val playedOutOf = { t: Int, c: Int -> if (c == 0) "Mâna se joacă din $t" else "Mâna se joacă din $t (16 + $c combinații)" }
    override val bolt = "Bolt"
    override val boltHelp = "Cine a luat și e căzut primește bolt automat. Apasă pe un nume ca să dai sau să scoți boltul. La al 3-lea bolt: -10."
    override val boltInfo = { n: String, b: Int -> if (b >= 3) "$n: B$b → -10 puncte, boltul o ia de la capăt" else "$n: B$b" }
}

object En : Strings {
    override val appTitle = "Belot – Score"
    override val newGame = "New game"
    override val noGames = "No games yet.\nTap “New game” to start."
    override val winnerIs = { n: String -> "Winner: $n" }
    override val inProgress = "In progress"
    override val toTarget = { t: Int -> "to $t" }
    override val deleteGameQ = "Delete this game?"
    override val delete = "Delete"
    override val cancel = "Cancel"
    override val back = "Back"
    override val yes = "Yes"
    override val no = "No"
    override val save = "Save"
    override val howManyPlayers = "How many players?"
    override val threePlayers = "3 players"
    override val fourPlayers = "4 players (2 teams)"
    override val playerNames = "Player names"
    override val teamNames = "Team names"
    override val player = { i: Int -> "Player $i" }
    override val team = { i: Int -> "Team $i" }
    override val defaultTeams = listOf("Us", "Them")
    override val playTo = "Play to"
    override val rules = "Rules"
    override val tieHangsRule = "On a tie, the taker's points are held and go to the winner of the next hand"
    override val startGame = "Start game"
    override val gameTo = { t: Int -> "Game to $t" }
    override val target = "Target"
    override val undoLastQ = "Undo the last hand?"
    override val newHand = "New hand"
    override val left = { n: Int -> "$n to go" }
    override val won = { n: String -> "🏆 $n wins!" }
    override val rematch = "Rematch (same players)"
    override val levelAboveTarget = "Level above the target – play another hand."
    override val extendedTarget = { a: Int, t: Int -> "Level above $a – the game now goes to $t." }
    override val playDouble = "Played double (×2)"
    override val doubleHelp = "All the hand's points are doubled at the end. If the side that played has less, they get a bolt and the others take all the points, doubled."
    override val resDoubled = "Double game: the points are doubled (×2)."
    override val tagDouble = "×2"
    override val hangingInfo = { p: Int -> "Held points (tie): $p – they go to the winner of the next hand." }
    override val emptyHands = "Tap “New hand” after each hand you play."
    override val tagManual = "manual"
    override val tagMade = "made ✓"
    override val tagInside = "inside ✗"
    override val tagTie = "tie"
    override val tagHanging = { p: Int -> "+$p held" }
    override val hand = { i: Int -> "Hand $i" }
    override val deleteHand = "Delete hand"
    override val whoTook = "Who played the hand (took the contract)?"
    override val nobody = "Nobody"
    override val handTotal = "Points this hand"
    override val result = "Result"
    override val resNoTaker = "No taker chosen – points are written as typed."
    override val resMade = { n: String, a: Int, b: Int -> "$n has $a against $b – made it." }
    override val resInside = { n: String, a: Int, to: String, b: Int, all: Int ->
        "$n has $a, $to has $b – $n is inside and gets a bolt. $to gets all the points ($all), cards and combinations of both sides."
    }
    override val resTie = { n: String -> "Tie – $n's points are held." }
    override val manualEntry = "Type the score by hand (no rules)"
    override val saveHand = "Save hand"
    override val language = "Language"
    override val and = " and "
    override val cardPoints = "Card points"
    override val combinations = "Combinations"
    override val tapToRemove = "Tap a combination to remove it"
    override val total = { p: Int -> "Total: $p" }
    override val cardSum = { s: Int, t: Int -> "Card points: $s / $t" }
    override val code = "en"
    override val addCombination = "Add combination"
    override val onlyFor4 = "4 players only"
    override val pointsLabel = { p: Int -> if (p == 1) "+1 point" else "+$p points" }
    override val redealInfo = "Four 7s: the hand is cancelled and dealt again. This hand won't be saved."
    override val redeal = "Cancel the hand (deal again)"
    override val instantWinInfo = { n: String -> "Belot combination: $n wins the game at once." }
    override val penalty = "Penalty"
    override val penaltyHelp = "Type the points exactly as they are (use ± for minus). Nothing is auto-completed to 16 and no rules apply. E.g. -10 and 0."
    override val tagPenalty = "penalty"
    override val outOfShort = { p: Int -> "of $p" }
    override val playedOutOf = { t: Int, c: Int -> if (c == 0) "This hand is played out of $t" else "This hand is played out of $t (16 + $c in combinations)" }
    override val bolt = "Bolt"
    override val boltHelp = "A taker who falls inside gets a bolt automatically. Tap a name to give or remove a bolt. On the 3rd bolt: -10."
    override val boltInfo = { n: String, b: Int -> if (b >= 3) "$n: B$b → -10 points, bolts start over" else "$n: B$b" }
}

object Ru : Strings {
    override val appTitle = "Белот – Счёт"
    override val newGame = "Новая игра"
    override val noGames = "Игр пока нет.\nНажмите «Новая игра», чтобы начать."
    override val winnerIs = { n: String -> "Победитель: $n" }
    override val inProgress = "Идёт игра"
    override val toTarget = { t: Int -> "до $t" }
    override val deleteGameQ = "Удалить игру?"
    override val delete = "Удалить"
    override val cancel = "Отмена"
    override val back = "Назад"
    override val yes = "Да"
    override val no = "Нет"
    override val save = "Сохранить"
    override val howManyPlayers = "Сколько игроков?"
    override val threePlayers = "3 игрока"
    override val fourPlayers = "4 игрока (2 команды)"
    override val playerNames = "Имена игроков"
    override val teamNames = "Названия команд"
    override val player = { i: Int -> "Игрок $i" }
    override val team = { i: Int -> "Команда $i" }
    override val defaultTeams = listOf("Мы", "Вы")
    override val playTo = "Играем до"
    override val rules = "Правила"
    override val tieHangsRule = "При равенстве очки взявшего «висят» и достаются победителю следующей раздачи"
    override val startGame = "Начать игру"
    override val gameTo = { t: Int -> "Игра до $t" }
    override val target = "Цель"
    override val undoLastQ = "Отменить последнюю раздачу?"
    override val newHand = "Новая раздача"
    override val left = { n: Int -> "осталось $n" }
    override val won = { n: String -> "🏆 Победил(а) $n!" }
    override val rematch = "Реванш (те же игроки)"
    override val levelAboveTarget = "Равенство выше цели – сыграйте ещё одну раздачу."
    override val extendedTarget = { a: Int, t: Int -> "Равенство выше $a – игра идёт до $t." }
    override val playDouble = "Играется вдвойне (×2)"
    override val doubleHelp = "Все очки раздачи в конце удваиваются. Если у игравших меньше, они получают болт, а другие забирают все очки, удвоенные."
    override val resDoubled = "Двойная игра: очки удвоены (×2)."
    override val tagDouble = "×2"
    override val hangingInfo = { p: Int -> "Висящие очки (равенство): $p – их получит победитель следующей раздачи." }
    override val emptyHands = "Нажимайте «Новая раздача» после каждой сыгранной раздачи."
    override val tagManual = "вручную"
    override val tagMade = "взял ✓"
    override val tagInside = "внутри ✗"
    override val tagTie = "равенство"
    override val tagHanging = { p: Int -> "+$p висящих" }
    override val hand = { i: Int -> "Раздача $i" }
    override val deleteHand = "Удалить раздачу"
    override val whoTook = "Кто играл раздачу (взял)?"
    override val nobody = "Никто"
    override val handTotal = "Очки за раздачу"
    override val result = "Результат"
    override val resNoTaker = "Не выбрано, кто взял – очки записываются как есть."
    override val resMade = { n: String, a: Int, b: Int -> "У $n $a против $b – выполнил(а)." }
    override val resInside = { n: String, a: Int, to: String, b: Int, all: Int ->
        "У $n $a, у $to $b – $n внутри и получает болт. $to получает все очки ($all): карты и комбинации обеих сторон."
    }
    override val resTie = { n: String -> "Равенство – очки $n висят." }
    override val manualEntry = "Ввести счёт вручную (без правил)"
    override val saveHand = "Сохранить раздачу"
    override val language = "Язык"
    override val and = " и "
    override val cardPoints = "Очки за карты"
    override val combinations = "Комбинации"
    override val tapToRemove = "Нажмите на комбинацию, чтобы удалить её"
    override val total = { p: Int -> "Всего: $p" }
    override val cardSum = { s: Int, t: Int -> "Очки за карты: $s / $t" }
    override val code = "ru"
    override val addCombination = "Добавить комбинацию"
    override val onlyFor4 = "только на 4"
    override val pointsLabel = { p: Int -> "+$p очк." }
    override val redealInfo = "Четыре семёрки: раздача отменяется, карты сдаются заново. Эта раздача не сохраняется."
    override val redeal = "Отменить раздачу (сдать заново)"
    override val instantWinInfo = { n: String -> "Комбинация Белот: $n сразу выигрывает игру." }
    override val penalty = "Штраф"
    override val penaltyHelp = "Введите очки точно как есть (минус – кнопкой ±). Ничего не дополняется до 16, правила не применяются. Напр.: -10 и 0."
    override val tagPenalty = "штраф"
    override val outOfShort = { p: Int -> "из $p" }
    override val playedOutOf = { t: Int, c: Int -> if (c == 0) "Раздача играется из $t" else "Раздача играется из $t (16 + $c за комбинации)" }
    override val bolt = "Болт"
    override val boltHelp = "Взявший, который остался внутри, получает болт автоматически. Нажмите на имя, чтобы дать или убрать болт. На 3-м болте: -10."
    override val boltInfo = { n: String, b: Int -> if (b >= 3) "$n: B$b → -10 очков, болты с начала" else "$n: B$b" }
}

val LocalStrings = staticCompositionLocalOf<Strings> { Ro }
