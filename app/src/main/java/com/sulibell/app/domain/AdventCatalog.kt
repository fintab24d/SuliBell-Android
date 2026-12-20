package com.sulibell.app.domain

import androidx.compose.ui.graphics.Color
import com.sulibell.app.data.SuliBellThemeId
import java.time.LocalDate

data class AdventDoorItem(
    val day: Int,
    val date: String,
    val shortDate: String,
    val icon: String,
    val category: String,
    val title: String,
    val body: String,
    val themeToApply: SuliBellThemeId? = null
)

data class VibeOptionItem(
    val id: String,
    val emoji: String,
    val label: String,
    val color: Color
)

object AdventCatalog {
    private val adventSundayDates = listOf(
        LocalDate.of(2026, 11, 29),
        LocalDate.of(2026, 12, 6),
        LocalDate.of(2026, 12, 13),
        LocalDate.of(2026, 12, 20)
    )

    fun litAdventCandles(today: LocalDate): Int =
        adventSundayDates.count { !today.isBefore(it) }

    val STANDARD_VIBES = listOf(
        VibeOptionItem("fire", "🔥", "Pörgés", Color(0xFFFF4FC3)),
        VibeOptionItem("party", "🎉", "Szünet!", Color(0xFF39FF7A)),
        VibeOptionItem("sleep", "😴", "Álmos", Color(0xFF8A5CFF)),
        VibeOptionItem("mind", "🤯", "Kemény", Color(0xFFFFB02E)),
        VibeOptionItem("coffee", "☕", "Kávét!", Color(0xFF2DE2FF)),
        VibeOptionItem("love", "❤️", "Szuper", Color(0xFFFF4F6A))
    )

    val CHRISTMAS_VIBES = listOf(
        VibeOptionItem("fire", "🎄", "Ünnepi", Color(0xFF2ECC71)),
        VibeOptionItem("party", "🎁", "Szünet!", Color(0xFFE63946)),
        VibeOptionItem("sleep", "❄️", "Fázom", Color(0xFF7DD3FC)),
        VibeOptionItem("mind", "🎅", "Mikulás", Color(0xFFFF4D6D)),
        VibeOptionItem("coffee", "☕", "Forró csoki", Color(0xFFFFD166)),
        VibeOptionItem("love", "⭐", "Varázs", Color(0xFFFBBF24))
    )

    val DOORS = listOf(
        AdventDoorItem(1, "2026-11-29", "Nov. 29.", "❄️", "1. Adventi vasárnap • Effekt", "Hóesés háttéreffekt", "Meggyulladt az 1. adventi gyertya! Kapcsold be a téli hóesés effektet a Beállításokban."),
        AdventDoorItem(2, "2026-11-30", "Nov. 30.", "📝", "Tanár-kompatibilis kifogás", "A fagyos házi esete", "„Tanárnő, a füzetem sajnos beleesett a reggeli dérbe, és szó szerint befagyott rajta a házi — de mire kiolvad, meglesz!”"),
        AdventDoorItem(3, "2026-12-01", "Dec. 1.", "🛷", "Ünnepi meglepetés", "Száncsengő hangulat", "Üdv decemberben! A Száncsengő dallama már csak a szünetre vár."),
        AdventDoorItem(4, "2026-12-02", "Dec. 2.", "🔮", "Ünnepi diák-jóslat", "Röpdolgozat-védelem", "A téli csillagállás szerint a héten egy váratlan felelés elkerül — vagy pont az a kérdés jön szembe, amit utoljára átfutottál a buszon!"),
        AdventDoorItem(5, "2026-12-03", "Dec. 3.", "🤝", "Szüneti mini-kihívás", "Jófejség-küldetés", "Kívánj mosolyogva szép napot egy olyan osztálytársadnak vagy tanárnak, akivel ritkábban szoktál beszélni!"),
        AdventDoorItem(6, "2026-12-04", "Dec. 4.", "🦌", "Tanár-kompatibilis kifogás", "Rudolf volt a tettes", "„A kutyám helyett ma reggel egy eltévedt rénszarvas kóstolt bele a munkafüzetembe — a megoldásokat szerencsére fejben még elmentettem!”"),
        AdventDoorItem(7, "2026-12-05", "Dec. 5.", "🥾", "Mikulás-előesti jóslat", "Csizmapucolós szerencse", "Ha ma este rendet raksz a táskádban, holnap dupla adag szerencse jár az iskolában — és talán csoki is!"),
        AdventDoorItem(8, "2026-12-06", "Dec. 6.", "🎅", "Mikulás • 2. Adventi vasárnap", "Mikulás keret feloldva!", "Boldog Mikulást! Meggyulladt a 2. adventi gyertya, és ragyog a piros-arany Mikulás keret a visszaszámláló körül!"),
        AdventDoorItem(9, "2026-12-07", "Dec. 7.", "✊", "Szüneti mini-kihívás", "Offline 5 perc", "A mai nagyszünetben tedd le 5 percre a telefont, és tartsatok egy villám kő-papír-olló bajnokságot!"),
        AdventDoorItem(10, "2026-12-08", "Dec. 8.", "🐍", "Ünnepi játékbőr", "Karácsonyi hangulat", "Piros-fehér cukorpálca-sáv és téli fenyőpálya várja a visszaszámlálót!"),
        AdventDoorItem(11, "2026-12-09", "Dec. 9.", "⏰", "Tanár-kompatibilis kifogás", "Téli akksi-szindróma", "„Tanár úr, nem én aludtam el — a telefonom akkumulátora a hideg miatt hirtelen téli álmot aludt!”"),
        AdventDoorItem(12, "2026-12-10", "Dec. 10.", "🌌", "Új színpaletta", "Északi fény (Aurora) téma", "Sarkvidéki csoda! Próbáld ki az Északi fény színpalettát smaragdzöld, jégkék és aurora-lila ragyogással!", themeToApply = SuliBellThemeId.AURORA),
        AdventDoorItem(13, "2026-12-11", "Dec. 11.", "✨", "Ünnepi diák-jóslat", "A rejtett bónuszpont", "Egy közelgő dolgozat barátibb lesz, mint amire számítasz — csak a végén még egyszer olvasd át a számolásokat!"),
        AdventDoorItem(14, "2026-12-12", "Dec. 12.", "🕹️", "Retro ünnep", "8-bites Jingle Bells", "Retro karácsony! A téli zenelistában már várnak a karácsonyi slágerek is a Zenegépben."),
        AdventDoorItem(15, "2026-12-13", "Dec. 13.", "🕯️", "Luca napja • 3. Adventi vasárnap", "Luca-napi kihívás", "Meggyulladt a 3., rózsaszín örömgyertya! Írj fel egyetlen elmaradt dolgot, amit a téli szünet előtt biztosan kipipálsz!"),
        AdventDoorItem(16, "2026-12-14", "Dec. 14.", "☁️", "Tanár-kompatibilis kifogás", "Hófelhőben ragadt beadandó", "„Feltöltöttem a házit a felhőbe, de a tél miatt hófelhő lett belőle és elfújta a szél — amint kitisztul a Wi-Fi, küldöm!”"),
        AdventDoorItem(17, "2026-12-15", "Dec. 15.", "🍪", "Új színpaletta", "Mézeskalács téma", "Illatos, meleg ünnepi hangulat! Próbáld ki a Mézeskalács színpalettát fahéjbarna és mézes arany színekkel!", themeToApply = SuliBellThemeId.GINGERBREAD),
        AdventDoorItem(18, "2026-12-16", "Dec. 16.", "🚀", "Ünnepi diák-jóslat", "Már csak két lépés a szünet!", "A legutolsó órától tartasz a legjobban, mégis az fog elrepülni a leggyorsabban — a téli szünet már karnyújtásnyira van!"),
        AdventDoorItem(19, "2026-12-17", "Dec. 17.", "🔔", "Ünnepi csengő", "Ho-ho-ho! Ünnepi finálé", "Holnap az utolsó tanítási nap! Hangolódj az ünnepre a szüneti zenegéppel!"),
        AdventDoorItem(20, "2026-12-18", "Dec. 18.", "🎉", "Téli szünet előtti kihívás", "Év végi pacsi-kör", "Elérkezett december 18.! Adj egy őszinte év végi dicséretet vagy nagy pacsit a padtársadnak!"),
        AdventDoorItem(21, "2026-12-19", "Dec. 19.", "🛌", "Szüneti kifogás", "Agy-defragmentálás", "„Nem azért alszom még délben, mert lusta vagyok — hanem mert az agyam kötelező téli rendszerfrissítést futtat!”"),
        AdventDoorItem(22, "2026-12-20", "Dec. 20.", "🌟", "4. Adventi vasárnap • Jóslat", "Mind a 4 gyertya ég!", "Teljes fényben ragyog az adventi koszorú! Az ünnepek alatt egy váratlan jó hír vagy emlékezetes pillanat vár rád."),
        AdventDoorItem(23, "2026-12-21", "Dec. 21.", "☕", "Téli napforduló kihívás", "Forró csoki & chill", "Készíts egy bögre forró teát vagy kakaót, és tarts legalább 1 óra teljesen rohanásmentes pihenőt!"),
        AdventDoorItem(24, "2026-12-22", "Dec. 22.", "🍪", "Ünnepi kifogás", "Szigorú minőségellenőrzés", "„Nem én ettem meg a fél tepsi mézeskalácsot! Csak tudományos mintavételt végeztem, hogy tökéletes-e szentestére!”"),
        AdventDoorItem(25, "2026-12-23", "Dec. 23.", "🌠", "Szenteste előtti jóslat", "A holnapi varázslat", "Már csak egyet kell aludni! A legjobb ajándék az a nyugalom, hogy egy darabig nem szól a reggeli ébresztő."),
        AdventDoorItem(26, "2026-12-24", "Dec. 24.", "🏆", "Szenteste • Főnyeremény", "SuliBell Téli Túlélő 2026", "Gratulálunk, végigcsináltad a téli hajrát! Békés, boldog karácsonyt kíván a SuliBell!")
    )
}
