# notapng-epic-server-menu

Ein Plugin für **Paper 26.3 und Folia 26.3**. Entwickelt für **Java 25**.

## Funktionen

| Befehl | Funktion |
| --- | --- |
| `/heal <Spieler>` | Heilt den Spieler und füllt seine Hungeranzeige auf. |
| `/feed <Spieler>` | Füllt die Hungeranzeige des Spielers auf. |
| `/fly <Spieler>` | Schaltet das Fliegen für den Spieler ein oder aus. |
| `/boom <Spieler>` | Erzeugt beim Spieler eine Explosion, die keine Blöcke zerstört, aber Schaden verursacht. |
| `/jumpscare <Spieler>` | Spielt beim Spieler einen Explosions-Effekt ab, ohne eine echte Explosion auszulösen oder Schaden und Blockschaden zu verursachen. |
| `/kick <Spieler> <Grund>` | Entfernt einen Spieler mit Begründung vom Server. |
| `/menu` | Öffnet das Spielermenü mit den Tabs Optionen (ChestPunch, ChestPunch-Sound, TPS-Anzeige), Profil, Server und Spieler. |
| `/lpc <help\|version\|reload\|mute\|unmute>` | Verwaltet den integrierten LuckPerms-Chatformatter. |
| `/rank <add\|remove\|list\|create>` | Verwaltet LuckPerms-Gruppen als OP oder über die Serverkonsole. |
| `/tpd [time\|settings]` | Zeigt das TimePerDay-Profil oder schaltet die persönliche Actionbar-Anzeige der Restzeit um. |
| `/tpdadmin <Befehl>` | Verwaltet TimePerDay-Limits, Levels, Whitelist und gespeicherte Zustände. |
| `/tpddebug <Befehl>` | Löst nach expliziter Freigabe diagnostische TimePerDay-Ereignisse aus. |

Die Moderator-Befehle benötigen die Berechtigung `notapng-epic-server-menu.mod`, die standardmäßig Operatoren vorbehalten ist. `/menu` ist für alle Spieler verfügbar. Bei den Moderator-Befehlen ist der Spielername verpflichtend; sie können auch über die Serverkonsole ausgeführt werden.

## Umschaltbare Funktionen (`/sigma`)

`/sigma` öffnet für Spieler mit der Berechtigung `notapng-epic-server-menu.sigma` (standardmäßig Operatoren) das Servermenü. Spieler ohne diese Berechtigung gelangen in ihr persönliches Menü wie mit `/menu`; serverweite Einstellungen können sie nicht über `/sigma <Funktion> [on|off]` ändern. Im Servermenü lassen sich Funktionen per Linksklick aktivieren oder deaktivieren. Bei `NoCreeperGrief` schaltet ein Rechtsklick zusätzlich den Creeper-Schaden um. Berechtigte Spieler können die Funktionen auch direkt per Befehl umschalten; über die Konsole geht das ebenfalls. Ohne `on`/`off` wird umgeschaltet. Die Zustände werden unter `features` in der `config.yml` gespeichert. `keep-inventory` ist standardmäßig deaktiviert; `time-pause` ist standardmäßig aktiviert.

| Funktion | ID | Beschreibung |
| --- | --- | --- |
| ChestPunch | `chest-punch` | Ein Linksklick mit einem Gegenstand auf eine Truhe, Falltruhe oder ein Fass (nicht mit einer Axt) bzw. auf einen Spender, Werfer oder Trichter (nicht mit einer Spitzhacke) legt den Stapel hinein. Nicht beim Schleichen. Jeder Spieler kann ChestPunch und den Sound im persönlichen `/menu` unabhängig für sich ein- oder ausschalten. Alternativ schaltet `/chestpunch` ChestPunch für den Spieler um (Berechtigung `notapng-epic-server-menu.chestpunch`, standardmäßig für alle). |
| NoCreeperGrief | `no-creeper-grief` | Creeper-Explosionen zerstören keine Blöcke; ob sie Spielern und Entities Schaden zufügen, lässt sich per Rechtsklick im Menü umschalten. |
| NoEndermanGrief | `no-enderman-grief` | Verhindert, dass Endermen Blöcke aufnehmen. Das Platzieren bereits getragener Blöcke bleibt unverändert. |
| KeepInventory | `keep-inventory` | Schaltet das Minecraft-Gamerule `keepInventory` in allen geladenen Welten ein oder aus. Spieler behalten so nach dem Tod Inventar und Erfahrung. Später geladene Welten übernehmen den gespeicherten Zustand. |
| TimePause | `time-pause` | Schaltet das Minecraft-Gamerule `advance_time` aus, solange kein Spieler im Survival-Modus online ist. Beim Beitritt oder Wechsel in den Survival-Modus läuft die Spielzeit weiter; später geladene Welten übernehmen den aktuellen Zustand. |
| TimePerDay | `time-per-day` | Begrenzt die Spielzeit jedes Spielers pro Tag, warnt vor Ablauf und kickt nicht-whitelistete Spieler am Limit. Limits, Whitelist, Progressionslevel und tägliche Kits werden persistent gespeichert. Standardmäßig deaktiviert. |
| Trial Omen | `trial-omen` | Verleiht in natürlich generierten Prüfkammern automatisch Trial Omen I, damit Prüfungs-Spawner unheilvoll werden können. Beim Verlassen endet nur der automatisch verliehene Effekt. Standardmäßig aktiviert. |

Im persönlichen `/menu` schaltet ein Linksklick auf die TPS-Anzeige den ausgewählten Ausgabemodus ein oder aus. Ein Rechtsklick wechselt zwischen Tablist, Actionbar und Bossbar. Angezeigt werden TPS und MSPT; Actionbar und Bossbar zeigen zusätzlich den Ping. Die Auswahl wird pro Spieler gespeichert.

### Menü-Design und Nexo-Texturen

Alle Menüs teilen sich eine Tab-Leiste in der obersten Reihe:

| Tab | Inhalt | Berechtigung |
| --- | --- | --- |
| Optionen | Persönliche Schalter für ChestPunch, Sound und TPS-Anzeige samt Auswahl des Anzeigemodus. | alle |
| Profil | TimePerDay-Restzeit als Fortschrittsbalken, Level, Sitzungsdauer, tägliches Kit und Actionbar-Schalter. | alle |
| Server | Die umschaltbaren Funktionen mit Status-Lämpchen sowie aktive Funktionen, TPS und Spieler online. | `notapng-epic-server-menu.sigma` |
| Spieler | Spielerliste mit Seiten; ein Klick auf einen Kopf öffnet Heilen, Sättigen, Fliegen und Kicken (Kicken nur per Shift-Klick). | `notapng-epic-server-menu.mod` |

Tabs ohne Berechtigung werden gesperrt angezeigt. Rechts oben schließt das X das Menü. Profil und Servermenü aktualisieren sich jede Sekunde. Klicks spielen Sounds ab (`menu.sounds`).

Ohne Nexo nutzen die Menüs ein Design aus Glasscheiben. Ist [Nexo](https://nexomc.com) installiert, legt das Plugin beim Start folgende Dateien an:

- `plugins/Nexo/glyphs/notapng-epic-server-menu.yml`
- Menü-Hintergründe unter `plugins/Nexo/pack/assets/notapng/textures/gui/`
- Item-Modelle für Schalter, Pfeile und Fortschrittsbalken unter `plugins/Nexo/pack/assets/notapng/items/gui/`, `models/gui/icons/` und `textures/item/gui/`

Nach der ersten Installation oder einem Update meldet die Konsole, dass `/nexo reload all` nötig ist. Danach erscheinen die Menüs im smaragdgrünen Vollbild-Design mit Kacheln und Beschriftungen; Spieler brauchen dafür das Nexo-Ressourcenpaket. `menu.nexo.textures: false` schaltet die Texturen ab. Mit `menu.nexo.install-assets: false` überschreibt das Plugin die Dateien nicht mehr, sodass du eigene Texturen unter denselben Pfaden ablegen kannst.

## LPC-Chatformatierung

LPC 4.4.0 ist in der Plugin-JAR enthalten. Installiere **LuckPerms**, um den Formatter unter
Paper oder Folia 26.3 zu nutzen. Ohne LuckPerms bleibt der bisherige Chat aktiv.
**PlaceholderAPI** ist optional; eingesetzte Erweiterungen müssen die Serverplattform unterstützen.
Entferne die separate LPC-JAR beim Umstieg, damit nicht zwei Formatter parallel laufen.

- Einstellungen: `plugins/notapng-epic-server-menu/lpc.yml`. Bestehende LPC-Einstellungen kannst
  du aus `plugins/LPC/config.yml` übernehmen; ein alter `update-checker`-Eintrag ist nicht mehr nötig.
- MiniMessage, LuckPerms-Präfixe und -Suffixe, Gruppen- und Track-Formate, Erwähnungen, Emojis,
  Links und `[item]` werden unterstützt. Für `[item]` und Chatfarben gelten die Berechtigungen
  `lpc.itemplaceholder` bzw. `lpc.chatcolor`.
- Moderation und eigene Join-/Quit-/Todesnachrichten sind standardmäßig aus. Wenn du LPCs
  Join-Nachrichten einschaltest, ersetzen sie die öffentliche Beitrittsmeldung; die persönliche
  Begrüßung bleibt bestehen.
- `/lpc reload` liest `lpc.yml` neu (`lpc.reload`). Für `enabled` ist ein Neustart nötig.
  `/lpc mute` und `/lpc unmute` benötigen `lpc.mute` und eine aktivierte Mute-Funktion.
  Über `/lpc` gesetzte Stummschaltungen gelten bis zum Neustart.

## LuckPerms-Gruppen mit `/rank`

- `/rank add owner notapng` weist `notapng` die Gruppe `owner` zusätzlich, dauerhaft und global zu,
  genau wie `/lp user notapng parent add owner`. Der Befehl setzt keine primäre Gruppe;
  dafür gelten weiterhin die Einstellungen von LuckPerms.
- `/rank remove owner notapng` entfernt nur die direkte, dauerhafte und globale Zuweisung.
  Geerbte, befristete und kontextgebundene Zuweisungen bleiben bestehen.
- `/rank list` zeigt alle LuckPerms-Gruppen; `/rank list notapng` zeigt die direkt zugewiesenen Gruppen.
  Mit Nexo und geladenem Rank-Pack zeigt der Befehl im Spiel das Glyph-Abzeichen neben dem
  Gruppennamen. Er verwendet das Abzeichen aus dem globalen LuckPerms-Präfix, wenn es vorhanden
  und verfügbar ist, sonst das passende `rank_<gruppe>`-Abzeichen aus dem Pack. Ohne verfügbares
  Abzeichen und in der Konsole bleibt der Gruppenname als Text sichtbar.
- `/rank create` legt die 69 Gruppen aus der Nexo-Variante des
  [Rank Packs](https://builtbybit.com/resources/rank-pack-69-ranks-animated-vip.130579/) an und speichert
  globale Präfixe mit Priorität `100`, z. B. `<glyph:rank_admin> ` für `admin`. Die Plus-Gruppen heißen
  `vip_plus`, `svip_plus`, `uvip_plus` und `mvip_plus`. Abweichende vorhandene globale Präfixe mit
  Priorität `100` werden gemeldet, aber nicht überschrieben. Der Befehl weist keine Gruppen oder
  Berechtigungen zu. Für die Anzeige müssen Nexo und das passende Ressourcenpaket installiert sein,
  und der Chatformatter muss Nexo-Glyphen auflösen können; der integrierte LPC-Formatter löst
  `<glyph:…>` nicht direkt auf.
- Tab vervollständigt Gruppennamen aus LuckPerms und Namen von Online-Spielern. LuckPerms
  bekannte Offline-Spieler kannst du mit ihrem Namen angeben. Der Befehl benötigt LuckPerms,
  ist aber unabhängig vom integrierten LPC-Chatformatter.

## TimePerDay

Das Feature ist bewusst standardmäßig deaktiviert und lässt sich über `/sigma time-per-day on`
oder über das eigene Feld im Servermenü aktivieren. `/tpd` zeigt die heutige Spielzeit,
Restzeit, Session-Punkte, Gesamtlevel und das beste erreichbare Kit. `/tpd settings`
schaltet die persönliche Actionbar-Anzeige um. `timeleft` ist ein Alias für `/tpd`.

`/tpdadmin` stellt diese Verwaltungsbefehle bereit:

| Befehl | Wirkung |
| --- | --- |
| `/tpdadmin set <Spieler> <Minuten>` | Setzt ein individuelles Tageslimit. |
| `/tpdadmin setdefault <Minuten>` | Ändert das Standardlimit für Spieler ohne individuelles Limit. |
| `/tpdadmin info [Spieler]` | Zeigt Zeit, Level und Whitelist-Status. |
| `/tpdadmin whitelist <add\|remove> <Spieler>` | Erteilt oder entfernt unbegrenzte Spielzeit. |
| `/tpdadmin resetplayer <Spieler>` | Setzt nur die heutige Spielzeit des Spielers zurück. |
| `/tpdadmin setlevel <Spieler> <Level>` | Setzt das persistente Gesamtlevel. |
| `/tpdadmin addlevel <Spieler> <Level>` | Erhöht das persistente Gesamtlevel. |
| `/tpdadmin reset` | Setzt alle TimePerDay-Daten und aktive Spielerzustände global zurück. |
| `/tpdadmin reload` | Lädt Konfiguration und Daten neu. |

Die Berechtigungen `timeperday.use`, `timeperday.admin`, `timeperday.bypass` und
`timeperday.debug` entsprechen den Funktionen des übernommenen Plugins. `timeperday.bypass`
ist wie ein Whitelist-Eintrag dauerhaft unbegrenzt.

Die Zeitzone für den Tageswechsel, Warnschwellen, MiniMessage-Texte, Itemwerte und Kits werden
unter `time-per-day` in der `config.yml` konfiguriert. Bei aktivem `reset-player-on-day: true`
werden am Tageswechsel Inventar, Enderchest und Erfahrungswerte vor dem Reset in das Gesamtlevel
übernommen; der Spieler wird anschließend auf Survival, volle Versorgung und den Weltspawn
gesetzt. Die Option kann auf `false` gestellt werden, wenn nur die täglichen Zeit- und
Kit-Werte zurückgesetzt werden sollen.

Beim ersten Start wird eine vorhandene Datei
`plugins/TimePerDayWhitelist/playerdata.yml` ohne Veränderung der Quelle nach
`plugins/notapng-epic-server-menu/time-per-day.yml` übernommen. Bereits vorhandene
TimePerDay-Daten im neuen Plugin werden dabei nicht überschrieben. Die eigenständigen Border-
und Weltregenerationssysteme des Quellplugins sind nicht Teil dieses Features.

Zusätzliche Funktionen:

- Anpassbare Begrüßungsnachricht beim Betreten des Servers; `%player%` wird durch den Spielernamen ersetzt.
- Eine Nachricht im Chat und in der Konsole, wenn ein Diamanterzblock abgebaut wird.
- Beim Betreten wird zusätzlich eine Meldung an alle Spieler gesendet.
- Bei jedem Serverstart prüft das Plugin asynchron das neueste stabile GitHub-Release.
  Ist es neuer als die installierte Version, meldet die Konsole die konfigurierten Update-Hinweise.
  Der Serverstart wird nicht blockiert; Netzwerkfehler werden als Warnung protokolliert.
  Updates werden nicht automatisch heruntergeladen oder installiert.

## Konfiguration

In der `config.yml` lassen sich die persönliche Begrüßung (`join-message`), die Beitrittsmeldung
für alle Spieler (`join-broadcast-message`) und die Statusmeldungen unter `messages` anpassen.
Meldungen unterstützen `&`-Farbcodes; `%player%` steht für den Spielernamen und `%feature%`
für den Namen der umgeschalteten Funktion.

Die persönliche Begrüßung listet nur die aktuell aktivierten Serverfunktionen auf.
`messages.join-active-features` steuert den Text; `%features%` wird durch die Liste ersetzt.
Ohne aktive Funktionen oder bei leerem Text entfällt die Zeile.

Die Update-Prüfung lässt sich mit `update-check.enabled: false` deaktivieren. Die Hinweise bei
verfügbaren Updates sind ebenfalls konfigurierbar; `%latest%`, `%current%` und `%url%` werden
durch die verfügbare, installierte Version und den Release-Link ersetzt. Operatoren erhalten
den konfigurierbaren Hinweis außerdem bei jedem Betreten des Servers.

## Voraussetzungen

- Minecraft-Server **Paper 26.3 oder Folia 26.3**
- **Java 25** für Paper und den Build
- **Maven** zum Bauen des Plugins

Das Plugin verwendet die Paper-API. Es benötigt zur Laufzeit keine separat mitgelieferten Paper- oder Bukkit-Bibliotheken.

## Bauen

Im Projektverzeichnis ausführen:

```shell
mvn clean package
```

Unter Windows kannst du stattdessen `.\build.cmd` ausführen. Das Skript wechselt
ins Projektverzeichnis und führt denselben Maven-Build inklusive Tests aus.

Das Plugin-JAR wird hier erzeugt:

```text
target/notapng-epic-server-menu-<Version>.jar
```

Kopiere die JAR-Datei in den `plugins`-Ordner deines Paper- oder Folia-Servers und starte den Server.

## Build-System

Dieses Projekt verwendet **Maven**, nicht Gradle. Ein Gradle-Wrapper (`gradlew`) ist nicht vorhanden. Zum Bauen verwendest du `mvn clean package`.

## Drittanbietercode

Der TimePerDay-Kern wurde aus
[TimePerDayWhitelist_Plugin](https://github.com/notapng/TimePerDayWhitelist_Plugin)
integriert und ist MIT-lizenziert. Der vollständige Hinweis steht in
[`THIRD-PARTY-NOTICES.md`](THIRD-PARTY-NOTICES.md).
Auch [LPC-with-minimessage](https://github.com/Ayont/LPC-with-minimessage) ist MIT-lizenziert;
der Lizenzhinweis steht in derselben Datei.

## GitHub Actions

- Bei Pushes und Pull Requests baut und testet GitHub Actions das Plugin. Das JAR steht anschließend als Workflow-Artefakt zum Download bereit.
- Für jedes veröffentlichte Release, auch manuell erstellte Releases und Vorabversionen, wird das Plugin gebaut, getestet und als JAR angehängt. Entwürfe werden spätestens bei ihrer Veröffentlichung berücksichtigt.
- Ein Versions-Tag wie `v1.3.0` erstellt ein GitHub-Release mit dem passenden JAR und generierten Release-Notizen. Tags mit einem Zusatz wie `v1.3.0-rc.1` werden als Vorabversion veröffentlicht.

Für lokale Builds steht die Plugin-Version als `plugin.version` in der `pom.xml`. Bei Releases wird sie automatisch aus dem Tag übernommen; Zeichen außerhalb von Buchstaben, Ziffern, Punkt, Unterstrich und Bindestrich werden durch Bindestriche ersetzt.

Ein vorhandenes Release-JAR mit demselben Namen wird ersetzt. GitHub startet keinen Release-Workflow für Releases, die ein anderer Workflow mit `GITHUB_TOKEN` erstellt; dieser muss das JAR selbst anhängen. Bei unveränderlichen Releases müssen Assets bereits vor der Veröffentlichung angehängt werden.
