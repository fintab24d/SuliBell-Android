# SuliBell Android 🔔📱
> **Natív Android alkalmazás a SuliBell iskolai csengetési, tájékoztatási és közösségi rendszerhez**  
> *Hivatalos weboldal:* [www.sulibell.com](https://www.sulibell.com)  
> *Webes és backend repó:* [fintab24d/SuliBell](https://github.com/fintab24d/SuliBell)  
> *Copyright © 2026 Finta Benjámin (SuliBell). Minden jog fenntartva (All Rights Reserved).*

A **SuliBell Android** (`com.sulibell.app`) natív Jetpack Compose alkalmazás, amely másodperc pontosan mutatja a tanítási órákat, szüneteket és órarendi változásokat, élőben szinkronizál a SuliBell Supabase backenddel, és 4×2-es kezdőképernyő-widgetet, valamint csengetés előtti helyi értesítéseket is kínál.

> [!TIP]
> **Nyilvános letöltés:** A kész Android telepítőcsomag (APK) a [www.sulibell.com/telepites](https://www.sulibell.com/telepites) oldalon érhető el, iskolai gépeken pedig a webes verzió is fut telepítés nélkül a [www.sulibell.com](https://www.sulibell.com) címen.

---

## 📱 Képernyők és felületek

| Képernyő | Leírás |
|---|---|
| `Számláló` | Bento dashboard: élő `HH:MM:SS` neon óra, 60 osztásos gyűrűs visszaszámláló, napi statisztika, aktív szavazás, gyors zenegép, napi hangulat, menü, képes/Discordos közlemények és esemény-visszaszámlálók. |
| `Órarend` | Heti bontású csengetési rend kapszula napválasztóval, szünet/nagyszünet/ebédszünet elválasztókkal, napi változás-jelzéssel és személyes tantárgy/terem szerkesztéssel. |
| `Zenegép` | Szüneti zenekérés YouTube-cím előnézettel, gyorsválasztókkal, VIP elsőbbséggel és SuliDJ vezérléssel, plusz iskolai szavazás, AI asszisztens és hibajelentő. |
| `Ranglista` | Játékosprofil (PIN + e-mailes 2FA belépés), VIP kód beváltása, Heti/Havi Bajnokok, Napi Top 10 (Reflex, Villámkvíz, Snake) és Támogatók fala. |
| `Opciók` | Csengetés előtti értesítések (1/2/5 perc, hang/rezgés/néma), app-on belüli rezgés, alap / ünnepi / VIP témák és élő 4×2 kezdőképernyő-widget előnézet. |
| `4×2 Widget` | Akkukímélő `Chronometer` alapú főképernyő-widget, amely internet nélkül is visszaszámol és csengetéskor automatikusan frissül. |

---

## ✨ Kiemelt funkciók

### 🕒 Élő csengetési számláló
- 60 osztásos színátmenetes gyűrűs visszaszámláló színkódolt fázisívekkel (óra, szünet, tanítás előtt/után), az utolsó 10 másodpercben pulzáló jelzéssel.
- Napi előrehaladás-csík és 2×2-es statisztika (teljesített órák, hátralévő tanítás, napi %, következő szünet).
- Közlemények (Discord-képekkel együtt), napi menza-menü, karbantartási és sürgősségi riasztási sávok, valamint automatikus új-verzió értesítő (`__APP_CONFIG__`).

### 📚 Személyes órarend
- Hétfőtől péntekig áttekinthető órák, elmaradó és „lyukas” órák áthúzással és automatikus átugrással a visszaszámlálásban.
- Egyéni tantárgyak és termek mentése (`MySchedule`), amelyek megjelennek a főszámlálón, a fejléc sávban és a widgeten is.

### 🎵 Szüneti zenegép, szavazás és AI
- YouTube-link beküldése automatikus címlekéréssel, gyorsválasztó slágerekkel, név- és tartalomszűréssel, valamint VIP soron kívüli előnnyel.
- Élő „Most szól” sáv animált equalizerrel, várólista és DJ-vezérlés (`SuliDJ`).
- Azonnali részvétel az iskolai szavazásokban, napi suli-hangulat reakciók, SuliBell AI asszisztens és közvetlen Discord visszajelzésküldés.

### 🏆 Ranglista, profil, PIN és 2FA
- Központi játékosprofil PIN-es és e-mailes kétlépcsős belépéssel, szinkronizálva a webes fiókkal.
- Heti és havi bajnokok, Napi Top 10 Aréna toplista (Reflex, Villámkvíz, Snake), támogatói fal és VIP kód beváltása.

### 🎄 Skinek, ünnepi témák és adventi kalendárium
- Alap (`SuliBell Neon Sötét`, `Világos mód`), ünnepi (`Karácsonyi Fenyő`, `Havazós Karácsony`, `Északi fény`, `Mézeskalács`) és VIP skinek (`Cyberpunk Lila`, `Vérvörös`, `Tiszta OLED Fekete`, `Arany VIP`).
- Téli hóesés háttéreffekt, arany Mikulás-keret cukorpálca haladásjelzővel, valamint 26 ablakos, fiókhoz szinkronizált Adventi Kalendárium.

### 🔔 Helyi értesítések, rezgés és 4×2 Widget
- `AlarmManager` alapú, internet nélkül is pontos csengetés előtti riasztások (1, 2 vagy 5 perccel előre), választható jelzési móddal.
- Finom haptikus visszajelzés óra- és szünetváltáskor, valamint egygombos főképernyő-widget kitűzés.

---

## 🛠️ Technológiai háttér

- **Nyelv & UI:** Kotlin, Jetpack Compose, Material 3 (`Google Stitch` neon Bento dizájnrendszer)
- **Backend:** Supabase (`supabase-kt` PostgREST, Edge Functions, RPC, e-mailes 2FA)
- **Perzisztencia & Háttér:** Preferences DataStore, WorkManager (`SchoolSyncWorker`), `AlarmManager`, `AppWidgetProvider`
- **Képek & Hálózat:** Ktor OkHttp engine, Coil 3

### Fejlesztés és Build

1. Másold le a sablon környezeti fájlt, és töltsd ki a Supabase adataiddal:
   ```powershell
   copy .env.example .env
   ```
2. Futtasd a unit teszteket és a debug APK buildet:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```
3. Kiadási (Release) APK készítéséhez másold le a `keystore.properties.example` fájlt `keystore.properties` néven a saját aláíró kulcsod adataival, majd futtasd:
   ```powershell
   .\gradlew.bat assembleRelease
   ```

---

## 🔒 Szerzői jogi és licenc nyilatkozat

**Ez a projekt zárt forráskódú, saját tulajdonú szoftver (Proprietary / All Rights Reserved).**  
**Szerző és kizárólagos tulajdonos:** Finta Benjámin (2026)

A SuliBell Android teljes forráskódja, felhasználói felülete, designja, egyedi grafikái, widgetje és lefordított APK csomagja szerzői jogi védelem alatt áll.

- **SZIGORÚAN TILOS** a forráskód vagy annak részeinek másolása, sokszorosítása, forkolása, újrafordítása, újrahasznosítása vagy terjesztése a szerző (**Finta Benjámin**) előzetes írásos engedélye nélkül.
- A GitHub repository megtekinthetősége kizárólag a kód áttekintésére szolgál, **nem jelent nyílt forráskódú licencet (Open Source)**, és nem jogosít fel a projekt használatára vagy terjesztésére.
- Részletes jogi nyilatkozat a [LICENSE](LICENSE) fájlban olvasható.
