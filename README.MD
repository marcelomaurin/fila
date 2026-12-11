# Projeto Fila

**Idiomas:** Português · [English](README_EN.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Italiano](README_IT.md) · [Deutsch](README_DE.md) · [Русский](README_RU.md) · [日本語](README_JA.md) · [中文](README_ZH.md) · [العربية](README_AR.md) · [हिन्दी](README_HI.md)

Sistema de controle de filas, emissão de tickets, chamada de senhas e exibição em painel, desenvolvido principalmente em **Lazarus / Free Pascal**.

O projeto foi criado para cenários de atendimento em balcão, recepção, unidades públicas, postos de atendimento, unidades de saúde, repartições, escolas, clínicas ou qualquer ambiente onde seja necessário emitir uma senha, organizar a ordem de chamada e mostrar o atendimento em um painel.

Site do projeto: http://maurinsoft.com.br/index.php/projeto-fila/

Vídeo demonstrativo:

[![Demonstração do Projeto Fila](https://img.youtube.com/vi/wPoVD_J6qp4/0.jpg)](https://www.youtube.com/watch?v=wPoVD_J6qp4)

---

## Visão geral

O **Projeto Fila** é formado por vários módulos independentes que trabalham em conjunto por rede local e arquivos de configuração.

A ideia central é simples:

1. o usuário retira uma senha no módulo **Fila**;
2. a senha entra em uma lista de atendimento;
3. o atendente usa o módulo **Guichê** para chamar a próxima senha;
4. o módulo **Fila** devolve a senha chamada;
5. o **Guichê** envia a chamada para o **PainelDesk**;
6. o painel exibe a senha, o guichê e mantém o histórico visual das últimas chamadas;
7. o módulo **Fila** registra emissão, chamada e estado da senha em `fila.db` (SQLite), mantendo os arquivos TXT como compatibilidade;
8. o atendimento pode seguir os estados **CHAMADA → EM_ATENDIMENTO → FINALIZADA**, ou terminar como **AUSENTE/CANCELADA**;
9. o painel **web-admin** apresenta indicadores e permite ações administrativas;
10. opcionalmente, o módulo **Contador** pode continuar sendo usado como integração externa.

---

## Documentação dos módulos

Cada módulo possui uma documentação própria:

| Módulo | Documentação | Função principal |
|---|---|---|
| Fila | [Fila/README.md](Fila/README.md) | servidor/emissor de senhas e controlador das filas |
| Guichê | [Guiche/README.md](Guiche/README.md) | terminal do atendente para chamar senhas |
| PainelDesk | [PainelDesk/README.md](PainelDesk/README.md) | painel desktop TCP para exibir senhas chamadas |
| Contador | [Contador/README.md](Contador/README.md) | executável auxiliar para registrar chamadas em SQLite |
| PainelAndroid | [PainelAndroid/README.md](PainelAndroid/README.md) | painel para Smart TV Android / TV Box |
| Tablet | [Tablet/README.md](Tablet/README.md) | aplicativo Android (Kotlin): tablet como tela touch para retirar senha |
| Web Admin | [web-admin/README.md](web-admin/README.md) | indicadores, histórico e ações administrativas |

Manual do usuário (instalação, primeiro uso, operação diária e solução de problemas): [docs/README.md](docs/README.md).

---

## Suporte a idiomas

Os aplicativos (Fila, Guichê, PainelDesk, Contador e PainelAndroid) e os instaladores Windows suportam 10 idiomas, com **português como padrão**:

| Código | Idioma |
|---|---|
| `pt` | Português (padrão) |
| `en` | English |
| `es` | Español |
| `fr` | Français |
| `de` | Deutsch |
| `ru` | Русский |
| `ja` | 日本語 |
| `zh` | 中文 (简体) |
| `ar` | العربية |
| `hi` | हिन्दी |

- O idioma é escolhido no instalador (Inno Setup) e pode ser trocado depois na tela de configuração dos aplicativos com interface gráfica.
- A escolha é gravada em `idioma.cfg` (linha `IDIOMA=<código>`) e no registro do Windows em `HKCU\Software\Maurinsoft\Fila\Language`.
- Ordem de leitura: `idioma.cfg` do usuário → `idioma.cfg` da pasta do aplicativo → registro HKCU → registro HKLM → `pt`.
- As traduções ficam na pasta `lang/` (`<código>.lang`, texto original e tradução separados por TAB); a lógica está em `shared/uIdioma.pas` e `shared/uIdiomaCore.pas`.
- O PainelAndroid usa os recursos `values-<código>/strings.xml` e permite trocar o idioma nas configurações.

Esta documentação também está disponível em italiano; a interface dos aplicativos ainda não possui tradução para italiano.

---

## Arquitetura geral

```text
+-------------------+          TCP 8095           +-------------------+
|      Guichê       |  ------------------------->  |       Fila        |
| terminal atendente|   solicita próxima senha     | servidor/emissor  |
+-------------------+                              +-------------------+
          |
          | TCP 8196
          | envia senha chamada
          v
+-------------------+
|    PainelDesk     |
| painel de chamada |
+-------------------+

Opcional:

+-------------------+
|     Contador      |
| registra chamada  |
| em SQLite         |
+-------------------+
```

---

## Módulos do sistema

### Fila

O módulo **Fila** é o núcleo do sistema.

Ele permite configurar até cinco filas, emitir tickets, controlar a numeração, salvar a lista de senhas pendentes, escutar os guichês pela porta `8095` e fornecer informações de painel pela porta `8096`.

A partir da refatoração do núcleo, o Fila também mantém um banco `fila.db` no diretório de configuração do usuário. O banco registra emissão, chamada, início e fim do atendimento, ausência, cancelamento e histórico de eventos. Os arquivos `list01.txt` a `list05.txt` continuam sendo gravados como mecanismo de compatibilidade e recuperação.

O núcleo calcula ainda quantidade aguardando, chamadas pendentes, atendimentos em andamento, finalizadas/ausentes/canceladas no dia, tempo médio de espera e tempo médio de atendimento.

Também concentra configurações como empresa, localização, tipo de impressora, modelo de impressora, tipo de papel, imagem, fala, painel, fonte, reset programado e integração externa por executável.

![Fila](img/fila.png)

---

### Guichê

O módulo **Guichê** é usado pelo atendente.

Ele conecta ao servidor Fila, chama a próxima senha de uma fila, mantém histórico local, permite rechamar senha e envia a senha chamada para até três painéis configurados.

![Guichê](img/Guiche.png)

---

### PainelDesk

O **PainelDesk** é o painel desktop do sistema.

Ele escuta chamadas TCP na porta `8196`, interpreta mensagens de chamada, exibe a senha atual, mostra o guichê, guarda um pequeno histórico visual, emite alerta sonoro e pode falar a senha usando o módulo auxiliar de fala.

Também possui área de anúncios, com download de imagens a partir de uma URL configurada.

![Painel Desktop](img/paineldesktop.png)

---

### Contador

O **Contador** é um utilitário de console.

Ele recebe parâmetros pela linha de comando e grava registros na tabela `registro` de um banco SQLite. Pode ser usado como integração externa do Fila para persistir eventos de chamada.

Exemplo conceitual:

```text
contador.exe 3 A015 2
```

Nesse exemplo:

- `3` é o número do guichê;
- `A015` é a senha;
- `2` é o tipo de evento.

---

## Portas de comunicação

| Porta | Origem | Destino | Uso |
|---:|---|---|---|
| `8095` | Guichê | Fila | solicitar próxima senha |
| `8096` | Painel/cliente | Fila | consulta/envio de informações de painel no módulo Fila |
| `8196` | Guichê | PainelDesk | enviar senha chamada ao painel |
| `8097` | Tablet | Fila | tela touch remota para retirar senha (ver [Porta do tablet](#porta-do-tablet-tela-touch)) |

Em ambiente real, essas portas devem estar liberadas no firewall.

---

## Porta do tablet (tela touch)

A porta `8097` permite usar um **tablet como tela touch de baixo custo**: o tablet mostra os tipos de ticket e o cliente toca no desejado; o Fila gera a senha e devolve ao tablet, que mostra a senha por 5 segundos. O ticket é impresso na impressora do servidor Fila e/ou numa impressora térmica Bluetooth ligada ao tablet. O aplicativo está em [Tablet/](Tablet/README.md). Passo a passo de instalação: [docs/11-instalar-tablet.md](docs/11-instalar-tablet.md); especificação completa do protocolo: [docs/12-protocolo-tablet.md](docs/12-protocolo-tablet.md).

**Ativação:** nas configurações do Fila (aba *Iniciar*), marque **"Aceitar tablet (tela touch, porta 8097)"**. Desmarcada (padrão), a porta não é aberta. A porta só fica ativa com o Fila em execução.

O protocolo é texto simples, um comando por linha, terminado em `<CR>`:

| Tablet → Fila | Fila → Tablet |
|---|---|
| `LISTATICKETS<CR>` | `LISTATICKETS 1=Normal;2=Preferencial<CR>` (somente filas habilitadas) |
| `SOLICITATICKET <fila><CR>` | `TICKET <senha><CR>` |

- Se houver apenas uma fila habilitada, `SOLICITATICKET<CR>` (sem número) também é aceito.
- Em caso de erro o Fila responde `ERRO <motivo><CR>`, com motivo `FILA_INVALIDA`, `FILA_DESABILITADA`, `INFORME_A_FILA`, `FILA_NAO_INICIADO`, `FALHA <mensagem>` ou `COMANDO_DESCONHECIDO`.

Exemplo:

```text
tablet → LISTATICKETS
fila   → LISTATICKETS 1=Normal;2=Preferencial
tablet → SOLICITATICKET 2
fila   → TICKET P15
```

A codificação está em `shared/uFilaProtocol.pas` (coberta por `tests/test_core.lpr`) e o tratamento em `Fila/main.pas` (`LTCPTabletReceive` e `ProcessaComandoTablet`).

---

## Fluxo funcional

```text
Usuário toca/clica no terminal Fila
        ↓
Fila gera a próxima senha do tipo selecionado
        ↓
Fila imprime o ticket
        ↓
Senha é adicionada à lista da fila correspondente
        ↓
Atendente pressiona o botão da fila no Guichê
        ↓
Guichê envia requisição para o Fila pela porta 8095
        ↓
Fila remove a primeira senha da lista e devolve ao Guichê
        ↓
status = CHAMADA
        ↓
Guichê mostra a senha chamada e registra no histórico
        ↓
opcionalmente: INICIAR → EM_ATENDIMENTO
        ↓
FINALIZAR → FINALIZADA
ou AUSENTE / CANCELADA
        ↓
Guichê envia a chamada ao PainelDesk pela porta 8196
        ↓
PainelDesk exibe senha, guichê, pisca, emite som e pode falar a chamada
        ↓
Opcionalmente, Contador registra a chamada no SQLite
```

---

## Estrutura do repositório

```text
fila/
├── database/              # esquema SQLite do núcleo
├── docs/                  # manual do usuário (instalação e operação)
├── lang/                  # arquivos de tradução dos aplicativos (<código>.lang)
├── shared/                # protocolo, serviço de filas, tipos e repositório SQLite
├── tests/                 # testes automatizados do núcleo
├── web-admin/             # administração PHP, indicadores e ações
├── Contador/              # utilitário console para registro de chamadas em SQLite
│   └── README.md
├── Fila/                  # aplicação principal de emissão e controle de fila
│   └── README.md
├── Guiche/                # aplicação usada pelo atendente
│   └── README.md
├── Painel/Painel_Laz/     # módulo antigo/Android LAMW relacionado a painel
├── PainelDesk/            # painel desktop TCP
│   └── README.md
├── PainelAndroid/         # painel para Android TV / TV Box
│   └── README.md
├── Tablet/                # app Android: tablet como tela touch para retirar senha
│   └── README.md
├── bin/                   # binários e arquivos de distribuição
├── drivers/               # drivers e dependências externas
├── img/                   # imagens usadas na documentação
├── tools/SQLiteStudio/    # ferramenta auxiliar para SQLite
├── README.MD              # documentação central (português)
├── README_XX.md           # documentação central em outros idiomas
└── readme.txt             # instruções antigas de build Android/LAMW
```

---

## Tecnologias usadas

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
- ZeosDB no módulo Contador;
- SQLDB / SQLite3Conn no núcleo do Fila;
- SQLite no módulo Contador;
- LAMW em parte do projeto Android;
- Inno Setup em materiais de empacotamento Windows.

---

## Requisitos gerais para desenvolvimento

- Lazarus instalado;
- Free Pascal compatível;
- pacotes Lazarus exigidos por cada projeto;
- drivers de impressora térmica, quando usados;
- `sqlite3.dll` compatível com a arquitetura do executável no Windows, para o novo histórico SQLite do Fila e para o Contador;
- permissões de firewall para as portas `8095`, `8096`, `8097` (tablet) e `8196`;
- permissão de porta serial, quando usar impressora serial;
- ambiente LAMW configurado, caso vá trabalhar com a versão Android.

---

## Compilação rápida

### Fila

Abra no Lazarus:

```text
Fila/Fila.lpi
```

Compile o projeto e execute a aplicação `Fila`.

### Guichê

Abra no Lazarus:

```text
Guiche/Guiche.lpi
```

Compile o projeto e execute a aplicação `Guiche`.

### PainelDesk

Abra o projeto do painel desktop na pasta:

```text
PainelDesk/
```

Compile e execute o painel.

### Contador

Abra no Lazarus:

```text
Contador/src/contador.lpi
```

Compile o executável de console.

---

## Configuração básica de implantação

Exemplo de rede local:

```text
Computador 1 - Servidor Fila
IP: 192.168.0.10
Portas: 8095 e 8096
Impressora térmica conectada

Computador 2 - Guichê 1
IP Fila: 192.168.0.10
Número do guichê: 1
Painel 1: 192.168.0.20

Computador 3 - PainelDesk
IP: 192.168.0.20
Porta: 8196
```

Ordem recomendada de execução:

1. iniciar o **Fila**;
2. configurar e iniciar o **PainelDesk**;
3. configurar e iniciar o **Guichê**;
4. testar emissão de senha;
5. testar chamada pelo guichê;
6. validar exibição no painel.

---

## Ciclo de atendimento

O ciclo estruturado da senha é:

```text
AGUARDANDO
   ↓ chamada
CHAMADA
   ├─→ AUSENTE
   ├─→ CANCELADA
   ↓ iniciar
EM_ATENDIMENTO
   ├─→ AUSENTE
   ├─→ CANCELADA
   ↓ finalizar
FINALIZADA
```

O protocolo mantém compatibilidade com as mensagens antigas e acrescenta comandos opcionais:

```text
ATENDIMENTO:INICIAR>A015>3>;
ATENDIMENTO:FINALIZAR>A015>3>;
ATENDIMENTO:AUSENTE>A015>3>;
ATENDIMENTO:CANCELAR>A015>3>motivo;
```

O servidor responde com `ATENDIMENTO:OK>...` ou `ATENDIMENTO:ERRO>...`.

---

## Administração web

A pasta `web-admin/` contém um painel PHP. Ele consulta o `fila.db` para indicadores e histórico, mas envia alterações de estado ao servidor Fila pela porta `8095`, evitando divergência entre o SQLite e a fila mantida em memória.

A configuração usa as variáveis `FILA_DB_PATH`, `FILA_ADMIN_TOKEN`, `FILA_HOST` e `FILA_PORT`.

---

## Protocolos de mensagem observados

O sistema usa mensagens simples em texto.

Exemplos observados nos fontes:

```text
Fila:<tipo>
><guiche>;
Fila:<senha>
FILA:<senha>><guiche>;
GUICHE><guiche>:<senha>;
GRUPO><grupo>:<descricao>;
```

Essas mensagens são usadas entre Fila, Guichê e PainelDesk.

---

## Observações importantes

- O Fila deve estar ativo antes do Guichê solicitar senhas.
- O PainelDesk precisa estar escutando a porta `8196` para receber chamadas.
- O firewall pode bloquear a comunicação TCP.
- As configurações são salvas em arquivos locais.
- O módulo Contador depende de SQLite, Zeos e `sqlite3.dll` no Windows.
- Existem partes antigas do projeto, principalmente relacionadas ao Android/LAMW.
- A estrutura tem histórico de evolução, portanto alguns nomes e pastas ainda refletem decisões legadas.

---

## Status do projeto

O projeto é funcional e possui histórico de uso real.

Órgão citado na documentação original:

- Secretaria da Saúde de Ribeirão Preto

---

## Melhorias recomendadas

Para evolução futura:

- formalizar o protocolo de comunicação em um arquivo próprio;
- criar releases por versão com executáveis separados;
- revisar nomes de pastas e padronizar caixa alta/baixa;
- adicionar licença explícita ao repositório;
- revisar módulos antigos do Android/LAMW;
- criar instalador atualizado para Windows;
- separar documentação de usuário, instalação e desenvolvedor;
- adicionar prints atualizados de todos os módulos;
- adicionar testes de comunicação TCP;
- validar compatibilidade Windows/Linux por módulo.

---

## Autor

Desenvolvido por **Marcelo Maurin Martins**.

GitHub: https://github.com/marcelomaurin

Site: http://maurinsoft.com.br/

---

## CI do Guichê

Além dos testes do núcleo, o repositório possui o workflow **Guiche full Lazarus build**, que compila integralmente o cliente Guichê em Linux/GTK2 e publica o executável como artefato `Guiche-linux-x86_64`.

O Guichê passou a depender apenas de LCL + lNet para comunicação. Dependências legadas não utilizadas de Indy e DataPort foram removidas desse módulo.
