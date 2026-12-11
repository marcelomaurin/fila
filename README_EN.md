# Fila Project

**Languages:** [Português](README.MD) · English · [Español](README_ES.md) · [Français](README_FR.md) · [Italiano](README_IT.md) · [Deutsch](README_DE.md) · [Русский](README_RU.md) · [日本語](README_JA.md) · [中文](README_ZH.md) · [العربية](README_AR.md) · [हिन्दी](README_HI.md)

Queue management system for ticket issuing, ticket calling and display panels, developed mainly in **Lazarus / Free Pascal**.

The project was created for counter service, reception desks, public offices, service centers, health units, government offices, schools, clinics or any place where you need to issue a ticket, organize the calling order and show the service on a display panel.

Project website: http://maurinsoft.com.br/index.php/projeto-fila/

Demo video:

[![Fila Project demo](https://img.youtube.com/vi/wPoVD_J6qp4/0.jpg)](https://www.youtube.com/watch?v=wPoVD_J6qp4)

---

## Overview

The **Fila Project** is made of several independent modules that work together over a local network and configuration files.

The core idea is simple:

1. the customer takes a ticket at the **Fila** module;
2. the ticket enters a service list;
3. the attendant uses the **Guichê** (counter desk) module to call the next ticket;
4. the **Fila** module returns the called ticket;
5. **Guichê** sends the call to **PainelDesk**;
6. the panel shows the ticket and the desk, and keeps a visual history of the latest calls;
7. the **Fila** module records issue, call and ticket state in `fila.db` (SQLite), keeping the TXT files for compatibility;
8. the service can follow the states **CHAMADA → EM_ATENDIMENTO → FINALIZADA** (called → in service → finished), or end as **AUSENTE/CANCELADA** (absent/cancelled);
9. the **web-admin** panel shows indicators and allows administrative actions;
10. optionally, the **Contador** module can still be used as an external integration.

---

## Module documentation

Each module has its own documentation (in Portuguese):

| Module | Documentation | Main role |
|---|---|---|
| Fila | [Fila/README.md](Fila/README.md) | ticket server/issuer and queue controller |
| Guichê | [Guiche/README.md](Guiche/README.md) | attendant terminal to call tickets |
| PainelDesk | [PainelDesk/README.md](PainelDesk/README.md) | TCP desktop panel that displays called tickets |
| Contador | [Contador/README.md](Contador/README.md) | helper executable that records calls in SQLite |
| PainelAndroid | [PainelAndroid/README.md](PainelAndroid/README.md) | panel for Android Smart TV / TV Box |
| Web Admin | [web-admin/README.md](web-admin/README.md) | indicators, history and administrative actions |

User manual (installation, first use, daily operation and troubleshooting, in Portuguese): [docs/README.md](docs/README.md).

---

## Language support

The applications (Fila, Guichê, PainelDesk, Contador and PainelAndroid) and the Windows installers support 10 languages, with **Portuguese as the default**:

| Code | Language |
|---|---|
| `pt` | Português (default) |
| `en` | English |
| `es` | Español |
| `fr` | Français |
| `de` | Deutsch |
| `ru` | Русский |
| `ja` | 日本語 |
| `zh` | 中文 (简体) |
| `ar` | العربية |
| `hi` | हिन्दी |

- The language is chosen in the installer (Inno Setup) and can be changed later in the settings screen of the graphical applications.
- The choice is saved in `idioma.cfg` (line `IDIOMA=<code>`) and in the Windows registry at `HKCU\Software\Maurinsoft\Fila\Language`.
- Lookup order: user `idioma.cfg` → `idioma.cfg` in the application folder → HKCU registry → HKLM registry → `pt`.
- Translations live in the `lang/` folder (`<code>.lang`, original text and translation separated by TAB); the logic is in `shared/uIdioma.pas` and `shared/uIdiomaCore.pas`.
- PainelAndroid uses `values-<code>/strings.xml` resources and lets you change the language in its settings.

This documentation is also available in Italian; the application interface is not yet translated into Italian.

---

## General architecture

```text
+-------------------+          TCP 8095            +-------------------+
|      Guichê       |  ------------------------->  |       Fila        |
| attendant desk    |   requests next ticket       |  server/issuer    |
+-------------------+                              +-------------------+
          |
          | TCP 8196
          | sends called ticket
          v
+-------------------+
|    PainelDesk     |
|   call display    |
+-------------------+

Optional:

+-------------------+
|     Contador      |
|  records call     |
|  in SQLite        |
+-------------------+
```

---

## System modules

### Fila

The **Fila** module is the core of the system.

It lets you configure up to five queues, issue tickets, control numbering, save the list of pending tickets, listen to the counter desks on port `8095` and provide panel information on port `8096`.

Since the core refactoring, Fila also keeps a `fila.db` database in the user's configuration directory. The database records issue, call, start and end of service, absence, cancellation and an event history. The files `list01.txt` to `list05.txt` are still written as a compatibility and recovery mechanism.

The core also computes the number of people waiting, pending calls, services in progress, finished/absent/cancelled tickets of the day, average waiting time and average service time.

It also holds settings such as company, location, printer type, printer model, paper type, image, speech, panel, font, scheduled reset and external integration through an executable.

![Fila](img/fila.png)

---

### Guichê

The **Guichê** (counter desk) module is used by the attendant.

It connects to the Fila server, calls the next ticket of a queue, keeps a local history, allows recalling a ticket and sends the called ticket to up to three configured panels.

![Guichê](img/Guiche.png)

---

### PainelDesk

**PainelDesk** is the system's desktop display panel.

It listens for TCP calls on port `8196`, parses call messages, displays the current ticket, shows the desk, keeps a small visual history, plays an audible alert and can speak the ticket using the speech helper module.

It also has an advertising area that downloads images from a configured URL.

![Desktop Panel](img/paineldesktop.png)

---

### Contador

**Contador** is a console utility.

It receives parameters on the command line and writes records to the `registro` table of a SQLite database. It can be used as an external integration of Fila to persist call events.

Conceptual example:

```text
contador.exe 3 A015 2
```

In this example:

- `3` is the desk number;
- `A015` is the ticket;
- `2` is the event type.

---

## Communication ports

| Port | Source | Destination | Use |
|---:|---|---|---|
| `8095` | Guichê | Fila | request next ticket |
| `8096` | Panel/client | Fila | query/send panel information in the Fila module |
| `8196` | Guichê | PainelDesk | send the called ticket to the panel |
| `8097` | Tablet | Fila | remote touch screen for taking tickets |

In a real deployment, these ports must be open in the firewall.

---

## Functional flow

```text
Customer taps/clicks the Fila terminal
        ↓
Fila generates the next ticket of the selected type
        ↓
Fila prints the ticket
        ↓
Ticket is added to the list of the corresponding queue
        ↓
Attendant presses the queue button in Guichê
        ↓
Guichê sends a request to Fila on port 8095
        ↓
Fila removes the first ticket from the list and returns it to Guichê
        ↓
status = CHAMADA (called)
        ↓
Guichê shows the called ticket and records it in the history
        ↓
optionally: INICIAR (start) → EM_ATENDIMENTO (in service)
        ↓
FINALIZAR (finish) → FINALIZADA (finished)
or AUSENTE (absent) / CANCELADA (cancelled)
        ↓
Guichê sends the call to PainelDesk on port 8196
        ↓
PainelDesk shows ticket and desk, blinks, plays a sound and can speak the call
        ↓
Optionally, Contador records the call in SQLite
```

---

## Repository structure

```text
fila/
├── database/              # SQLite schema of the core
├── docs/                  # user manual (installation and operation)
├── lang/                  # application translation files (<code>.lang)
├── shared/                # protocol, queue service, types and SQLite repository
├── tests/                 # automated tests of the core
├── web-admin/             # PHP administration, indicators and actions
├── Contador/              # console utility that records calls in SQLite
│   └── README.md
├── Fila/                  # main ticket issuing and queue control application
│   └── README.md
├── Guiche/                # application used by the attendant
│   └── README.md
├── Painel/Painel_Laz/     # legacy Android/LAMW panel module
├── PainelDesk/            # TCP desktop panel
│   └── README.md
├── PainelAndroid/         # panel for Android TV / TV Box
│   └── README.md
├── bin/                   # binaries and distribution files
├── drivers/               # drivers and external dependencies
├── img/                   # images used in the documentation
├── tools/SQLiteStudio/    # SQLite helper tool
├── README.MD              # main documentation (Portuguese)
├── README_XX.md           # main documentation in other languages
└── readme.txt             # old Android/LAMW build instructions
```

---

## Technologies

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
- ZeosDB in the Contador module;
- SQLDB / SQLite3Conn in the Fila core;
- SQLite in the Contador module;
- LAMW in part of the Android project;
- Inno Setup for Windows packaging.

---

## General development requirements

- Lazarus installed;
- compatible Free Pascal;
- Lazarus packages required by each project;
- thermal printer drivers, when used;
- `sqlite3.dll` matching the executable's architecture on Windows, for the new Fila SQLite history and for Contador;
- firewall permissions for ports `8095`, `8096` and `8196`;
- serial port permission, when using a serial printer;
- LAMW environment configured, if you work on the Android version.

---

## Quick build

### Fila

Open in Lazarus:

```text
Fila/Fila.lpi
```

Build the project and run the `Fila` application.

### Guichê

Open in Lazarus:

```text
Guiche/Guiche.lpi
```

Build the project and run the `Guiche` application.

### PainelDesk

Open the desktop panel project in the folder:

```text
PainelDesk/
```

Build and run the panel.

### Contador

Open in Lazarus:

```text
Contador/src/contador.lpi
```

Build the console executable.

---

## Basic deployment configuration

Local network example:

```text
Computer 1 - Fila server
IP: 192.168.0.10
Ports: 8095 and 8096
Thermal printer attached

Computer 2 - Guichê 1
Fila IP: 192.168.0.10
Desk number: 1
Panel 1: 192.168.0.20

Computer 3 - PainelDesk
IP: 192.168.0.20
Port: 8196
```

Recommended start order:

1. start **Fila**;
2. configure and start **PainelDesk**;
3. configure and start **Guichê**;
4. test ticket issuing;
5. test calling from the desk;
6. check the display on the panel.

---

## Service cycle

The structured ticket cycle is:

```text
AGUARDANDO (waiting)
   ↓ call
CHAMADA (called)
   ├─→ AUSENTE (absent)
   ├─→ CANCELADA (cancelled)
   ↓ start
EM_ATENDIMENTO (in service)
   ├─→ AUSENTE (absent)
   ├─→ CANCELADA (cancelled)
   ↓ finish
FINALIZADA (finished)
```

The protocol stays compatible with the old messages and adds optional commands:

```text
ATENDIMENTO:INICIAR>A015>3>;
ATENDIMENTO:FINALIZAR>A015>3>;
ATENDIMENTO:AUSENTE>A015>3>;
ATENDIMENTO:CANCELAR>A015>3>reason;
```

The server replies with `ATENDIMENTO:OK>...` or `ATENDIMENTO:ERRO>...`.

---

## Web administration

The `web-admin/` folder contains a PHP panel. It queries `fila.db` for indicators and history, but sends state changes to the Fila server on port `8095`, avoiding divergence between SQLite and the in-memory queue.

Configuration uses the variables `FILA_DB_PATH`, `FILA_ADMIN_TOKEN`, `FILA_HOST` and `FILA_PORT`.

---

## Message protocols

The system uses simple text messages.

Examples found in the source code:

```text
Fila:<type>><desk>;
Fila:<ticket>
FILA:<ticket>><desk>;
GUICHE><desk>:<ticket>;
GRUPO><group>:<description>;
```

These messages are exchanged between Fila, Guichê and PainelDesk.

---

## Important notes

- Fila must be running before Guichê requests tickets.
- PainelDesk must be listening on port `8196` to receive calls.
- The firewall may block TCP communication.
- Settings are saved in local files.
- The Contador module depends on SQLite, Zeos and `sqlite3.dll` on Windows.
- Some parts of the project are old, mainly those related to Android/LAMW.
- The structure has evolved over time, so some names and folders still reflect legacy decisions.

---

## Project status

The project is functional and has a history of real-world use.

Organization mentioned in the original documentation:

- Secretaria da Saúde de Ribeirão Preto (Ribeirão Preto Health Department)

---

## Recommended improvements

For future evolution:

- formalize the communication protocol in its own document;
- create versioned releases with separate executables;
- review folder names and standardize letter case;
- add an explicit license to the repository;
- review the old Android/LAMW modules;
- create an updated Windows installer;
- separate user, installation and developer documentation;
- add up-to-date screenshots of all modules;
- add TCP communication tests;
- validate Windows/Linux compatibility per module.

---

## Author

Developed by **Marcelo Maurin Martins**.

GitHub: https://github.com/marcelomaurin

Website: http://maurinsoft.com.br/

---

## Guichê CI

Besides the core tests, the repository has the **Guiche full Lazarus build** workflow, which fully builds the Guichê client on Linux/GTK2 and publishes the executable as the `Guiche-linux-x86_64` artifact.

Guichê now depends only on LCL + lNet for communication. Unused legacy Indy and DataPort dependencies were removed from this module.
