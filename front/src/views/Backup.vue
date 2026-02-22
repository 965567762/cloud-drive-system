<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { backupApi } from '@/api'
import { RotateCcw, Plus, Smartphone, Tablet, Computer, Play, Pause, Trash2, RefreshCw, Settings } from 'lucide-vue-next'

const tasks = ref<any[]>([])
const loading = ref(false)
const showCreateDialog = ref(false)

const newTask = ref({
  sourceDevice: 'phone',
  sourcePath: '',
  targetFolderId: null,
  schedule: '0 0 2 * * ?',
  backupType: 'incremental',
  fileTypes: 'photo,video',
  autoBackup: true,
  wifiOnly: true
})

const deviceIcons: Record<string, any> = {
  phone: Smartphone,
  tablet: Tablet,
  computer: Computer
}

const statusColors: Record<string, string> = {
  active: 'bg-green-100 text-green-600',
  paused: 'bg-yellow-100 text-yellow-600',
  running: 'bg-blue-100 text-blue-600',
  failed: 'bg-red-100 text-red-600'
}

const formatSize = (bytes: number) => {
  if (!bytes) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i]
}

const formatDate = (date: string) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}

const scheduleLabels: Record<string, string> = {
  '0 0 2 * * ?': '每天凌晨2点',
  '0 0 * * * ?': '每小时',
  '0 0 * * 0 ?': '每周日',
  '0 0 1 * * ?': '每天凌晨1点'
}

async function loadTasks() {
  loading.value = true
  try {
    const response = await backupApi.getBackupTasks()
    tasks.value = response.data
  } catch (error) {
    console.error('加载备份任务失败', error)
  } finally {
    loading.value = false
  }
}

async function createTask() {
  try {
    await backupApi.createBackupTask(newTask.value)
    await loadTasks()
    showCreateDialog.value = false
    resetForm()
  } catch (error) {
    console.error('创建备份任务失败', error)
  }
}

async function triggerBackup(taskId: number) {
  try {
    await backupApi.triggerBackup(taskId)
    await loadTasks()
  } catch (error) {
    console.error('触发备份失败', error)
  }
}

async function deleteTask(taskId: number) {
  if (!confirm('确定要删除这个备份任务吗？')) return

  try {
    await backupApi.deleteBackupTask(taskId)
    await loadTasks()
  } catch (error) {
    console.error('删除备份任务失败', error)
  }
}

function resetForm() {
  newTask.value = {
    sourceDevice: 'phone',
    sourcePath: '',
    targetFolderId: null,
    schedule: '0 0 2 * * ?',
    backupType: 'incremental',
    fileTypes: 'photo,video',
    autoBackup: true,
    wifiOnly: true
  }
}

onMounted(() => {
  loadTasks()
})
</script>

<template>
  <div>
    <div class="flex items-center justify-between mb-6">
      <h2 class="text-xl font-bold text-text">文件备份</h2>
      <button @click="showCreateDialog = true" class="flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-blue-500 to-purple-500 text-white rounded-xl hover:shadow-lg hover:shadow-blue-500/30 transition-all">
        <Plus class="w-5 h-5" />
        <span>创建备份任务</span>
      </button>
    </div>

    <div v-if="loading" class="flex items-center justify-center h-64">
      <RefreshCw class="w-8 h-8 text-primary animate-spin" />
    </div>

    <div v-else-if="tasks.length === 0" class="flex flex-col items-center justify-center h-64 text-center">
      <div class="w-20 h-20 bg-gray-100 rounded-full flex items-center justify-center mb-4">
        <RotateCcw class="w-10 h-10 text-gray-300" />
      </div>
      <p class="text-text-secondary mb-2">还没有备份任务</p>
      <p class="text-sm text-text-muted">创建备份任务自动保护您的文件</p>
    </div>

    <div v-else class="space-y-4">
      <div
        v-for="task in tasks"
        :key="task.id"
        class="bg-white rounded-2xl p-6 hover:shadow-lg transition-all border border-gray-100"
      >
        <div class="flex items-start justify-between">
          <div class="flex items-center gap-4">
            <div class="w-12 h-12 bg-gradient-to-br from-blue-500 to-purple-500 rounded-xl flex items-center justify-center text-white">
              <component :is="deviceIcons[task.sourceDevice] || Smartphone" class="w-6 h-6" />
            </div>
            <div>
              <div class="flex items-center gap-3 mb-1">
                <h3 class="font-semibold text-text">{{ task.sourceDevice }} 备份</h3>
                <span :class="['px-2 py-0.5 rounded-full text-xs font-medium', statusColors[task.status]]">
                  {{ task.status === 'active' ? '运行中' : task.status === 'paused' ? '已暂停' : task.status === 'running' ? '备份中' : '失败' }}
                </span>
              </div>
              <p class="text-sm text-text-muted">{{ scheduleLabels[task.schedule] || task.schedule }}</p>
            </div>
          </div>

          <div class="flex items-center gap-2">
            <button
              @click="triggerBackup(task.id)"
              class="p-2 hover:bg-blue-50 rounded-lg transition-colors"
              title="立即备份"
            >
              <Play class="w-5 h-5 text-blue-500" />
            </button>
            <button
              @click="deleteTask(task.id)"
              class="p-2 hover:bg-red-50 rounded-lg transition-colors"
              title="删除"
            >
              <Trash2 class="w-5 h-5 text-danger" />
            </button>
          </div>
        </div>

        <div class="grid grid-cols-4 gap-4 mt-6 pt-6 border-t border-gray-100">
          <div>
            <p class="text-xs text-text-muted mb-1">备份类型</p>
            <p class="text-sm font-medium text-text">{{ task.backupType === 'incremental' ? '增量备份' : '完整备份' }}</p>
          </div>
          <div>
            <p class="text-xs text-text-muted mb-1">文件类型</p>
            <p class="text-sm font-medium text-text">{{ task.fileTypes || '全部' }}</p>
          </div>
          <div>
            <p class="text-xs text-text-muted mb-1">已备份</p>
            <p class="text-sm font-medium text-text">{{ task.totalFiles }} 个文件 ({{ formatSize(task.totalSize) }})</p>
          </div>
          <div>
            <p class="text-xs text-text-muted mb-1">上次备份</p>
            <p class="text-sm font-medium text-text">{{ formatDate(task.lastBackupAt) }}</p>
          </div>
        </div>
      </div>
    </div>

    <!-- 创建备份任务对话框 -->
    <el-dialog v-model="showCreateDialog" title="创建备份任务" width="500px">
      <div class="space-y-4">
        <div>
          <label class="text-sm text-text-secondary mb-2 block">源设备</label>
          <el-select v-model="newTask.sourceDevice" class="w-full">
            <el-option value="phone" label="手机" />
            <el-option value="tablet" label="平板" />
            <el-option value="computer" label="电脑" />
          </el-select>
        </div>

        <div>
          <label class="text-sm text-text-secondary mb-2 block">备份类型</label>
          <el-select v-model="newTask.backupType" class="w-full">
            <el-option value="incremental" label="增量备份" />
            <el-option value="full" label="完整备份" />
          </el-select>
        </div>

        <div>
          <label class="text-sm text-text-secondary mb-2 block">文件类型</label>
          <el-input v-model="newTask.fileTypes" placeholder="photo,video,document" />
          <p class="text-xs text-text-muted mt-1">多个类型用逗号分隔</p>
        </div>

        <div>
          <label class="text-sm text-text-secondary mb-2 block">备份计划</label>
          <el-select v-model="newTask.schedule" class="w-full">
            <el-option value="0 0 2 * * ?" label="每天凌晨2点" />
            <el-option value="0 0 * * * ?" label="每小时" />
            <el-option value="0 0 * * 0 ?" label="每周日" />
          </el-select>
        </div>

        <div class="flex items-center gap-6">
          <el-checkbox v-model="newTask.autoBackup">自动备份</el-checkbox>
          <el-checkbox v-model="newTask.wifiOnly">仅WiFi备份</el-checkbox>
        </div>
      </div>

      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="createTask">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>
