<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { fileApi, shareApi } from '@/api'
import {
  Folder, File, Image, Video, Music, FileText, Archive,
  Upload, FolderPlus, Download, Share2, Trash2, MoreVertical,
  Search, Grid, List, ChevronRight, RefreshCw, Eye
} from 'lucide-vue-next'

const files = ref<any[]>([])
const loading = ref(false)
const currentPath = ref<number | null>(null)
const pathBreadcrumb = ref<{ id: number | null; name: string }[]>([{ id: null, name: '全部文件' }])
const viewMode = ref<'grid' | 'list'>('grid')
const searchKeyword = ref('')
const isSearching = ref(false)
let searchTimeout: any = null
const selectedFiles = ref<number[]>([])
const showUploadDialog = ref(false)
const showNewFolderDialog = ref(false)
const showShareDialog = ref(false)
const showPreviewDialog = ref(false)
const newFolderName = ref('')
const shareLink = ref('')
const sharePassword = ref('')
const previewFile = ref<any>(null)
const previewContent = ref<any>(null)
const uploadProgress = ref(0)
const isUploading = ref(false)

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

async function loadFiles() {
  loading.value = true
  try {
    const response = await fileApi.getFiles(currentPath.value || undefined)
    files.value = response.data
  } catch (error) {
    console.error('加载文件失败', error)
  } finally {
    loading.value = false
  }
}

async function searchFiles(keyword: string) {
  if (!keyword.trim()) {
    await loadFiles()
    return
  }

  loading.value = true
  isSearching.value = true
  try {
    const response = await fileApi.searchFiles(keyword)
    files.value = response.data
  } catch (error) {
    console.error('搜索文件失败', error)
  } finally {
    loading.value = false
  }
}

watch(searchKeyword, (keyword) => {
  // 清除之前的定时器
  if (searchTimeout) {
    clearTimeout(searchTimeout)
  }

  if (keyword.trim()) {
    // 防抖：延迟300ms后再搜索
    searchTimeout = setTimeout(() => {
      searchFiles(keyword)
    }, 300)
  } else {
    isSearching.value = false
    loadFiles()
  }
})

function handleFileUpload(event: Event) {
  const input = event.target as HTMLInputElement
  if (!input.files?.length) return

  const file = input.files[0]
  uploadFile(file)
}

async function uploadFile(file: File) {
  isUploading.value = true
  uploadProgress.value = 0

  try {
    const response = await fileApi.uploadFile(file, currentPath.value || undefined)
    const uploadedFile = response.data

    // 如果文件名被修改了，提示用户
    if (uploadedFile.name !== file.name) {
      alert(`文件已上传成功！\n\n原文件名：${file.name}\n保存为：${uploadedFile.name}`)
    }

    await loadFiles()
  } catch (error) {
    console.error('上传失败', error)
    alert('上传失败：' + (error as any).message)
  } finally {
    isUploading.value = false
    uploadProgress.value = 0
  }
}

async function createFolder() {
  if (!newFolderName.value.trim()) return

  try {
    const response = await fileApi.createFolder(newFolderName.value, currentPath.value || undefined)
    const createdFolder = response.data

    // 如果文件夹名被修改了，提示用户
    if (createdFolder.name !== newFolderName.value) {
      alert(`文件夹已创建成功！\n\n原名称：${newFolderName.value}\n保存为：${createdFolder.name}`)
    }

    await loadFiles()
    showNewFolderDialog.value = false
    newFolderName.value = ''
  } catch (error) {
    console.error('创建文件夹失败', error)
    alert('创建失败：' + (error as any).message)
  }
}

function navigateToFolder(folderId: number, folderName: string) {
  currentPath.value = folderId
  pathBreadcrumb.value.push({ id: folderId, name: folderName })
  loadFiles()
}

function navigateToBreadcrumb(index: number) {
  currentPath.value = pathBreadcrumb.value[index].id
  pathBreadcrumb.value = pathBreadcrumb.value.slice(0, index + 1)
  loadFiles()
}

async function downloadFile(file: any) {
  try {
    const response = await fileApi.downloadFile(file.id)
    const url = window.URL.createObjectURL(new Blob([response.data]))
    const link = document.createElement('a')
    link.href = url

    // 如果是文件夹，添加 .zip 扩展名
    const fileName = file.isFolder ? `${file.name}.zip` : file.name
    link.download = fileName

    link.click()
    window.URL.revokeObjectURL(url)
  } catch (error) {
    console.error('下载失败', error)
  }
}

async function deleteFile(fileId: number) {
  if (!confirm('确定要删除这个文件吗？')) return

  try {
    await fileApi.deleteFile(fileId)
    await loadFiles()
  } catch (error) {
    console.error('删除失败', error)
  }
}

async function shareFile(file: any) {
  try {
    const response = await shareApi.createShareLink({
      fileId: file.id,
      accessType: 'public'
    })
    shareLink.value = window.location.origin + '/share/' + response.data.linkToken
    showShareDialog.value = true
  } catch (error) {
    console.error('分享失败', error)
  }
}

function copyToClipboard(text: string) {
  try {
    if (navigator.clipboard) {
      navigator.clipboard.writeText(text)
    } else {
      // 降级方案
      const textarea = document.createElement('textarea')
      textarea.value = text
      document.body.appendChild(textarea)
      textarea.select()
      document.execCommand('copy')
      document.body.removeChild(textarea)
    }
  } catch (error) {
    console.error('复制失败', error)
  }
}

async function previewFileContent(file: any) {
  previewFile.value = file
  showPreviewDialog.value = true

  if (file.isFolder) {
    previewContent.value = null
    return
  }

  try {
    const response = await fetch(`/api/preview/${file.id}`, {
      headers: { 'Authorization': `Bearer ${localStorage.getItem('token')}` }
    })
    if (file.fileType === 'image') {
      const blob = await response.blob()
      previewContent.value = URL.createObjectURL(blob)
    } else if (file.fileType === 'document' || file.extension === 'txt') {
      const text = await response.text()
      previewContent.value = text
    }
  } catch (error) {
    console.error('预览失败', error)
  }
}

onMounted(() => {
  loadFiles()
})
</script>

<template>
  <div>
    <!-- 工具栏 -->
    <div class="flex items-center justify-between mb-6">
      <div class="flex items-center gap-4">
        <!-- 上传按钮 -->
        <label class="flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-blue-500 to-purple-500 text-white rounded-xl cursor-pointer hover:shadow-lg hover:shadow-blue-500/30 transition-all">
          <Upload class="w-5 h-5" />
          <span>上传文件</span>
          <input type="file" class="hidden" @change="handleFileUpload" />
        </label>

        <!-- 新建文件夹 -->
        <button @click="showNewFolderDialog = true" class="flex items-center gap-2 px-4 py-2 bg-white border border-gray-200 text-text rounded-xl hover:bg-gray-50 transition-all">
          <FolderPlus class="w-5 h-5" />
          <span>新建文件夹</span>
        </button>

        <!-- 搜索框 -->
        <div class="relative">
          <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-text-muted" />
          <input
            v-model="searchKeyword"
            type="text"
            placeholder="搜索文件..."
            class="pl-10 pr-10 py-2 w-64 bg-white border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-primary/20"
          />
          <button
            v-if="searchKeyword"
            @click="searchKeyword = ''"
            class="absolute right-3 top-1/2 -translate-y-1/2 text-text-muted hover:text-text"
          >
            <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12"></path>
            </svg>
          </button>
        </div>
      </div>

      <!-- 视图切换 -->
      <div class="flex items-center gap-2 bg-white rounded-xl p-1 border border-gray-200">
        <button
          @click="viewMode = 'grid'"
          class="p-2 rounded-lg transition-colors"
          :class="viewMode === 'grid' ? 'bg-primary text-white' : 'text-text-muted hover:bg-gray-100'"
        >
          <Grid class="w-4 h-4" />
        </button>
        <button
          @click="viewMode = 'list'"
          class="p-2 rounded-lg transition-colors"
          :class="viewMode === 'list' ? 'bg-primary text-white' : 'text-text-muted hover:bg-gray-100'"
        >
          <List class="w-4 h-4" />
        </button>
      </div>
    </div>

    <!-- 面包屑 -->
    <div v-if="!isSearching" class="flex items-center gap-2 mb-6 text-sm">
      <button
        v-for="(item, index) in pathBreadcrumb"
        :key="index"
        @click="navigateToBreadcrumb(index)"
        class="flex items-center gap-2 px-3 py-1.5 rounded-lg transition-colors"
        :class="index === pathBreadcrumb.length - 1 ? 'bg-gray-100 text-text' : 'text-text-muted hover:bg-gray-50'"
      >
        <span>{{ item.name }}</span>
        <ChevronRight v-if="index < pathBreadcrumb.length - 1" class="w-4 h-4" />
      </button>
    </div>
    <!-- 搜索结果提示 -->
    <div v-else class="flex items-center gap-2 mb-6 text-sm">
      <span class="text-text-secondary">搜索结果：</span>
      <span class="px-3 py-1.5 bg-blue-50 text-blue-600 rounded-lg font-medium">{{ searchKeyword }}</span>
      <button @click="searchKeyword = ''" class="px-3 py-1.5 text-text-muted hover:bg-gray-100 rounded-lg transition-colors">
        清除搜索
      </button>
    </div>

    <!-- 文件列表 -->
    <div v-if="loading" class="flex items-center justify-center h-64">
      <RefreshCw class="w-8 h-8 text-primary animate-spin" />
    </div>

    <!-- 网格视图 -->
    <div v-else-if="viewMode === 'grid'" class="grid grid-cols-6 gap-4">
      <div
        v-for="file in files"
        :key="file.id"
        class="group bg-white rounded-2xl p-4 hover:shadow-lg transition-all cursor-pointer border border-transparent hover:border-primary/20"
        @dblclick="file.isFolder ? navigateToFolder(file.id, file.name) : previewFileContent(file)"
      >
        <div class="flex items-start justify-between mb-3">
          <div :class="['w-12 h-12 rounded-xl flex items-center justify-center', getIconColor(file.fileType, file.isFolder)]">
            <component :is="getFileIcon(file.fileType, file.isFolder)" class="w-6 h-6" />
          </div>
          <div class="opacity-0 group-hover:opacity-100 transition-opacity">
            <el-dropdown trigger="click">
              <button class="p-1.5 hover:bg-gray-100 rounded-lg">
                <MoreVertical class="w-4 h-4 text-text-muted" />
              </button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="previewFileContent(file)">
                    <Eye class="w-4 h-4 mr-2" />预览
                  </el-dropdown-item>
                  <el-dropdown-item @click="downloadFile(file)">
                    <Download class="w-4 h-4 mr-2" />下载
                  </el-dropdown-item>
                  <el-dropdown-item @click="shareFile(file)">
                    <Share2 class="w-4 h-4 mr-2" />分享
                  </el-dropdown-item>
                  <el-dropdown-item divided @click="deleteFile(file.id)">
                    <Trash2 class="w-4 h-4 mr-2 text-danger" />删除
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
        <p class="font-medium text-text truncate text-sm">{{ file.name }}</p>
        <p class="text-xs text-text-muted mt-1">{{ formatSize(file.fileSize) }}</p>
      </div>
    </div>

    <!-- 列表视图 -->
    <div v-else class="bg-white rounded-2xl overflow-hidden border border-gray-100">
      <table class="w-full">
        <thead class="bg-gray-50">
          <tr>
            <th class="text-left px-6 py-3 text-xs font-medium text-text-muted uppercase">名称</th>
            <th class="text-left px-6 py-3 text-xs font-medium text-text-muted uppercase">大小</th>
            <th class="text-left px-6 py-3 text-xs font-medium text-text-muted uppercase">修改日期</th>
            <th class="text-right px-6 py-3 text-xs font-medium text-text-muted uppercase">操作</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-gray-100">
          <tr
            v-for="file in files"
            :key="file.id"
            class="hover:bg-gray-50 cursor-pointer transition-colors"
            @dblclick="file.isFolder ? navigateToFolder(file.id, file.name) : previewFileContent(file)"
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
            <td class="px-6 py-4 text-sm text-text-secondary">{{ formatDate(file.updatedAt) }}</td>
            <td class="px-6 py-4">
              <div class="flex items-center justify-end gap-2">
                <button @click.stop="previewFileContent(file)" class="p-2 hover:bg-gray-100 rounded-lg" title="预览">
                  <Eye class="w-4 h-4 text-text-muted" />
                </button>
                <button @click.stop="downloadFile(file)" class="p-2 hover:bg-gray-100 rounded-lg" title="下载">
                  <Download class="w-4 h-4 text-text-muted" />
                </button>
                <button @click.stop="shareFile(file)" class="p-2 hover:bg-gray-100 rounded-lg" title="分享">
                  <Share2 class="w-4 h-4 text-text-muted" />
                </button>
                <button @click.stop="deleteFile(file.id)" class="p-2 hover:bg-red-50 rounded-lg" title="删除">
                  <Trash2 class="w-4 h-4 text-danger" />
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 空状态 -->
    <div v-if="!loading && files.length === 0" class="flex flex-col items-center justify-center h-64 text-center">
      <div class="w-20 h-20 bg-gray-100 rounded-full flex items-center justify-center mb-4">
        <component :is="isSearching ? Search : Folder" class="w-10 h-10 text-gray-300" />
      </div>
      <p class="text-text-secondary mb-2">{{ isSearching ? '未找到相关文件' : '还没有文件' }}</p>
      <p class="text-sm text-text-muted">{{ isSearching ? '请尝试其他关键词' : '点击上方"上传文件"开始上传' }}</p>
    </div>

    <!-- 新建文件夹对话框 -->
    <el-dialog v-model="showNewFolderDialog" title="新建文件夹" width="400px">
      <el-input v-model="newFolderName" placeholder="请输入文件夹名称" @keyup.enter="createFolder" />
      <template #footer>
        <el-button @click="showNewFolderDialog = false">取消</el-button>
        <el-button type="primary" @click="createFolder">创建</el-button>
      </template>
    </el-dialog>

    <!-- 分享对话框 -->
    <el-dialog v-model="showShareDialog" title="分享文件" width="450px">
      <div class="space-y-4">
        <div>
          <label class="text-sm text-text-secondary mb-2 block">分享链接</label>
          <div class="flex gap-2">
            <input v-model="shareLink" readonly class="flex-1 px-3 py-2 bg-gray-100 rounded-lg text-sm" />
            <el-button type="primary" @click="copyToClipboard(shareLink)">复制</el-button>
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 预览对话框 -->
    <el-dialog v-model="showPreviewDialog" :title="previewFile?.name" width="800px" top="5vh">
      <div v-if="previewFile?.isFolder" class="text-center py-12">
        <Folder class="w-16 h-16 text-yellow-500 mx-auto mb-4" />
        <p class="text-text-secondary">这是一个文件夹</p>
      </div>
      <div v-else-if="previewFile?.fileType === 'image'" class="flex justify-center">
        <img :src="previewContent" :alt="previewFile.name" class="max-w-full max-h-[60vh] rounded-lg" />
      </div>
      <div v-else class="bg-gray-50 rounded-lg p-4 max-h-[60vh] overflow-auto">
        <pre class="text-sm text-text whitespace-pre-wrap">{{ previewContent }}</pre>
      </div>
    </el-dialog>
  </div>
</template>
