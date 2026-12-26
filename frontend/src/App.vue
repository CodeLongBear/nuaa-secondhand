<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useUserStore } from './store/user'
import { useRouter, useRoute } from 'vue-router'
import { getUnreadCount } from './api'
const userStore = useUserStore()
const router = useRouter()
const route = useRoute()

const nav = computed(() => {
  const items = [
    { path: '/home', label: '首页' },
    { path: '/seckill', label: '限时抢购' },
    { path: '/mine', label: '我的' },
    { path: '/nearby', label: '附近好物' },
    { path: '/feed', label: '关注动态' },
    { path: '/users', label: '用户' },
    { path: '/sign', label: '每日签到' },
    { path: '/agent', label: 'AI 助手' },
    { path: '/orders', label: '我的订单' },
    { path: '/favorites', label: '我的收藏' },
    { path: '/messages', label: '消息' },
    { path: '/publish', label: '发布商品' }
  ]
  if (userStore.userInfo?.role === 1) {
    items.push({ path: '/demo', label: '并发演示' })
  }
  return items
})

const unreadCount = ref(0)
let timer = null

async function refreshUnread() {
  try {
    if (userStore.token) {
      const res = await getUnreadCount()
      unreadCount.value = res.data || 0
    } else {
      unreadCount.value = 0
    }
  } catch (e) {
    unreadCount.value = 0
  }
}

onMounted(() => {
  refreshUnread()
  timer = setInterval(refreshUnread, 15000)
})
onUnmounted(() => {
  if (timer) clearInterval(timer)
})

function logout() {
  userStore.logout()
  router.push('/login')
}
</script>

<template>
  <div class="shell">
    <!-- 侧栏：白底，橙色激活态 -->
    <aside class="sidebar">
      <div class="brand" @click="router.push('/home')">
        <svg class="mark" width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <circle cx="12" cy="12" r="9" />
          <path d="M7 7l4.5 5.5L17 6" />
        </svg>
        <div class="brand-text">
          <span class="brand-name">校园二手</span>
          <span class="brand-sub">闲置好物集市</span>
        </div>
      </div>

      <nav class="nav">
        <a
          v-for="item in nav"
          :key="item.path"
          class="nav-item"
          :class="{ active: route.path === item.path }"
          @click="router.push(item.path)"
        >
          {{ item.label }}
          <span v-if="item.path === '/messages' && unreadCount > 0" class="badge">
            {{ unreadCount > 99 ? '99+' : unreadCount }}
          </span>
        </a>
      </nav>
    </aside>

    <!-- 右半：顶栏 + 内容 -->
    <div class="frame">
      <header class="topbar">
        <span class="topbar-context">南京航空航天大学 · 校园二手交易平台</span>
        <div class="topbar-actions">
          <template v-if="userStore.token">
            <span class="account">{{ userStore.userInfo?.nickname || '已登录' }}</span>
            <el-button link @click="logout">退出</el-button>
          </template>
          <el-button v-else type="primary" size="small" @click="router.push('/login')">登录</el-button>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <keep-alive :key="userStore.token" include="Home,Nearby,Seckill,Feed,Favorites,Users">
            <component :is="Component" />
          </keep-alive>
        </router-view>
      </main>
    </div>
  </div>
</template>

<style scoped>
.shell {
  display: flex;
  min-height: 100vh;
  background: var(--ground);
}

/* 侧栏：白底 + 右分隔线 */
.sidebar {
  width: var(--sidebar-width);
  flex: none;
  padding: 18px 12px;
  display: flex;
  flex-direction: column;
  gap: 20px;
  background: var(--surface);
  border-right: 1px solid var(--border);
  position: sticky;
  top: 0;
  height: 100vh;
  overflow: auto;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 4px 10px;
  cursor: pointer;
}
.mark {
  color: var(--brand);
  flex: none;
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}
.brand-name {
  font-size: 16px;
  font-weight: 700;
  color: var(--text);
}
.brand-sub {
  font-size: 11px;
  color: var(--faint);
}
.nav {
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.nav-item {
  position: relative;
  display: block;
  padding: 10px 12px;
  font-size: 14px;
  color: var(--muted);
  border-radius: var(--radius-control);
  cursor: pointer;
  text-decoration: none;
  transition: background-color 0.15s, color 0.15s;
}
.nav-item:hover {
  color: var(--text);
  background: var(--raised);
}
.nav-item.active {
  color: var(--brand);
  font-weight: 600;
  background: var(--brand-soft);
}
.badge {
  display: inline-block;
  margin-left: 8px;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  background: var(--danger);
  color: #fff;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
  border-radius: 9px;
}

/* 右半框架 */
.frame {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

/* 顶栏：白底 + 下分隔线 */
.topbar {
  height: var(--topbar-height);
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  background: var(--surface);
  border-bottom: 1px solid var(--border);
  position: sticky;
  top: 0;
  z-index: 10;
}
.topbar-context {
  font-size: var(--fs-small);
  color: var(--faint);
}
.topbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
.account {
  font-size: var(--fs-body);
  color: var(--text);
}

/* 内容区：浅灰底，白卡片浮于其上（点评风格） */
.content {
  flex: 1;
  padding: var(--pad);
  overflow: auto;
}
</style>
