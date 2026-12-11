# Progetto Fila

**Lingue:** [Português](README.MD) · [English](README_EN.md) · [Español](README_ES.md) · [Français](README_FR.md) · Italiano · [Deutsch](README_DE.md) · [Русский](README_RU.md) · [日本語](README_JA.md) · [中文](README_ZH.md) · [العربية](README_AR.md) · [हिन्दी](README_HI.md)

Sistema di gestione delle code per l'emissione di biglietti, la chiamata dei numeri e la visualizzazione su display, sviluppato principalmente in **Lazarus / Free Pascal**.

Il progetto è nato per sportelli, reception, uffici pubblici, centri servizi, strutture sanitarie, enti, scuole, cliniche o qualsiasi ambiente in cui sia necessario emettere un numero, organizzare l'ordine di chiamata e mostrare il servizio su un display.

Sito del progetto: http://maurinsoft.com.br/index.php/projeto-fila/

Video dimostrativo:

[![Dimostrazione del Progetto Fila](https://img.youtube.com/vi/wPoVD_J6qp4/0.jpg)](https://www.youtube.com/watch?v=wPoVD_J6qp4)

---

## Panoramica

Il **Progetto Fila** è composto da diversi moduli indipendenti che lavorano insieme tramite rete locale e file di configurazione.

L'idea centrale è semplice:

1. l'utente ritira un numero nel modulo **Fila**;
2. il numero entra in una lista di servizio;
3. l'operatore usa il modulo **Guichê** (sportello) per chiamare il numero successivo;
4. il modulo **Fila** restituisce il numero chiamato;
5. **Guichê** invia la chiamata a **PainelDesk**;
6. il display mostra il numero e lo sportello, e mantiene uno storico visivo delle ultime chiamate;
7. il modulo **Fila** registra emissione, chiamata e stato del numero in `fila.db` (SQLite), mantenendo i file TXT per compatibilità;
8. il servizio può seguire gli stati **CHAMADA → EM_ATENDIMENTO → FINALIZADA** (chiamato → in servizio → concluso), oppure terminare come **AUSENTE/CANCELADA** (assente/annullato);
9. il pannello **web-admin** presenta indicatori e consente azioni amministrative;
10. facoltativamente, il modulo **Contador** può ancora essere usato come integrazione esterna.

---

## Documentazione dei moduli

Ogni modulo ha la propria documentazione (in portoghese):

| Modulo | Documentazione | Funzione principale |
|---|---|---|
| Fila | [Fila/README.md](Fila/README.md) | server/emettitore di numeri e controllore delle code |
| Guichê | [Guiche/README.md](Guiche/README.md) | terminale dell'operatore per chiamare i numeri |
| PainelDesk | [PainelDesk/README.md](PainelDesk/README.md) | display desktop TCP che mostra i numeri chiamati |
| Contador | [Contador/README.md](Contador/README.md) | eseguibile ausiliario che registra le chiamate in SQLite |
| PainelAndroid | [PainelAndroid/README.md](PainelAndroid/README.md) | display per Smart TV Android / TV Box |
| Web Admin | [web-admin/README.md](web-admin/README.md) | indicatori, storico e azioni amministrative |

Manuale utente (installazione, primo utilizzo, operatività quotidiana e risoluzione dei problemi, in portoghese): [docs/README.md](docs/README.md).

---

## Supporto delle lingue

Le applicazioni (Fila, Guichê, PainelDesk, Contador e PainelAndroid) e gli installer Windows supportano 10 lingue, con il **portoghese come lingua predefinita**:

| Codice | Lingua |
|---|---|
| `pt` | Português (predefinita) |
| `en` | English |
| `es` | Español |
| `fr` | Français |
| `de` | Deutsch |
| `ru` | Русский |
| `ja` | 日本語 |
| `zh` | 中文 (简体) |
| `ar` | العربية |
| `hi` | हिन्दी |

- La lingua si sceglie nell'installer (Inno Setup) e può essere cambiata in seguito nella schermata di configurazione delle applicazioni grafiche.
- La scelta viene salvata in `idioma.cfg` (riga `IDIOMA=<codice>`) e nel registro di Windows in `HKCU\Software\Maurinsoft\Fila\Language`.
- Ordine di lettura: `idioma.cfg` dell'utente → `idioma.cfg` della cartella dell'applicazione → registro HKCU → registro HKLM → `pt`.
- Le traduzioni si trovano nella cartella `lang/` (`<codice>.lang`, testo originale e traduzione separati da TAB); la logica è in `shared/uIdioma.pas` e `shared/uIdiomaCore.pas`.
- PainelAndroid usa le risorse `values-<codice>/strings.xml` e consente di cambiare lingua nelle impostazioni.

**Nota:** l'italiano è disponibile solo in questa documentazione; l'interfaccia delle applicazioni non è ancora tradotta in italiano.

---

## Architettura generale

```text
+-------------------+          TCP 8095            +-------------------+
|      Guichê       |  ------------------------->  |       Fila        |
| terminale operat. |   richiede numero successivo | server/emettitore |
+-------------------+                              +-------------------+
          |
          | TCP 8196
          | invia numero chiamato
          v
+-------------------+
|    PainelDesk     |
| display chiamate  |
+-------------------+

Facoltativo:

+-------------------+
|     Contador      |
| registra chiamata |
| in SQLite         |
+-------------------+
```

---

## Moduli del sistema

### Fila

Il modulo **Fila** è il nucleo del sistema.

Consente di configurare fino a cinque code, emettere biglietti, controllare la numerazione, salvare la lista dei numeri in attesa, ascoltare gli sportelli sulla porta `8095` e fornire informazioni al display sulla porta `8096`.

Dopo il refactoring del nucleo, Fila mantiene anche un database `fila.db` nella directory di configurazione dell'utente. Il database registra emissione, chiamata, inizio e fine del servizio, assenza, annullamento e storico degli eventi. I file da `list01.txt` a `list05.txt` continuano a essere scritti come meccanismo di compatibilità e recupero.

Il nucleo calcola inoltre il numero di persone in attesa, le chiamate pendenti, i servizi in corso, i numeri conclusi/assenti/annullati del giorno, il tempo medio di attesa e il tempo medio di servizio.

Concentra anche impostazioni come azienda, sede, tipo e modello di stampante, tipo di carta, immagine, sintesi vocale, display, carattere, reset programmato e integrazione esterna tramite eseguibile.

![Fila](img/fila.png)

---

### Guichê

Il modulo **Guichê** (sportello) è usato dall'operatore.

Si connette al server Fila, chiama il numero successivo di una coda, mantiene uno storico locale, consente di richiamare un numero e invia il numero chiamato a un massimo di tre display configurati.

![Guichê](img/Guiche.png)

---

### PainelDesk

**PainelDesk** è il display desktop del sistema.

Ascolta le chiamate TCP sulla porta `8196`, interpreta i messaggi di chiamata, mostra il numero corrente e lo sportello, conserva un piccolo storico visivo, emette un avviso sonoro e può pronunciare il numero tramite il modulo ausiliario di sintesi vocale.

Dispone anche di un'area annunci che scarica immagini da un URL configurato.

![Display desktop](img/paineldesktop.png)

---

### Contador

**Contador** è un'utilità da console.

Riceve parametri dalla riga di comando e scrive record nella tabella `registro` di un database SQLite. Può essere usato come integrazione esterna di Fila per memorizzare gli eventi di chiamata.

Esempio concettuale:

```text
contador.exe 3 A015 2
```

In questo esempio:

- `3` è il numero dello sportello;
- `A015` è il numero del biglietto;
- `2` è il tipo di evento.

---

## Porte di comunicazione

| Porta | Origine | Destinazione | Uso |
|---:|---|---|---|
| `8095` | Guichê | Fila | richiedere il numero successivo |
| `8096` | Display/client | Fila | consultazione/invio di informazioni del display nel modulo Fila |
| `8196` | Guichê | PainelDesk | inviare il numero chiamato al display |
| `8097` | Tablet | Fila | touch screen remoto per ritirare il numero |

In un ambiente reale, queste porte devono essere aperte nel firewall.

---

## Flusso funzionale

```text
L'utente tocca/clicca sul terminale Fila
        ↓
Fila genera il numero successivo del tipo selezionato
        ↓
Fila stampa il biglietto
        ↓
Il numero viene aggiunto alla lista della coda corrispondente
        ↓
L'operatore preme il pulsante della coda in Guichê
        ↓
Guichê invia la richiesta a Fila sulla porta 8095
        ↓
Fila rimuove il primo numero dalla lista e lo restituisce a Guichê
        ↓
stato = CHAMADA (chiamato)
        ↓
Guichê mostra il numero chiamato e lo registra nello storico
        ↓
facoltativo: INICIAR → EM_ATENDIMENTO (in servizio)
        ↓
FINALIZAR → FINALIZADA (concluso)
oppure AUSENTE (assente) / CANCELADA (annullato)
        ↓
Guichê invia la chiamata a PainelDesk sulla porta 8196
        ↓
PainelDesk mostra numero e sportello, lampeggia, emette un suono e può annunciare la chiamata
        ↓
Facoltativamente, Contador registra la chiamata in SQLite
```

---

## Struttura del repository

```text
fila/
├── database/              # schema SQLite del nucleo
├── docs/                  # manuale utente (installazione e utilizzo)
├── lang/                  # file di traduzione delle applicazioni (<codice>.lang)
├── shared/                # protocollo, servizio code, tipi e repository SQLite
├── tests/                 # test automatici del nucleo
├── web-admin/             # amministrazione PHP, indicatori e azioni
├── Contador/              # utilità console che registra le chiamate in SQLite
│   └── README.md
├── Fila/                  # applicazione principale di emissione e controllo code
│   └── README.md
├── Guiche/                # applicazione usata dall'operatore
│   └── README.md
├── Painel/Painel_Laz/     # vecchio modulo display Android/LAMW
├── PainelDesk/            # display desktop TCP
│   └── README.md
├── PainelAndroid/         # display per Android TV / TV Box
│   └── README.md
├── bin/                   # binari e file di distribuzione
├── drivers/               # driver e dipendenze esterne
├── img/                   # immagini usate nella documentazione
├── tools/SQLiteStudio/    # strumento ausiliario per SQLite
├── README.MD              # documentazione principale (portoghese)
├── README_XX.md           # documentazione principale in altre lingue
└── readme.txt             # vecchie istruzioni di build Android/LAMW
```

---

## Tecnologie utilizzate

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
- ZeosDB nel modulo Contador;
- SQLDB / SQLite3Conn nel nucleo di Fila;
- SQLite nel modulo Contador;
- LAMW in parte del progetto Android;
- Inno Setup per il packaging Windows.

---

## Requisiti generali di sviluppo

- Lazarus installato;
- Free Pascal compatibile;
- pacchetti Lazarus richiesti da ciascun progetto;
- driver della stampante termica, se utilizzata;
- `sqlite3.dll` compatibile con l'architettura dell'eseguibile su Windows, per il nuovo storico SQLite di Fila e per Contador;
- permessi del firewall per le porte `8095`, `8096` e `8196`;
- permesso di accesso alla porta seriale, se si usa una stampante seriale;
- ambiente LAMW configurato, se si lavora sulla versione Android.

---

## Compilazione rapida

### Fila

Aprire in Lazarus:

```text
Fila/Fila.lpi
```

Compilare il progetto ed eseguire l'applicazione `Fila`.

### Guichê

Aprire in Lazarus:

```text
Guiche/Guiche.lpi
```

Compilare il progetto ed eseguire l'applicazione `Guiche`.

### PainelDesk

Aprire il progetto del display desktop nella cartella:

```text
PainelDesk/
```

Compilare ed eseguire il display.

### Contador

Aprire in Lazarus:

```text
Contador/src/contador.lpi
```

Compilare l'eseguibile da console.

---

## Configurazione base di installazione

Esempio di rete locale:

```text
Computer 1 - Server Fila
IP: 192.168.0.10
Porte: 8095 e 8096
Stampante termica collegata

Computer 2 - Guichê 1
IP di Fila: 192.168.0.10
Numero sportello: 1
Display 1: 192.168.0.20

Computer 3 - PainelDesk
IP: 192.168.0.20
Porta: 8196
```

Ordine di avvio consigliato:

1. avviare **Fila**;
2. configurare e avviare **PainelDesk**;
3. configurare e avviare **Guichê**;
4. provare l'emissione di un numero;
5. provare la chiamata dallo sportello;
6. verificare la visualizzazione sul display.

---

## Ciclo di servizio

Il ciclo strutturato del numero è:

```text
AGUARDANDO (in attesa)
   ↓ chiamata
CHAMADA (chiamato)
   ├─→ AUSENTE (assente)
   ├─→ CANCELADA (annullato)
   ↓ avvia
EM_ATENDIMENTO (in servizio)
   ├─→ AUSENTE (assente)
   ├─→ CANCELADA (annullato)
   ↓ concludi
FINALIZADA (concluso)
```

Il protocollo resta compatibile con i vecchi messaggi e aggiunge comandi opzionali:

```text
ATENDIMENTO:INICIAR>A015>3>;
ATENDIMENTO:FINALIZAR>A015>3>;
ATENDIMENTO:AUSENTE>A015>3>;
ATENDIMENTO:CANCELAR>A015>3>motivo;
```

Il server risponde con `ATENDIMENTO:OK>...` o `ATENDIMENTO:ERRO>...`.

---

## Amministrazione web

La cartella `web-admin/` contiene un pannello PHP. Interroga `fila.db` per indicatori e storico, ma invia i cambi di stato al server Fila sulla porta `8095`, evitando divergenze tra SQLite e la coda mantenuta in memoria.

La configurazione usa le variabili `FILA_DB_PATH`, `FILA_ADMIN_TOKEN`, `FILA_HOST` e `FILA_PORT`.

---

## Protocolli dei messaggi

Il sistema usa semplici messaggi di testo.

Esempi rilevati nel codice sorgente:

```text
Fila:<tipo>><sportello>;
Fila:<numero>
FILA:<numero>><sportello>;
GUICHE><sportello>:<numero>;
GRUPO><gruppo>:<descrizione>;
```

Questi messaggi sono scambiati tra Fila, Guichê e PainelDesk.

---

## Note importanti

- Fila deve essere attivo prima che Guichê richieda numeri.
- PainelDesk deve essere in ascolto sulla porta `8196` per ricevere le chiamate.
- Il firewall può bloccare la comunicazione TCP.
- Le impostazioni sono salvate in file locali.
- Il modulo Contador dipende da SQLite, Zeos e `sqlite3.dll` su Windows.
- Alcune parti del progetto sono datate, soprattutto quelle legate ad Android/LAMW.
- La struttura si è evoluta nel tempo, quindi alcuni nomi e cartelle riflettono ancora scelte storiche.

---

## Stato del progetto

Il progetto è funzionante e ha una storia di utilizzo reale.

Ente citato nella documentazione originale:

- Secretaria da Saúde de Ribeirão Preto (Assessorato alla Salute di Ribeirão Preto)

---

## Miglioramenti consigliati

Per l'evoluzione futura:

- formalizzare il protocollo di comunicazione in un documento dedicato;
- creare release per versione con eseguibili separati;
- rivedere i nomi delle cartelle e uniformare maiuscole/minuscole;
- aggiungere una licenza esplicita al repository;
- rivedere i vecchi moduli Android/LAMW;
- creare un installer Windows aggiornato;
- separare la documentazione per utenti, installazione e sviluppatori;
- aggiungere screenshot aggiornati di tutti i moduli;
- aggiungere test di comunicazione TCP;
- validare la compatibilità Windows/Linux per modulo.

---

## Autore

Sviluppato da **Marcelo Maurin Martins**.

GitHub: https://github.com/marcelomaurin

Sito: http://maurinsoft.com.br/

---

## CI di Guichê

Oltre ai test del nucleo, il repository include il workflow **Guiche full Lazarus build**, che compila completamente il client Guichê su Linux/GTK2 e pubblica l'eseguibile come artefatto `Guiche-linux-x86_64`.

Guichê ora dipende solo da LCL + lNet per la comunicazione. Le dipendenze storiche inutilizzate da Indy e DataPort sono state rimosse da questo modulo.
