package br.com.maurinsoft.tablettouch;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;

/**
 * Monta o ticket em comandos ESC/POS (padrao das impressoras termicas
 * Bluetooth de 58/80 mm). O texto e convertido para ASCII sem acentos para
 * funcionar em qualquer tabela de caracteres da impressora.
 */
public final class EscPosTicket {
    private static final byte ESC = 0x1B;
    private static final byte GS = 0x1D;

    private EscPosTicket() {
    }

    public static byte[] build(String title, String ticket, String queueName, String dateTime,
                               String footer) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(out, ESC, '@');                 // inicializa
        write(out, ESC, 'a', 1);              // centraliza
        if (!isEmpty(title)) {
            write(out, ESC, 'E', 1);          // negrito
            text(out, title);
            write(out, ESC, 'E', 0);
            feed(out, 1);
        }
        if (!isEmpty(queueName)) {
            text(out, queueName);
            feed(out, 1);
        }
        write(out, GS, '!', 0x33);            // fonte 4x largura e altura
        text(out, ticket);
        write(out, GS, '!', 0x00);
        feed(out, 1);
        if (!isEmpty(dateTime)) {
            text(out, dateTime);
            feed(out, 1);
        }
        if (!isEmpty(footer)) {
            text(out, footer);
            feed(out, 1);
        }
        feed(out, 4);
        write(out, GS, 'V', 66, 0);           // corte parcial (ignorado se nao houver guilhotina)
        return out.toByteArray();
    }

    public static String toAscii(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        StringBuilder sb = new StringBuilder(n.length());
        for (char c : n.toCharArray()) {
            sb.append(c >= 32 && c < 127 ? c : '?');
        }
        return sb.toString();
    }

    private static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static void text(ByteArrayOutputStream out, String s) {
        byte[] bytes = toAscii(s).getBytes(StandardCharsets.US_ASCII);
        out.write(bytes, 0, bytes.length);
        out.write('\n');
    }

    private static void feed(ByteArrayOutputStream out, int lines) {
        write(out, ESC, 'd', lines);
    }

    private static void write(ByteArrayOutputStream out, int... bytes) {
        for (int b : bytes) out.write(b);
    }
}
