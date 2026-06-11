# springboot-vue-sse

Spring Boot 서버가 **SSE(Server-Sent Events)** 로 Vue 클라이언트에 실시간 알림을 푸시하는 풀스택 최소 예제입니다.

여러 브라우저 탭을 열어 두고 메시지를 한 번 발송하면, 접속 중인 모든 탭에 즉시 도착합니다.

```
┌─────────────┐   POST /api/notifications/broadcast   ┌──────────────────┐
│  관리자/호출  │ ────────────────────────────────────▶ │   Spring Boot     │
└─────────────┘                                        │  SseEmitterService │
                                                        │  (emitter 레지스트리)│
┌─────────────┐   GET /subscribe (text/event-stream)   │                   │
│ Vue (탭 A)   │ ◀───────────── push ────────────────── │                   │
│ Vue (탭 B)   │ ◀───────────── push ────────────────── │                   │
└─────────────┘                                        └──────────────────┘
```

## 기술 스택

- **Backend** — Java 17, Spring Boot 3.2, `SseEmitter`
- **Frontend** — Vue 3 (`<script setup>`, TypeScript), Vite, 브라우저 내장 `EventSource`
- **Infra** — Docker / docker-compose, Nginx(SSE 프록시)

## 실행 방법

### 방법 1) Docker 한 방 실행 (권장)

```bash
docker compose up --build
```

- 프론트엔드: http://localhost:5173
- 백엔드 API: http://localhost:8080

### 방법 2) 로컬 개발 모드

```bash
# 1) 백엔드 (터미널 A)
cd backend
gradle bootRun          # 또는 IDE에서 SseApplication 실행

# 2) 프론트엔드 (터미널 B)
cd frontend
npm install
npm run dev             # http://localhost:5173 (vite가 /api 를 8080으로 프록시)
```

> Gradle wrapper(`gradlew`) 파일은 포함하지 않았습니다. 로컬에 Gradle이 없다면 위 Docker 방식을 쓰거나, `cd backend && gradle wrapper` 로 래퍼를 생성하거나, IDE로 import 해 실행하세요.

## 동작 확인 (curl)

```bash
# 1) 구독 (스트림이 열린 채 유지된다)
curl -N http://localhost:8080/api/notifications/subscribe

# 2) 다른 터미널에서 발송 → 위 터미널에 즉시 도착
curl -X POST http://localhost:8080/api/notifications/broadcast \
     -H "Content-Type: application/json" \
     -d '{"type":"INFO","content":"hello"}'
# 응답: {"delivered":1}
```

## 주요 코드

| 위치 | 역할 |
|------|------|
| `backend/.../service/SseEmitterService.java` | emitter 레지스트리, 브로드캐스트, 연결 정리 |
| `backend/.../controller/NotificationController.java` | `/subscribe`, `/broadcast`, `/connections` |
| `frontend/src/composables/useSse.ts` | `EventSource` 래퍼 (상태/메시지 reactive) |
| `frontend/nginx.conf` | SSE 를 위한 프록시 버퍼링 해제 설정 |

## 설계 메모 — 왜 이렇게 했나

SSE는 "그냥 스트림 열면 끝"이 아니라, 실무에서 다음 지점을 놓치면 장애로 이어집니다.

- **연결 정리(누수 방지)** — `onCompletion / onTimeout / onError` 에서 emitter를 레지스트리에서 제거합니다. 안 하면 끊긴 연결이 쌓여 발송 때마다 예외가 나고 메모리가 샙니다.
- **최초 더미 이벤트로 즉시 flush** — 구독 직후 `CONNECT` 이벤트를 한 번 보냅니다. 첫 데이터가 늦으면 일부 프록시/브라우저가 연결을 실패로 보고 재연결을 반복하는 이슈를 막습니다.
- **Nginx `proxy_buffering off`** — 끄지 않으면 이벤트가 버퍼에 모였다가 한꺼번에 전달돼 "실시간"이 깨집니다. `proxy_read_timeout` 도 늘려 장시간 연결이 끊기지 않게 합니다.
- **타임아웃을 길게(1시간)** — `SseEmitter` 기본 타임아웃은 짧아 연결이 자주 끊깁니다.

## 한계 / 확장 포인트

- CORS를 전체 허용(`@CrossOrigin(origins = "*")`)한 것은 샘플 편의를 위해서입니다. 운영에서는 허용 origin을 명시하세요.
- emitter를 **단일 인스턴스 메모리**에 들고 있으므로, 서버를 여러 대로 늘리면 발송이 한 인스턴스의 구독자에게만 갑니다. 다중 인스턴스 환경에서는 **Redis pub/sub** 등 메시지 브로커로 인스턴스 간 전파를 추가해야 합니다.
- 인증/권한은 범위에서 제외했습니다. 실제로는 `clientId` 대신 인증 주체(사용자 ID)로 구독을 식별하게 됩니다.

## 테스트

```bash
cd backend
gradle test
```

- `SseEmitterServiceTest` — 구독 등록 / 브로드캐스트 대상 수
- `NotificationControllerTest` — 발송 API 응답(`delivered`)
