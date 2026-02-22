import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/store/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/Login.vue')
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('@/views/Register.vue')
    },
    {
      path: '/',
      component: () => import('@/views/MainLayout.vue'),
      children: [
        {
          path: '',
          name: 'files',
          component: () => import('@/views/Files.vue')
        },
        {
          path: 'share',
          name: 'share',
          component: () => import('@/views/Share.vue')
        },
        {
          path: 'backup',
          name: 'backup',
          component: () => import('@/views/Backup.vue')
        },
        {
          path: 'chat',
          name: 'chat',
          component: () => import('@/views/Chat.vue')
        },
        {
          path: 'messages',
          name: 'messages',
          component: () => import('@/views/Messages.vue')
        },
        {
          path: 'trash',
          name: 'trash',
          component: () => import('@/views/Trash.vue')
        }
      ]
    },
    {
      path: '/share/:token',
      name: 'shared-file',
      component: () => import('@/views/SharedFile.vue')
    }
  ]
})

router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()
  const token = localStorage.getItem('token')

  if (token) {
    authStore.setToken(token)
  }

  if (to.meta.requiresAuth !== false && !token && to.path !== '/login' && to.path !== '/register') {
    next('/login')
  } else if ((to.path === '/login' || to.path === '/register') && token) {
    next('/')
  } else {
    next()
  }
})

export default router
