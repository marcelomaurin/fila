# TabletTouch (tela touch de baixo custo)

Aplicativo Android que transforma um **tablet em tela touch para retirada de senha** do Projeto Fila. O cliente toca no tipo de atendimento; o tablet pede a senha ao Fila pela rede, mostra a senha por 5 segundos e volta para a tela de seleção.

O ticket pode ser impresso:

- na impressora ligada ao **servidor Fila** (como no terminal touch tradicional); e/ou
- numa **impressora térmica Bluetooth** pareada com o tablet (opção nas configurações do app).

## Requisitos

- Android 5.0 (API 21) ou superior.
- Fila na mesma rede, com a opção **"Aceitar tablet (tela touch, porta 8097)"** marcada na aba *Iniciar* das configurações do Fila.
- Porta `8097` liberada no firewall do computador do Fila.
- Para impressão no tablet: impressora térmica Bluetooth compatível com ESC/POS (58 ou 80 mm), pareada nas configurações de Bluetooth do Android.

## Configuração no tablet

1. Instale o APK e abra o **Fila Touch**.
2. **Toque e segure o título** da tela para abrir as configurações.
3. Informe o IP do computador do Fila e a porta (padrão `8097`) e toque em **Testar conexão**.
4. Opcional: título da tela, segundos de exibição da senha (padrão 5) e idioma.
5. Opcional: marque **Imprimir o ticket no tablet**, escolha a impressora pareada e toque em **Imprimir teste**.
6. Toque em **Salvar**.

Para uso como quiosque, ative a **fixação de tela** (*screen pinning*) do Android.

## Protocolo

Texto simples, um comando por linha terminado em `<CR>`, porta `8097`:

| Tablet → Fila | Fila → Tablet |
|---|---|
| `LISTATICKETS<CR>` | `LISTATICKETS 1=Normal;2=Preferencial<CR>` |
| `SOLICITATICKET <fila><CR>` | `TICKET <senha><CR>` |

Em caso de erro: `ERRO <motivo><CR>`. Detalhes no [README principal](../README.MD#porta-do-tablet-tela-touch).

## Compilação

```text
cd TabletTouch
gradle testDebugUnitTest assembleDebug
```

O APK fica em `app/build/outputs/apk/debug/app-debug.apk`. O código segue o mesmo padrão do PainelAndroid (Java, minSdk 21, compileSdk 34, 10 idiomas com português como padrão).
