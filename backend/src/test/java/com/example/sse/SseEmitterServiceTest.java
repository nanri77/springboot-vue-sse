package com.example.sse;

import com.example.sse.dto.NotificationMessage;
import com.example.sse.service.SseEmitterService;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class SseEmitterServiceTest {

    @Test
    void subscribe_registersConnection() {
        SseEmitterService service = new SseEmitterService();
        assertEquals(0, service.connectionCount());

        SseEmitter emitter = service.subscribe("client-1");

        assertNotNull(emitter);
        assertEquals(1, service.connectionCount());
    }

    @Test
    void broadcast_returnsNumberOfConnectedClients() {
        SseEmitterService service = new SseEmitterService();
        service.subscribe("client-1");
        service.subscribe("client-2");

        int delivered = service.broadcast(new NotificationMessage("INFO", "hello", "now"));

        assertEquals(2, delivered);
    }
}
