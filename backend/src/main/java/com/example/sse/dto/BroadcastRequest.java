package com.example.sse.dto;

/**
 * 알림 발송 요청 바디.
 *
 * @param type    알림 종류 (INFO / WARN / ERROR)
 * @param content 메시지 본문
 */
public record BroadcastRequest(String type, String content) {
}
