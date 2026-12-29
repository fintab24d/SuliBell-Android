package com.sulibell.app.domain

import com.sulibell.app.data.AnnouncementRowDto
import com.sulibell.app.data.SupabaseProvider
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

data class RadioTrackItem(
    val title: String,
    val ytId: String,
    val artist: String = "",
    val tier: String = "core"
)

object RadioCatalog {
    private const val RADIO_PREFIX = "__RADIO__:"
    private val ytIdRegex = Regex("""^[\w-]{11}$""")

    /** Állandó kedvencek (18 dal) — egyezik a webes CORE_RADIO_TRACKS listával. */
    val CORE_RADIO_TRACKS: List<RadioTrackItem> = listOf(
        RadioTrackItem("Bagossy Brothers Company – Olyan Ő", "lEU011dGjbk", "Bagossy Brothers Company", "core"),
        RadioTrackItem("Follow The Flow – Nem tudja senki", "lLZ-sHGcgjo", "Follow The Flow", "core"),
        RadioTrackItem("Halott Pénz – Valami van a levegőben", "ArTbyFQpQ_8", "Halott Pénz", "core"),
        RadioTrackItem("Wellhello – Rakpart", "KoViCHyvZLk", "Wellhello", "core"),
        RadioTrackItem("VALMAR ft. Szikora Robi – Úristen", "HOF3PYjKxm0", "VALMAR", "core"),
        RadioTrackItem("Punnany Massif – Élvezd", "UrGS9EARHRc", "Punnany Massif", "core"),
        RadioTrackItem("Azahriah – Introvertált dal", "L99hpL5rLrs", "Azahriah", "core"),
        RadioTrackItem("Carson Coma – Pók", "1CLqEgTHrDM", "Carson Coma", "core"),
        RadioTrackItem("Rúzsa Magdi – Április", "cu7ft2Z2v3c", "Rúzsa Magdi", "core"),
        RadioTrackItem("Azahriah – 3korty (Clean Version)", "rPDhFKvTO7o", "Azahriah", "core"),
        RadioTrackItem("4S Street – Mesélek a bornak", "0ElyzQ5TeCA", "4S Street", "core"),
        RadioTrackItem("Republic – Szállj el kismadár", "2LkUu85JLAc", "Republic", "core"),
        RadioTrackItem("Neoton Família – Santa Maria", "DjRD1qmUkCw", "Neoton Família", "core"),
        RadioTrackItem("The Weeknd – Blinding Lights", "fHI8X4OXluQ", "The Weeknd", "core"),
        RadioTrackItem("Avicii – Wake Me Up", "IcrbM1l_BoI", "Avicii", "core"),
        RadioTrackItem("Imagine Dragons – Believer", "7wtfhZwyrcc", "Imagine Dragons", "core"),
        RadioTrackItem("Harry Styles – As It Was", "H5v3kku4y6Q", "Harry Styles", "core"),
        RadioTrackItem("OneRepublic – Counting Stars", "hT_nvWreIhg", "OneRepublic", "core")
    )

    /** Rotálódó katalógus (68 dal) — egyezik a webes ROTATING_RADIO_TRACKS listával. */
    val ROTATING_RADIO_TRACKS: List<RadioTrackItem> = listOf(
        RadioTrackItem("Bagossy Brothers Company – Visszajövök", "Qjmj9aNqgG8", "Bagossy Brothers Company", "daily"),
        RadioTrackItem("Bagossy Brothers Company – Van ez a hely", "ioPj_ziafQU", "Bagossy Brothers Company", "daily"),
        RadioTrackItem("Bagossy Brothers Company – Csillag az égen", "0aNyq38AfYI", "Bagossy Brothers Company", "daily"),
        RadioTrackItem("Follow The Flow – Maradok távol", "gcCiQXlNJh4", "Follow The Flow", "daily"),
        RadioTrackItem("Follow The Flow – Szélcsend", "5TuxKvorZOQ", "Follow The Flow", "daily"),
        RadioTrackItem("Halott Pénz – Darabokra törted a szívem", "yNnFGRXayS0", "Halott Pénz", "daily"),
        RadioTrackItem("Halott Pénz – Élnünk kellett volna", "xRGNzR34FKU", "Halott Pénz", "daily"),
        RadioTrackItem("Halott Pénz – Amikor feladnád", "avtsc6j0gns", "Halott Pénz", "daily"),
        RadioTrackItem("Wellhello – Apuveddmeg", "gDAQ5hUUzRo", "Wellhello", "daily"),
        RadioTrackItem("Wellhello – Sokszor volt már így", "l5RjTu7l3zs", "Wellhello", "daily"),
        RadioTrackItem("DESH – Kukásautó", "NT1wMengxQc", "DESH", "daily"),
        RadioTrackItem("Majka – Mindenki táncol /90'/", "WfDdGWfVu0E", "Majka", "daily"),
        RadioTrackItem("Horváth Tamás – Meggyfa", "t58r0WXHQ5s", "Horváth Tamás", "daily"),
        RadioTrackItem("Paulina – Ajándék", "HVKLblxNpWI", "Paulina", "daily"),
        RadioTrackItem("Carson Coma – Immunissá válunk", "4QSOTN45h_M", "Carson Coma", "daily"),
        RadioTrackItem("Carson Coma – Kék Hullám Kemping", "GN5FNPdfBmk", "Carson Coma", "daily"),
        RadioTrackItem("Kowalsky meg a Vega – Amilyen hülye vagy, én úgy szeretlek", "WA8j_b5WTys", "Kowalsky meg a Vega", "daily"),
        RadioTrackItem("Kowalsky meg a Vega – Mit mondjak még", "VBDbbgUIE0I", "Kowalsky meg a Vega", "daily"),
        RadioTrackItem("ByeAlex és a Slepp – Még mindig...", "i8H1RqLoWwA", "ByeAlex és a Slepp", "daily"),
        RadioTrackItem("ByeAlex – Kedvesem", "cBOmcnHMJ3E", "ByeAlex", "daily"),
        RadioTrackItem("Ákos – Ilyenek voltunk", "URbYei513Y0", "Ákos", "daily"),
        RadioTrackItem("Margaret Island – Eső", "TNEJm6EoGCY", "Margaret Island", "daily"),
        RadioTrackItem("Margaret Island – Veled minden", "Qe8I8Ovir7g", "Margaret Island", "daily"),
        RadioTrackItem("Honeybeast – A legnagyobb hős", "0ShzHUq_ejI", "Honeybeast", "daily"),
        RadioTrackItem("Honeybeast – Bódottá", "nsbPs5_V9os", "Honeybeast", "daily"),
        RadioTrackItem("Caramel – Lélekdonor", "Ed-KHp9MJ9o", "Caramel", "daily"),
        RadioTrackItem("Hooligans – Királylány", "89ikVC_Pbdo", "Hooligans", "daily"),
        RadioTrackItem("Blahalouisiana – Ahol összeér", "VExlAf6Rzyw", "Blahalouisiana", "daily"),
        RadioTrackItem("Blahalouisiana – Túl távol, elég közel", "D5LlxPCGMGY", "Blahalouisiana", "daily"),
        RadioTrackItem("Bagossy Brothers Company – Valahol itt", "BkPRZgk1LDs", "Bagossy Brothers Company", "daily"),
        RadioTrackItem("Compact Disco – Sound of Our Hearts", "qVXhElLlWb8", "Compact Disco", "daily"),
        RadioTrackItem("Lóci játszik – Nem táncolsz jobban, mint én", "ucaDb4878g4", "Lóci játszik", "daily"),
        RadioTrackItem("Aurevoir. – Délibáb", "1kq9BQ_nOYU", "Aurevoir.", "daily"),
        RadioTrackItem("Elefánt – Ikarosz", "Mh_cp4zKIKo", "Elefánt", "daily"),
        RadioTrackItem("KFT – Balatoni nyár", "Qv5swJqhR7c", "KFT", "daily"),
        RadioTrackItem("TNT – Titkos üzenet", "j3198VyyQyA", "TNT", "daily"),
        RadioTrackItem("Demjén Ferenc – Szabadság vándorai", "9LdoDDOFKu4", "Demjén Ferenc", "daily"),
        RadioTrackItem("Tankcsapda – Egyszerű dal", "OS07TNrrwjU", "Tankcsapda", "daily"),
        RadioTrackItem("Edda Művek – A kör", "xtOlSfGIkjc", "Edda Művek", "daily"),
        RadioTrackItem("Charlie – Jég dupla whiskyvel", "B5Deno4mqpA", "Charlie", "daily"),
        RadioTrackItem("Quimby – Most múlik pontosan", "bbF7VVsKYIw", "Quimby", "daily"),
        RadioTrackItem("Magna Cum Laude – Vidéki sanzon", "0ybB92b_iM0", "Magna Cum Laude", "daily"),
        RadioTrackItem("Rúzsa Magdi – Egyszer", "WiK4zt5UVMI", "Rúzsa Magdi", "daily"),
        RadioTrackItem("Vad Fruttik – Lehetek én is", "SY4_HO1pNyA", "Vad Fruttik", "daily"),
        RadioTrackItem("Máté Péter – Zene nélkül mit érek én", "kJUL_hwA5mY", "Máté Péter", "daily"),
        RadioTrackItem("Péterfy Bori & Love Band – Hajolj bele a hajamba", "9Qf6vmELIhI", "Péterfy Bori & Love Band", "daily"),
        RadioTrackItem("Coldplay – Viva La Vida", "dvgZkm1xWPE", "Coldplay", "daily"),
        RadioTrackItem("Dua Lipa – Levitating", "TUVcZfQe-Kw", "Dua Lipa", "daily"),
        RadioTrackItem("Queen – Don't Stop Me Now", "HgzGwKwLmgM", "Queen", "daily"),
        RadioTrackItem("Avicii – Levels", "_ovdm2yX4MA", "Avicii", "daily"),
        RadioTrackItem("Mark Ronson ft. Bruno Mars – Uptown Funk", "OPf0YbXqDm0", "Mark Ronson", "daily"),
        RadioTrackItem("Pharrell Williams – Happy", "ZbZSe6N_BXs", "Pharrell Williams", "daily"),
        RadioTrackItem("Daft Punk – Get Lucky", "5NV6Rdv1a3I", "Daft Punk", "daily"),
        RadioTrackItem("Ed Sheeran – Shape of You", "JGwWNGJdvx8", "Ed Sheeran", "daily"),
        RadioTrackItem("Ed Sheeran – Bad Habits", "orJSJGHjBLI", "Ed Sheeran", "daily"),
        RadioTrackItem("Bruno Mars – Locked Out of Heaven", "e-fA-gBCkj0", "Bruno Mars", "daily"),
        RadioTrackItem("Calvin Harris – Summer", "ebXbLfLACGM", "Calvin Harris", "daily"),
        RadioTrackItem("a-ha – Take On Me", "djV11Xbc914", "a-ha", "daily"),
        RadioTrackItem("Toto – Africa", "FTQbiNvZqaY", "Toto", "daily"),
        RadioTrackItem("Bon Jovi – Livin' On A Prayer", "lDK9QqIzhwk", "Bon Jovi", "daily"),
        RadioTrackItem("Rick Astley – Never Gonna Give You Up", "dQw4w9WgXcQ", "Rick Astley", "daily"),
        RadioTrackItem("Miley Cyrus – Flowers", "G7KNmW9a75Y", "Miley Cyrus", "daily"),
        RadioTrackItem("Adele – Rolling in the Deep", "rYEDA3JcQqw", "Adele", "daily"),
        RadioTrackItem("Sia – Cheap Thrills", "nYh-n7EOtMA", "Sia", "daily"),
        RadioTrackItem("The Weeknd – Save Your Tears", "XXYlFuWEuKI", "The Weeknd", "daily"),
        RadioTrackItem("Imagine Dragons – Thunder", "fKopy74weus", "Imagine Dragons", "daily"),
        RadioTrackItem("Alan Walker – Faded", "60ItHLz5WEA", "Alan Walker", "daily"),
        RadioTrackItem("Maroon 5 – Sugar", "09R8_2nJtjg", "Maroon 5", "daily")
    )

    /** Teljes alapértelmezett katalógus (86 dal). */
    val DEFAULT_RADIO_TRACKS: List<RadioTrackItem> = CORE_RADIO_TRACKS + ROTATING_RADIO_TRACKS

    /** Ünnepi / téli szüneti extra dalok (3 dal). */
    val XMAS_RADIO_TRACKS: List<RadioTrackItem> = listOf(
        RadioTrackItem("Wham! – Last Christmas", "E8gmARGvPlI", "Wham!", "xmas"),
        RadioTrackItem("Mariah Carey – All I Want For Christmas Is You", "yXQViqx6GMY", "Mariah Carey", "xmas"),
        RadioTrackItem("Shakin’ Stevens – Merry Christmas Everyone", "N-PyWfVkjZc", "Shakin’ Stevens", "xmas")
    )

    fun parseCustomRadioTracks(announcements: List<AnnouncementRowDto>): List<RadioTrackItem> {
        val raw = announcements
            .firstOrNull { it.text.trim().startsWith(RADIO_PREFIX) }
            ?.text?.trim()?.removePrefix(RADIO_PREFIX)
            ?: return emptyList()
        return runCatching {
            val arr = SupabaseProvider.json.decodeFromString<JsonArray>(raw)
            val seen = HashSet<String>()
            arr.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val ytId = obj["ytId"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (!ytIdRegex.matches(ytId) || title.isEmpty() || !seen.add(ytId)) return@mapNotNull null
                val artist = obj["artist"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                RadioTrackItem(title = title, ytId = ytId, artist = artist, tier = "custom")
            }
        }.getOrDefault(emptyList())
    }

    fun buildCatalog(
        isChristmas: Boolean,
        announcements: List<AnnouncementRowDto>
    ): List<RadioTrackItem> {
        val seen = HashSet<String>()
        val result = ArrayList<RadioTrackItem>()
        fun addAll(items: List<RadioTrackItem>) {
            for (t in items) {
                if (ytIdRegex.matches(t.ytId) && seen.add(t.ytId)) {
                    result.add(t)
                }
            }
        }
        if (isChristmas) addAll(XMAS_RADIO_TRACKS)
        addAll(DEFAULT_RADIO_TRACKS)
        addAll(parseCustomRadioTracks(announcements))
        return result
    }

    fun isTrackInRadio(ytId: String, announcements: List<AnnouncementRowDto>): Boolean {
        val clean = ytId.trim()
        if (!ytIdRegex.matches(clean)) return false
        return DEFAULT_RADIO_TRACKS.any { it.ytId == clean } ||
            XMAS_RADIO_TRACKS.any { it.ytId == clean } ||
            parseCustomRadioTracks(announcements).any { it.ytId == clean }
    }
}
