# SuliBell Android — Fejlesztői Útmutató (`CONTRIBUTING.md`)

Üdv a **SuliBell Android** fejlesztésében! Ez az útmutató a helyi beüzemelést, a projektfelépítést és a közös Git/PR munkafolyamatot foglalja össze.

> [!NOTE]
> A webes PWA (`React 18 + TypeScript + Vite`) és a Supabase backend külön repóban található: [fintab24d/SuliBell](https://github.com/fintab24d/SuliBell).

---

## 1. Előfeltételek

- **Android Studio** (beépített JBR / JDK 17+)
- **Android SDK** (`compileSdk = 37`, `minSdk = 26`, `targetSdk = 36`)
- **Git**

---

## 2. Helyi indítás

1. Klónozd a repót és lépj be a mappába:
   ```bash
   git clone https://github.com/fintab24d/SuliBell-Android.git
   cd SuliBell-Android
   ```
2. Másold le a környezeti sablont `.env` néven, és töltsd ki a Supabase adataival:
   ```bash
   cp .env.example .env
   ```
3. Nyisd meg a projektet Android Studióban, vagy építsd le parancssorból (Windows PowerShell):
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```

---

## 3. Ellenőrzés és Build

Minden nagyobb módosítás után és **minden Pull Request előtt** futtasd le az alábbi parancsot:

```bash
./gradlew testDebugUnitTest assembleDebug
```

- `testDebugUnitTest`: Futtatja az üzleti logikai és téma/zenegép unit teszteket (`app/src/test/`).
- `assembleDebug`: Lefordítja a Jetpack Compose UI-t és előállítja a debug APK-t.

---

## 4. Projektfelépítés (`app/src/main/java/com/sulibell/app/`)

| Csomag / Útvonal | Szerepe |
|---|---|
| `data/` | Adatmodellek (`Models.kt`), helyi DataStore gyorsítótár (`SuliBellCacheStore.kt`), Supabase kliens és hálózati réteg (`SupabaseProvider.kt`, `SuliBellRepository.kt`). |
| `domain/` | Csengetési motor (`BellScheduleEngine.kt`), hirdetmény/konfig elemző (`AnnouncementMerger.kt`), zenegép moderáció (`JukeboxValidator.kt`), adventi katalógus (`AdventCatalog.kt`). |
| `notifications/` | Helyi `AlarmManager` időzítés (`BellAlarmScheduler.kt`, `BellAlarmReceiver.kt`) és értesítéskezelő (`NotificationHelper.kt`). |
| `ui/` | `MainViewModel.kt`, témák (`ui/theme/Theme.kt`), közös Stitch komponensek (`ui/components/SuliBellComponents.kt`) és az 5 fő képernyő (`ui/screens/`). |
| `widget/` | 4×2 kezdőképernyő-widget (`SuliBellWidgetProvider.kt`). |
| `work/` | Háttér szinkronizáló worker (`SchoolSyncWorker.kt`). |

---

## 5. Git munkafolyamat és szabályok

1. **Mindig külön ágon dolgozz**, ne közvetlenül a `main` ágon (`feature/rovid-leiras` vagy `fix/rovid-leiras`).
2. **Commit üzenetek nyelve:** Minden `git commit` üzenet **magyar nyelven** készüljön, tömören összefoglalva a változtatást.
3. **Pull Request (PR):** A GitHub Actions CI (`Ellenőrzés és Build`) minden push és PR esetén automatikusan lefuttatja a teszteket és a debug buildet.
4. **Biztonság:** `.env`, `local.properties`, `keystore.properties`, `*.jks`, `*.keystore` vagy API kulcsok **soha** ne kerüljenek a kódtárba!
