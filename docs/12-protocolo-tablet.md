# Protocolo de comunicação tablet ↔ Fila

Especificação técnica da comunicação entre o aplicativo do tablet (tela touch) e o módulo **Fila**. Para instalar e configurar, veja [Instalação e uso do tablet como tela touch](11-instalar-tablet.md).

Versão do protocolo: **1** (introduzida no Fila com suporte à porta 8097).

---

## Visão geral

| Item | Valor |
|---|---|
| Transporte | TCP/IP |
| Servidor | Fila (`LTCPTablet`, em `Fila/main.pas`) |
| Cliente | tablet (aplicativo Kotlin em `Tablet/`) ou qualquer cliente TCP |
| Porta | `8097` (constante `FILA_PORT_TABLET` em `shared/uFilaProtocol.pas`) |
| Formato | texto simples, uma mensagem por linha |
| Fim de linha | `<CR>` (byte `0x0D`); o Fila também aceita `<LF>` (`0x0A`) e `<CR><LF>` |
| Separador de campos | um espaço entre o comando e o parâmetro |
| Maiúsculas/minúsculas | o Fila aceita o comando em qualquer caixa e sempre responde em maiúsculas |
| Codificação | UTF-8; os nomes das filas podem ter acentos |
| Autenticação | nenhuma (veja [Segurança](#segurança)) |
| Ativação | opção **Aceitar tablet (tela touch, porta 8097)** na aba *Iniciar* do Fila (chave `ACEITATABLET` no arquivo de configuração); desativada por padrão |

A porta só é aberta quando:

1. a opção **Aceitar tablet** está marcada; e
2. o Fila entrou em execução (tela de retirada de senha ativa).

---

## Comandos

### LISTATICKETS: lista os tipos de ticket

Pede ao Fila a lista das filas habilitadas, para o tablet montar os botões.

**Requisição**

```text
LISTATICKETS<CR>
```

**Resposta**

```text
LISTATICKETS <id>=<nome>;<id>=<nome>;...<CR>
```

| Campo | Descrição |
|---|---|
| `<id>` | número da fila, de `1` a `5` |
| `<nome>` | nome da fila como configurado no Fila (campos *Tipo 1* a *Tipo 5*) |

- Somente as filas **habilitadas** no Fila aparecem, na ordem de 1 a 5.
- Os itens são separados por `;`.
- Se nenhuma fila estiver habilitada, a resposta é `LISTATICKETS <CR>` (lista vazia).
- Os caracteres `;`, `=`, `<CR>` e `<LF>` dentro do nome são trocados por espaço antes do envio.

**Exemplo**

```text
→ LISTATICKETS
← LISTATICKETS 1=Normal;2=Preferencial;4=Retirada de exames
```

---

### SOLICITATICKET: emite uma senha

Pede ao Fila uma nova senha da fila indicada. É o mesmo efeito de tocar no botão da fila na tela do próprio Fila:

1. o Fila gera a próxima senha (abreviação da fila + número sequencial);
2. a senha entra na lista de espera da fila;
3. o Fila imprime o ticket na impressora configurada no servidor, se houver;
4. o evento de emissão é registrado (`fila.db` e integração externa, se configurada);
5. o Fila devolve a senha ao tablet.

**Requisição**

```text
SOLICITATICKET <id><CR>
```

| Campo | Descrição |
|---|---|
| `<id>` | número da fila (`1` a `5`), obtido em `LISTATICKETS` |

O parâmetro pode ser omitido (`SOLICITATICKET<CR>`) somente quando existe **uma única** fila habilitada; nesse caso a senha é emitida nessa fila.

**Resposta de sucesso**

```text
TICKET <senha><CR>
```

**Exemplo**

```text
→ SOLICITATICKET 2
← TICKET P15
```

---

### Resposta de erro

Qualquer comando pode receber:

```text
ERRO <motivo><CR>
```

| Motivo | Quando ocorre |
|---|---|
| `FILA_INVALIDA` | o parâmetro não é um número de 1 a 5 |
| `FILA_DESABILITADA` | a fila existe, mas está desabilitada no Fila |
| `INFORME_A_FILA` | `SOLICITATICKET` sem número e com mais de uma fila habilitada (ou nenhuma) |
| `FILA_NAO_INICIADO` | o Fila ainda não está em modo de execução |
| `FALHA <mensagem>` | erro ao gerar a senha ou imprimir no Fila; `<mensagem>` traz o detalhe |
| `COMANDO_DESCONHECIDO` | o comando recebido não existe |

Linhas vazias são ignoradas e não geram resposta.

---

## Conexão

- O tablet pode abrir **uma conexão por comando** (envia, lê a resposta, fecha) ou manter a conexão aberta e enviar vários comandos. O Fila **não fecha** a conexão após responder.
- Cada comando recebe **exatamente uma** linha de resposta, na mesma ordem em que os comandos chegaram.
- Vários comandos podem chegar no mesmo pacote TCP; o Fila separa pelas quebras de linha.
- Envie cada comando completo em uma única escrita no socket. O Fila não junta pedaços de linha que cheguem em pacotes separados.
- O Fila atende os comandos na thread da interface, um por vez. Dois tablets que pedem senha ao mesmo tempo recebem senhas diferentes, em sequência.

### Comportamento do aplicativo do tablet

| Situação | Comportamento |
|---|---|
| Modelo de conexão | uma conexão por comando |
| Tempo limite de conexão | 4 segundos |
| Tempo limite de resposta | 8 segundos |
| Atualização da lista | `LISTATICKETS` ao abrir e a cada 30 segundos |
| Falha ao listar | mantém os botões atuais e tenta de novo em 5 segundos |
| Toque no botão | envia `SOLICITATICKET <id>` e bloqueia os botões até a resposta |
| `TICKET <senha>` | mostra a senha por 5 segundos (configurável de 2 a 60) e volta à tela de escolha; se ativado, imprime na impressora Bluetooth |
| `ERRO <motivo>` | mostra "Não foi possível emitir a senha" e atualiza a lista de filas |

---

## Sequência completa

```text
Tablet                                   Fila
  |                                        |
  |  conecta em <ip-do-fila>:8097          |
  |--------------------------------------->|
  |  LISTATICKETS<CR>                      |
  |--------------------------------------->|
  |        LISTATICKETS 1=Normal;2=Pref<CR>|
  |<---------------------------------------|
  |  (mostra os botões "Normal" e "Pref")  |
  |                                        |
  |  (cliente toca em "Pref")              |
  |  SOLICITATICKET 2<CR>                  |
  |--------------------------------------->|
  |                                        |  gera P15, põe na fila 2,
  |                                        |  imprime, registra evento
  |                        TICKET P15<CR>  |
  |<---------------------------------------|
  |  mostra "P15" por 5 s                  |
  |  (opcional) imprime via Bluetooth      |
  |  volta à tela de escolha               |
```

Depois disso, a senha segue o fluxo normal: o Guichê chama pela porta `8095` e o Painel exibe pela porta `8196`.

---

## Impressão no tablet (Bluetooth)

A impressão no tablet é local: não passa pelo protocolo com o Fila.

| Item | Valor |
|---|---|
| Perfil Bluetooth | SPP (porta serial), UUID `00001101-0000-1000-8000-00805F9B34FB` |
| Linguagem da impressora | ESC/POS |
| Conteúdo | texto do topo (ou "Fila Tablet"), nome da fila, senha em fonte 4×, data/hora, rodapé |
| Texto | convertido para ASCII sem acentos |
| Corte | `GS V 66 0` (corte parcial; ignorado por impressoras sem guilhotina) |
| Permissão Android | `BLUETOOTH_CONNECT` (Android 12+), pedida ao ativar a opção |

O código está em `Tablet/app/src/main/java/br/com/maurinsoft/tablet/EscPosTicket.kt` e `BluetoothPrinter.kt`.

---

## Teste manual

Dá para testar o protocolo sem o tablet, a partir de qualquer computador da rede. No PowerShell (troque o IP pelo do Fila):

```powershell
$c = New-Object System.Net.Sockets.TcpClient('192.168.0.10', 8097); $s = $c.GetStream(); $w = New-Object System.IO.StreamWriter($s); $r = New-Object System.IO.StreamReader($s); $w.Write("LISTATICKETS`r"); $w.Flush(); $r.ReadLine(); $c.Close()
```

A saída esperada é parecida com:

```text
LISTATICKETS 1=Normal;2=Preferencial
```

Trocando `LISTATICKETS` por `SOLICITATICKET 1`, o Fila emite e imprime uma senha real da fila 1.

No log do Fila aparecem as linhas:

```text
Tablet conectado: 192.168.0.30
Tablet 192.168.0.30: SOLICITATICKET 1
Tablet emitiu senha N16 na fila 1
```

---

## Segurança

- O protocolo não tem senha nem criptografia. Qualquer equipamento que alcance a porta `8097` consegue listar as filas e emitir senhas.
- Use somente em rede interna confiável. Não exponha a porta `8097` para a internet.
- Se possível, restrinja a regra de firewall ao IP do tablet:

```powershell
netsh advfirewall firewall add rule name="Fila Tablet 8097" dir=in action=allow protocol=TCP localport=8097 remoteip=192.168.0.30
```

- Desmarque **Aceitar tablet** no Fila quando o tablet não estiver em uso.

---

## Implementação de referência

| Parte | Arquivo |
|---|---|
| Constantes e codificação (Fila) | `shared/uFilaProtocol.pas`: `FILA_PORT_TABLET`, `TryParseTabletCommand`, `EncodeTabletTicketList`, `EncodeTabletTicket`, `EncodeTabletError` |
| Testes (Fila) | `tests/test_core.lpr`: `TestTabletProtocol` |
| Servidor | `Fila/main.pas`: `LTCPTabletReceive`, `ProcessaComandoTablet` |
| Opção de ativação | `Fila/setmain.pas`: `AceitaTablet` |
| Cliente (tablet, Kotlin) | `Tablet/app/src/main/java/br/com/maurinsoft/tablet/TabletProtocol.kt` e `FilaClient.kt` |
| Testes (tablet) | `Tablet/app/src/test/java/br/com/maurinsoft/tablet/TabletProtocolTest.kt` |

Para criar outro cliente (por exemplo, um totem em outra linguagem), basta abrir um socket TCP na porta `8097`, enviar os comandos terminados em `<CR>` e ler uma linha de resposta para cada comando.
