# Allgorithmus

Offline-Quiz und Sternenreise für **Kaufleute für Digitalisierungsmanagement**. Die Android-App enthält 3.372 eigenständig erstellte Übungen und hilft dir, dich auf AP1, AP2 und das Fachgespräch vorzubereiten.

**[Allgorithmus.apk herunterladen](https://github.com/Ambivalenton/allgorithmus/releases/latest/download/Allgorithmus.apk)** · [Aktuelles Release mit SHA-256-Prüfsumme](https://github.com/Ambivalenton/allgorithmus/releases/latest)

Ab Android 8. Allgorithmus startet mit Version 1.0.0 als eigenständige Android-App.

## Lernen mit Allgorithmus

- **Quiz** für gezieltes Training nach Prüfungsteil, Lernfeld, Thema und Aufgabentyp. Schwierige und fällige Aufgaben kannst du häufiger wiederholen.
- **Fallakte** für zusammenhängende Prüfungsübungen. Sechs Fälle mit 36 Teilaufgaben und 20 gemeinsamen Anlagen verbinden Auswertung, Rechenwege und fachliche Begründungen. Die Anlagen findest du unter **Unterlagen**.
- **Sternenreise** für spielerische Runden mit Planeten, Bossen und Modulen. Schwierigkeit und Antwortform entwickeln sich mit deiner Reise.
- **Schaubilder und Feedback** mit vergrößerbaren Tabellen, Liniendiagrammen und Netzplänen. Nach der Antwort siehst du die Musterlösung, eine Erklärung oder den Rechenweg.

Allgorithmus läuft offline. Lernstand, Fehlerhistorie und selbst importierte Fragenpakete bleiben auf dem Gerät. Die Prüfungsfälle enthalten fiktive Betriebsdaten.

## Dokumentation

- [Fragenkatalog und Quellen](docs/katalog.md)
- [Abdeckung der Lernfelder und Prüfungsbereiche](docs/rahmenplan.md)
- [Beispiel für ein eigenes Fragenpaket](docs/beispiel.md)
- [Lokales Lernmodell und Auswertung](docs/lernen.md)
- [Lokale Rangliste](docs/rangliste.md)
- [Gestaltung: Schrift, Farbe, Nebel-Knöpfe und Bewegung](docs/gestaltung.md)

<details>
<summary>Entwicklung und Build</summary>

Allgorithmus verwendet Kotlin, Jetpack Compose und Material 3 Expressive. Für den Build brauchst du JDK 17 oder 21, das Android SDK mit Plattform 36 und Build Tools 35.0.0 sowie Python ab 3.10. Der Wrapper legt die Gradle-Version fest.

```sh
# Fragenkatalog prüfen
python3 tools/verify.py

# Android-Tests, Lint und unsignierten Release-Build ausführen
./gradlew testDebugUnitTest lintDebug assembleRelease
python3 tools/verify.py app/build/outputs/apk/release/app-release-unsigned.apk

# Android-Build für eigene Fragenpakete erstellen
./gradlew -PwithoutSample=true assembleDebug testDebugUnitTest --tests '*FlowTest.firstStartReflectsBundledCatalog'
python3 tools/verify.py --empty app/build/outputs/apk/debug/app-debug.apk
```

Der [GitHub-Actions-Workflow](.github/workflows/android.yml) prüft beide Builds und legt Android-Bildschirmaufnahmen ab. Für einen freigegebenen Stand von `main` veröffentlicht er die signierte APK und die SHA-256-Prüfsumme.

</details>
