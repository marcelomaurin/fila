# Fila プロジェクト

**言語:** [Português](README.MD) · [English](README_EN.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Italiano](README_IT.md) · [Deutsch](README_DE.md) · [Русский](README_RU.md) · 日本語 · [中文](README_ZH.md) · [العربية](README_AR.md) · [हिन्दी](README_HI.md)

整理券の発行、番号の呼び出し、表示パネルへの表示を行う順番待ち管理システムです。主に **Lazarus / Free Pascal** で開発されています。

窓口対応、受付、公共機関、サービスセンター、医療機関、役所、学校、クリニックなど、整理券を発行し、呼び出し順を管理し、パネルに表示する必要があるあらゆる場面を想定しています。

プロジェクトサイト: http://maurinsoft.com.br/index.php/projeto-fila/

デモ動画:

[![Fila プロジェクトのデモ](https://img.youtube.com/vi/wPoVD_J6qp4/0.jpg)](https://www.youtube.com/watch?v=wPoVD_J6qp4)

---

## 概要

**Fila プロジェクト**は、ローカルネットワークと設定ファイルを通じて連携する複数の独立したモジュールで構成されています。

基本的な流れはシンプルです。

1. 利用者が **Fila** モジュールで整理券を受け取る
2. 整理券が待ちリストに追加される
3. 担当者が **Guichê**(窓口)モジュールで次の番号を呼び出す
4. **Fila** モジュールが呼び出された番号を返す
5. **Guichê** が **PainelDesk** に呼び出しを送信する
6. パネルが番号と窓口を表示し、直近の呼び出し履歴を表示し続ける
7. **Fila** モジュールが発行・呼び出し・状態を `fila.db`(SQLite)に記録し、互換性のため TXT ファイルも維持する
8. 対応は **CHAMADA → EM_ATENDIMENTO → FINALIZADA**(呼び出し済み → 対応中 → 完了)の状態をたどるか、**AUSENTE/CANCELADA**(不在/取り消し)で終了する
9. **web-admin** パネルで指標を確認し、管理操作を行える
10. 必要に応じて、**Contador** モジュールを外部連携として引き続き利用できる

---

## モジュールのドキュメント

各モジュールには個別のドキュメントがあります(ポルトガル語)。

| モジュール | ドキュメント | 主な役割 |
|---|---|---|
| Fila | [Fila/README.md](Fila/README.md) | 整理券の発行サーバーとキューの制御 |
| Guichê | [Guiche/README.md](Guiche/README.md) | 番号を呼び出す担当者用端末 |
| PainelDesk | [PainelDesk/README.md](PainelDesk/README.md) | 呼び出し番号を表示する TCP デスクトップパネル |
| Contador | [Contador/README.md](Contador/README.md) | 呼び出しを SQLite に記録する補助プログラム |
| PainelAndroid | [PainelAndroid/README.md](PainelAndroid/README.md) | Android スマートテレビ / TV ボックス用パネル |
| Web Admin | [web-admin/README.md](web-admin/README.md) | 指標、履歴、管理操作 |

ユーザーマニュアル(インストール、初回利用、日常運用、トラブルシューティング、ポルトガル語): [docs/README.md](docs/README.md)

---

## 言語サポート

アプリケーション(Fila、Guichê、PainelDesk、Contador、PainelAndroid)と Windows インストーラーは 10 言語に対応しており、**既定の言語はポルトガル語**です。

| コード | 言語 |
|---|---|
| `pt` | Português(既定) |
| `en` | English |
| `es` | Español |
| `fr` | Français |
| `de` | Deutsch |
| `ru` | Русский |
| `ja` | 日本語 |
| `zh` | 中文 (简体) |
| `ar` | العربية |
| `hi` | हिन्दी |

- 言語はインストーラー(Inno Setup)で選択し、後から GUI アプリケーションの設定画面で変更できます。
- 選択内容は `idioma.cfg`(`IDIOMA=<コード>` の行)と Windows レジストリ `HKCU\Software\Maurinsoft\Fila\Language` に保存されます。
- 読み込み順序: ユーザーの `idioma.cfg` → アプリケーションフォルダーの `idioma.cfg` → HKCU レジストリ → HKLM レジストリ → `pt`
- 翻訳は `lang/` フォルダー(`<コード>.lang`、原文と訳文をタブ区切り)にあり、処理は `shared/uIdioma.pas` と `shared/uIdiomaCore.pas` にあります。
- PainelAndroid は `values-<コード>/strings.xml` リソースを使用し、設定画面から言語を変更できます。

このドキュメントはイタリア語版もありますが、アプリケーションの画面はまだイタリア語に対応していません。

---

## 全体構成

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

## システムのモジュール

### Fila

**Fila** モジュールはシステムの中核です。

最大 5 つのキューの設定、整理券の発行、番号管理、未呼び出し番号リストの保存、ポート `8095` での窓口からの要求受付、ポート `8096` でのパネル情報の提供を行います。

コアのリファクタリング以降、Fila はユーザーの設定ディレクトリに `fila.db` データベースも保持します。発行、呼び出し、対応の開始と終了、不在、取り消し、イベント履歴が記録されます。`list01.txt` ～ `list05.txt` は互換性と復旧のために引き続き書き込まれます。

さらに、待ち人数、未処理の呼び出し、対応中の件数、当日の完了/不在/取り消し件数、平均待ち時間、平均対応時間を算出します。

会社名、所在地、プリンターの種類と機種、用紙の種類、画像、音声読み上げ、パネル、フォント、定時リセット、外部プログラムによる連携などの設定もここで管理します。

![Fila](img/fila.png)

---

### Guichê

**Guichê**(窓口)モジュールは担当者が使用します。

Fila サーバーに接続してキューの次の番号を呼び出し、ローカル履歴を保持し、番号の再呼び出しを行い、呼び出した番号を最大 3 台のパネルに送信します。

![Guichê](img/Guiche.png)

---

### PainelDesk

**PainelDesk** はシステムのデスクトップ表示パネルです。

ポート `8196` で TCP の呼び出しを待ち受け、メッセージを解析して現在の番号と窓口を表示し、簡単な履歴を表示し、通知音を鳴らし、音声補助モジュールで番号を読み上げることができます。

設定した URL から画像をダウンロードして表示する広告エリアもあります。

![デスクトップパネル](img/paineldesktop.png)

---

### Contador

**Contador** はコンソールユーティリティです。

コマンドラインで引数を受け取り、SQLite データベースの `registro` テーブルに記録します。Fila の外部連携として、呼び出しイベントの保存に利用できます。

概念的な例:

```text
contador.exe 3 A015 2
```

この例では:

- `3` は窓口番号
- `A015` は整理券番号
- `2` はイベント種別

---

## 通信ポート

| ポート | 送信元 | 送信先 | 用途 |
|---:|---|---|---|
| `8095` | Guichê | Fila | 次の番号の要求 |
| `8096` | パネル/クライアント | Fila | Fila モジュールでのパネル情報の照会/送信 |
| `8196` | Guichê | PainelDesk | 呼び出し番号をパネルへ送信 |
| `8097` | タブレット | Fila | 整理券を受け取るためのリモートタッチ画面 |

実運用では、これらのポートをファイアウォールで許可する必要があります。

---

## 処理の流れ

```text
利用者が Fila 端末をタッチ/クリック
        ↓
Fila が選択された種別の次の番号を生成
        ↓
Fila が整理券を印刷
        ↓
番号が該当するキューのリストに追加される
        ↓
担当者が Guichê のキューボタンを押す
        ↓
Guichê がポート 8095 で Fila に要求を送信
        ↓
Fila がリスト先頭の番号を取り出して Guichê に返す
        ↓
状態 = CHAMADA(呼び出し済み)
        ↓
Guichê が呼び出し番号を表示し履歴に記録
        ↓
任意: INICIAR → EM_ATENDIMENTO(対応中)
        ↓
FINALIZAR → FINALIZADA(完了)
または AUSENTE(不在)/ CANCELADA(取り消し)
        ↓
Guichê がポート 8196 で PainelDesk に呼び出しを送信
        ↓
PainelDesk が番号と窓口を表示し、点滅・通知音・読み上げを行う
        ↓
任意で Contador が呼び出しを SQLite に記録
```

---

## リポジトリ構成

```text
fila/
├── database/              # コアの SQLite スキーマ
├── docs/                  # ユーザーマニュアル(インストールと運用)
├── lang/                  # アプリケーションの翻訳ファイル(<code>.lang)
├── shared/                # プロトコル、キューサービス、型、SQLite リポジトリ
├── tests/                 # コアの自動テスト
├── web-admin/             # PHP 管理画面、指標、操作
├── Contador/              # 呼び出しを SQLite に記録するコンソールツール
│   └── README.md
├── Fila/                  # 発行とキュー制御のメインアプリケーション
│   └── README.md
├── Guiche/                # 担当者用アプリケーション
│   └── README.md
├── Painel/Painel_Laz/     # 旧 Android/LAMW パネルモジュール
├── PainelDesk/            # TCP デスクトップパネル
│   └── README.md
├── PainelAndroid/         # Android TV / TV ボックス用パネル
│   └── README.md
├── bin/                   # バイナリと配布ファイル
├── drivers/               # ドライバーと外部依存
├── img/                   # ドキュメント用画像
├── tools/SQLiteStudio/    # SQLite 補助ツール
├── README.MD              # メインドキュメント(ポルトガル語)
├── README_XX.md           # 他言語のメインドキュメント
└── readme.txt             # 旧 Android/LAMW ビルド手順
```

---

## 使用技術

- Lazarus / Free Pascal
- LCL
- lNet / `lnetvisual`
- Indy / `indylaz`
- Synapse / `laz_synapse`
- UniqueInstance
- RxLib / `rxnew`
- LazSerialPort
- DataPortLasarus
- Fortes Report for Lazarus
- ZeosDB(Contador モジュール)
- SQLDB / SQLite3Conn(Fila コア)
- SQLite(Contador モジュール)
- LAMW(Android プロジェクトの一部)
- Inno Setup(Windows パッケージ)

---

## 開発に必要な環境

- Lazarus のインストール
- 対応する Free Pascal
- 各プロジェクトが必要とする Lazarus パッケージ
- 使用する場合はサーマルプリンターのドライバー
- Windows では実行ファイルのアーキテクチャに合った `sqlite3.dll`(Fila の SQLite 履歴と Contador 用)
- ポート `8095`、`8096`、`8196` のファイアウォール許可
- シリアルプリンター使用時はシリアルポートへのアクセス権
- Android 版を扱う場合は LAMW 環境の設定

---

## クイックビルド

### Fila

Lazarus で開く:

```text
Fila/Fila.lpi
```

プロジェクトをビルドし、`Fila` アプリケーションを実行します。

### Guichê

Lazarus で開く:

```text
Guiche/Guiche.lpi
```

プロジェクトをビルドし、`Guiche` アプリケーションを実行します。

### PainelDesk

次のフォルダーにあるデスクトップパネルのプロジェクトを開きます:

```text
PainelDesk/
```

ビルドしてパネルを実行します。

### Contador

Lazarus で開く:

```text
Contador/src/contador.lpi
```

コンソール実行ファイルをビルドします。

---

## 基本的な導入構成

ローカルネットワークの例:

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

推奨される起動順序:

1. **Fila** を起動
2. **PainelDesk** を設定して起動
3. **Guichê** を設定して起動
4. 整理券の発行をテスト
5. 窓口からの呼び出しをテスト
6. パネルの表示を確認

---

## 対応サイクル

整理券の状態遷移は次のとおりです。

```text
AGUARDANDO(待機中)
   ↓ 呼び出し
CHAMADA(呼び出し済み)
   ├─→ AUSENTE(不在)
   ├─→ CANCELADA(取り消し)
   ↓ 開始
EM_ATENDIMENTO(対応中)
   ├─→ AUSENTE(不在)
   ├─→ CANCELADA(取り消し)
   ↓ 完了
FINALIZADA(完了)
```

プロトコルは従来のメッセージとの互換性を保ちつつ、任意のコマンドを追加しています。

```text
ATENDIMENTO:INICIAR>A015>3>;
ATENDIMENTO:FINALIZAR>A015>3>;
ATENDIMENTO:AUSENTE>A015>3>;
ATENDIMENTO:CANCELAR>A015>3>reason;
```

サーバーは `ATENDIMENTO:OK>...` または `ATENDIMENTO:ERRO>...` で応答します。

---

## Web 管理

`web-admin/` フォルダーには PHP の管理パネルがあります。指標と履歴は `fila.db` から読み取りますが、状態の変更はポート `8095` で Fila サーバーに送信するため、SQLite とメモリ上のキューの不整合を防げます。

設定には環境変数 `FILA_DB_PATH`、`FILA_ADMIN_TOKEN`、`FILA_HOST`、`FILA_PORT` を使用します。

---

## メッセージプロトコル

システムはシンプルなテキストメッセージを使用します。

ソースコードに見られる例:

```text
Fila:<type>><desk>;
Fila:<ticket>
FILA:<ticket>><desk>;
GUICHE><desk>:<ticket>;
GRUPO><group>:<description>;
```

これらのメッセージは Fila、Guichê、PainelDesk の間でやり取りされます。

---

## 重要な注意事項

- Guichê が番号を要求する前に Fila を起動しておく必要があります。
- 呼び出しを受け取るには PainelDesk がポート `8196` で待ち受けている必要があります。
- ファイアウォールが TCP 通信をブロックすることがあります。
- 設定はローカルファイルに保存されます。
- Contador モジュールは Windows では SQLite、Zeos、`sqlite3.dll` に依存します。
- 主に Android/LAMW 関連で、古い部分が残っています。
- 構成は段階的に発展してきたため、一部の名前やフォルダーには過去の設計が残っています。

---

## プロジェクトの状況

本プロジェクトは動作可能で、実運用の実績があります。

元のドキュメントに記載されている機関:

- Secretaria da Saúde de Ribeirão Preto(リベイラン・プレト市保健局)

---

## 推奨される改善点

今後の発展に向けて:

- 通信プロトコルを専用ドキュメントとして正式化する
- 実行ファイルを分けたバージョン別リリースを作成する
- フォルダー名を見直し、大文字/小文字を統一する
- リポジトリに明示的なライセンスを追加する
- 旧 Android/LAMW モジュールを見直す
- 最新の Windows インストーラーを作成する
- ユーザー向け、導入向け、開発者向けのドキュメントを分ける
- すべてのモジュールの最新スクリーンショットを追加する
- TCP 通信のテストを追加する
- モジュールごとに Windows/Linux の互換性を検証する

---

## 作者

開発: **Marcelo Maurin Martins**

GitHub: https://github.com/marcelomaurin

サイト: http://maurinsoft.com.br/

---

## Guichê の CI

コアのテストに加えて、リポジトリには **Guiche full Lazarus build** ワークフローがあり、Linux/GTK2 上で Guichê クライアントを完全にビルドし、実行ファイルを `Guiche-linux-x86_64` アーティファクトとして公開します。

Guichê の通信は LCL + lNet のみに依存するようになりました。使われていなかった旧来の Indy と DataPort への依存はこのモジュールから削除されています。
