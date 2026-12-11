# Fila 项目

**语言：** [Português](README.MD) · [English](README_EN.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Italiano](README_IT.md) · [Deutsch](README_DE.md) · [Русский](README_RU.md) · [日本語](README_JA.md) · 中文 · [العربية](README_AR.md) · [हिन्दी](README_HI.md)

排队管理系统,用于取号、叫号和在显示屏上展示,主要使用 **Lazarus / Free Pascal** 开发。

本项目适用于柜台服务、前台接待、政务大厅、服务网点、医疗机构、办事机构、学校、诊所等任何需要发放号码、安排叫号顺序并在显示屏上展示的场景。

项目网站: http://maurinsoft.com.br/index.php/projeto-fila/

演示视频:

[![Fila 项目演示](https://img.youtube.com/vi/wPoVD_J6qp4/0.jpg)](https://www.youtube.com/watch?v=wPoVD_J6qp4)

---

## 概述

**Fila 项目**由多个独立模块组成,它们通过局域网和配置文件协同工作。

核心思路很简单:

1. 用户在 **Fila** 模块取号;
2. 号码进入等候列表;
3. 工作人员使用 **Guichê**(服务窗口)模块呼叫下一个号码;
4. **Fila** 模块返回被呼叫的号码;
5. **Guichê** 将叫号信息发送给 **PainelDesk**;
6. 显示屏展示号码和窗口,并保留最近叫号的历史;
7. **Fila** 模块将取号、叫号和号码状态记录到 `fila.db`(SQLite),同时保留 TXT 文件以保证兼容;
8. 服务可按 **CHAMADA → EM_ATENDIMENTO → FINALIZADA**(已叫号 → 服务中 → 已完成)流转,也可以 **AUSENTE/CANCELADA**(未到/已取消)结束;
9. **web-admin** 面板提供统计指标并支持管理操作;
10. 可选地,仍可将 **Contador** 模块作为外部集成使用。

---

## 模块文档

每个模块都有独立的文档(葡萄牙语):

| 模块 | 文档 | 主要功能 |
|---|---|---|
| Fila | [Fila/README.md](Fila/README.md) | 取号服务器与队列控制 |
| Guichê | [Guiche/README.md](Guiche/README.md) | 工作人员叫号终端 |
| PainelDesk | [PainelDesk/README.md](PainelDesk/README.md) | 显示叫号的 TCP 桌面显示屏 |
| Contador | [Contador/README.md](Contador/README.md) | 将叫号记录写入 SQLite 的辅助程序 |
| PainelAndroid | [PainelAndroid/README.md](PainelAndroid/README.md) | Android 智能电视 / 电视盒子显示屏 |
| Web Admin | [web-admin/README.md](web-admin/README.md) | 指标、历史记录与管理操作 |

用户手册(安装、首次使用、日常操作和故障排除,葡萄牙语):[docs/README.md](docs/README.md)。

---

## 多语言支持

各应用(Fila、Guichê、PainelDesk、Contador 和 PainelAndroid)及 Windows 安装程序支持 10 种语言,**默认语言为葡萄牙语**:

| 代码 | 语言 |
|---|---|
| `pt` | Português(默认) |
| `en` | English |
| `es` | Español |
| `fr` | Français |
| `de` | Deutsch |
| `ru` | Русский |
| `ja` | 日本語 |
| `zh` | 中文 (简体) |
| `ar` | العربية |
| `hi` | हिन्दी |

- 在安装程序(Inno Setup)中选择语言,之后可在图形界面应用的设置界面中更改。
- 所选语言保存在 `idioma.cfg`(`IDIOMA=<代码>` 行)以及 Windows 注册表 `HKCU\Software\Maurinsoft\Fila\Language` 中。
- 读取顺序:用户目录的 `idioma.cfg` → 应用目录的 `idioma.cfg` → HKCU 注册表 → HKLM 注册表 → `pt`。
- 翻译文件位于 `lang/` 目录(`<代码>.lang`,原文与译文以 TAB 分隔);相关逻辑在 `shared/uIdioma.pas` 和 `shared/uIdiomaCore.pas` 中。
- PainelAndroid 使用 `values-<代码>/strings.xml` 资源,可在设置中切换语言。

本文档也提供意大利语版本;应用界面暂未提供意大利语翻译。

---

## 总体架构

```text
+-------------------+          TCP 8095            +-------------------+
|      Guichê       |  ------------------------->  |       Fila        |
| operator desk     |   requests next ticket       |  server/issuer    |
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

## 系统模块

### Fila

**Fila** 模块是系统的核心。

它可以配置最多五个队列、发放号票、控制编号、保存待叫号码列表、在端口 `8095` 上监听各服务窗口,并在端口 `8096` 上提供显示屏信息。

核心重构后,Fila 还会在用户配置目录中维护 `fila.db` 数据库,记录取号、叫号、服务开始与结束、未到、取消以及事件历史。`list01.txt` 至 `list05.txt` 文件仍会写入,用于兼容和恢复。

核心还会计算等候人数、待处理叫号、正在服务数量、当天已完成/未到/已取消数量、平均等候时间和平均服务时间。

它还集中管理各项设置,例如单位名称、地点、打印机类型和型号、纸张类型、图片、语音播报、显示屏、字体、定时重置以及通过外部可执行程序进行集成。

![Fila](img/fila.png)

---

### Guichê

**Guichê**(服务窗口)模块供工作人员使用。

它连接到 Fila 服务器,呼叫某个队列的下一个号码,保存本地历史,支持重新呼叫,并将叫号发送到最多三个已配置的显示屏。

![Guichê](img/Guiche.png)

---

### PainelDesk

**PainelDesk** 是系统的桌面显示屏。

它在端口 `8196` 上监听 TCP 叫号,解析叫号消息,显示当前号码和窗口,保留简短的历史记录,发出提示音,并可借助语音辅助模块播报号码。

它还提供广告区域,可从配置的 URL 下载图片。

![桌面显示屏](img/paineldesktop.png)

---

### Contador

**Contador** 是一个控制台工具。

它从命令行接收参数,并将记录写入 SQLite 数据库的 `registro` 表。可作为 Fila 的外部集成,用于持久化叫号事件。

概念示例:

```text
contador.exe 3 A015 2
```

在此示例中:

- `3` 是窗口编号;
- `A015` 是号码;
- `2` 是事件类型。

---

## 通信端口

| 端口 | 来源 | 目标 | 用途 |
|---:|---|---|---|
| `8095` | Guichê | Fila | 请求下一个号码 |
| `8096` | 显示屏/客户端 | Fila | 在 Fila 模块中查询/发送显示屏信息 |
| `8196` | Guichê | PainelDesk | 将叫号发送到显示屏 |
| `8097` | 平板 | Fila | 用于取号的远程触摸屏 |

在实际部署中,必须在防火墙中开放这些端口。

---

## 功能流程

```text
用户点击 Fila 终端
        ↓
Fila 生成所选类型的下一个号码
        ↓
Fila 打印号票
        ↓
号码加入对应队列的列表
        ↓
工作人员在 Guichê 中按下队列按钮
        ↓
Guichê 通过端口 8095 向 Fila 发送请求
        ↓
Fila 取出列表中的第一个号码并返回给 Guichê
        ↓
状态 = CHAMADA(已叫号)
        ↓
Guichê 显示被叫号码并记录到历史中
        ↓
可选:INICIAR → EM_ATENDIMENTO(服务中)
        ↓
FINALIZAR → FINALIZADA(已完成)
或 AUSENTE(未到)/ CANCELADA(已取消)
        ↓
Guichê 通过端口 8196 将叫号发送给 PainelDesk
        ↓
PainelDesk 显示号码和窗口,闪烁、发出提示音并可语音播报
        ↓
可选:Contador 将叫号记录到 SQLite
```

---

## 仓库结构

```text
fila/
├── database/              # 核心 SQLite 架构
├── docs/                  # 用户手册(安装与操作)
├── lang/                  # 应用翻译文件(<code>.lang)
├── shared/                # 协议、队列服务、类型和 SQLite 仓储
├── tests/                 # 核心自动化测试
├── web-admin/             # PHP 管理后台、指标与操作
├── Contador/              # 将叫号记录到 SQLite 的控制台工具
│   └── README.md
├── Fila/                  # 取号与队列控制主程序
│   └── README.md
├── Guiche/                # 工作人员使用的程序
│   └── README.md
├── Painel/Painel_Laz/     # 旧版 Android/LAMW 显示屏模块
├── PainelDesk/            # TCP 桌面显示屏
│   └── README.md
├── PainelAndroid/         # Android 电视 / 电视盒子显示屏
│   └── README.md
├── bin/                   # 二进制与分发文件
├── drivers/               # 驱动与外部依赖
├── img/                   # 文档使用的图片
├── tools/SQLiteStudio/    # SQLite 辅助工具
├── README.MD              # 主文档(葡萄牙语)
├── README_XX.md           # 其他语言的主文档
└── readme.txt             # 旧版 Android/LAMW 构建说明
```

---

## 使用的技术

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
- ZeosDB(Contador 模块);
- SQLDB / SQLite3Conn(Fila 核心);
- SQLite(Contador 模块);
- LAMW(部分 Android 项目);
- Inno Setup(Windows 打包)。

---

## 开发环境要求

- 已安装 Lazarus;
- 兼容的 Free Pascal;
- 各项目所需的 Lazarus 包;
- 如使用热敏打印机,需安装其驱动;
- Windows 下与可执行文件架构匹配的 `sqlite3.dll`(用于 Fila 新的 SQLite 历史和 Contador);
- 防火墙放行端口 `8095`、`8096` 和 `8196`;
- 使用串口打印机时的串口访问权限;
- 如需开发 Android 版本,需配置 LAMW 环境。

---

## 快速编译

### Fila

在 Lazarus 中打开:

```text
Fila/Fila.lpi
```

编译项目并运行 `Fila` 应用。

### Guichê

在 Lazarus 中打开:

```text
Guiche/Guiche.lpi
```

编译项目并运行 `Guiche` 应用。

### PainelDesk

打开以下目录中的桌面显示屏项目:

```text
PainelDesk/
```

编译并运行显示屏。

### Contador

在 Lazarus 中打开:

```text
Contador/src/contador.lpi
```

编译控制台程序。

---

## 基本部署配置

局域网示例:

```text
Computer 1 - Fila server
IP: 192.168.0.10
Ports: 8095, 8096
Thermal printer attached

Computer 2 - Guichê 1
Fila IP: 192.168.0.10
Desk number: 1
Panel 1: 192.168.0.20

Computer 3 - PainelDesk
IP: 192.168.0.20
Port: 8196
```

推荐的启动顺序:

1. 启动 **Fila**;
2. 配置并启动 **PainelDesk**;
3. 配置并启动 **Guichê**;
4. 测试取号;
5. 测试窗口叫号;
6. 确认显示屏显示正常。

---

## 服务周期

号码的状态流转如下:

```text
AGUARDANDO(等候中)
   ↓ 叫号
CHAMADA(已叫号)
   ├─→ AUSENTE(未到)
   ├─→ CANCELADA(已取消)
   ↓ 开始
EM_ATENDIMENTO(服务中)
   ├─→ AUSENTE(未到)
   ├─→ CANCELADA(已取消)
   ↓ 完成
FINALIZADA(已完成)
```

协议保持与旧消息兼容,并新增可选命令:

```text
ATENDIMENTO:INICIAR>A015>3>;
ATENDIMENTO:FINALIZAR>A015>3>;
ATENDIMENTO:AUSENTE>A015>3>;
ATENDIMENTO:CANCELAR>A015>3>reason;
```

服务器返回 `ATENDIMENTO:OK>...` 或 `ATENDIMENTO:ERRO>...`。

---

## Web 管理

`web-admin/` 目录包含一个 PHP 管理面板。它从 `fila.db` 读取指标和历史记录,但通过端口 `8095` 将状态变更发送给 Fila 服务器,以避免 SQLite 与内存中的队列不一致。

配置使用环境变量 `FILA_DB_PATH`、`FILA_ADMIN_TOKEN`、`FILA_HOST` 和 `FILA_PORT`。

---

## 消息协议

系统使用简单的文本消息。

源码中的示例:

```text
Fila:<type>><desk>;
Fila:<ticket>
FILA:<ticket>><desk>;
GUICHE><desk>:<ticket>;
GRUPO><group>:<description>;
```

这些消息在 Fila、Guichê 和 PainelDesk 之间传递。

---

## 重要说明

- Guichê 请求号码之前,Fila 必须已在运行。
- PainelDesk 需要监听端口 `8196` 才能接收叫号。
- 防火墙可能会阻止 TCP 通信。
- 设置保存在本地文件中。
- Contador 模块在 Windows 下依赖 SQLite、Zeos 和 `sqlite3.dll`。
- 项目中有部分旧代码,主要与 Android/LAMW 相关。
- 项目结构经过长期演进,部分名称和目录仍保留历史设计。

---

## 项目状态

本项目可正常运行,并有实际使用经历。

原始文档中提到的机构:

- Secretaria da Saúde de Ribeirão Preto(里贝朗普雷图市卫生局)

---

## 建议的改进

后续可考虑:

- 将通信协议整理为独立文档;
- 按版本发布,提供独立的可执行文件;
- 检查目录名称并统一大小写;
- 为仓库添加明确的许可证;
- 整理旧的 Android/LAMW 模块;
- 制作新版 Windows 安装程序;
- 将用户、安装和开发文档分开;
- 为所有模块添加最新截图;
- 增加 TCP 通信测试;
- 按模块验证 Windows/Linux 兼容性。

---

## 作者

开发者:**Marcelo Maurin Martins**

GitHub: https://github.com/marcelomaurin

网站: http://maurinsoft.com.br/

---

## Guichê 的 CI

除核心测试外,仓库还包含 **Guiche full Lazarus build** 工作流,在 Linux/GTK2 上完整编译 Guichê 客户端,并将可执行文件发布为 `Guiche-linux-x86_64` 构建产物。

Guichê 现在的通信仅依赖 LCL + lNet。该模块中未使用的旧版 Indy 和 DataPort 依赖已被移除。
