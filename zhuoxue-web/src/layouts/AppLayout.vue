<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { pageTodayReview } from '@/api/wrongQuestion'

const route = useRoute()
const router = useRouter()
const user = useUserStore()

/** 今日待复习题数，用于菜单上的消息气泡 */
const reviewCount = ref(0)

async function loadReviewCount() {
  if (!user.isLogin) return
  try {
    // 只需要总数，pageSize 取 1 避免多拉数据
    const page = await pageTodayReview(1, 1)
    reviewCount.value = page.total
  } catch {
    reviewCount.value = 0
  }
}

onMounted(() => {
  if (user.isLogin && !user.profile) user.loadProfile()
  loadReviewCount()
})

/** 复习完切走或切换菜单时重新拉一次，保证数字实时 */
watch(
  () => route.path,
  () => loadReviewCount()
)

/** 当前高亮的菜单项：把整片路径映射到某个菜单 */
const activeMenu = computed(() => {
  if (route.path.startsWith('/wrong-questions/new')) return '/wrong-questions/new'
  if (route.path.startsWith('/wrong-questions')) return '/wrong-questions'
  return route.path
})

async function onCommand(command: string) {
  if (command === 'profile') {
    router.push('/profile')
    return
  }

  if (command !== 'logout') return

  // confirm 返回 Promise，点取消会 reject，用 catch 吞掉
  const ok = await ElMessageBox.confirm('确定退出登录吗？', '提示', {
    type: 'warning',
    confirmButtonText: '退出',
    cancelButtonText: '取消'
  }).catch(() => false)

  if (!ok) return

  user.logout()
  router.replace('/login')
}
</script>

<template>
  <el-container class="layout">
    <!-- 左侧菜单 -->
    <el-aside width="208px" class="aside">
      <div class="logo">
        <img class="logo-img" src="/title.png" alt="琢学错题本" />
      </div>

      <el-menu :default-active="activeMenu" router class="menu">
        <el-menu-item index="/wrong-questions">
          <el-icon><Notebook /></el-icon>
          <span>错题本</span>
        </el-menu-item>

        <el-sub-menu index="question">
          <template #title>
            <el-icon><EditPen /></el-icon>
            <span>录入错题</span>
          </template>
          <el-menu-item index="/wrong-questions/new">新增错题</el-menu-item>
        </el-sub-menu>

        <el-menu-item index="/review">
          <el-icon><AlarmClock /></el-icon>
          <span>今日复习</span>
          <span v-if="reviewCount > 0" class="menu-badge">
            {{ reviewCount > 99 ? '99+' : reviewCount }}
          </span>
        </el-menu-item>

        <el-menu-item index="/generated-questions">
          <el-icon><MagicStick /></el-icon>
          <span>AI 生成题</span>
        </el-menu-item>

        <el-menu-item index="/tags">
          <el-icon><CollectionTag /></el-icon>
          <span>标签管理</span>
        </el-menu-item>

        <el-menu-item index="/knowledge">
          <el-icon><Files /></el-icon>
          <span>知识点管理</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <!-- 顶栏 -->
      <el-header class="header">
        <div class="header-title">{{ route.meta.title || '' }}</div>

        <el-dropdown @command="onCommand">
          <span class="user">
            <el-avatar :size="28" :src="user.profile?.avatarUrl || undefined">
              {{ user.nickname.slice(0, 1) }}
            </el-avatar>
            <span class="user-name">{{ user.nickname }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <!-- 子页面渲染在这里 -->
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout { height: 100vh; }
.aside {
  background: #fff;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
}
.logo {
  height: 56px;
  padding: 0 20px;
  display: flex;
  align-items: center;
  border-bottom: 1px solid #f0f2f5;
}
.logo-img { height: 32px; width: auto; display: block; }
.menu { border-right: none; flex: 1; }
.menu-badge {
  margin-left: auto;
  min-width: 18px;
  height: 18px;
  padding: 0 6px;
  border-radius: 9px;
  background: #f56c6c;
  color: #fff;
  font-size: 12px;
  line-height: 18px;
  text-align: center;
}
.header {
  height: 56px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.header-title { font-size: 15px; font-weight: 600; color: #303133; }
.user { display: flex; align-items: center; gap: 8px; cursor: pointer; outline: none; }
.user-name { font-size: 13px; color: #606266; }
.main { background: #f5f7fa; padding: 20px; }
</style>