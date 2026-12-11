package br.com.maurinsoft.tablet

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TabletProtocolTest {

    @Test
    fun commandsEndWithCarriageReturn() {
        assertEquals("LISTATICKETS\r", TabletProtocol.listCommand())
        assertEquals("SOLICITATICKET 2\r", TabletProtocol.requestCommand(2))
    }

    @Test
    fun parsesTicketList() {
        val list = TabletProtocol.parseTicketList("LISTATICKETS 1=Normal;2=Preferencial Idoso\r")!!
        assertEquals(
            listOf(TabletProtocol.TicketType(1, "Normal"), TabletProtocol.TicketType(2, "Preferencial Idoso")),
            list
        )
    }

    @Test
    fun emptyListAndInvalidItems() {
        assertTrue(TabletProtocol.parseTicketList("LISTATICKETS")!!.isEmpty())
        assertTrue(TabletProtocol.parseTicketList("LISTATICKETS ")!!.isEmpty())
        assertEquals(1, TabletProtocol.parseTicketList("LISTATICKETS x=A;9=B;3=C")!!.size)
        assertNull(TabletProtocol.parseTicketList("ERRO FALHA"))
        assertNull(TabletProtocol.parseTicketList("LISTATICKETSX 1=A"))
        assertNull(TabletProtocol.parseTicketList(null))
    }

    @Test
    fun parsesTicket() {
        assertEquals(TabletProtocol.TicketResult.Success("P15"), TabletProtocol.parseTicket("TICKET P15\r"))
    }

    @Test
    fun parsesError() {
        assertEquals(
            TabletProtocol.TicketResult.Failure("FILA_DESABILITADA"),
            TabletProtocol.parseTicket("ERRO FILA_DESABILITADA")
        )
        assertTrue(TabletProtocol.parseTicket("TICKET") is TabletProtocol.TicketResult.Failure)
        assertTrue(TabletProtocol.parseTicket("QUALQUER") is TabletProtocol.TicketResult.Failure)
        assertTrue(TabletProtocol.parseTicket(null) is TabletProtocol.TicketResult.Failure)
    }

    @Test
    fun escPosTicketContainsTicketAndCut() {
        val data = EscPosTicket.build("Clínica", "P15", "Preferencial", "11/12/2026 10:00", "")
        val text = String(data, Charsets.US_ASCII)
        assertTrue(text.contains("Clinica"))
        assertTrue(text.contains("P15"))
        assertEquals(0x1B.toByte(), data[0])
        assertEquals('@'.code.toByte(), data[1])
        assertArrayEquals(byteArrayOf(0x1D, 'V'.code.toByte(), 66, 0), data.copyOfRange(data.size - 4, data.size))
        assertEquals("Acao ?", EscPosTicket.toAscii("Ação €"))
    }
}
