<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useAuthStore } from '@/store/auth'
import {
  Bell, Check, CheckCheck, Trash2, FolderOpen, Share2,
  RotateCcw, MessageCircle
} from 'lucide-vue-next'

const authStore = useAuthStore()

const notifications = ref<any[]>([])
const unreadCount = ref(0)
const loading = ref(false)
const filterType = ref('all')

const typeMap: Record<string, { icon: any; color: string; label: string }> = {
  system: { icon: Bell, color: 'bg-blue-100 text-blue-600', label: '系统通知' },
  file: { icon: FolderOpen, color: 'bg-green-100 text-green-600', label: '文件通知' },
  share: { icon: Share2, color: 'bg-purple-100 text-purple-600', label: '分享通知' },
  backup: { icon: RotateCcw, color: 'bg-orange-100 text-orange-600', label: '备份通知' },
  chat: { icon: MessageCircle, color: 'bg-pink-100 text-pink-600', label: '客服消息' }
}

function formatTime(time: string) {
  const now = new Date()
  const msgTime = new Date(time)
  const diff = now.getTime() - msgTime.getTime()

  const minutes = Math.floor(diff / 60000)
  const hours = Math.floor(diff / 3600000)
  const days = Math.floor(diff / 86400000)

  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  if (hours < 24) return `${hours}小时前`
  if (days < 7) return `${days}天前`
  return msgTime.toLocaleDateString()
}

async function loadNotifications() {
  loading.value = true
  try {
    const response = await fetch('http://localhost:8080/api/notifications', {
      headers: {
        'Authorization': `Bearer ${authStore.token}`
      }
    })
    if (response.ok) {
      notifications.value = await response.json()
    } else {
      console.error('加载通知失败')
    }
  } catch (error) {
    console.error('加载通知出错:', error)
  } finally {
    loading.value = false
  }
}

async function loadUnreadCount() {
  try {
    const response = await fetch('http://localhost:8080/api/notifications/unread-count', {
      headers: {
        'Authorization': `Bearer ${authStore.token}`
      }
    })
    if (response.ok) {
      const data = await response.json()
      unreadCount.value = data.count
    }
  } catch (error) {
    console.error('加载未读数量失败:', error)
  }
}

async function markAsRead(id: number) {
  try {
    const response = await fetch(`http://localhost:8080/api/notifications/${id}/read`, {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${authStore.token}`
      }
    })
    if (response.ok) {
      const notification = notifications.value.find(n => n.id === id)
      if (notification) {
        notification.isRead = true
        unreadCount.value--
      }
    }
  } catch (error) {
    console.error('标记为已读失败:', error)
  }
}

async function markAllAsRead() {
  try {
    const response = await fetch('http://localhost:8080/api/notifications/read-all', {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${authStore.token}`
      }
    })
    if (response.ok) {
      notifications.value.forEach(n => n.isRead = true)
      unreadCount.value = 0
    }
  } catch (error) {
    console.error('标记全部已读失败:', error)
  }
}

async function deleteNotification(id: number) {
  if (!confirm('确定要删除这条通知吗？')) return

  try {
    const response = await fetch(`http://localhost:8080/api/notifications/${id}`, {
      method: 'DELETE',
      headers: {
        'Authorization': `Bearer ${authStore.token}`
      }
    })
    if (response.ok) {
      const index = notifications.value.findIndex(n => n.id === id)
      if (index > -1) {
        if (!notifications.value[index].isRead) {
          unreadCount.value--
        }
        notifications.value.splice(index, 1)
      }
    }
  } catch (error) {
    console.error('删除通知失败:', error)
  }
}

async function deleteAllNotifications() {
  if (!confirm('确定要删除所有通知吗？')) return

  try {
    const response = await fetch('http://localhost:8080/api/notifications', {
      method: 'DELETE',
      headers: {
        'Authorization': `Bearer ${authStore.token}`
      }
    })
    if (response.ok) {
      notifications.value = []
      unreadCount.value = 0
    }
  } catch (error) {
    console.error('删除全部通知失败:', error)
  }
}

function handleNotificationClick(notification: any) {
  if (!notification.isRead) {
    markAsRead(notification.id)
  }
  if (notification.link) {
    window.location.href = notification.link
  }
}

const filteredNotifications = computed(() => {
  if (filterType.value === 'all') return notifications.value
  if (filterType.value === 'unread') return notifications.value.filter((n: any) => !n.isRead)
  return notifications.value.filter((n: any) => n.type === filterType.value)
})

const hasNotifications = computed(() => filteredNotifications.value.length > 0)

onMounted(() => {
  loadNotifications()
  loadUnreadCount()
})
</script>

<template>
  <div class="p-6">
    <div class="mb-6">
      <h1 class="text-2xl font-bold mb-2">消息通知</h1>
      <p class="text-text-muted">查看和管理您的所有消息通知</p>
    </div>

    <div class="bg-white rounded-xl shadow-sm p-4 mb-6">
      <div class="flex items-center justify-between">
        <div class="flex items-center gap-2">
          <button
            @click="filterType = 'all'"
            :class="[
              'px-4 py-2 rounded-lg text-sm font-medium transition-colors',
              filterType === 'all' ? 'bg-primary text-white' : 'bg-gray-100 text-text-secondary hover:bg-gray-200'
            ]"
          >
            全部
          </button>
          <button
            @click="filterType = 'unread'"
            :class="[
              'px-4 py-2 rounded-lg text-sm font-medium transition-colors',
              filterType === 'unread' ? 'bg-primary text-white' : 'bg-gray-100 text-text-secondary hover:bg-gray-200'
            ]"
          >
            未读
            <span v-if="unreadCount > 0" class="ml-1 px-2 py-0.5 bg-danger text-white text-xs rounded-full">
              {{ unreadCount }}
            </span>
          </button>
        </div>

        <div class="flex items-center gap-2">
          <button
            v-if="unreadCount > 0"
            @click="markAllAsRead"
            class="flex items-center gap-2 px-4 py-2 text-sm text-primary hover:bg-blue-50 rounded-lg transition-colors"
          >
            <CheckCheck class="w-4 h-4" />
            全部已读
          </button>
          <button
            v-if="notifications.length > 0"
            @click="deleteAllNotifications"
            class="flex items-center gap-2 px-4 py-2 text-sm text-danger hover:bg-red-50 rounded-lg transition-colors"
          >
            <Trash2 class="w-4 h-4" />
            清空消息
          </button>
        </div>
      </div>
    </div>

    <div v-if="loading" class="flex items-center justify-center py-12">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-primary"></div>
    </div>

    <div v-else-if="!hasNotifications" class="bg-white rounded-xl shadow-sm p-12 text-center">
      <Bell class="w-16 h-16 mx-auto text-text-muted mb-4" />
      <h3 class="text-lg font-medium mb-2">暂无消息</h3>
      <p class="text-text-muted">您暂时还没有任何消息通知</p>
    </div>

    <div v-else class="space-y-3">
      <div
        v-for="notification in filteredNotifications"
        :key="notification.id"
        @click="handleNotificationClick(notification)"
        :class="[
          'bg-white rounded-xl shadow-sm p-4 cursor-pointer transition-all hover:shadow-md',
          !notification.isRead ? 'border-l-4 border-primary' : ''
        ]"
      >
        <div class="flex items-start gap-4">
          <div :class="['w-10 h-10 rounded-lg flex items-center justify-center flex-shrink-0', typeMap[notification.type]?.color || 'bg-gray-100 text-gray-600']">
            <component :is="typeMap[notification.type]?.icon || Bell" class="w-5 h-5" />
          </div>

          <div class="flex-1 min-w-0">
            <div class="flex items-start justify-between mb-1">
              <h3 :class="['font-medium', !notification.isRead ? 'text-text' : 'text-text-muted']">
                {{ notification.title }}
              </h3>
              <div class="flex items-center gap-2 flex-shrink-0 ml-4">
                <span class="text-xs text-text-muted">{{ formatTime(notification.createdAt) }}</span>
                <button
                  @click.stop="markAsRead(notification.id)"
                  v-if="!notification.isRead"
                  class="p-1 text-primary hover:bg-blue-50 rounded transition-colors"
                  title="标记为已读"
                >
                  <Check class="w-4 h-4" />
                </button>
                <button
                  @click.stop="deleteNotification(notification.id)"
                  class="p-1 text-text-muted hover:text-danger hover:bg-red-50 rounded transition-colors"
                  title="删除"
                >
                  <Trash2 class="w-4 h-4" />
                </button>
              </div>
            </div>
            <p :class="['text-sm', !notification.isRead ? 'text-text-secondary' : 'text-text-muted']">
              {{ notification.content }}
            </p>
            <span v-if="typeMap[notification.type]" class="inline-block mt-2 px-2 py-1 text-xs bg-gray-100 text-text-muted rounded">
              {{ typeMap[notification.type].label }}
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
