package com.laawe.purchasing.common.constant;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WebSocketTicketConstantsTest {

    @Test
    void ticketKeyPrefixMatchesConsumers() {
        assertEquals("notification:ws:ticket:", WebSocketTicketConstants.TICKET_KEY_PREFIX);
    }
}
