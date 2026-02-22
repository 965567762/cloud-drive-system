<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '@/store/auth'
import {
  Cloud, FolderOpen, Share2, RotateCcw, MessageCircle,
  LogOut, Search, Bell, User, ChevronRight, Home, Trash2
} from 'lucide-vue-next'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const unreadCount = ref(0)

const storagePercent = computed(() => authStore.getStorageUsedPercent())

const formatSize = (bytes: number) => {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

const navItems = [
  { name: '我的文件', path: '/', icon: FolderOpen },
  { name: '文件分享', path: '/share', icon: Share2 },
  { name: '文件备份', path: '/backup', icon: RotateCcw },
  { name: '智能客服', path: '/chat', icon: MessageCircle },
  { name: '回收站', path: '/trash', icon: Trash2 }
]

// 页面加载时获取最新的用户信息
onMounted(() => {
  if (authStore.token) {
    authStore.fetchUserInfo()
    loadUnreadCount()
  }
})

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
    console.error('加载未读消息数量失败:', error)
  }
}

function handleMessagesClick() {
  router.push('/messages')
}

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>

<template>
  <div class="min-h-screen bg-background flex">
    <!-- 侧边栏 -->
    <aside class="w-64 bg-white shadow-lg flex flex-col fixed h-full z-20">
      <!-- Logo -->
      <div class="p-6 border-b border-gray-100">
        <div class="flex items-center gap-3">
          <div class="w-10 h-10 bg-gradient-to-br from-blue-500 to-purple-600 rounded-xl flex items-center justify-center shadow-lg shadow-purple-500/30">
            <Cloud class="w-6 h-6 text-white" />
          </div>
          <div>
            <h1 class="font-bold text-text text-lg">云盘系统</h1>
            <p class="text-xs text-text-muted">Cloud Drive</p>
          </div>
        </div>
      </div>

      <!-- 存储空间 -->
      <div class="p-4 mx-4 mt-4 bg-gradient-to-r from-blue-50 to-purple-50 rounded-xl">
        <div class="flex justify-between items-center mb-2">
          <span class="text-sm text-text-secondary">存储空间</span>
          <span class="text-xs text-text-muted">{{ formatSize(authStore.storageUsed) }} / {{ formatSize(authStore.storageQuota) }}</span>
        </div>
        <div class="h-2 bg-gray-200 rounded-full overflow-hidden">
          <div
            class="h-full bg-gradient-to-r from-blue-500 to-purple-500 rounded-full transition-all duration-500"
            :style="{ width: `${storagePercent}%` }"
          ></div>
        </div>
      </div>

      <!-- 导航 -->
      <nav class="flex-1 p-4 space-y-1">
        <router-link
          v-for="item in navItems"
          :key="item.path"
          :to="item.path"
          class="flex items-center gap-3 px-4 py-3 rounded-xl transition-all duration-200"
          :class="route.path === item.path
            ? 'bg-gradient-to-r from-blue-500 to-purple-500 text-white shadow-lg shadow-blue-500/25'
            : 'text-text-secondary hover:bg-gray-50'"
        >
          <component :is="item.icon" class="w-5 h-5" />
          <span class="font-medium">{{ item.name }}</span>
        </router-link>
      </nav>

      <!-- 用户信息 -->
      <div class="p-4 border-t border-gray-100">
        <div class="flex items-center gap-3 p-3 bg-gray-50 rounded-xl">
          <div class="w-10 h-10 bg-gradient-to-br from-blue-400 to-purple-500 rounded-full flex items-center justify-center text-white font-bold">
            {{ authStore.username.charAt(0).toUpperCase() }}
          </div>
          <div class="flex-1 min-w-0">
            <p class="font-medium text-text truncate">{{ authStore.username }}</p>
            <p class="text-xs text-text-muted truncate">{{ authStore.email }}</p>
          </div>
          <button @click="handleLogout" class="p-2 text-text-muted hover:text-danger hover:bg-red-50 rounded-lg transition-colors" title="退出登录">
            <LogOut class="w-5 h-5" />
          </button>
        </div>
      </div>
    </aside>

    <!-- 主内容区 -->
    <main class="flex-1 ml-64">
      <!-- 顶部栏 -->
      <header class="bg-white shadow-sm h-16 flex items-center justify-between px-8 sticky top-0 z-10">
        <div class="flex items-center gap-2 text-sm text-text-muted">
          <Home class="w-4 h-4" />
          <span>/</span>
          <span class="text-text">{{ navItems.find(i => i.path === route.path)?.name || '文件' }}</span>
        </div>

        <div class="flex items-center gap-4">
          <div class="relative">
            <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-text-muted" />
            <input
              type="text"
              placeholder="搜索文件..."
              class="pl-10 pr-4 py-2 w-64 bg-gray-100 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-primary/20 focus:bg-white transition-all"
            />
          </div>

          <button @click="handleMessagesClick" class="p-2 text-text-muted hover:text-primary hover:bg-blue-50 rounded-lg transition-colors relative">
            <Bell class="w-5 h-5" />
            <span v-if="unreadCount > 0" class="absolute -top-1 -right-1 px-1.5 py-0.5 bg-danger text-white text-xs rounded-full min-w-[1.25rem] h-5 flex items-center justify-center">
              {{ unreadCount > 99 ? '99+' : unreadCount }}
            </span>
          </button>
        </div>
      </header>

      <!-- 内容 -->
      <div class="p-8">
        <router-view />
      </div>
    </main>
  </div>
</template>
