# Instalação e uso do tablet como tela touch

Este guia mostra como usar um **tablet Android** como tela touch de retirada de senha, no lugar de um monitor touch ligado ao computador do Fila.

O cliente toca no tipo de atendimento no tablet. O tablet pede a senha ao Fila pela rede, mostra a senha na tela por 5 segundos e volta para a tela inicial. O ticket pode sair na impressora do computador do Fila, numa impressora Bluetooth ligada ao tablet, ou nas duas.

A descrição técnica da comunicação está em [Protocolo de comunicação tablet ↔ Fila](12-protocolo-tablet.md).

---

## Como funciona

```text
+-----------------+        rede (Wi-Fi)        +-----------------+
|     Tablet      |  ----------------------->  |      Fila       |
|  Fila Tablet     |       porta TCP 8097       |  (computador)   |
+-----------------+  <-----------------------  +-----------------+
        |                  senha emitida                |
        | Bluetooth (opcional)                          | USB/serial (opcional)
        v                                               v
+-----------------+                            +-----------------+
| Impressora      |                            | Impressora do   |
| Bluetooth       |                            | Fila            |
+-----------------+                            +-----------------+
```

1. Ao abrir, o tablet pergunta ao Fila quais tipos de ticket existem e mostra um botão para cada um.
2. O cliente toca em um botão.
3. O Fila gera a próxima senha daquele tipo, coloca a senha na fila de espera e imprime o ticket, se tiver impressora.
4. O Fila devolve a senha ao tablet.
5. O tablet mostra a senha por 5 segundos e, se configurado, imprime o ticket na impressora Bluetooth.
6. O tablet volta para a tela de escolha.

A senha emitida pelo tablet é igual a uma senha emitida na tela do próprio Fila: entra na mesma fila, é chamada pelo Guichê e aparece no Painel.

---

## O que você precisa

| Item | Observação |
|---|---|
| Computador com o **Fila** | versão com suporte a tablet (porta 8097) |
| Tablet Android | Android 5.0 ou superior; tela de 8" ou maior é recomendada |
| Rede | tablet e computador do Fila na mesma rede |
| Aplicativo **Fila Tablet** | arquivo `app-debug.apk`, gerado a partir da pasta `Tablet/` do repositório |
| Impressora Bluetooth (opcional) | impressora térmica de 58 ou 80 mm compatível com ESC/POS |
| Suporte para o tablet | recomendado, para fixar o tablet no balcão |

---

## Passo 1: ativar o tablet no Fila

No computador do Fila:

1. abra o **Fila** em modo de configuração;
2. vá até a aba **Iniciar**;
3. marque **Aceitar tablet (tela touch, porta 8097)**;
4. salve a configuração;
5. inicie o Fila normalmente.

Enquanto a opção estiver desmarcada, o Fila não aceita conexões do tablet.

No log do Fila deve aparecer a mensagem:

```text
Tablet: escutando a porta 8097
```

Se aparecer `Tablet: desativado nas configuracoes`, a opção não foi marcada. Se aparecer `Tablet: falha ao abrir a porta 8097`, outro programa já está usando a porta.

---

## Passo 2: liberar a porta no firewall

O Windows precisa permitir que o tablet se conecte à porta `8097` do computador do Fila.

Abra o PowerShell **como administrador** no computador do Fila e execute:

```powershell
netsh advfirewall firewall add rule name="Fila Tablet 8097" dir=in action=allow protocol=TCP localport=8097
```

---

## Passo 3: descobrir o IP do computador do Fila

No computador do Fila, abra o PowerShell e execute:

```powershell
ipconfig
```

Anote o **Endereço IPv4** da placa de rede usada, por exemplo `192.168.0.10`.

Recomenda-se fixar esse IP (IP fixo ou reserva no roteador), para que o tablet não perca a conexão quando o computador reiniciar.

---

## Passo 4: instalar o aplicativo no tablet

1. copie o arquivo `app-debug.apk` para o tablet (cabo USB, pendrive, e-mail ou download);
2. no tablet, abra o arquivo;
3. se o Android pedir, permita a **instalação de aplicativos desta fonte**;
4. confirme a instalação;
5. abra o aplicativo **Fila Tablet**.

Na primeira vez aparece a mensagem pedindo para configurar o servidor.

---

## Passo 5: configurar o tablet

1. **toque e segure o texto do topo** da tela ("Toque no botão para imprimir seu ticket") por cerca de 1 segundo;
2. a tela de **Configurações** abre;
3. preencha:

| Campo | O que colocar |
|---|---|
| Endereço IP do Fila | o IP anotado no passo 3, por exemplo `192.168.0.10` |
| Porta | `8097` (padrão) |
| Segundos mostrando a senha | `5` (padrão); entre 2 e 60 |
| Texto do topo | opcional; substitui "Toque no botão para imprimir seu ticket", como o *Rótulo do topo* do Fila |
| Idioma | idioma das telas do tablet |

4. toque em **Testar conexão**;
5. deve aparecer `Conexão OK: N tipo(s) de ticket`;
6. toque em **Salvar**.

A tela inicial passa a mostrar um botão para cada fila habilitada no Fila, com o mesmo visual da tela de retirada de senha do próprio Fila: texto no topo, botões largos empilhados e rodapé do projeto. A lista é atualizada sozinha a cada 30 segundos; se você habilitar ou renomear uma fila no Fila, o tablet mostra a mudança em até 30 segundos.

---

## Passo 6 (opcional): impressora Bluetooth no tablet

Use quando a impressora fica junto do tablet, sem cabo até o computador do Fila.

1. ligue a impressora Bluetooth;
2. no tablet, abra **Configurações do Android → Bluetooth** e faça o **pareamento** com a impressora (o PIN costuma ser `0000` ou `1234`, conforme o manual da impressora);
3. volte ao **Fila Tablet** e abra as configurações (toque longo no texto do topo);
4. marque **Imprimir o ticket no tablet (impressora Bluetooth)**;
5. se o Android pedir permissão de **Dispositivos próximos / Bluetooth**, toque em **Permitir**;
6. escolha a impressora em **Impressora Bluetooth pareada**;
7. toque em **Imprimir teste**; deve sair um ticket `A000`;
8. toque em **Salvar**.

O ticket do tablet traz: texto do topo (ou "Fila Tablet"), nome do tipo de atendimento, senha em letras grandes, data e hora e a frase "Aguarde ser chamado". Acentos são impressos sem acento, para funcionar em qualquer impressora.

**Atenção:** se o computador do Fila também tiver impressora configurada, o ticket sai **nas duas** impressoras. Para imprimir só no tablet, deixe o Fila sem impressora configurada.

---

## Passo 7: deixar o tablet em modo quiosque

Para que o cliente não saia do aplicativo:

1. no Android, ative a **Fixação de tela** (em *Configurações → Segurança → Fixar app*, o nome varia conforme o fabricante);
2. abra o **Fila Tablet**;
3. abra a tela de aplicativos recentes e escolha **Fixar** no Fila Tablet.

O aplicativo já mantém a tela ligada e esconde as barras do sistema. Mantenha o tablet na tomada.

---

## Primeiro teste

1. o Fila está aberto e o log mostra `Tablet: escutando a porta 8097`;
2. o tablet mostra os botões das filas;
3. toque em um botão;
4. o tablet mostra a senha por 5 segundos;
5. o ticket sai na impressora (do Fila e/ou do tablet);
6. a senha aparece na lista da fila no Fila;
7. no Guichê, chame a próxima senha dessa fila;
8. a mesma senha aparece no Painel.

---

## Problemas comuns

| Sintoma no tablet | Causa provável | O que fazer |
|---|---|---|
| "Toque e segure o texto do topo para configurar o servidor Fila" | IP do Fila não configurado | faça o passo 5 |
| "Sem conexão com o Fila em …" | Fila fechado, IP errado, rede diferente ou firewall | confira se o Fila está aberto, o IP, a rede Wi-Fi e a regra de firewall do passo 2 |
| "Sem conexão…" mesmo com tudo certo | opção do tablet desmarcada no Fila | faça o passo 1 e reinicie o Fila |
| "Nenhuma fila habilitada no Fila" | nenhuma fila marcada como habilitada | habilite as filas na configuração do Fila |
| "Fila respondeu: FILA_DESABILITADA" | a fila foi desabilitada depois de aparecer no tablet | aguarde até 30 s; o tablet atualiza os botões |
| "Fila respondeu: FALHA …" | erro no Fila ao emitir ou imprimir | veja o log do Fila e a impressora do Fila |
| Senha aparece, mas o ticket não sai no tablet | impressora Bluetooth desligada, sem papel, despareada ou sem permissão | ligue a impressora, confira o papel, use **Imprimir teste** nas configurações |
| "Erro na impressora: Bluetooth desligado" | Bluetooth do tablet desligado | ligue o Bluetooth |
| "Nenhuma impressora pareada" | impressora não pareada no Android | faça o pareamento (passo 6, item 2) |

Para conferir a comunicação sem o tablet, use o teste manual descrito em [Protocolo de comunicação tablet ↔ Fila](12-protocolo-tablet.md#teste-manual).

---

## Checklist

```text
[ ] Fila com "Aceitar tablet" marcado
[ ] Log do Fila: "Tablet: escutando a porta 8097"
[ ] Porta 8097 liberada no firewall
[ ] IP do Fila anotado (de preferência fixo)
[ ] Tablet na mesma rede do Fila
[ ] App Fila Tablet instalado e configurado
[ ] Testar conexão: OK
[ ] Impressora Bluetooth pareada e testada (se usada)
[ ] Fixação de tela ativada
[ ] Teste completo: tablet → Guichê → Painel
```
