<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { shareApi } from '@/api'
import { File, Image, Video, Music, FileText, Archive, Download, Lock, Eye, AlertCircle } from 'lucide-vue-next'

const route = useRoute()
const token = route.params.token as string

const loading = ref(true)
const error = ref('')
const isPrivate = ref(false)
const passwordRequired = ref(false)
const shareData = ref<any>(null)
const password = ref('')

const getFileIcon = (type: string) => {
  switch (type) {
    case 'image': return Image
    case 'video': return Video
    case 'audio': return Music
    case 'document': return FileText
    case 'archive': return Archive
    default: return File
  }
}

const getIconColor = (type: string) => {
  switch (type) {
    case 'image': return 'text-green-500 bg-green-100'
    case 'video': return 'text-purple-500 bg-purple-100'
    case 'audio': return 'text-pink-500 bg-pink-100'
    case 'document': return 'text-blue-500 bg-blue-100'
    case 'archive': return 'text-orange-500 bg-orange-100'
    default: return 'text-gray-500 bg-gray-100'
  }
}

const formatSize = (bytes: number) => {
  if (!bytes) return '-'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i]
}

async function loadShareLink() {
  loading.value = true
  error.value = ''

  try {
    const response = await shareApi.getShareLink(token)
    shareData.value = response.data
    isPrivate.value = response.data.accessType === 'private'
    passwordRequired.value = isPrivate.value && !shareData.value.hasPassword
  } catch (err: any) {
    error.value = err.response?.data?.error || '加载分享链接失败'
  } finally {
    loading.value = false
  }
}

async function submitPassword() {
  if (!password.value) return

  loading.value = true
  try {
    const response = await shareApi.getShareLink(token)
    shareData.value = response.data
    passwordRequired.value = false
  } catch (err: any) {
    error.value = '密码错误'
  } finally {
    loading.value = false
  }
}

async function downloadFile() {
  if (!shareData.value) return

  try {
    const response = await fetch(`/api/share/${token}/download`)
    const blob = await response.blob()
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url

    const fileName = shareData.value.isFolder
      ? `${shareData.value.fileName}.zip`
      : shareData.value.fileName

    link.download = fileName
    link.click()
    window.URL.revokeObjectURL(url)
  } catch (err) {
    console.error('下载失败', err)
  }
}

onMounted(() => {
  loadShareLink()
})
</script>

<template>
  <div class="min-h-screen bg-gradient-to-br from-slate-900 via-purple-900 to-slate-900 flex items-center justify-center p-6">
    <div class="w-full max-w-lg">
      <!-- 加载状态 -->
      <div v-if="loading" class="text-center">
        <div class="w-16 h-16 border-4 border-white/20 border-t-white rounded-full animate-spin mx-auto mb-4"></div>
        <p class="text-white/80">加载中...</p>
      </div>

      <!-- 错误状态 -->
      <div v-else-if="error" class="bg-red-500/20 backdrop-blur-xl rounded-2xl p-8 border border-red-500/30 text-center">
        <AlertCircle class="w-12 h-12 text-red-400 mx-auto mb-4" />
        <p class="text-red-300 mb-4">{{ error }}</p>
        <router-link to="/login" class="text-primary hover:underline">
          登录后访问
        </router-link>
      </div>

      <!-- 密码输入 -->
      <div v-else-if="passwordRequired" class="bg-white/10 backdrop-blur-xl rounded-2xl p-8 border border-white/20">
        <div class="text-center mb-6">
          <div class="w-16 h-16 bg-orange-500/20 rounded-full flex items-center justify-center mx-auto mb-4">
            <Lock class="w-8 h-8 text-orange-400" />
          </div>
          <h2 class="text-xl font-bold text-white mb-2">私密链接</h2>
          <p class="text-white/60 text-sm">此分享链接受密码保护，请输入访问密码</p>
        </div>

        <form @submit.prevent="submitPassword" class="space-y-4">
          <input
            v-model="password"
            type="password"
            placeholder="请输入访问密码"
            class="w-full px-4 py-3 bg-white/10 border border-white/20 rounded-xl text-white placeholder-white/40 focus:outline-none focus:ring-2 focus:ring-primary/50"
          />
          <button
            type="submit"
            class="w-full py-3 bg-gradient-to-r from-blue-500 to-purple-500 text-white font-semibold rounded-xl hover:shadow-lg hover:shadow-blue-500/30 transition-all"
          >
            访问
          </button>
        </form>
      </div>

      <!-- 分享内容 -->
      <div v-else class="bg-white/10 backdrop-blur-xl rounded-2xl p-8 border border-white/20">
        <div class="text-center mb-6">
          <div :class="['w-16 h-16 rounded-2xl flex items-center justify-center mx-auto mb-4', getIconColor(shareData?.fileType)]">
            <component :is="getFileIcon(shareData?.fileType)" class="w-8 h-8" />
          </div>
          <h2 class="text-xl font-bold text-white mb-2">{{ shareData?.fileName }}</h2>
          <p class="text-white/60 text-sm">{{ shareData?.title || '文件分享' }}</p>
        </div>

        <div class="space-y-4 mb-6">
          <div class="flex justify-between text-white/80 text-sm">
            <span>分享者</span>
            <span>用户{{ shareData?.userId }}</span>
          </div>
          <div class="flex justify-between text-white/80 text-sm">
            <span>文件大小</span>
            <span>{{ formatSize(shareData?.fileSize) }}</span>
          </div>
          <div class="flex justify-between text-white/80 text-sm">
            <span>访问次数</span>
            <span>{{ shareData?.accessCount }} {{ shareData?.maxAccessCount ? `/ ${shareData.maxAccessCount}` : '' }}</span>
          </div>
          <div v-if="shareData?.expiresAt" class="flex justify-between text-white/80 text-sm">
            <span>有效期至</span>
            <span>{{ new Date(shareData.expiresAt).toLocaleDateString('zh-CN') }}</span>
          </div>
        </div>

        <div class="space-y-3">
          <button
            @click="downloadFile"
            class="w-full py-3 bg-gradient-to-r from-blue-500 to-purple-500 text-white font-semibold rounded-xl hover:shadow-lg hover:shadow-blue-500/30 transition-all flex items-center justify-center gap-2"
          >
            <Download class="w-5 h-5" />
            下载文件
          </button>
        </div>

        <p v-if="shareData?.description" class="mt-6 pt-6 border-t border-white/10 text-sm text-white/60 text-center">
          {{ shareData.description }}
        </p>
      </div>
    </div>
  </div>
</template>
