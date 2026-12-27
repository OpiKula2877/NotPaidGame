# Zvířátkov

Dětská hra pro Android tablet (Android 8.0 a novější), pro děti kolem čtyř let. Bez reklam,
plateb a internetu. Obsahuje 30 aktivit, levely, hvězdičky, samolepky a dárky s oblečky.
Popis hry je v [docs/PLAN.md](docs/PLAN.md), návod pro rodiče v [docs/INSTALACE.md](docs/INSTALACE.md).

## Sestavení

```
./gradlew testDebugUnitTest assembleRelease
```

APK vznikne v `app/build/outputs/apk/release/`. Je podepsané místním ladicím klíčem
(`~/.android/debug.keystore`). Aktualizace musí být podepsaná stejným klíčem, jinak ji tablet
odmítne a hru je nutné odinstalovat i s postupem. Klíč si proto zálohujte.

- Grafika: `cd tools && npm install && node build-art.mjs` převede SVG do aplikace.
- Zvuky a hudba: `python tools/build-sounds.py` (potřebuje numpy a ffmpeg).

## Kód

Balíček `cz.zviratkov`:

- `core`: herní plocha, postavičky, scény, zvuky, postup a odměny
- `menu`: výběr zvířátka, mapa, levely, odměny, album, rodičovský koutek
- `kitchen`, `stories`, `play`, `create`: aktivity podle čtyř míst na mapě

Scéna je skript, který popisuje děj shora dolů. Každý úkol umí nakreslit nápovědu rukou.
Podle stejné nápovědy hraje `Robot`, takže testy projdou všechny aktivity a levely bez tabletu.

Ladicí verze umí otevřít libovolnou aktivitu, případně ji nechat zahrát robota:

```
adb shell am start -n cz.zviratkov/.MainActivity --es open MAZE --ei level 2 --ez robot true
```

## Licence cizí grafiky

`art/fluent/` je z Microsoft Fluent Emoji, licence MIT ([art/fluent/LICENSE](art/fluent/LICENSE)).
Ostatní grafika a zvuky vznikly pro tuto hru. Písnička Skákal pes je lidová.
