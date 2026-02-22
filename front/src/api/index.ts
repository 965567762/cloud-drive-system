import axios from 'axios'
import { useAuthStore } from '@/store/auth'

const api = axios.create({
  baseURL: '/api',
  timeout: 30000
})

api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

api.interceptors.response.use(
  (response) => {
    return response
  },
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export const authApi = {
  login: (data: { username: string; password: string }) =>
    api.post('/auth/login', data),
  register: (data: { username: string; email: string; password: string; nickname?: string }) =>
    api.post('/auth/register', data),
  getCurrentUser: () =>
    api.get('/auth/me')
}

export const fileApi = {
  getFiles: (parentId?: number) =>
    api.get('/files', { params: { parentId } }),
  getFile: (fileId: number) =>
    api.get(`/files/${fileId}`),
  uploadFile: (file: File, parentId?: number) => {
    const formData = new FormData()
    formData.append('file', file)
    if (parentId) formData.append('parentId', parentId.toString())
    return api.post('/files/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  createFolder: (name: string, parentId?: number) =>
    api.post('/files/folder', { name, parentId }),
  updateFile: (fileId: number, name: string) =>
    api.put(`/files/${fileId}`, { name }),
  deleteFile: (fileId: number) =>
    api.delete(`/files/${fileId}`),
  moveFile: (fileId: number, parentId: number) =>
    api.put(`/files/${fileId}/move`, { parentId }),
  downloadFile: (fileId: number) =>
    api.get(`/files/${fileId}/download`, { responseType: 'blob' }),
  searchFiles: (keyword: string) =>
    api.get('/files/search', { params: { keyword } }),
  getTrash: () =>
    api.get('/files/trash'),
  restoreFile: (fileId: number) =>
    api.post(`/files/${fileId}/restore`),
  permanentlyDeleteFile: (fileId: number) =>
    api.delete(`/files/${fileId}/permanent`)
}

export const shareApi = {
  createShareLink: (data: {
    fileId: number
    accessType?: string
    password?: string
    permissions?: string
    maxAccessCount?: number
    expiresAt?: string
    title?: string
    description?: string
  }) => api.post('/share/create', data),
  getShareLink: (token: string) => api.get(`/share/${token}`),
  getMyShareLinks: () => api.get('/share/my'),
  updateShareLink: (shareId: number, data: any) => api.put(`/share/${shareId}`, data),
  deleteShareLink: (shareId: number) => api.delete(`/share/${shareId}`)
}

export const backupApi = {
  createBackupTask: (data: any) => api.post('/backup/config', data),
  getBackupTasks: () => api.get('/backup/tasks'),
  getBackupTask: (taskId: number) => api.get(`/backup/tasks/${taskId}`),
  updateBackupTask: (taskId: number, data: any) => api.put(`/backup/tasks/${taskId}`, data),
  deleteBackupTask: (taskId: number) => api.delete(`/backup/tasks/${taskId}`),
  triggerBackup: (taskId: number) => api.post(`/backup/trigger/${taskId}`)
}

export const chatApi = {
  sendMessage: (message: string, sessionId?: string) =>
    api.post('/chat/send', { message, sessionId }),
  sendMessageStream: (message: string, onChunk: (chunk: string) => void, sessionId?: string) => {
    const token = localStorage.getItem('token')
    const url = sessionId
      ? `/api/chat/send/stream?sessionId=${sessionId}`
      : '/api/chat/send/stream'

    return fetch(url, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify({ message })
    }).then(response => {
      if (!response.ok) {
        throw new Error(`服务器返回错误状态码: ${response.status}`)
      }
      
      const reader = response.body?.getReader()
      const decoder = new TextDecoder()

      if (!reader) {
        throw new Error('无法获取响应流')
      }

      return new Promise((resolve, reject) => {
        let buffer = ''

        function read() {
          reader!.read().then(({ done, value }) => {
            if (done) {
              // 处理缓冲区中剩余的数据
              if (buffer.trim()) {
                processSSEData(buffer)
              }
              resolve(null)
              return
            }

            const chunk = decoder.decode(value, { stream: true })
            buffer += chunk

            // 处理完整的SSE消息
            const lines = buffer.split('\n')
            buffer = lines.pop() || '' // 保留不完整的行

            for (const line of lines) {
              processSSEData(line)
            }

            read()
          }).catch(reject)
        }

        function processSSEData(line: string) {
          const trimmedLine = line.trim()
          if (!trimmedLine) return

          // SSE格式：data:xxx
          if (trimmedLine.startsWith('data:')) {
            const data = trimmedLine.substring(5).trim()
            if (data) {
              onChunk(data)
            }
          }
        }

        read()
      })
    })
  },
  getHistory: (sessionId?: string) =>
    api.get('/chat/history', { params: { sessionId } }),
  clearHistory: (sessionId?: string) =>
    api.delete('/chat/history', { params: { sessionId } })
}

export const previewApi = {
  getPreviewType: (fileId: number) => api.get(`/preview/${fileId}/type`),
  getTextContent: (fileId: number) => api.get(`/preview/${fileId}/text`),
  getThumbnail: (fileId: number) => api.get(`/preview/${fileId}/thumbnail`)
}

export default api
