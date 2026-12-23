# GitHub-Issues: Reihenfolge und beauftragter Umfang

**Stand:** 2026-12-23

Die Nummern beziehen sich auf die ursprüngliche Chat-Liste. Im ersten Export war
`/sigma-config` versehentlich von Platz 30 auf Platz 7 gerutscht; das ist hier korrigiert.
Die Zuordnung und Abweichungen wurden mit dem Nutzer bestätigt.

## In diesem Auftrag erledigt (completed)

Die zehn nachstehenden GitHub-Issues wurden auf Nutzerwunsch am 2026-12-23
als **completed** geschlossen. Die Umsetzung ist in thematisch getrennten Commits festgehalten.

| Chat-Platz | Issue | Umsetzung |
| --- | --- | --- |
| 1 | [#35](https://github.com/notapng/notapng-epic-server-menu/issues/35) | TimePause standardmäßig aus; ausdrücklich gespeicherte Werte bleiben erhalten. |
| 2 | [#28](https://github.com/notapng/notapng-epic-server-menu/issues/28) | `/stop` und `/stopserver` mit schlichter grüner/roter Ja/Nein-Bestätigung. Konsole/RCON ohne GUI. |
| 3 | [#32](https://github.com/notapng/notapng-epic-server-menu/issues/32) | Normale Inventarmenüs ohne Nexo-Design; Optionen, Profil, Server und Spielerfunktionen bleiben erhalten. |
| 5 | [#26](https://github.com/notapng/notapng-epic-server-menu/issues/26) | LPC im `/sigma`-Menü und über `features.lpc` schaltbar, standardmäßig an. LuckPerms bleibt Voraussetzung. |
| 7 | [#30](https://github.com/notapng/notapng-epic-server-menu/issues/30) | `/lobby` und `/spawn` verbinden über Velocity mit `lobby`, entsprechend `/server lobby`. Kein zusätzlicher `/lb`-Alias beauftragt. |
| 8 | [#33](https://github.com/notapng/notapng-epic-server-menu/issues/33) | `/ec` nutzt die echte Enderchest und wird erst nach mindestens einer echten Block-Öffnung verfügbar. |
| 9 | [#29](https://github.com/notapng/notapng-epic-server-menu/issues/29) | `/restart` und `/restartserver` mit derselben Bestätigung. Alle vier Stop-/Restart-Befehle stoppen nur; den Wiederanlauf übernimmt ein externer Serverdienst. |
| 12 | [#16](https://github.com/notapng/notapng-epic-server-menu/issues/16) | NoPhantoms als `/sigma`-Schalter für alle Welten. |
| 13 | [#15](https://github.com/notapng/notapng-epic-server-menu/issues/15) | SleepVote mit einstellbarer Quote: Spieler derselben Welt ohne Zuschauer. Menü-Presets 1/25/50/75/100 %, frei über `/sigma sleep-vote <1-100>`. |
| 14 | [#19](https://github.com/notapng/notapng-epic-server-menu/issues/19) | NoGhastGrief und NoWitherGrief als getrennte Schalter; Schaden jeweils per Rechtsklick umschaltbar. |

## Ignoriert oder vertagt

| Chat-Platz | Issue | Entscheidung |
| --- | --- | --- |
| 6 | [#14](https://github.com/notapng/notapng-epic-server-menu/issues/14) – Importprozess | Ignorieren, in diesem Auftrag nicht umsetzen. |
| 10 | [#31](https://github.com/notapng/notapng-epic-server-menu/issues/31) – Combat Logger | Jetzt nicht machen. |
| 15 | [#20](https://github.com/notapng/notapng-epic-server-menu/issues/20) – `/freeze` | Erstmal ignorieren. |

## Weitere offene Punkte, unverändert und nicht beauftragt

| Chat-Platz | Issue | Bisherige Einordnung |
| --- | --- | --- |
| 16 | [#17](https://github.com/notapng/notapng-epic-server-menu/issues/17) – Auto-Replant | Ernte, Drops und Saatgutverbrauch sauber behandeln. |
| 17 | [#18](https://github.com/notapng/notapng-epic-server-menu/issues/18) – Death Chest | Item-Sicherheit und Sonderfälle berücksichtigen. |
| 18 | [#21](https://github.com/notapng/notapng-epic-server-menu/issues/21) – `/launch` | Optionale Moderator-/Spaßfunktion. |
| 19 | [#22](https://github.com/notapng/notapng-epic-server-menu/issues/22) – `/smite` | Optionale Moderator-/Spaßfunktion. |
| 20 | [#24](https://github.com/notapng/notapng-epic-server-menu/issues/24) – Polls | Abstimmungslogik und GUI. |
| 21 | [#23](https://github.com/notapng/notapng-epic-server-menu/issues/23) – Daily Login Rewards | Persistenz, Streaks und Kalender-GUI. |
| 22 | [#4](https://github.com/notapng/notapng-epic-server-menu/issues/4) – Veinminer importieren | Später. |
| 23 | [#7](https://github.com/notapng/notapng-epic-server-menu/issues/7) – BetterBans importieren | Später. |
| 24 | [#10](https://github.com/notapng/notapng-epic-server-menu/issues/10) – InvSee++ importieren | Später. |
| 25 | [#34](https://github.com/notapng/notapng-epic-server-menu/issues/34) – Kits-Duplikat | Verlinkt dieselbe Quelle wie #11; noch nicht geschlossen oder zusammengeführt. |
| 26 | [#11](https://github.com/notapng/notapng-epic-server-menu/issues/11) – Kits importieren | Einmalig importieren. |
| 27 | [#13](https://github.com/notapng/notapng-epic-server-menu/issues/13) – Duels importieren | Später. |
| 28 | [#12](https://github.com/notapng/notapng-epic-server-menu/issues/12) – SmartSpawner importieren | Später. |
| 29 | [#36](https://github.com/notapng/notapng-epic-server-menu/issues/36) – Bessere Bienenstöcke | Spawn-Regel vor der Umsetzung klären. |
| 30 | [#9](https://github.com/notapng/notapng-epic-server-menu/issues/9) – `/sigma-config` | Übergreifendes Konfigurationsmenü zuletzt ergänzen. |

## Geschlossen

Auf ausdrücklichen Nutzerwunsch aus der Arbeitsliste gestrichen und auf GitHub als
**nicht geplant** geschlossen: [#27](https://github.com/notapng/notapng-epic-server-menu/issues/27)
(Umbenennung, früher Chat-Platz 4) und [#25](https://github.com/notapng/notapng-epic-server-menu/issues/25)
(AFK, früher Chat-Platz 11).

Bereits vorher geschlossen: [#1](https://github.com/notapng/notapng-epic-server-menu/issues/1),
[#2](https://github.com/notapng/notapng-epic-server-menu/issues/2),
[#3](https://github.com/notapng/notapng-epic-server-menu/issues/3),
[#5](https://github.com/notapng/notapng-epic-server-menu/issues/5),
[#6](https://github.com/notapng/notapng-epic-server-menu/issues/6) und
[#8](https://github.com/notapng/notapng-epic-server-menu/issues/8).
