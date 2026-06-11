package com.example.sse.service;

import com.example.sse.dto.NotificationMessage;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 접속 중인 SSE 연결을 관리하고, 전체 클라이언트에 메시지를 푸시한다.
 *
 * 여러 요청 스레드가 동시에 구독/발송하므로 emitter 저장소는 ConcurrentHashMap 을 쓴다.
 */
@Service
public class SseEmitterService {

    /** SSE 연결은 오래 유지되므로 타임아웃을 넉넉히 잡는다. (기본값이면 금방 끊긴다) */
    private static final long TIMEOUT_MS = 60L * 60 * 1000;

    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();
    private final AtomicLong eventId = new AtomicLong();

    public SseEmitter subscribe(String clientId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        emitters.put(clientId, emitter);

        // 종료/타임아웃/에러 시 반드시 제거한다.
        // 안 그러면 죽은 emitter 가 쌓여 메모리 누수 + 발송 때마다 예외가 터진다.
        emitter.onCompletion(() -> emitters.remove(clientId));
        emitter.onTimeout(() -> {
            emitter.complete();
            emitters.remove(clientId);
        });
        emitter.onError(e -> emitters.remove(clientId));

        // 최초 연결 직후 더미 이벤트를 한 번 보내 헤더를 즉시 flush 한다.
        // 첫 데이터가 늦으면 일부 프록시/브라우저가 연결을 실패로 보고 재연결을 반복하는 이슈가 있다.
        send(clientId, emitter,
                new NotificationMessage("CONNECT", "connected:" + clientId, Instant.now().toString()));

        return emitter;
    }

    /** 접속 중인 모든 클라이언트에게 동일 메시지를 푸시하고, 전송 대상 수를 돌려준다. */
    public int broadcast(NotificationMessage message) {
        emitters.forEach((id, emitter) -> send(id, emitter, message));
        return emitters.size();
    }

    public int connectionCount() {
        return emitters.size();
    }

    private void send(String clientId, SseEmitter emitter, NotificationMessage message) {
        try {
            emitter.send(SseEmitter.event()
                    .id(String.valueOf(eventId.incrementAndGet()))
                    .name("notification")
                    .data(message));
        } catch (IOException e) {
            // 전송 실패 = 이미 끊긴 연결. 정리한다.
            emitter.complete();
            emitters.remove(clientId);
        }
    }
}
