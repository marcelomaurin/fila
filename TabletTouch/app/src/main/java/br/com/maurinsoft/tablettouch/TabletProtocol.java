package br.com.maurinsoft.tablettouch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Protocolo texto simples com o Fila (porta 8097). Cada linha termina em CR.
 *
 * <pre>
 * Tablet -> Fila: LISTATICKETS
 * Fila -> Tablet: LISTATICKETS 1=Normal;2=Preferencial
 * Tablet -> Fila: SOLICITATICKET 2
 * Fila -> Tablet: TICKET P15      ou   ERRO &lt;motivo&gt;
 * </pre>
 */
public final class TabletProtocol {
    public static final int DEFAULT_PORT = 8097;
    public static final String CMD_LIST = "LISTATICKETS";
    public static final String CMD_REQUEST = "SOLICITATICKET";
    private static final String RESP_LIST = "LISTATICKETS";
    private static final String RESP_TICKET = "TICKET";
    private static final String RESP_ERROR = "ERRO";

    private TabletProtocol() {
    }

    /** Tipo de ticket (fila) oferecido pelo Fila. */
    public static final class TicketType {
        public final int queueId;
        public final String name;

        public TicketType(int queueId, String name) {
            this.queueId = queueId;
            this.name = name;
        }
    }

    /** Resposta a SOLICITATICKET. */
    public static final class TicketResult {
        public final boolean ok;
        public final String ticket;
        public final String error;

        private TicketResult(boolean ok, String ticket, String error) {
            this.ok = ok;
            this.ticket = ticket;
            this.error = error;
        }

        static TicketResult success(String ticket) {
            return new TicketResult(true, ticket, "");
        }

        static TicketResult failure(String error) {
            return new TicketResult(false, "", error);
        }
    }

    public static String listCommand() {
        return CMD_LIST + "\r";
    }

    public static String requestCommand(int queueId) {
        return CMD_REQUEST + " " + queueId + "\r";
    }

    /** Retorna o conteudo apos a palavra-chave (separada por espaco), ou null. */
    static String payloadAfter(String line, String keyword) {
        if (line == null) return null;
        String s = line.trim();
        if (s.length() < keyword.length()) return null;
        if (!s.substring(0, keyword.length()).equalsIgnoreCase(keyword)) return null;
        String rest = s.substring(keyword.length());
        if (rest.isEmpty()) return "";
        char sep = rest.charAt(0);
        if (sep != ' ' && sep != ':') return null;
        return rest.substring(1).trim();
    }

    /** Converte "LISTATICKETS 1=Normal;2=Preferencial". Retorna null se a linha nao for uma lista. */
    public static List<TicketType> parseTicketList(String line) {
        String payload = payloadAfter(line, RESP_LIST);
        if (payload == null) return null;
        if (payload.isEmpty()) return Collections.emptyList();

        List<TicketType> result = new ArrayList<>();
        for (String item : payload.split(";")) {
            int eq = item.indexOf('=');
            if (eq <= 0) continue;
            try {
                int id = Integer.parseInt(item.substring(0, eq).trim());
                String name = item.substring(eq + 1).trim();
                if (id >= 1 && id <= 5 && !name.isEmpty()) {
                    result.add(new TicketType(id, name));
                }
            } catch (NumberFormatException ignored) {
                // item malformado: ignora
            }
        }
        return result;
    }

    /** Converte "TICKET P15" ou "ERRO motivo". */
    public static TicketResult parseTicket(String line) {
        if (line == null) return TicketResult.failure("SEM_RESPOSTA");
        String error = parseError(line);
        if (error != null) return TicketResult.failure(error);
        String ticket = payloadAfter(line, RESP_TICKET);
        if (ticket != null && !ticket.isEmpty()) return TicketResult.success(ticket);
        return TicketResult.failure("RESPOSTA_INVALIDA");
    }

    /** Extrai o motivo de "ERRO motivo", ou null. */
    public static String parseError(String line) {
        return payloadAfter(line, RESP_ERROR);
    }
}
