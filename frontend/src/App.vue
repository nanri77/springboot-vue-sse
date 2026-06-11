<script setup lang="ts">
import { ref } from 'vue'
import { useSse } from './composables/useSse'

const { messages, status, connect, disconnect } = useSse('/api/notifications/subscribe')

const type = ref('INFO')
const content = ref('')

async function broadcast() {
  if (!content.value.trim()) return
  await fetch('/api/notifications/broadcast', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ type: type.value, content: content.value }),
  })
  content.value = ''
}
</script>

<template>
  <main>
    <h1>실시간 알림 — Spring Boot + Vue (SSE)</h1>

    <section class="bar">
      <span class="status" :data-status="status">● {{ status }}</span>
      <button @click="connect" :disabled="status !== 'closed'">연결</button>
      <button @click="disconnect" :disabled="status === 'closed'">해제</button>
    </section>

    <section class="send">
      <select v-model="type">
        <option>INFO</option>
        <option>WARN</option>
        <option>ERROR</option>
      </select>
      <input v-model="content" placeholder="보낼 메시지" @keyup.enter="broadcast" />
      <button @click="broadcast">전송</button>
    </section>

    <ul class="feed">
      <li v-for="(m, i) in messages" :key="i" :data-type="m.type">
        <strong>{{ m.type }}</strong>
        <span>{{ m.content }}</span>
        <time>{{ m.timestamp }}</time>
      </li>
      <li v-if="messages.length === 0" class="empty">아직 수신한 알림이 없습니다. "연결" 후 메시지를 전송해 보세요.</li>
    </ul>
  </main>
</template>

<style scoped>
main {
  max-width: 640px;
  margin: 2rem auto;
  padding: 0 1rem;
  font-family: system-ui, -apple-system, sans-serif;
}
h1 {
  font-size: 1.25rem;
}
.bar,
.send {
  display: flex;
  gap: 0.5rem;
  align-items: center;
  margin-bottom: 1rem;
}
.send input {
  flex: 1;
  padding: 0.4rem;
}
button {
  padding: 0.4rem 0.8rem;
  cursor: pointer;
}
button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}
.status {
  font-weight: 600;
}
.status[data-status='open'] {
  color: #16a34a;
}
.status[data-status='connecting'] {
  color: #d97706;
}
.status[data-status='closed'] {
  color: #9ca3af;
}
.feed {
  list-style: none;
  padding: 0;
}
.feed li {
  display: grid;
  grid-template-columns: 70px 1fr auto;
  gap: 0.5rem;
  align-items: center;
  padding: 0.5rem;
  border-bottom: 1px solid #eee;
  font-size: 0.9rem;
}
.feed li[data-type='ERROR'] strong {
  color: #dc2626;
}
.feed li[data-type='WARN'] strong {
  color: #d97706;
}
.feed time {
  color: #9ca3af;
  font-size: 0.75rem;
}
.empty {
  color: #9ca3af;
  text-align: center;
}
</style>
