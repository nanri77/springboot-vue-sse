package com.example.sse.dto;

/**
 * 클라이언트로 푸시되는 알림 한 건.
 *
 * @param type      알림 종류 (INFO / WARN / ERROR / CONNECT 등)
 * @param content   메시지 본문
 * @param timestamp 서버 발송 시각 (ISO-8601)
 */
public record NotificationMessage(String type, String content, String timestamp) {
}
