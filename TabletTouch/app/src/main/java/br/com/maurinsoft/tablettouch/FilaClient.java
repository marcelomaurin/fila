package br.com.maurinsoft.tablettouch;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Cliente TCP do Fila. Cada chamada abre uma conexao, envia um comando
 * terminado em CR, le uma linha de resposta e fecha. Deve ser chamado
 * fora da thread de interface.
 */
public class FilaClient {
    private static final int CONNECT_TIMEOUT_MS = 4000;
    private static final int READ_TIMEOUT_MS = 8000;
    private static final int MAX_LINE = 4096;

    private final String host;
    private final int port;

    public FilaClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public String send(String command) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(READ_TIMEOUT_MS);
            OutputStream out = socket.getOutputStream();
            out.write(command.getBytes(StandardCharsets.UTF_8));
            out.flush();
            return readLine(socket.getInputStream());
        }
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\r' || b == '\n') {
                if (buffer.size() > 0) break;
                continue;
            }
            buffer.write(b);
            if (buffer.size() >= MAX_LINE) break;
        }
        if (buffer.size() == 0) throw new IOException("Conexao encerrada sem resposta");
        // O Fila (Lazarus) pode enviar texto em UTF-8; nomes sem acento funcionam em qualquer caso.
        return buffer.toString("UTF-8");
    }
}
