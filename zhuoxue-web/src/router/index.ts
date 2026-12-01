import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    /* ---------- 免登录页面 ---------- */
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true, title: '登录' }
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('@/views/RegisterView.vue'),
      meta: { public: true, title: '注册' }
    },

    /* ---------- 需要登录的内页：共用 AppLayout ---------- */
    {
      path: '/',
      component: () => import('@/layouts/AppLayout.vue'),
      redirect: '/wrong-questions',
      children: [
        {
          path: 'wrong-questions',
          name: 'wrong-list',
          component: () => import('@/views/WrongListView.vue'),
          meta: { title: '错题本' }
        },
        // 注意：new 必须写在 :id 前面
        {
          path: 'wrong-questions/new',
          name: 'wrong-new',
          component: () => import('@/views/WrongFormView.vue'),
          meta: { title: '新增错题' }
        },
        {
          path: 'wrong-questions/:id',
          name: 'wrong-detail',
          component: () => import('@/views/WrongDetailView.vue'),
          props: true,
          meta: { title: '错题详情' }
        },
        {
          path: 'review',
          name: 'review',
          component: () => import('@/views/ReviewView.vue'),
          meta: { title: '今日复习' }
        },
        {
          path: 'tags',
          name: 'tags',
          component: () => import('@/views/TagView.vue'),
          meta: { title: '标签管理' }
        },
        {
          path: 'generated-questions',
          name: 'generated-list',
          component: () => import('@/views/GeneratedQuestionListView.vue'),
          meta: { title: 'AI 生成题' }
        },
        {
          path: 'knowledge',
          name: 'knowledge',
          component: () => import('@/views/KnowledgeNodeView.vue'),
          meta: { title: '知识点管理' }
        },
        {
          path: 'profile',
          name: 'profile',
          component: () => import('@/views/ProfileView.vue'),
          meta: { title: '个人中心' }
        }
      ]
    },

    /* ---------- 兜底：乱七八糟的地址都回首页 ---------- */
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

/**
 * 全局前置守卫：每次跳转前都会执行。
 * 返回 false 取消跳转；返回一个 location 表示改去那里。
 */
router.beforeEach((to) => {
  const user = useUserStore()

  // 去免登录页：已登录就别再看登录页了
  if (to.meta.public) {
    if (user.isLogin && (to.name === 'login' || to.name === 'register')) {
      return { path: '/' }
    }
    return true
  }

  // 去受保护页：没 token 就带去登录页，并记住原本想去哪
  if (!user.isLogin) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  return true
})

// 跳转后顺手改一下浏览器标签页标题
router.afterEach((to) => {
  const title = to.meta.title as string | undefined
  document.title = title ? `${title} · 琢学错题本` : ' 琢学错题本'
})

export default router