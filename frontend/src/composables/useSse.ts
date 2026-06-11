import { ref, onUnmounted } from 'vue'

export interface NotificationMessage {
  type: string
  content: string
  timestamp: string
}

export type SseStatus = 'closed' | 'connecting' | 'open'

/**
 * SSE 연결을 다루는 컴포저블.
 * - messages: 최신 순으로 누적된 수신 알림
 * - status:   현재 연결 상태
 */
export function useSse(url: string) {
  const messages = ref<NotificationMessage[]>([])
  const status = ref<SseStatus>('closed')
  let source: EventSource | null = null

  function connect() {
    if (source) return
    status.value = 'connecting'
    source = new EventSource(url)

    source.onopen = () => {
      status.value = 'open'
    }

    // 백엔드가 보내는 이벤트 이름("notification")과 일치시켜 구독한다.
    source.addEventListener('notification', (event) => {
      const data = JSON.parse((event as MessageEvent).data) as NotificationMessage
      messages.value = [data, ...messages.value]
    })

    source.onerror = () => {
      // EventSource 는 연결이 끊기면 브라우저가 자동으로 재연결을 시도한다.
      status.value = 'connecting'
    }
  }

  function disconnect() {
    source?.close()
    source = null
    status.value = 'closed'
  }

  // 컴포넌트가 사라질 때 연결을 반드시 닫는다.
  onUnmounted(disconnect)

  return { messages, status, connect, disconnect }
}
