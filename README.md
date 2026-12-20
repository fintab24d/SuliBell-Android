# SuliBell Android

Natív Jetpack Compose alkalmazás a **SuliBell** iskolai csengetés-számlálóhoz és közösségi felülethez.

## Főbb funkciók
- **Élő csengetés-számláló:** Gyűrűs visszaszámláló, napi statisztikák, közelgő csengetések, menü és közlemények.
- **Személyes órarend:** Heti bontású csengetési rend, szünetekkel és saját tantárgy/terem beállítással.
- **Szüneti zenegép & Szavazás:** YouTube-os zenekérés, SuliDJ támogatás, iskolai szavazások és napi suli-hangulat.
- **Ranglista & Profil:** PIN-kódos és 2FA belépés, napi Aréna toplista, bajnokok, támogatók fala és VIP kód beváltás.
- **Értesítések, Témák & Widget:** Csengetés előtti helyi riasztások, alap / ünnepi / VIP skinek, valamint 4×2-es főképernyő widget.

## Build parancsok (Windows PowerShell)

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug
```

### Release APK készítése
A kiadási aláíráshoz hozd létre a projekt gyökerében a `keystore.properties` fájlt (nem kerül Gitbe):

```properties
storeFile=sulibell-release.jks
storePassword=...
keyAlias=sulibell
keyPassword=...
```

Majd futtasd:

```powershell
.\gradlew.bat assembleRelease
```
