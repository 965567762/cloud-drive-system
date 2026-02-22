<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { shareApi } from '@/api'
import { Share2, Link, Lock, Clock, Trash2, Copy, ExternalLink, RefreshCw } from 'lucide-vue-next'

const shareLinks = ref<any[]>([])
const loading = ref(false)
const origin = window.location.origin

const formatDate = (date: string) => {
  if (!date) return '永久有效'
  return new Date(date).toLocaleDateString('zh-CN')
}

async function loadShareLinks() {
  loading.value = true
  try {
    const response = await shareApi.getMyShareLinks()
    shareLinks.value = response.data
  } catch (error) {
    console.error('加载分享记录失败', error)
  } finally {
    loading.value = false
  }
}

async function deleteShareLink(shareId: number) {
  if (!confirm('确定要取消这个分享吗？')) return

  try {
    await shareApi.deleteShareLink(shareId)
    await loadShareLinks()
  } catch (error) {
    console.error('取消分享失败', error)
  }
}

function copyLink(url: string) {
  navigator.clipboard.writeText(url)
}

onMounted(() => {
  loadShareLinks()
})
</script>

<template>
  <div>
    <div class="flex items-center justify-between mb-6">
      <h2 class="text-xl font-bold text-text">我的分享</h2>
      <span class="text-sm text-text-muted">共 {{ shareLinks.length }} 个分享</span>
    </div>

    <div v-if="loading" class="flex items-center justify-center h-64">
      <RefreshCw class="w-8 h-8 text-primary animate-spin" />
    </div>

    <div v-else-if="shareLinks.length === 0" class="flex flex-col items-center justify-center h-64 text-center">
      <div class="w-20 h-20 bg-gray-100 rounded-full flex items-center justify-center mb-4">
        <Share2 class="w-10 h-10 text-gray-300" />
      </div>
      <p class="text-text-secondary mb-2">还没有分享记录</p>
      <p class="text-sm text-text-muted">在文件页面选择文件进行分享</p>
    </div>

    <div v-else class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
      <div
        v-for="link in shareLinks"
        :key="link.id"
        class="bg-white rounded-2xl p-5 hover:shadow-lg transition-all border border-gray-100"
      >
        <div class="flex items-start justify-between mb-4">
          <div class="flex items-center gap-3">
            <div :class="['w-10 h-10 rounded-lg flex items-center justify-center', link.accessType === 'private' ? 'bg-orange-100 text-orange-500' : 'bg-blue-100 text-blue-500']">
              <component :is="link.accessType === 'private' ? Lock : Link" class="w-5 h-5" />
            </div>
            <div>
              <p class="font-medium text-text">{{ link.title || link.fileName }}</p>
              <p class="text-xs text-text-muted">{{ link.accessType === 'private' ? '私密链接' : '公开链接' }}</p>
            </div>
          </div>
          <button
            @click="deleteShareLink(link.id)"
            class="p-2 hover:bg-red-50 rounded-lg transition-colors"
          >
            <Trash2 class="w-4 h-4 text-danger" />
          </button>
        </div>

        <div class="space-y-2 text-sm">
          <div class="flex items-center justify-between text-text-secondary">
            <span>访问次数</span>
            <span>{{ link.accessCount }} {{ link.maxAccessCount ? `/ ${link.maxAccessCount}` : '' }}</span>
          </div>
          <div class="flex items-center justify-between text-text-secondary">
            <span>有效期</span>
            <span>{{ formatDate(link.expiresAt) }}</span>
          </div>
          <div class="flex items-center justify-between text-text-secondary">
            <span>权限</span>
            <span>{{ link.permissions }}</span>
          </div>
        </div>

        <div class="mt-4 pt-4 border-t border-gray-100">
          <div class="flex gap-2">
            <input
              :value="origin + link.shareUrl"
              readonly
              class="flex-1 px-3 py-2 bg-gray-50 rounded-lg text-xs text-text-secondary"
            />
            <button
              @click="copyLink(origin + link.shareUrl)"
              class="p-2 bg-gray-100 hover:bg-gray-200 rounded-lg transition-colors"
              title="复制链接"
            >
              <Copy class="w-4 h-4 text-text-secondary" />
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
