package br.com.maurinsoft.tablet

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Cliente TCP do Fila. Cada chamada abre uma conexao, envia um comando terminado
 * em CR, le uma linha de resposta e fecha. Chamar fora da thread de interface.
 */
class FilaClient(private val host: String, private val port: Int) {

    @Throws(IOException::class)
    fun send(command: String): String {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
            socket.soTimeout = READ_TIMEOUT_MS
            socket.getOutputStream().apply {
                write(command.toByteArray(Charsets.UTF_8))
                flush()
            }
            return readLine(socket.getInputStream())
        }
    }

    private fun readLine(input: InputStream): String {
        val buffer = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1) break
            if (b == '\r'.code || b == '\n'.code) {
                if (buffer.size() > 0) break else continue
            }
            buffer.write(b)
            if (buffer.size() >= MAX_LINE) break
        }
        if (buffer.size() == 0) throw IOException("Conexao encerrada sem resposta")
        return buffer.toString("UTF-8")
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 4000
        const val READ_TIMEOUT_MS = 8000
        const val MAX_LINE = 4096
    }
}
