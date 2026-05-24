import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/login/index.vue'),
      meta: { public: true }
    },
    {
      path: '/',
      name: 'Layout',
      component: () => import('@/layouts/MainLayout.vue'),
      redirect: '/dashboard',
      children: [
        {
          path: '/dashboard',
          name: 'Dashboard',
          component: () => import('@/views/dashboard/index.vue'),
          meta: { title: '数据可视化', icon: 'DataLine' }
        },
        {
          path: '/team',
          name: 'Team',
          component: () => import('@/views/team/index.vue'),
          meta: { title: '团队管理', icon: 'UserFilled' }
        },
        {
          path: '/project',
          name: 'Project',
          component: () => import('@/views/project/index.vue'),
          meta: { title: '项目管理', icon: 'FolderOpened' }
        },
        {
          path: '/project/:id',
          name: 'ProjectDetail',
          component: () => import('@/views/project/detail.vue'),
          meta: { title: '项目详情', hidden: true }
        },
        {
          path: '/document',
          name: 'Document',
          component: () => import('@/views/document/index.vue'),
          meta: { title: '文档协作', icon: 'Document' }
        },
        {
          path: '/document/:id',
          name: 'DocumentEditor',
          component: () => import('@/views/document/editor.vue'),
          meta: { title: '文档编辑', hidden: true }
        },
        {
          path: '/funding',
          name: 'Funding',
          component: () => import('@/views/funding/index.vue'),
          meta: { title: '经费管理', icon: 'Money' }
        },
        {
          path: '/funding/report',
          name: 'FundingReport',
          component: () => import('@/views/funding/report.vue'),
          meta: { title: '经费报表', icon: 'DataAnalysis' }
        },
        {
          path: '/file-management',
          name: 'FileManagement',
          component: () => import('@/views/file/index.vue'),
          meta: { title: '文件管理', icon: 'Folder' }
        },
        {
          path: '/achievement',
          name: 'Achievement',
          component: () => import('@/views/achievement/index.vue'),
          meta: { title: '成果库', icon: 'Trophy' }
        },
        {
          path: '/achievement/public/:shareCode',
          name: 'PublicAchievement',
          component: () => import('@/views/achievement/public.vue'),
          meta: { title: '成果展示' }
        },
        {
          path: '/workspace',
          name: 'Workspace',
          component: () => import('@/views/workspace/index.vue'),
          meta: { title: '我的工作台', icon: 'HomeFilled' }
        },
        {
          path: '/system',
          name: 'System',
          component: () => import('@/views/system/index.vue'),
          meta: { title: '系统管理', icon: 'Setting', admin: true }
        }
      ]
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'NotFound',
      component: () => import('@/views/error/404.vue')
    }
  ]
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  userStore.initUserInfo() // 初始化用户信息
  
  if (!to.meta.public && !userStore.token) {
    next('/login')
  } else if (to.meta.admin && userStore.userInfo?.role !== 'admin') {
    next('/')
  } else {
    next()
  }
})

export default router
