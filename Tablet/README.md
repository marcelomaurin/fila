# Tablet: Fila Tablet (tela touch de baixo custo)

Aplicativo Android, em **Kotlin** (projeto do Android Studio), que transforma um **tablet em tela touch para retirada de senha** do Projeto Fila.

A tela é igual à tela de retirada de senha do Fila (`Fila/menu.lfm`): faixa superior com o texto "Toque no botão para imprimir seu ticket", um botão largo para cada tipo de ticket e o rodapé do projeto. O cliente toca no tipo de atendimento; o tablet pede a senha ao Fila pela rede, mostra a senha por 5 segundos e volta para a tela de escolha.

O ticket pode ser impresso:

- na impressora ligada ao **servidor Fila** (como no terminal touch tradicional); e/ou
- numa **impressora térmica Bluetooth** pareada com o tablet (opção nas configurações do app).

## Requisitos

- Android 5.0 (API 21) ou superior.
- Fila na mesma rede, com a opção **"Aceitar tablet (tela touch, porta 8097)"** marcada na aba *Iniciar* das configurações do Fila.
- Porta `8097` liberada no firewall do computador do Fila.
- Para impressão no tablet: impressora térmica Bluetooth compatível com ESC/POS (58 ou 80 mm), pareada nas configurações de Bluetooth do Android.

## Configuração no tablet

1. Instale o APK e abra o **Fila Tablet**.
2. **Toque e segure o texto do topo** da tela para abrir as configurações.
3. Informe o IP do computador do Fila e a porta (padrão `8097`) e toque em **Testar conexão**.
4. Opcional: texto do topo, segundos de exibição da senha (padrão 5) e idioma.
5. Opcional: marque **Imprimir o ticket no tablet**, escolha a impressora pareada e toque em **Imprimir teste**.
6. Toque em **Salvar**.

Passo a passo completo: [docs/11-instalar-tablet.md](../docs/11-instalar-tablet.md).

## Protocolo

Texto simples, um comando por linha terminado em `<CR>`, porta `8097`:

| Tablet → Fila | Fila → Tablet |
|---|---|
| `LISTATICKETS<CR>` | `LISTATICKETS 1=Normal;2=Preferencial<CR>` |
| `SOLICITATICKET <fila><CR>` | `TICKET <senha><CR>` |

Em caso de erro: `ERRO <motivo><CR>`. Especificação completa: [docs/12-protocolo-tablet.md](../docs/12-protocolo-tablet.md).

## Desenvolvimento

Abra a pasta `Tablet/` no **Android Studio** (*File → Open*). O projeto usa:

- Kotlin 1.9 e Android Gradle Plugin 8.4 (Kotlin DSL, catálogo de versões em `gradle/libs.versions.toml`);
- Gradle 8.9 (wrapper incluído: `gradlew`);
- minSdk 21, compileSdk/targetSdk 34, Java/JVM 17;
- 10 idiomas, com português como padrão (`res/values-*`).

| Arquivo | Função |
|---|---|
| `MainActivity.kt` | tela de retirada de senha (layout igual ao Fila) e exibição da senha |
| `SettingsActivity.kt` | configurações: servidor, porta, tempo, texto do topo, idioma, Bluetooth |
| `TabletProtocol.kt` | montagem e leitura das mensagens do protocolo |
| `FilaClient.kt` | conexão TCP com o Fila |
| `EscPosTicket.kt` / `BluetoothPrinter.kt` | ticket ESC/POS e impressão Bluetooth (SPP) |
| `AppPreferences.kt` / `LocaleHelper.kt` | configurações gravadas e idioma |

Pela linha de comando:

```text
cd Tablet
gradlew testDebugUnitTest assembleDebug
```

O APK fica em `app/build/outputs/apk/debug/app-debug.apk`.
