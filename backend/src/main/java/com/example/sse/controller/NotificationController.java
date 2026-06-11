package com.example.sse.controller;

import com.example.sse.dto.BroadcastRequest;
import com.example.sse.dto.NotificationMessage;
import com.example.sse.service.SseEmitterService;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "*") // 샘플 편의를 위해 전체 허용. 운영에서는 허용 origin 을 명시할 것.
public class NotificationController {

    private final SseEmitterService sseEmitterService;

    public NotificationController(SseEmitterService sseEmitterService) {
        this.sseEmitterService = sseEmitterService;
    }

    /** 클라이언트가 EventSource 로 연결해 실시간 알림을 구독한다. */
    @GetMapping(value = "/subscribe", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(@RequestParam(required = false) String clientId) {
        String id = StringUtils.hasText(clientId) ? clientId : UUID.randomUUID().toString();
        return sseEmitterService.subscribe(id);
    }

    /** 관리자/다른 서비스가 알림을 발송하면 구독 중인 전원에게 푸시된다. */
    @PostMapping("/broadcast")
    public Map<String, Object> broadcast(@RequestBody BroadcastRequest request) {
        NotificationMessage message = new NotificationMessage(
                request.type(),
                request.content(),
                Instant.now().toString());
        int delivered = sseEmitterService.broadcast(message);
        return Map.of("delivered", delivered);
    }

    /** 현재 접속 중인 연결 수 (모니터링/디버깅용). */
    @GetMapping("/connections")
    public Map<String, Object> connections() {
        return Map.of("count", sseEmitterService.connectionCount());
    }
}
