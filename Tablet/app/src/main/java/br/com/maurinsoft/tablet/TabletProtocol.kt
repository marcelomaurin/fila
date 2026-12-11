package br.com.maurinsoft.tablet

/**
 * Protocolo texto simples com o Fila (porta 8097). Cada linha termina em CR.
 *
 * ```
 * Tablet -> Fila: LISTATICKETS
 * Fila -> Tablet: LISTATICKETS 1=Normal;2=Preferencial
 * Tablet -> Fila: SOLICITATICKET 2
 * Fila -> Tablet: TICKET P15        ou   ERRO <motivo>
 * ```
 *
 * Especificacao completa: docs/12-protocolo-tablet.md
 */
object TabletProtocol {
    const val DEFAULT_PORT = 8097
    const val CMD_LIST = "LISTATICKETS"
    const val CMD_REQUEST = "SOLICITATICKET"
    private const val RESP_LIST = "LISTATICKETS"
    private const val RESP_TICKET = "TICKET"
    private const val RESP_ERROR = "ERRO"

    /** Tipo de ticket (fila) oferecido pelo Fila. */
    data class TicketType(val queueId: Int, val name: String)

    /** Resultado de SOLICITATICKET. */
    sealed class TicketResult {
        data class Success(val ticket: String) : TicketResult()
        data class Failure(val reason: String) : TicketResult()
    }

    fun listCommand(): String = "$CMD_LIST\r"

    fun requestCommand(queueId: Int): String = "$CMD_REQUEST $queueId\r"

    /** Conteudo depois da palavra-chave (separada por espaco), ou null se a linha nao comeca com ela. */
    internal fun payloadAfter(line: String?, keyword: String): String? {
        val s = line?.trim() ?: return null
        if (!s.startsWith(keyword, ignoreCase = true)) return null
        val rest = s.substring(keyword.length)
        if (rest.isEmpty()) return ""
        if (rest[0] != ' ') return null
        return rest.substring(1).trim()
    }

    /** "LISTATICKETS 1=Normal;2=Preferencial" -> lista; null se a linha nao for uma lista. */
    fun parseTicketList(line: String?): List<TicketType>? {
        val payload = payloadAfter(line, RESP_LIST) ?: return null
        if (payload.isEmpty()) return emptyList()
        return payload.split(';').mapNotNull { item ->
            val eq = item.indexOf('=')
            if (eq <= 0) return@mapNotNull null
            val id = item.substring(0, eq).trim().toIntOrNull() ?: return@mapNotNull null
            val name = item.substring(eq + 1).trim()
            if (id in 1..5 && name.isNotEmpty()) TicketType(id, name) else null
        }
    }

    /** "TICKET P15" ou "ERRO motivo". */
    fun parseTicket(line: String?): TicketResult {
        if (line == null) return TicketResult.Failure("SEM_RESPOSTA")
        parseError(line)?.let { return TicketResult.Failure(it) }
        val ticket = payloadAfter(line, RESP_TICKET)
        return if (!ticket.isNullOrEmpty()) TicketResult.Success(ticket)
        else TicketResult.Failure("RESPOSTA_INVALIDA")
    }

    /** Motivo de "ERRO motivo", ou null. */
    fun parseError(line: String?): String? = payloadAfter(line, RESP_ERROR)
}
