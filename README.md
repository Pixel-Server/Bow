# Bow Boost (Fabric, Minecraft 1.21.11)

Client-Mod: Ein Tastendruck führt automatisch einen Bow Boost aus, während du sprintest.

## Ablauf
Beim Druck auf **B** (anpassbar):
1. Sprint-Sprung
2. Bogen wird gespannt (Bogen aus der Hotbar wird automatisch genommen)
3. Blick gleitet weich nach oben (kein plötzliches Umschnappen, Dauer über `lookTicks` in der Config einstellbar, Standard 4 Ticks)
4. Bogen wird zum eingestellten Tick losgelassen (ca. Höhepunkt des Sprungs)
5. Blick gleitet zurück, Slot wird wiederhergestellt

Voraussetzungen: du stehst auf dem Boden, sprintest und hast einen Bogen in der Hotbar.

## Tasten (unter Steuerung → "Bow Boost" änderbar)
| Taste | Funktion |
|-------|----------|
| B | Bow Boost ausführen |
| N | Speed-Stufe wechseln: kein Speed → Speed I → Speed II |
| Pfeil hoch / runter | Loslass-Zeitpunkt für die aktuelle Stufe um 1 Tick später / früher |

Die Tick-Werte sind **Startwerte**. Passe sie im Spiel mit den Pfeiltasten an, bis es bei dir passt
(Anzeige in der Actionbar). Sie werden in `config/bowboost.properties` gespeichert.

## Bauen mit GitHub
1. Neues Repository auf GitHub anlegen und den Inhalt dieses Ordners hochladen.
2. Reiter **Actions** öffnen → Workflow "build" läuft automatisch.
3. Im fertigen Lauf unter **Artifacts** → `bowboost-jar` herunterladen und die `.jar` (nicht `-sources`) in den `mods`-Ordner legen.
4. Fabric Loader 0.18.1+ und Fabric API für 1.21.11 werden benötigt.

Lokal: `gradle build` (Java 21), Ergebnis in `build/libs/`.

## Hinweis
Viele Multiplayer-Server werten automatisierte Eingaben als Cheat. Nutze die Mod nur dort, wo es erlaubt ist.
