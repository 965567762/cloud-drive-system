<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { fileApi } from '@/api'
import {
  Folder, File, Image, Video, Music, FileText, Archive,
  Download, Trash2, MoreVertical, RefreshCw, Undo
} from 'lucide-vue-next'

const files = ref<any[]>([])
const loading = ref(false)

const getFileIcon = (type: string, isFolder: boolean) => {
  if (isFolder) return Folder
  switch (type) {
    case 'image': return Image
    case 'video': return Video
    case 'audio': return Music
    case 'document': return FileText
    case 'archive': return Archive
    default: return File
  }
}

const getIconColor = (type: string, isFolder: boolean) => {
  if (isFolder) return 'text-yellow-500 bg-yellow-100'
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

const formatDate = (date: string) => {
  if (!date) return '-'
  return new Date(date).toLocaleDateString('zh-CN')
}

async function loadTrash() {
  loading.value = true
  try {
    const response = await fileApi.getTrash()
    files.value = response.data
  } catch (error) {
    console.error('加载回收站失败', error)
  } finally {
    loading.value = false
  }
}

async function restoreFile(fileId: number) {
  try {
    await fileApi.restoreFile(fileId)
    await loadTrash()
  } catch (error) {
    console.error('恢复文件失败', error)
  }
}

async function permanentlyDeleteFile(fileId: number) {
  if (!confirm('确定要永久删除这个文件吗？此操作不可恢复！')) return

  try {
    await fileApi.permanentlyDeleteFile(fileId)
    await loadTrash()
  } catch (error) {
    console.error('删除文件失败', error)
  }
}

async function downloadFile(file: any) {
  try {
    const response = await fileApi.downloadFile(file.id)
    const url = window.URL.createObjectURL(new Blob([response.data]))
    const link = document.createElement('a')
    link.href = url
    link.download = file.name
    link.click()
    window.URL.revokeObjectURL(url)
  } catch (error) {
    console.error('下载失败', error)
  }
}

onMounted(() => {
  loadTrash()
})
</script>

<template>
  <div>
    <div class="flex items-center justify-between mb-6">
      <h1 class="text-2xl font-bold text-text">回收站</h1>
      <button @click="loadTrash" class="flex items-center gap-2 px-4 py-2 bg-white border border-gray-200 text-text rounded-xl hover:bg-gray-50 transition-all">
        <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': loading }" />
        <span>刷新</span>
      </button>
    </div>

    <div v-if="loading" class="flex items-center justify-center h-64">
      <RefreshCw class="w-8 h-8 text-primary animate-spin" />
    </div>

    <div v-else-if="files.length === 0" class="flex flex-col items-center justify-center h-64 text-center">
      <div class="w-20 h-20 bg-gray-100 rounded-full flex items-center justify-center mb-4">
        <Trash2 class="w-10 h-10 text-gray-300" />
      </div>
      <p class="text-text-secondary mb-2">回收站为空</p>
      <p class="text-sm text-text-muted">删除的文件会保留90天，之后会自动清理</p>
    </div>

    <div v-else class="bg-white rounded-2xl overflow-hidden border border-gray-100">
      <table class="w-full">
        <thead class="bg-gray-50">
          <tr>
            <th class="text-left px-6 py-3 text-xs font-medium text-text-muted uppercase">名称</th>
            <th class="text-left px-6 py-3 text-xs font-medium text-text-muted uppercase">大小</th>
            <th class="text-left px-6 py-3 text-xs font-medium text-text-muted uppercase">删除时间</th>
            <th class="text-right px-6 py-3 text-xs font-medium text-text-muted uppercase">操作</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-gray-100">
          <tr
            v-for="file in files"
            :key="file.id"
            class="hover:bg-gray-50 transition-colors"
          >
            <td class="px-6 py-4">
              <div class="flex items-center gap-3">
                <div :class="['w-10 h-10 rounded-lg flex items-center justify-center', getIconColor(file.fileType, file.isFolder)]">
                  <component :is="getFileIcon(file.fileType, file.isFolder)" class="w-5 h-5" />
                </div>
                <span class="font-medium text-text">{{ file.name }}</span>
              </div>
            </td>
            <td class="px-6 py-4 text-sm text-text-secondary">{{ formatSize(file.fileSize) }}</td>
            <td class="px-6 py-4 text-sm text-text-secondary">{{ formatDate(file.deletedAt) }}</td>
            <td class="px-6 py-4">
              <div class="flex items-center justify-end gap-2">
                <button @click="restoreFile(file.id)" class="p-2 hover:bg-green-50 rounded-lg text-green-600" title="恢复">
                  <Undo class="w-4 h-4" />
                </button>
                <button @click="downloadFile(file)" class="p-2 hover:bg-gray-100 rounded-lg" title="下载">
                  <Download class="w-4 h-4 text-text-muted" />
                </button>
                <button @click="permanentlyDeleteFile(file.id)" class="p-2 hover:bg-red-50 rounded-lg" title="永久删除">
                  <Trash2 class="w-4 h-4 text-danger" />
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
