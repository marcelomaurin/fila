package br.com.maurinsoft.tablet

import java.io.ByteArrayOutputStream
import java.text.Normalizer

/**
 * Monta o ticket em comandos ESC/POS (padrao das impressoras termicas Bluetooth
 * de 58/80 mm). O texto vai em ASCII sem acentos, para funcionar em qualquer
 * tabela de caracteres da impressora.
 */
object EscPosTicket {
    private const val ESC = 0x1B
    private const val GS = 0x1D

    fun build(title: String, ticket: String, queueName: String, dateTime: String, footer: String): ByteArray {
        val out = ByteArrayOutputStream()
        out.cmd(ESC, '@'.code)                // inicializa
        out.cmd(ESC, 'a'.code, 1)             // centraliza
        if (title.isNotBlank()) {
            out.cmd(ESC, 'E'.code, 1)         // negrito
            out.text(title)
            out.cmd(ESC, 'E'.code, 0)
            out.feed(1)
        }
        if (queueName.isNotBlank()) {
            out.text(queueName)
            out.feed(1)
        }
        out.cmd(GS, '!'.code, 0x33)           // fonte 4x
        out.text(ticket)
        out.cmd(GS, '!'.code, 0x00)
        out.feed(1)
        if (dateTime.isNotBlank()) {
            out.text(dateTime)
            out.feed(1)
        }
        if (footer.isNotBlank()) {
            out.text(footer)
            out.feed(1)
        }
        out.feed(4)
        out.cmd(GS, 'V'.code, 66, 0)          // corte parcial (ignorado sem guilhotina)
        return out.toByteArray()
    }

    fun toAscii(s: String?): String {
        if (s == null) return ""
        val plain = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
        return plain.map { if (it.code in 32..126) it else '?' }.joinToString("")
    }

    private fun ByteArrayOutputStream.cmd(vararg bytes: Int) = bytes.forEach { write(it) }

    private fun ByteArrayOutputStream.text(s: String) {
        write(toAscii(s).toByteArray(Charsets.US_ASCII))
        write('\n'.code)
    }

    private fun ByteArrayOutputStream.feed(lines: Int) = cmd(ESC, 'd'.code, lines)
}
