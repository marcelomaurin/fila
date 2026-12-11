package br.com.maurinsoft.tablettouch;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class TabletProtocolTest {

    @Test
    public void commandsEndWithCarriageReturn() {
        assertEquals("LISTATICKETS\r", TabletProtocol.listCommand());
        assertEquals("SOLICITATICKET 2\r", TabletProtocol.requestCommand(2));
    }

    @Test
    public void parsesTicketList() {
        List<TabletProtocol.TicketType> list =
                TabletProtocol.parseTicketList("LISTATICKETS 1=Normal;2=Preferencial Idoso\r");
        assertEquals(2, list.size());
        assertEquals(1, list.get(0).queueId);
        assertEquals("Normal", list.get(0).name);
        assertEquals(2, list.get(1).queueId);
        assertEquals("Preferencial Idoso", list.get(1).name);
    }

    @Test
    public void emptyListAndInvalidItems() {
        assertTrue(TabletProtocol.parseTicketList("LISTATICKETS").isEmpty());
        assertTrue(TabletProtocol.parseTicketList("LISTATICKETS ").isEmpty());
        assertEquals(1, TabletProtocol.parseTicketList("LISTATICKETS x=A;9=B;3=C").size());
        assertNull(TabletProtocol.parseTicketList("ERRO FALHA"));
        assertNull(TabletProtocol.parseTicketList("LISTATICKETSX 1=A"));
        assertNull(TabletProtocol.parseTicketList(null));
    }

    @Test
    public void parsesTicket() {
        TabletProtocol.TicketResult r = TabletProtocol.parseTicket("TICKET P15\r");
        assertTrue(r.ok);
        assertEquals("P15", r.ticket);
    }

    @Test
    public void parsesError() {
        TabletProtocol.TicketResult r = TabletProtocol.parseTicket("ERRO FILA_DESABILITADA");
        assertFalse(r.ok);
        assertEquals("FILA_DESABILITADA", r.error);
        assertFalse(TabletProtocol.parseTicket("TICKET").ok);
        assertFalse(TabletProtocol.parseTicket("QUALQUER").ok);
        assertFalse(TabletProtocol.parseTicket(null).ok);
    }

    @Test
    public void escPosTicketContainsTicketAndCut() {
        byte[] data = EscPosTicket.build("Clínica", "P15", "Preferencial", "11/12/2026 10:00", "");
        String text = new String(data, java.nio.charset.StandardCharsets.US_ASCII);
        assertTrue(text.contains("Clinica"));
        assertTrue(text.contains("P15"));
        assertEquals(0x1B, data[0]);
        assertEquals('@', data[1]);
        byte[] tail = {0x1D, 'V', 66, 0};
        byte[] end = java.util.Arrays.copyOfRange(data, data.length - 4, data.length);
        assertArrayEquals(tail, end);
        assertEquals("Acao ?", EscPosTicket.toAscii("Ação €"));
    }
}
