# Projet Fila

**Langues :** [Português](README.MD) · [English](README_EN.md) · [Español](README_ES.md) · Français · [Italiano](README_IT.md) · [Deutsch](README_DE.md) · [Русский](README_RU.md) · [日本語](README_JA.md) · [中文](README_ZH.md) · [العربية](README_AR.md) · [हिन्दी](README_HI.md)

Système de gestion de files d'attente : émission de tickets, appel des numéros et affichage sur écran, développé principalement en **Lazarus / Free Pascal**.

Le projet a été conçu pour l'accueil au guichet, les réceptions, les services publics, les points d'accueil, les établissements de santé, les administrations, les écoles, les cliniques ou tout lieu où il faut délivrer un ticket, organiser l'ordre de passage et afficher l'appel sur un écran.

Site du projet : http://maurinsoft.com.br/index.php/projeto-fila/

Vidéo de démonstration :

[![Démonstration du Projet Fila](https://img.youtube.com/vi/wPoVD_J6qp4/0.jpg)](https://www.youtube.com/watch?v=wPoVD_J6qp4)

---

## Vue d'ensemble

Le **Projet Fila** se compose de plusieurs modules indépendants qui fonctionnent ensemble via le réseau local et des fichiers de configuration.

L'idée centrale est simple :

1. l'usager prend un ticket au module **Fila** ;
2. le ticket entre dans une liste d'attente ;
3. l'agent utilise le module **Guichê** (guichet) pour appeler le ticket suivant ;
4. le module **Fila** renvoie le ticket appelé ;
5. **Guichê** envoie l'appel à **PainelDesk** ;
6. l'écran affiche le ticket et le guichet, et conserve un historique visuel des derniers appels ;
7. le module **Fila** enregistre l'émission, l'appel et l'état du ticket dans `fila.db` (SQLite), en conservant les fichiers TXT pour compatibilité ;
8. le service peut suivre les états **CHAMADA → EM_ATENDIMENTO → FINALIZADA** (appelé → en cours → terminé), ou se terminer en **AUSENTE/CANCELADA** (absent/annulé) ;
9. le panneau **web-admin** présente des indicateurs et permet des actions d'administration ;
10. en option, le module **Contador** peut toujours servir d'intégration externe.

---

## Documentation des modules

Chaque module dispose de sa propre documentation (en portugais) :

| Module | Documentation | Rôle principal |
|---|---|---|
| Fila | [Fila/README.md](Fila/README.md) | serveur/émetteur de tickets et contrôleur des files |
| Guichê | [Guiche/README.md](Guiche/README.md) | poste de l'agent pour appeler les tickets |
| PainelDesk | [PainelDesk/README.md](PainelDesk/README.md) | écran de bureau TCP affichant les tickets appelés |
| Contador | [Contador/README.md](Contador/README.md) | exécutable auxiliaire qui enregistre les appels dans SQLite |
| PainelAndroid | [PainelAndroid/README.md](PainelAndroid/README.md) | écran pour Smart TV Android / TV Box |
| Web Admin | [web-admin/README.md](web-admin/README.md) | indicateurs, historique et actions d'administration |

Manuel utilisateur (installation, première utilisation, exploitation quotidienne et dépannage, en portugais) : [docs/README.md](docs/README.md).

---

## Prise en charge des langues

Les applications (Fila, Guichê, PainelDesk, Contador et PainelAndroid) et les installateurs Windows prennent en charge 10 langues, avec le **portugais par défaut** :

| Code | Langue |
|---|---|
| `pt` | Português (par défaut) |
| `en` | English |
| `es` | Español |
| `fr` | Français |
| `de` | Deutsch |
| `ru` | Русский |
| `ja` | 日本語 |
| `zh` | 中文 (简体) |
| `ar` | العربية |
| `hi` | हिन्दी |

- La langue est choisie dans l'installateur (Inno Setup) et peut être modifiée ensuite dans l'écran de configuration des applications graphiques.
- Le choix est enregistré dans `idioma.cfg` (ligne `IDIOMA=<code>`) et dans le registre Windows sous `HKCU\Software\Maurinsoft\Fila\Language`.
- Ordre de lecture : `idioma.cfg` de l'utilisateur → `idioma.cfg` du dossier de l'application → registre HKCU → registre HKLM → `pt`.
- Les traductions se trouvent dans le dossier `lang/` (`<code>.lang`, texte original et traduction séparés par une tabulation) ; la logique est dans `shared/uIdioma.pas` et `shared/uIdiomaCore.pas`.
- PainelAndroid utilise les ressources `values-<code>/strings.xml` et permet de changer la langue dans ses paramètres.

Cette documentation est aussi disponible en italien ; l'interface des applications n'est pas encore traduite en italien.

---

## Architecture générale

```text
+-------------------+          TCP 8095            +-------------------+
|      Guichê       |  ------------------------->  |       Fila        |
| poste de l'agent  |   demande ticket suivant     | serveur/émetteur  |
+-------------------+                              +-------------------+
          |
          | TCP 8196
          | envoie le ticket appelé
          v
+-------------------+
|    PainelDesk     |
| écran d'appel     |
+-------------------+

Optionnel :

+-------------------+
|     Contador      |
| enregistre appel  |
| dans SQLite       |
+-------------------+
```

---

## Modules du système

### Fila

Le module **Fila** est le cœur du système.

Il permet de configurer jusqu'à cinq files, d'émettre des tickets, de contrôler la numérotation, d'enregistrer la liste des tickets en attente, d'écouter les guichets sur le port `8095` et de fournir des informations d'affichage sur le port `8096`.

Depuis la refonte du cœur, Fila maintient aussi une base `fila.db` dans le répertoire de configuration de l'utilisateur. La base enregistre l'émission, l'appel, le début et la fin du service, l'absence, l'annulation et l'historique des événements. Les fichiers `list01.txt` à `list05.txt` sont toujours écrits comme mécanisme de compatibilité et de récupération.

Le cœur calcule également le nombre de personnes en attente, les appels en attente, les services en cours, les tickets terminés/absents/annulés du jour, le temps d'attente moyen et le temps de service moyen.

Il centralise aussi des paramètres tels que l'entreprise, le lieu, le type et le modèle d'imprimante, le type de papier, l'image, la synthèse vocale, l'écran, la police, la réinitialisation programmée et l'intégration externe par exécutable.

![Fila](img/fila.png)

---

### Guichê

Le module **Guichê** (guichet) est utilisé par l'agent.

Il se connecte au serveur Fila, appelle le ticket suivant d'une file, conserve un historique local, permet de rappeler un ticket et envoie le ticket appelé à un maximum de trois écrans configurés.

![Guichê](img/Guiche.png)

---

### PainelDesk

**PainelDesk** est l'écran d'affichage de bureau du système.

Il écoute les appels TCP sur le port `8196`, interprète les messages d'appel, affiche le ticket en cours et le guichet, conserve un petit historique visuel, émet une alerte sonore et peut annoncer le ticket à voix haute grâce au module auxiliaire de synthèse vocale.

Il dispose aussi d'une zone publicitaire qui télécharge des images depuis une URL configurée.

![Écran de bureau](img/paineldesktop.png)

---

### Contador

**Contador** est un utilitaire en ligne de commande.

Il reçoit des paramètres en ligne de commande et écrit des enregistrements dans la table `registro` d'une base SQLite. Il peut servir d'intégration externe de Fila pour conserver les événements d'appel.

Exemple conceptuel :

```text
contador.exe 3 A015 2
```

Dans cet exemple :

- `3` est le numéro du guichet ;
- `A015` est le ticket ;
- `2` est le type d'événement.

---

## Ports de communication

| Port | Origine | Destination | Usage |
|---:|---|---|---|
| `8095` | Guichê | Fila | demander le ticket suivant |
| `8096` | Écran/client | Fila | consultation/envoi d'informations d'affichage dans le module Fila |
| `8196` | Guichê | PainelDesk | envoyer le ticket appelé à l'écran |
| `8097` | Tablette | Fila | écran tactile distant pour prendre un ticket |

En environnement réel, ces ports doivent être ouverts dans le pare-feu.

---

## Flux fonctionnel

```text
L'usager touche/clique sur le terminal Fila
        ↓
Fila génère le ticket suivant du type choisi
        ↓
Fila imprime le ticket
        ↓
Le ticket est ajouté à la liste de la file correspondante
        ↓
L'agent appuie sur le bouton de la file dans Guichê
        ↓
Guichê envoie une requête à Fila sur le port 8095
        ↓
Fila retire le premier ticket de la liste et le renvoie à Guichê
        ↓
état = CHAMADA (appelé)
        ↓
Guichê affiche le ticket appelé et l'enregistre dans l'historique
        ↓
optionnel : INICIAR → EM_ATENDIMENTO (en cours)
        ↓
FINALIZAR → FINALIZADA (terminé)
ou AUSENTE (absent) / CANCELADA (annulé)
        ↓
Guichê envoie l'appel à PainelDesk sur le port 8196
        ↓
PainelDesk affiche ticket et guichet, clignote, émet un son et peut annoncer l'appel
        ↓
En option, Contador enregistre l'appel dans SQLite
```

---

## Structure du dépôt

```text
fila/
├── database/              # schéma SQLite du cœur
├── docs/                  # manuel utilisateur (installation et exploitation)
├── lang/                  # fichiers de traduction des applications (<code>.lang)
├── shared/                # protocole, service de files, types et dépôt SQLite
├── tests/                 # tests automatisés du cœur
├── web-admin/             # administration PHP, indicateurs et actions
├── Contador/              # utilitaire console d'enregistrement des appels dans SQLite
│   └── README.md
├── Fila/                  # application principale d'émission et de contrôle des files
│   └── README.md
├── Guiche/                # application utilisée par l'agent
│   └── README.md
├── Painel/Painel_Laz/     # ancien module d'affichage Android/LAMW
├── PainelDesk/            # écran de bureau TCP
│   └── README.md
├── PainelAndroid/         # écran pour Android TV / TV Box
│   └── README.md
├── bin/                   # binaires et fichiers de distribution
├── drivers/               # pilotes et dépendances externes
├── img/                   # images utilisées dans la documentation
├── tools/SQLiteStudio/    # outil auxiliaire pour SQLite
├── README.MD              # documentation principale (portugais)
├── README_XX.md           # documentation principale dans d'autres langues
└── readme.txt             # anciennes instructions de compilation Android/LAMW
```

---

## Technologies utilisées

- Lazarus / Free Pascal ;
- LCL ;
- lNet / `lnetvisual` ;
- Indy / `indylaz` ;
- Synapse / `laz_synapse` ;
- UniqueInstance ;
- RxLib / `rxnew` ;
- LazSerialPort ;
- DataPortLasarus ;
- Fortes Report for Lazarus ;
- ZeosDB dans le module Contador ;
- SQLDB / SQLite3Conn dans le cœur de Fila ;
- SQLite dans le module Contador ;
- LAMW dans une partie du projet Android ;
- Inno Setup pour le packaging Windows.

---

## Prérequis généraux de développement

- Lazarus installé ;
- Free Pascal compatible ;
- paquets Lazarus requis par chaque projet ;
- pilotes d'imprimante thermique, le cas échéant ;
- `sqlite3.dll` compatible avec l'architecture de l'exécutable sous Windows, pour le nouvel historique SQLite de Fila et pour Contador ;
- autorisations du pare-feu pour les ports `8095`, `8096` et `8196` ;
- autorisation d'accès au port série, si une imprimante série est utilisée ;
- environnement LAMW configuré, pour travailler sur la version Android.

---

## Compilation rapide

### Fila

Ouvrez dans Lazarus :

```text
Fila/Fila.lpi
```

Compilez le projet et lancez l'application `Fila`.

### Guichê

Ouvrez dans Lazarus :

```text
Guiche/Guiche.lpi
```

Compilez le projet et lancez l'application `Guiche`.

### PainelDesk

Ouvrez le projet de l'écran de bureau dans le dossier :

```text
PainelDesk/
```

Compilez et lancez l'écran.

### Contador

Ouvrez dans Lazarus :

```text
Contador/src/contador.lpi
```

Compilez l'exécutable console.

---

## Configuration de déploiement de base

Exemple de réseau local :

```text
Ordinateur 1 - Serveur Fila
IP : 192.168.0.10
Ports : 8095 et 8096
Imprimante thermique connectée

Ordinateur 2 - Guichê 1
IP de Fila : 192.168.0.10
Numéro du guichet : 1
Écran 1 : 192.168.0.20

Ordinateur 3 - PainelDesk
IP : 192.168.0.20
Port : 8196
```

Ordre de démarrage recommandé :

1. démarrer **Fila** ;
2. configurer et démarrer **PainelDesk** ;
3. configurer et démarrer **Guichê** ;
4. tester l'émission d'un ticket ;
5. tester l'appel depuis le guichet ;
6. vérifier l'affichage sur l'écran.

---

## Cycle de service

Le cycle structuré du ticket est :

```text
AGUARDANDO (en attente)
   ↓ appel
CHAMADA (appelé)
   ├─→ AUSENTE (absent)
   ├─→ CANCELADA (annulé)
   ↓ démarrer
EM_ATENDIMENTO (en cours)
   ├─→ AUSENTE (absent)
   ├─→ CANCELADA (annulé)
   ↓ terminer
FINALIZADA (terminé)
```

Le protocole reste compatible avec les anciens messages et ajoute des commandes optionnelles :

```text
ATENDIMENTO:INICIAR>A015>3>;
ATENDIMENTO:FINALIZAR>A015>3>;
ATENDIMENTO:AUSENTE>A015>3>;
ATENDIMENTO:CANCELAR>A015>3>motif;
```

Le serveur répond par `ATENDIMENTO:OK>...` ou `ATENDIMENTO:ERRO>...`.

---

## Administration web

Le dossier `web-admin/` contient un panneau PHP. Il interroge `fila.db` pour les indicateurs et l'historique, mais envoie les changements d'état au serveur Fila sur le port `8095`, ce qui évite toute divergence entre SQLite et la file gérée en mémoire.

La configuration utilise les variables `FILA_DB_PATH`, `FILA_ADMIN_TOKEN`, `FILA_HOST` et `FILA_PORT`.

---

## Protocoles de messages

Le système utilise de simples messages texte.

Exemples relevés dans le code source :

```text
Fila:<type>><guichet>;
Fila:<ticket>
FILA:<ticket>><guichet>;
GUICHE><guichet>:<ticket>;
GRUPO><groupe>:<description>;
```

Ces messages sont échangés entre Fila, Guichê et PainelDesk.

---

## Remarques importantes

- Fila doit être actif avant que Guichê ne demande des tickets.
- PainelDesk doit écouter le port `8196` pour recevoir les appels.
- Le pare-feu peut bloquer la communication TCP.
- Les paramètres sont enregistrés dans des fichiers locaux.
- Le module Contador dépend de SQLite, de Zeos et de `sqlite3.dll` sous Windows.
- Certaines parties du projet sont anciennes, surtout celles liées à Android/LAMW.
- La structure a évolué au fil du temps ; certains noms et dossiers reflètent encore des choix historiques.

---

## État du projet

Le projet est fonctionnel et a été utilisé en conditions réelles.

Organisme cité dans la documentation d'origine :

- Secretaria da Saúde de Ribeirão Preto (Secrétariat à la Santé de Ribeirão Preto)

---

## Améliorations recommandées

Pour l'évolution future :

- formaliser le protocole de communication dans un document dédié ;
- publier des versions avec des exécutables séparés ;
- revoir les noms de dossiers et uniformiser la casse ;
- ajouter une licence explicite au dépôt ;
- revoir les anciens modules Android/LAMW ;
- créer un installateur Windows à jour ;
- séparer la documentation utilisateur, installation et développeur ;
- ajouter des captures d'écran à jour de tous les modules ;
- ajouter des tests de communication TCP ;
- valider la compatibilité Windows/Linux par module.

---

## Auteur

Développé par **Marcelo Maurin Martins**.

GitHub : https://github.com/marcelomaurin

Site : http://maurinsoft.com.br/

---

## CI de Guichê

En plus des tests du cœur, le dépôt dispose du workflow **Guiche full Lazarus build**, qui compile entièrement le client Guichê sous Linux/GTK2 et publie l'exécutable comme artefact `Guiche-linux-x86_64`.

Guichê ne dépend plus que de LCL + lNet pour la communication. Les dépendances historiques inutilisées à Indy et DataPort ont été retirées de ce module.
