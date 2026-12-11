# Projekt Fila

**Sprachen:** [Português](README.MD) · [English](README_EN.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Italiano](README_IT.md) · Deutsch · [Русский](README_RU.md) · [日本語](README_JA.md) · [中文](README_ZH.md) · [العربية](README_AR.md) · [हिन्दी](README_HI.md)

Warteschlangensystem zur Ausgabe von Tickets, zum Aufrufen von Nummern und zur Anzeige auf Monitoren, hauptsächlich entwickelt in **Lazarus / Free Pascal**.

Das Projekt wurde für Schalterbetrieb, Empfangsbereiche, Behörden, Servicestellen, Gesundheitseinrichtungen, Ämter, Schulen, Kliniken und jede Umgebung entwickelt, in der eine Wartenummer ausgegeben, die Aufrufreihenfolge organisiert und der Aufruf auf einem Monitor angezeigt werden muss.

Projektwebsite: http://maurinsoft.com.br/index.php/projeto-fila/

Demovideo:

[![Demo des Projekts Fila](https://img.youtube.com/vi/wPoVD_J6qp4/0.jpg)](https://www.youtube.com/watch?v=wPoVD_J6qp4)

---

## Überblick

Das **Projekt Fila** besteht aus mehreren unabhängigen Modulen, die über das lokale Netzwerk und Konfigurationsdateien zusammenarbeiten.

Die Grundidee ist einfach:

1. der Kunde zieht eine Nummer am Modul **Fila**;
2. die Nummer wird in eine Warteliste aufgenommen;
3. der Mitarbeiter ruft mit dem Modul **Guichê** (Schalter) die nächste Nummer auf;
4. das Modul **Fila** liefert die aufgerufene Nummer zurück;
5. **Guichê** sendet den Aufruf an **PainelDesk**;
6. die Anzeige zeigt Nummer und Schalter und führt einen visuellen Verlauf der letzten Aufrufe;
7. das Modul **Fila** speichert Ausgabe, Aufruf und Status der Nummer in `fila.db` (SQLite) und schreibt aus Kompatibilitätsgründen weiterhin die TXT-Dateien;
8. die Bedienung kann die Zustände **CHAMADA → EM_ATENDIMENTO → FINALIZADA** (aufgerufen → in Bearbeitung → abgeschlossen) durchlaufen oder als **AUSENTE/CANCELADA** (abwesend/storniert) enden;
9. das Panel **web-admin** zeigt Kennzahlen und ermöglicht administrative Aktionen;
10. optional kann das Modul **Contador** weiterhin als externe Integration genutzt werden.

---

## Moduldokumentation

Jedes Modul hat eine eigene Dokumentation (auf Portugiesisch):

| Modul | Dokumentation | Hauptaufgabe |
|---|---|---|
| Fila | [Fila/README.md](Fila/README.md) | Server/Ausgabe von Nummern und Steuerung der Warteschlangen |
| Guichê | [Guiche/README.md](Guiche/README.md) | Mitarbeiterterminal zum Aufrufen von Nummern |
| PainelDesk | [PainelDesk/README.md](PainelDesk/README.md) | TCP-Desktopanzeige für aufgerufene Nummern |
| Contador | [Contador/README.md](Contador/README.md) | Hilfsprogramm, das Aufrufe in SQLite speichert |
| PainelAndroid | [PainelAndroid/README.md](PainelAndroid/README.md) | Anzeige für Android Smart TV / TV-Box |
| Web Admin | [web-admin/README.md](web-admin/README.md) | Kennzahlen, Verlauf und administrative Aktionen |

Benutzerhandbuch (Installation, Ersteinrichtung, täglicher Betrieb und Fehlerbehebung, auf Portugiesisch): [docs/README.md](docs/README.md).

---

## Sprachunterstützung

Die Anwendungen (Fila, Guichê, PainelDesk, Contador und PainelAndroid) und die Windows-Installer unterstützen 10 Sprachen, mit **Portugiesisch als Standard**:

| Code | Sprache |
|---|---|
| `pt` | Português (Standard) |
| `en` | English |
| `es` | Español |
| `fr` | Français |
| `de` | Deutsch |
| `ru` | Русский |
| `ja` | 日本語 |
| `zh` | 中文 (简体) |
| `ar` | العربية |
| `hi` | हिन्दी |

- Die Sprache wird im Installer (Inno Setup) gewählt und kann später im Einstellungsdialog der grafischen Anwendungen geändert werden.
- Die Auswahl wird in `idioma.cfg` (Zeile `IDIOMA=<Code>`) und in der Windows-Registry unter `HKCU\Software\Maurinsoft\Fila\Language` gespeichert.
- Lesereihenfolge: `idioma.cfg` des Benutzers → `idioma.cfg` im Anwendungsordner → Registry HKCU → Registry HKLM → `pt`.
- Die Übersetzungen liegen im Ordner `lang/` (`<Code>.lang`, Originaltext und Übersetzung durch TAB getrennt); die Logik befindet sich in `shared/uIdioma.pas` und `shared/uIdiomaCore.pas`.
- PainelAndroid verwendet die Ressourcen `values-<Code>/strings.xml` und erlaubt den Sprachwechsel in den Einstellungen.

Diese Dokumentation ist auch auf Italienisch verfügbar; die Oberfläche der Anwendungen ist noch nicht ins Italienische übersetzt.

---

## Gesamtarchitektur

```text
+-------------------+          TCP 8095            +-------------------+
|      Guichê       |  ------------------------->  |       Fila        |
| Mitarbeiterplatz  |   fordert nächste Nummer an  | Server/Ausgabe    |
+-------------------+                              +-------------------+
          |
          | TCP 8196
          | sendet aufgerufene Nummer
          v
+-------------------+
|    PainelDesk     |
| Aufrufanzeige     |
+-------------------+

Optional:

+-------------------+
|     Contador      |
| speichert Aufruf  |
| in SQLite         |
+-------------------+
```

---

## Systemmodule

### Fila

Das Modul **Fila** ist der Kern des Systems.

Es ermöglicht bis zu fünf Warteschlangen, die Ausgabe von Tickets, die Steuerung der Nummerierung, das Speichern der Liste offener Nummern, das Abhören der Schalter auf Port `8095` und die Bereitstellung von Anzeigeinformationen auf Port `8096`.

Seit der Überarbeitung des Kerns führt Fila außerdem eine Datenbank `fila.db` im Konfigurationsverzeichnis des Benutzers. Sie speichert Ausgabe, Aufruf, Beginn und Ende der Bedienung, Abwesenheit, Stornierung und einen Ereignisverlauf. Die Dateien `list01.txt` bis `list05.txt` werden weiterhin als Kompatibilitäts- und Wiederherstellungsmechanismus geschrieben.

Der Kern berechnet außerdem die Anzahl Wartender, offene Aufrufe, laufende Bedienungen, abgeschlossene/abwesende/stornierte Nummern des Tages, die durchschnittliche Wartezeit und die durchschnittliche Bedienzeit.

Er bündelt zudem Einstellungen wie Firma, Standort, Druckertyp und -modell, Papiertyp, Bild, Sprachausgabe, Anzeige, Schriftart, geplantes Zurücksetzen und externe Integration über ein Programm.

![Fila](img/fila.png)

---

### Guichê

Das Modul **Guichê** (Schalter) wird vom Mitarbeiter verwendet.

Es verbindet sich mit dem Fila-Server, ruft die nächste Nummer einer Warteschlange auf, führt einen lokalen Verlauf, erlaubt den erneuten Aufruf einer Nummer und sendet die aufgerufene Nummer an bis zu drei konfigurierte Anzeigen.

![Guichê](img/Guiche.png)

---

### PainelDesk

**PainelDesk** ist die Desktopanzeige des Systems.

Sie empfängt TCP-Aufrufe auf Port `8196`, wertet die Aufrufnachrichten aus, zeigt die aktuelle Nummer und den Schalter an, führt einen kleinen visuellen Verlauf, gibt einen Signalton aus und kann die Nummer mithilfe des Sprachausgabe-Hilfsmoduls ansagen.

Außerdem gibt es einen Werbebereich, der Bilder von einer konfigurierten URL herunterlädt.

![Desktopanzeige](img/paineldesktop.png)

---

### Contador

**Contador** ist ein Konsolenprogramm.

Es erhält Parameter über die Befehlszeile und schreibt Datensätze in die Tabelle `registro` einer SQLite-Datenbank. Es kann als externe Integration von Fila genutzt werden, um Aufrufereignisse zu speichern.

Konzeptbeispiel:

```text
contador.exe 3 A015 2
```

In diesem Beispiel:

- `3` ist die Schalternummer;
- `A015` ist die Wartenummer;
- `2` ist der Ereignistyp.

---

## Kommunikationsports

| Port | Quelle | Ziel | Verwendung |
|---:|---|---|---|
| `8095` | Guichê | Fila | nächste Nummer anfordern |
| `8096` | Anzeige/Client | Fila | Abfrage/Übermittlung von Anzeigeinformationen im Modul Fila |
| `8196` | Guichê | PainelDesk | aufgerufene Nummer an die Anzeige senden |
| `8097` | Tablet | Fila | entfernter Touchscreen zum Ziehen einer Nummer |

Im Produktivbetrieb müssen diese Ports in der Firewall freigegeben sein.

---

## Funktionsablauf

```text
Kunde tippt/klickt am Fila-Terminal
        ↓
Fila erzeugt die nächste Nummer des gewählten Typs
        ↓
Fila druckt das Ticket
        ↓
Nummer wird der Liste der passenden Warteschlange hinzugefügt
        ↓
Mitarbeiter drückt die Warteschlangen-Taste in Guichê
        ↓
Guichê sendet eine Anfrage an Fila über Port 8095
        ↓
Fila entnimmt die erste Nummer der Liste und gibt sie an Guichê zurück
        ↓
Status = CHAMADA (aufgerufen)
        ↓
Guichê zeigt die aufgerufene Nummer und speichert sie im Verlauf
        ↓
optional: INICIAR → EM_ATENDIMENTO (in Bearbeitung)
        ↓
FINALIZAR → FINALIZADA (abgeschlossen)
oder AUSENTE (abwesend) / CANCELADA (storniert)
        ↓
Guichê sendet den Aufruf an PainelDesk über Port 8196
        ↓
PainelDesk zeigt Nummer und Schalter, blinkt, gibt einen Ton aus und kann den Aufruf ansagen
        ↓
Optional speichert Contador den Aufruf in SQLite
```

---

## Repository-Struktur

```text
fila/
├── database/              # SQLite-Schema des Kerns
├── docs/                  # Benutzerhandbuch (Installation und Betrieb)
├── lang/                  # Übersetzungsdateien der Anwendungen (<Code>.lang)
├── shared/                # Protokoll, Warteschlangendienst, Typen und SQLite-Repository
├── tests/                 # automatisierte Tests des Kerns
├── web-admin/             # PHP-Administration, Kennzahlen und Aktionen
├── Contador/              # Konsolenprogramm zur Speicherung von Aufrufen in SQLite
│   └── README.md
├── Fila/                  # Hauptanwendung für Ausgabe und Warteschlangensteuerung
│   └── README.md
├── Guiche/                # vom Mitarbeiter genutzte Anwendung
│   └── README.md
├── Painel/Painel_Laz/     # altes Android/LAMW-Anzeigemodul
├── PainelDesk/            # TCP-Desktopanzeige
│   └── README.md
├── PainelAndroid/         # Anzeige für Android TV / TV-Box
│   └── README.md
├── bin/                   # Binärdateien und Distributionsdateien
├── drivers/               # Treiber und externe Abhängigkeiten
├── img/                   # Bilder der Dokumentation
├── tools/SQLiteStudio/    # Hilfswerkzeug für SQLite
├── README.MD              # zentrale Dokumentation (Portugiesisch)
├── README_XX.md           # zentrale Dokumentation in weiteren Sprachen
└── readme.txt             # alte Build-Anleitung für Android/LAMW
```

---

## Verwendete Technologien

- Lazarus / Free Pascal;
- LCL;
- lNet / `lnetvisual`;
- Indy / `indylaz`;
- Synapse / `laz_synapse`;
- UniqueInstance;
- RxLib / `rxnew`;
- LazSerialPort;
- DataPortLasarus;
- Fortes Report for Lazarus;
- ZeosDB im Modul Contador;
- SQLDB / SQLite3Conn im Fila-Kern;
- SQLite im Modul Contador;
- LAMW in Teilen des Android-Projekts;
- Inno Setup für Windows-Pakete.

---

## Allgemeine Entwicklungsvoraussetzungen

- installiertes Lazarus;
- kompatibles Free Pascal;
- von jedem Projekt benötigte Lazarus-Pakete;
- Thermodruckertreiber, falls verwendet;
- zur Architektur des Programms passende `sqlite3.dll` unter Windows, für den neuen SQLite-Verlauf von Fila und für Contador;
- Firewall-Freigaben für die Ports `8095`, `8096` und `8196`;
- Zugriffsrecht auf die serielle Schnittstelle bei seriellen Druckern;
- eingerichtete LAMW-Umgebung, wenn an der Android-Version gearbeitet wird.

---

## Schnelles Kompilieren

### Fila

In Lazarus öffnen:

```text
Fila/Fila.lpi
```

Projekt kompilieren und die Anwendung `Fila` starten.

### Guichê

In Lazarus öffnen:

```text
Guiche/Guiche.lpi
```

Projekt kompilieren und die Anwendung `Guiche` starten.

### PainelDesk

Das Projekt der Desktopanzeige im Ordner öffnen:

```text
PainelDesk/
```

Anzeige kompilieren und starten.

### Contador

In Lazarus öffnen:

```text
Contador/src/contador.lpi
```

Das Konsolenprogramm kompilieren.

---

## Grundlegende Installationskonfiguration

Beispiel für ein lokales Netzwerk:

```text
Rechner 1 - Fila-Server
IP: 192.168.0.10
Ports: 8095 und 8096
Thermodrucker angeschlossen

Rechner 2 - Guichê 1
Fila-IP: 192.168.0.10
Schalternummer: 1
Anzeige 1: 192.168.0.20

Rechner 3 - PainelDesk
IP: 192.168.0.20
Port: 8196
```

Empfohlene Startreihenfolge:

1. **Fila** starten;
2. **PainelDesk** konfigurieren und starten;
3. **Guichê** konfigurieren und starten;
4. Ausgabe einer Nummer testen;
5. Aufruf am Schalter testen;
6. Anzeige auf dem Monitor prüfen.

---

## Bedienzyklus

Der strukturierte Zyklus einer Nummer:

```text
AGUARDANDO (wartend)
   ↓ Aufruf
CHAMADA (aufgerufen)
   ├─→ AUSENTE (abwesend)
   ├─→ CANCELADA (storniert)
   ↓ starten
EM_ATENDIMENTO (in Bearbeitung)
   ├─→ AUSENTE (abwesend)
   ├─→ CANCELADA (storniert)
   ↓ abschließen
FINALIZADA (abgeschlossen)
```

Das Protokoll bleibt mit den alten Nachrichten kompatibel und ergänzt optionale Befehle:

```text
ATENDIMENTO:INICIAR>A015>3>;
ATENDIMENTO:FINALIZAR>A015>3>;
ATENDIMENTO:AUSENTE>A015>3>;
ATENDIMENTO:CANCELAR>A015>3>Grund;
```

Der Server antwortet mit `ATENDIMENTO:OK>...` oder `ATENDIMENTO:ERRO>...`.

---

## Web-Administration

Der Ordner `web-admin/` enthält ein PHP-Panel. Es liest Kennzahlen und Verlauf aus `fila.db`, sendet Statusänderungen jedoch über Port `8095` an den Fila-Server, damit SQLite und die im Speicher gehaltene Warteschlange nicht auseinanderlaufen.

Die Konfiguration erfolgt über die Variablen `FILA_DB_PATH`, `FILA_ADMIN_TOKEN`, `FILA_HOST` und `FILA_PORT`.

---

## Nachrichtenprotokolle

Das System verwendet einfache Textnachrichten.

Beispiele aus dem Quellcode:

```text
Fila:<Typ>><Schalter>;
Fila:<Nummer>
FILA:<Nummer>><Schalter>;
GUICHE><Schalter>:<Nummer>;
GRUPO><Gruppe>:<Beschreibung>;
```

Diese Nachrichten werden zwischen Fila, Guichê und PainelDesk ausgetauscht.

---

## Wichtige Hinweise

- Fila muss laufen, bevor Guichê Nummern anfordert.
- PainelDesk muss auf Port `8196` lauschen, um Aufrufe zu empfangen.
- Die Firewall kann die TCP-Kommunikation blockieren.
- Einstellungen werden in lokalen Dateien gespeichert.
- Das Modul Contador benötigt unter Windows SQLite, Zeos und `sqlite3.dll`.
- Einige Projektteile sind älter, vor allem im Bereich Android/LAMW.
- Die Struktur ist historisch gewachsen; manche Namen und Ordner spiegeln noch frühere Entscheidungen wider.

---

## Projektstatus

Das Projekt ist funktionsfähig und wurde bereits im Praxisbetrieb eingesetzt.

In der Originaldokumentation genannte Einrichtung:

- Secretaria da Saúde de Ribeirão Preto (Gesundheitsbehörde von Ribeirão Preto)

---

## Empfohlene Verbesserungen

Für die weitere Entwicklung:

- Kommunikationsprotokoll in einem eigenen Dokument formalisieren;
- versionierte Releases mit getrennten Programmen erstellen;
- Ordnernamen überprüfen und Groß-/Kleinschreibung vereinheitlichen;
- eine explizite Lizenz zum Repository hinzufügen;
- alte Android/LAMW-Module überarbeiten;
- aktuellen Windows-Installer erstellen;
- Benutzer-, Installations- und Entwicklerdokumentation trennen;
- aktuelle Screenshots aller Module hinzufügen;
- Tests der TCP-Kommunikation hinzufügen;
- Windows/Linux-Kompatibilität je Modul prüfen.

---

## Autor

Entwickelt von **Marcelo Maurin Martins**.

GitHub: https://github.com/marcelomaurin

Website: http://maurinsoft.com.br/

---

## CI für Guichê

Neben den Kerntests enthält das Repository den Workflow **Guiche full Lazarus build**, der den Guichê-Client vollständig unter Linux/GTK2 kompiliert und das Programm als Artefakt `Guiche-linux-x86_64` veröffentlicht.

Guichê benötigt für die Kommunikation nur noch LCL + lNet. Ungenutzte Altabhängigkeiten zu Indy und DataPort wurden aus diesem Modul entfernt.
