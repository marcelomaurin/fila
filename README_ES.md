# Proyecto Fila

**Idiomas:** [Português](README.MD) · [English](README_EN.md) · Español · [Français](README_FR.md) · [Italiano](README_IT.md) · [Deutsch](README_DE.md) · [Русский](README_RU.md) · [日本語](README_JA.md) · [中文](README_ZH.md) · [العربية](README_AR.md) · [हिन्दी](README_HI.md)

Sistema de gestión de turnos para emisión de tickets, llamada de turnos y visualización en pantalla, desarrollado principalmente en **Lazarus / Free Pascal**.

El proyecto fue creado para atención en mostrador, recepción, oficinas públicas, centros de atención, unidades de salud, dependencias gubernamentales, escuelas, clínicas o cualquier entorno donde sea necesario emitir un turno, organizar el orden de llamada y mostrar la atención en una pantalla.

Sitio del proyecto: http://maurinsoft.com.br/index.php/projeto-fila/

Video de demostración:

[![Demostración del Proyecto Fila](https://img.youtube.com/vi/wPoVD_J6qp4/0.jpg)](https://www.youtube.com/watch?v=wPoVD_J6qp4)

---

## Visión general

El **Proyecto Fila** está formado por varios módulos independientes que trabajan en conjunto a través de la red local y de archivos de configuración.

La idea central es sencilla:

1. el usuario retira un turno en el módulo **Fila**;
2. el turno entra en una lista de atención;
3. el agente usa el módulo **Guichê** (ventanilla) para llamar el siguiente turno;
4. el módulo **Fila** devuelve el turno llamado;
5. **Guichê** envía la llamada a **PainelDesk**;
6. la pantalla muestra el turno y la ventanilla, y mantiene un historial visual de las últimas llamadas;
7. el módulo **Fila** registra emisión, llamada y estado del turno en `fila.db` (SQLite), manteniendo los archivos TXT por compatibilidad;
8. la atención puede seguir los estados **CHAMADA → EM_ATENDIMENTO → FINALIZADA** (llamado → en atención → finalizado), o terminar como **AUSENTE/CANCELADA** (ausente/cancelado);
9. el panel **web-admin** muestra indicadores y permite acciones administrativas;
10. opcionalmente, el módulo **Contador** puede seguir usándose como integración externa.

---

## Documentación de los módulos

Cada módulo tiene su propia documentación (en portugués):

| Módulo | Documentación | Función principal |
|---|---|---|
| Fila | [Fila/README.md](Fila/README.md) | servidor/emisor de turnos y controlador de las filas |
| Guichê | [Guiche/README.md](Guiche/README.md) | terminal del agente para llamar turnos |
| PainelDesk | [PainelDesk/README.md](PainelDesk/README.md) | pantalla de escritorio TCP que muestra los turnos llamados |
| Contador | [Contador/README.md](Contador/README.md) | ejecutable auxiliar que registra llamadas en SQLite |
| PainelAndroid | [PainelAndroid/README.md](PainelAndroid/README.md) | pantalla para Smart TV Android / TV Box |
| Web Admin | [web-admin/README.md](web-admin/README.md) | indicadores, historial y acciones administrativas |

Manual del usuario (instalación, primer uso, operación diaria y solución de problemas, en portugués): [docs/README.md](docs/README.md).

---

## Soporte de idiomas

Las aplicaciones (Fila, Guichê, PainelDesk, Contador y PainelAndroid) y los instaladores de Windows admiten 10 idiomas, con **portugués como idioma predeterminado**:

| Código | Idioma |
|---|---|
| `pt` | Português (predeterminado) |
| `en` | English |
| `es` | Español |
| `fr` | Français |
| `de` | Deutsch |
| `ru` | Русский |
| `ja` | 日本語 |
| `zh` | 中文 (简体) |
| `ar` | العربية |
| `hi` | हिन्दी |

- El idioma se elige en el instalador (Inno Setup) y puede cambiarse después en la pantalla de configuración de las aplicaciones con interfaz gráfica.
- La elección se guarda en `idioma.cfg` (línea `IDIOMA=<código>`) y en el registro de Windows en `HKCU\Software\Maurinsoft\Fila\Language`.
- Orden de lectura: `idioma.cfg` del usuario → `idioma.cfg` de la carpeta de la aplicación → registro HKCU → registro HKLM → `pt`.
- Las traducciones están en la carpeta `lang/` (`<código>.lang`, texto original y traducción separados por TAB); la lógica está en `shared/uIdioma.pas` y `shared/uIdiomaCore.pas`.
- PainelAndroid usa los recursos `values-<código>/strings.xml` y permite cambiar el idioma en su configuración.

Esta documentación también está disponible en italiano; la interfaz de las aplicaciones aún no está traducida al italiano.

---

## Arquitectura general

```text
+-------------------+          TCP 8095            +-------------------+
|      Guichê       |  ------------------------->  |       Fila        |
| terminal agente   |   solicita siguiente turno   | servidor/emisor   |
+-------------------+                              +-------------------+
          |
          | TCP 8196
          | envía turno llamado
          v
+-------------------+
|    PainelDesk     |
| pantalla llamadas |
+-------------------+

Opcional:

+-------------------+
|     Contador      |
| registra llamada  |
| en SQLite         |
+-------------------+
```

---

## Módulos del sistema

### Fila

El módulo **Fila** es el núcleo del sistema.

Permite configurar hasta cinco filas, emitir tickets, controlar la numeración, guardar la lista de turnos pendientes, escuchar a las ventanillas en el puerto `8095` y proporcionar información de pantalla en el puerto `8096`.

Desde la refactorización del núcleo, Fila también mantiene una base de datos `fila.db` en el directorio de configuración del usuario. La base registra emisión, llamada, inicio y fin de la atención, ausencia, cancelación e historial de eventos. Los archivos `list01.txt` a `list05.txt` se siguen escribiendo como mecanismo de compatibilidad y recuperación.

El núcleo calcula además la cantidad de personas en espera, llamadas pendientes, atenciones en curso, turnos finalizados/ausentes/cancelados del día, tiempo medio de espera y tiempo medio de atención.

También concentra configuraciones como empresa, ubicación, tipo de impresora, modelo de impresora, tipo de papel, imagen, voz, pantalla, fuente, reinicio programado e integración externa mediante ejecutable.

![Fila](img/fila.png)

---

### Guichê

El módulo **Guichê** (ventanilla) es usado por el agente de atención.

Se conecta al servidor Fila, llama el siguiente turno de una fila, mantiene un historial local, permite volver a llamar un turno y envía el turno llamado a hasta tres pantallas configuradas.

![Guichê](img/Guiche.png)

---

### PainelDesk

**PainelDesk** es la pantalla de escritorio del sistema.

Escucha llamadas TCP en el puerto `8196`, interpreta los mensajes de llamada, muestra el turno actual y la ventanilla, guarda un pequeño historial visual, emite una alerta sonora y puede anunciar el turno por voz con el módulo auxiliar de habla.

También tiene un área de anuncios que descarga imágenes desde una URL configurada.

![Pantalla de escritorio](img/paineldesktop.png)

---

### Contador

**Contador** es una utilidad de consola.

Recibe parámetros por la línea de comandos y graba registros en la tabla `registro` de una base de datos SQLite. Puede usarse como integración externa de Fila para persistir eventos de llamada.

Ejemplo conceptual:

```text
contador.exe 3 A015 2
```

En este ejemplo:

- `3` es el número de ventanilla;
- `A015` es el turno;
- `2` es el tipo de evento.

---

## Puertos de comunicación

| Puerto | Origen | Destino | Uso |
|---:|---|---|---|
| `8095` | Guichê | Fila | solicitar siguiente turno |
| `8096` | Pantalla/cliente | Fila | consulta/envío de información de pantalla en el módulo Fila |
| `8196` | Guichê | PainelDesk | enviar el turno llamado a la pantalla |
| `8097` | Tablet | Fila | pantalla táctil remota para retirar turnos |

En un entorno real, estos puertos deben estar abiertos en el firewall.

---

## Flujo funcional

```text
El usuario toca/hace clic en el terminal Fila
        ↓
Fila genera el siguiente turno del tipo seleccionado
        ↓
Fila imprime el ticket
        ↓
El turno se añade a la lista de la fila correspondiente
        ↓
El agente pulsa el botón de la fila en Guichê
        ↓
Guichê envía la solicitud a Fila por el puerto 8095
        ↓
Fila retira el primer turno de la lista y lo devuelve a Guichê
        ↓
estado = CHAMADA (llamado)
        ↓
Guichê muestra el turno llamado y lo registra en el historial
        ↓
opcionalmente: INICIAR → EM_ATENDIMENTO (en atención)
        ↓
FINALIZAR → FINALIZADA (finalizado)
o AUSENTE / CANCELADA (cancelado)
        ↓
Guichê envía la llamada a PainelDesk por el puerto 8196
        ↓
PainelDesk muestra turno y ventanilla, parpadea, emite sonido y puede anunciar la llamada
        ↓
Opcionalmente, Contador registra la llamada en SQLite
```

---

## Estructura del repositorio

```text
fila/
├── database/              # esquema SQLite del núcleo
├── docs/                  # manual del usuario (instalación y operación)
├── lang/                  # archivos de traducción de las aplicaciones (<código>.lang)
├── shared/                # protocolo, servicio de filas, tipos y repositorio SQLite
├── tests/                 # pruebas automatizadas del núcleo
├── web-admin/             # administración PHP, indicadores y acciones
├── Contador/              # utilidad de consola que registra llamadas en SQLite
│   └── README.md
├── Fila/                  # aplicación principal de emisión y control de filas
│   └── README.md
├── Guiche/                # aplicación usada por el agente
│   └── README.md
├── Painel/Painel_Laz/     # módulo antiguo de pantalla Android/LAMW
├── PainelDesk/            # pantalla de escritorio TCP
│   └── README.md
├── PainelAndroid/         # pantalla para Android TV / TV Box
│   └── README.md
├── bin/                   # binarios y archivos de distribución
├── drivers/               # drivers y dependencias externas
├── img/                   # imágenes usadas en la documentación
├── tools/SQLiteStudio/    # herramienta auxiliar para SQLite
├── README.MD              # documentación central (portugués)
├── README_XX.md           # documentación central en otros idiomas
└── readme.txt             # instrucciones antiguas de compilación Android/LAMW
```

---

## Tecnologías utilizadas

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
- ZeosDB en el módulo Contador;
- SQLDB / SQLite3Conn en el núcleo de Fila;
- SQLite en el módulo Contador;
- LAMW en parte del proyecto Android;
- Inno Setup para el empaquetado en Windows.

---

## Requisitos generales de desarrollo

- Lazarus instalado;
- Free Pascal compatible;
- paquetes de Lazarus requeridos por cada proyecto;
- drivers de impresora térmica, cuando se usen;
- `sqlite3.dll` compatible con la arquitectura del ejecutable en Windows, para el nuevo historial SQLite de Fila y para Contador;
- permisos de firewall para los puertos `8095`, `8096` y `8196`;
- permiso de puerto serie, cuando se use una impresora serie;
- entorno LAMW configurado, si se trabaja con la versión Android.

---

## Compilación rápida

### Fila

Abra en Lazarus:

```text
Fila/Fila.lpi
```

Compile el proyecto y ejecute la aplicación `Fila`.

### Guichê

Abra en Lazarus:

```text
Guiche/Guiche.lpi
```

Compile el proyecto y ejecute la aplicación `Guiche`.

### PainelDesk

Abra el proyecto de la pantalla de escritorio en la carpeta:

```text
PainelDesk/
```

Compile y ejecute la pantalla.

### Contador

Abra en Lazarus:

```text
Contador/src/contador.lpi
```

Compile el ejecutable de consola.

---

## Configuración básica de implantación

Ejemplo de red local:

```text
Computadora 1 - Servidor Fila
IP: 192.168.0.10
Puertos: 8095 y 8096
Impresora térmica conectada

Computadora 2 - Guichê 1
IP de Fila: 192.168.0.10
Número de ventanilla: 1
Pantalla 1: 192.168.0.20

Computadora 3 - PainelDesk
IP: 192.168.0.20
Puerto: 8196
```

Orden de ejecución recomendado:

1. iniciar **Fila**;
2. configurar e iniciar **PainelDesk**;
3. configurar e iniciar **Guichê**;
4. probar la emisión de turnos;
5. probar la llamada desde la ventanilla;
6. validar la visualización en la pantalla.

---

## Ciclo de atención

El ciclo estructurado del turno es:

```text
AGUARDANDO (en espera)
   ↓ llamada
CHAMADA (llamado)
   ├─→ AUSENTE (ausente)
   ├─→ CANCELADA (cancelado)
   ↓ iniciar
EM_ATENDIMENTO (en atención)
   ├─→ AUSENTE (ausente)
   ├─→ CANCELADA (cancelado)
   ↓ finalizar
FINALIZADA (finalizado)
```

El protocolo mantiene compatibilidad con los mensajes antiguos y añade comandos opcionales:

```text
ATENDIMENTO:INICIAR>A015>3>;
ATENDIMENTO:FINALIZAR>A015>3>;
ATENDIMENTO:AUSENTE>A015>3>;
ATENDIMENTO:CANCELAR>A015>3>motivo;
```

El servidor responde con `ATENDIMENTO:OK>...` o `ATENDIMENTO:ERRO>...`.

---

## Administración web

La carpeta `web-admin/` contiene un panel PHP. Consulta `fila.db` para indicadores e historial, pero envía los cambios de estado al servidor Fila por el puerto `8095`, evitando divergencias entre SQLite y la fila mantenida en memoria.

La configuración usa las variables `FILA_DB_PATH`, `FILA_ADMIN_TOKEN`, `FILA_HOST` y `FILA_PORT`.

---

## Protocolos de mensajes

El sistema usa mensajes de texto simples.

Ejemplos encontrados en el código fuente:

```text
Fila:<tipo>><ventanilla>;
Fila:<turno>
FILA:<turno>><ventanilla>;
GUICHE><ventanilla>:<turno>;
GRUPO><grupo>:<descripción>;
```

Estos mensajes se intercambian entre Fila, Guichê y PainelDesk.

---

## Observaciones importantes

- Fila debe estar activo antes de que Guichê solicite turnos.
- PainelDesk debe estar escuchando el puerto `8196` para recibir llamadas.
- El firewall puede bloquear la comunicación TCP.
- Las configuraciones se guardan en archivos locales.
- El módulo Contador depende de SQLite, Zeos y `sqlite3.dll` en Windows.
- Existen partes antiguas del proyecto, principalmente relacionadas con Android/LAMW.
- La estructura ha evolucionado con el tiempo, por lo que algunos nombres y carpetas aún reflejan decisiones heredadas.

---

## Estado del proyecto

El proyecto es funcional y tiene historial de uso real.

Organismo citado en la documentación original:

- Secretaria da Saúde de Ribeirão Preto (Secretaría de Salud de Ribeirão Preto)

---

## Mejoras recomendadas

Para la evolución futura:

- formalizar el protocolo de comunicación en un documento propio;
- crear releases por versión con ejecutables separados;
- revisar los nombres de carpetas y estandarizar mayúsculas/minúsculas;
- añadir una licencia explícita al repositorio;
- revisar los módulos antiguos de Android/LAMW;
- crear un instalador actualizado para Windows;
- separar la documentación de usuario, instalación y desarrollador;
- añadir capturas actualizadas de todos los módulos;
- añadir pruebas de comunicación TCP;
- validar la compatibilidad Windows/Linux por módulo.

---

## Autor

Desarrollado por **Marcelo Maurin Martins**.

GitHub: https://github.com/marcelomaurin

Sitio: http://maurinsoft.com.br/

---

## CI de Guichê

Además de las pruebas del núcleo, el repositorio tiene el workflow **Guiche full Lazarus build**, que compila completamente el cliente Guichê en Linux/GTK2 y publica el ejecutable como artefacto `Guiche-linux-x86_64`.

Guichê ahora depende solo de LCL + lNet para la comunicación. Las dependencias heredadas no utilizadas de Indy y DataPort se eliminaron de este módulo.
