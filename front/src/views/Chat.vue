<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import { chatApi } from '@/api'
import { useAuthStore } from '@/store/auth'
import { MessageCircle, Send, Trash2, Bot, User, Loader } from 'lucide-vue-next'
import { marked } from 'marked'

const authStore = useAuthStore()
const messages = ref<any[]>([])
const inputMessage = ref('')
const loading = ref(false)
const streamingMessage = ref('')
const messagesContainer = ref<HTMLElement>()

const suggestions = [
  '如何上传文件？',
  '如何分享文件？',
  '如何设置自动备份？',
  '支持哪些文件预览格式？'
]

// 渲染Markdown
const renderMarkdown = (content: string) => {
  try {
    if (!content || content === undefined || content === null) return ''
    // 配置marked选项，确保换行符被正确处理
    const html = marked.parse(content, {
      breaks: true,  // 将换行符转换为 <br>
      gfm: true,     // 启用GitHub Flavored Markdown
      mangle: false, // 不混淆邮件地址
      headerIds: false // 不生成标题ID
    })
    return html
  } catch (error) {
    console.error('Markdown渲染失败', error)
    // 如果渲染失败，手动将换行符转换为 <br>
    return content?.replace(/\n/g, '<br>') || ''
  }
}

async function loadHistory() {
  try {
    const response = await chatApi.getHistory()
    if (response.data && Array.isArray(response.data)) {
      messages.value = response.data.map((msg: any) => ({
        ...msg,
        content: msg.content || '',
        renderedContent: renderMarkdown(msg.content || '')
      }))
    }
    scrollToBottom()
  } catch (error) {
    console.error('加载聊天记录失败', error)
  }
}

async function sendMessage() {
  if (!inputMessage.value.trim() || loading.value) return

  const userMessage = inputMessage.value.trim()
  inputMessage.value = ''
  loading.value = true

  // 添加用户消息
  messages.value.push({
    role: 'user',
    content: userMessage,
    timestamp: new Date().toISOString()
  })

  // 添加AI消息占位符
  const assistantIndex = messages.value.push({
    role: 'assistant',
    content: '',
    renderedContent: '',
    timestamp: new Date().toISOString()
  }) - 1

  try {
    streamingMessage.value = ''
    let firstChunkReceived = false
    await chatApi.sendMessageStream(userMessage, (chunk: string) => {
      console.log('收到流数据:', chunk)
      // 收到第一个chunk时就将loading设置为false，隐藏"正在思考中"的消息
      if (!firstChunkReceived) {
        loading.value = false
        firstChunkReceived = true
      }
      // 直接拼接chunk，因为API层已经正确解析了SSE数据
      streamingMessage.value += chunk
      messages.value[assistantIndex].content = streamingMessage.value
      messages.value[assistantIndex].renderedContent = renderMarkdown(streamingMessage.value)
      scrollToBottom()
    })
  } catch (error) {
    console.error('发送消息失败', error)
    messages.value[assistantIndex].content = '抱歉，服务器暂时不可用，请稍后再试。'
    messages.value[assistantIndex].renderedContent = renderMarkdown('抱歉，服务器暂时不可用，请稍后再试。')
  } finally {
    loading.value = false
    scrollToBottom()
  }
}

async function clearHistory() {
  if (!confirm('确定要清空聊天记录吗？')) return

  try {
    await chatApi.clearHistory()
    messages.value = []
  } catch (error) {
    console.error('清空聊天记录失败', error)
  }
}

function useSuggestion(suggestion: string) {
  inputMessage.value = suggestion
}

function scrollToBottom() {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

const formatTime = (timestamp: string) => {
  return new Date(timestamp).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

onMounted(() => {
  loadHistory()
})
</script>

<template>
  <div class="flex h-[calc(100vh-180px)]">
    <!-- 聊天区域 -->
    <div class="flex-1 flex flex-col bg-white rounded-2xl overflow-hidden shadow-sm border border-gray-100">
      <!-- 头部 -->
      <div class="flex items-center justify-between px-6 py-4 border-b border-gray-100">
        <div class="flex items-center gap-3">
          <div class="w-10 h-10 bg-gradient-to-br from-blue-500 to-purple-500 rounded-xl flex items-center justify-center text-white">
            <Bot class="w-5 h-5" />
          </div>
          <div>
            <h3 class="font-semibold text-text">智能客服</h3>
            <p class="text-xs text-text-muted">AI助手 24/7在线</p>
          </div>
        </div>
        <button @click="clearHistory" class="p-2 hover:bg-red-50 rounded-lg transition-colors" title="清空记录">
          <Trash2 class="w-5 h-5 text-text-muted hover:text-danger" />
        </button>
      </div>

      <!-- 消息列表 -->
      <div ref="messagesContainer" class="flex-1 overflow-y-auto p-6 space-y-4">
        <div v-if="messages.length === 0" class="flex flex-col items-center justify-center h-full text-center">
          <div class="w-16 h-16 bg-gradient-to-br from-blue-100 to-purple-100 rounded-full flex items-center justify-center mb-4">
            <MessageCircle class="w-8 h-8 text-primary" />
          </div>
          <p class="text-text-secondary mb-2">你好！我是智能客服助手</p>
          <p class="text-sm text-text-muted mb-6">有什么可以帮助你的吗？</p>

          <div class="flex flex-wrap gap-2 justify-center">
            <button
              v-for="suggestion in suggestions"
              :key="suggestion"
              @click="useSuggestion(suggestion)"
              class="px-4 py-2 bg-gray-50 hover:bg-blue-50 text-text-secondary text-sm rounded-full transition-colors"
            >
              {{ suggestion }}
            </button>
          </div>
        </div>

        <div
          v-for="(message, index) in messages"
          :key="index"
          class="flex gap-3"
          :class="message.role === 'user' ? 'flex-row-reverse' : ''"
        >
          <div
            :class="['w-8 h-8 rounded-full flex items-center justify-center flex-shrink-0', message.role === 'user' ? 'bg-blue-500' : 'bg-purple-500']"
          >
            <User v-if="message.role === 'user'" class="w-4 h-4 text-white" />
            <Bot v-else class="w-4 h-4 text-white" />
          </div>

          <div
            :class="['max-w-[70%] rounded-2xl px-4 py-3', message.role === 'user' ? 'bg-blue-500 text-white' : 'bg-gray-100 text-text']"
          >
            <div
              v-if="message.role === 'assistant'"
              class="prose prose-sm max-w-none markdown-content"
              v-html="message.renderedContent || message.content"
            ></div>
            <p v-else class="text-sm whitespace-pre-wrap">{{ message.content }}</p>
            <p :class="['text-xs mt-1', message.role === 'user' ? 'text-blue-200' : 'text-text-muted']">
              {{ formatTime(message.timestamp) }}
            </p>
          </div>
        </div>

        <div v-if="loading" class="flex gap-3">
          <div class="w-8 h-8 bg-purple-500 rounded-full flex items-center justify-center">
            <Loader class="w-4 h-4 text-white animate-spin" />
          </div>
          <div class="bg-gray-100 rounded-2xl px-4 py-3">
            <p class="text-sm text-text-secondary">正在思考中...</p>
          </div>
        </div>
      </div>

      <!-- 输入区域 -->
      <div class="px-6 py-4 border-t border-gray-100">
        <div class="flex items-center gap-3">
          <input
            v-model="inputMessage"
            type="text"
            placeholder="输入你的问题..."
            class="flex-1 px-4 py-3 bg-gray-100 rounded-xl focus:outline-none focus:ring-2 focus:ring-primary/20 transition-all"
            @keyup.enter="sendMessage"
          />
          <button
            @click="sendMessage"
            :disabled="!inputMessage.trim() || loading"
            class="p-3 bg-gradient-to-r from-blue-500 to-purple-500 text-white rounded-xl hover:shadow-lg hover:shadow-blue-500/30 transition-all disabled:opacity-50 disabled:cursor-not-allowed"
          >
            <Send class="w-5 h-5" />
          </button>
        </div>
      </div>
    </div>

    <!-- 侧边栏 -->
    <div class="w-72 ml-6 space-y-4">
      <div class="bg-white rounded-2xl p-5 border border-gray-100">
        <h4 class="font-semibold text-text mb-4">常见问题</h4>
        <div class="space-y-2">
          <button
            v-for="suggestion in suggestions"
            :key="suggestion"
            @click="useSuggestion(suggestion)"
            class="w-full text-left px-3 py-2 text-sm text-text-secondary hover:bg-gray-50 rounded-lg transition-colors"
          >
            {{ suggestion }}
          </button>
        </div>
      </div>

      <div class="bg-gradient-to-br from-blue-500 to-purple-500 rounded-2xl p-5 text-white">
        <h4 class="font-semibold mb-2">需要更多帮助？</h4>
        <p class="text-sm text-white/80 mb-4">联系人工客服获得更多支持</p>
        <button class="w-full py-2 bg-white/20 hover:bg-white/30 rounded-lg text-sm transition-colors">
          联系客服
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.markdown-content {
  font-size: 14px;
  line-height: 1.6;
}

.markdown-content :deep(h1),
.markdown-content :deep(h2),
.markdown-content :deep(h3) {
  font-size: 1.1em;
  font-weight: 600;
  margin-top: 0.5em;
  margin-bottom: 0.3em;
}

.markdown-content :deep(p) {
  margin: 0.3em 0;
}

.markdown-content :deep(ul),
.markdown-content :deep(ol) {
  margin: 0.3em 0;
  padding-left: 1.5em;
}

.markdown-content :deep(li) {
  margin: 0.1em 0;
}

.markdown-content :deep(code) {
  background: rgba(0, 0, 0, 0.06);
  padding: 2px 4px;
  border-radius: 3px;
  font-family: 'Courier New', monospace;
  font-size: 0.9em;
}

.markdown-content :deep(pre) {
  background: #1e1e1e;
  color: #d4d4d4;
  padding: 12px;
  border-radius: 8px;
  overflow-x: auto;
  margin: 0.5em 0;
}

.markdown-content :deep(pre code) {
  background: none;
  padding: 0;
  color: inherit;
}

.markdown-content :deep(blockquote) {
  border-left: 3px solid #6366f1;
  padding-left: 12px;
  margin: 0.5em 0;
  color: #64748b;
}

.markdown-content :deep(a) {
  color: #6366f1;
  text-decoration: underline;
}

.markdown-content :deep(table) {
  border-collapse: collapse;
  width: 100%;
  margin: 0.5em 0;
}

.markdown-content :deep(th),
.markdown-content :deep(td) {
  border: 1px solid #e2e8f0;
  padding: 6px 10px;
  text-align: left;
}

.markdown-content :deep(th) {
  background: #f8fafc;
  font-weight: 600;
}

.markdown-content :deep(hr) {
  border: none;
  border-top: 1px solid #e2e8f0;
  margin: 1em 0;
}
</style>
