<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMe, getUserDetail, getMyGoods, offlineGoods, resolveImage } from '../api'
import { coverClass } from '../utils/cover'

const router = useRouter()
const user = ref(null)
const goodsList = ref([])
const loading = ref(false)

const statusMap = { 1: '在售', 2: '已售', 3: '已下架' }
const statusType = { 1: 'success', 2: 'warning', 3: 'info' }

async function load() {
  loading.value = true
  try {
    const me = await getMe()
    const id = me.data && me.data.id
    if (!id) {
      router.push('/login')
      return
    }
    const [u, g] = await Promise.all([getUserDetail(id), getMyGoods()])
    user.value = u.data
    goodsList.value = g.data || []
  } finally {
    loading.value = false
  }
}

async function handleOffline(goods) {
  try {
    await ElMessageBox.confirm(
      `确定取消发布「${goods.title}」吗？商品信息会保留，之后可重新上架。`,
      '取消发布',
      { type: 'warning', confirmButtonText: '确认下架', cancelButtonText: '再想想' }
    )
  } catch (e) {
    return
  }
  await offlineGoods(goods.id)
  ElMessage.success('已取消发布')
  load()
}

function goDetail(id) {
  router.push(`/goods/${id}`)
}

onMounted(load)
</script>

<template>
  <div v-loading="loading">
    <!-- 用户信息 -->
    <el-card style="margin-bottom: 20px">
      <div class="head">
        <div class="avatar">{{ (user?.nickname || '?').charAt(0) }}</div>
        <div class="info">
          <h2>{{ user?.nickname || '加载中...' }}</h2>
          <p class="sub">{{ user?.school || '未知学院' }}</p>
          <div class="meta-line">
            <el-tag size="small" type="info">积分 {{ user?.credit || 0 }}</el-tag>
            <span v-if="user?.reviewCount" class="rating-text">
              信誉 {{ Number(user.rating).toFixed(1) }} · 好评率 {{ user.positiveRate }}%
            </span>
            <span v-else class="rating-text">暂无评价</span>
          </div>
        </div>
        <el-button type="primary" @click="router.push('/publish')">发布新商品</el-button>
      </div>
    </el-card>

    <!-- 我的商品 -->
    <el-card>
      <h3 style="margin-bottom: 16px">我的商品（{{ goodsList.length }}）</h3>
      <el-empty v-if="!goodsList.length" description="还没有发布过商品，点右上角发布一件吧" />
      <div v-for="g in goodsList" :key="g.id" class="goods-item">
        <img
          v-if="g.images"
          :src="resolveImage(g.images.split(',')[0])"
          class="cover"
          @click="goDetail(g.id)"
        />
        <div v-else class="cover cover-ph" :class="coverClass(g.category)" @click="goDetail(g.id)">
          <span class="cat-name">{{ g.category }}</span>
        </div>
        <div class="goods-info">
          <h4 class="t">{{ g.title }}</h4>
          <p class="desc">{{ g.conditionDesc }} · {{ g.location }}</p>
          <div class="gm">
            <span class="price num">￥{{ g.price }}</span>
            <el-tag size="small" :type="statusType[g.status]">{{ statusMap[g.status] || '未知' }}</el-tag>
          </div>
        </div>
        <div class="goods-actions">
          <el-button v-if="g.status === 1" size="small" type="danger" plain @click="handleOffline(g)">
            取消发布
          </el-button>
          <el-button size="small" @click="goDetail(g.id)">查看</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.head {
  display: flex;
  align-items: center;
  gap: 16px;
}
.avatar {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: var(--accent);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
  flex: none;
}
.info {
  flex: 1;
}
.sub {
  color: var(--faint);
  font-size: 13px;
  margin: 4px 0 10px;
}
.meta-line {
  display: flex;
  align-items: center;
  gap: 12px;
}
.rating-text {
  color: var(--muted);
  font-size: 13px;
}
.goods-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px 0;
  border-bottom: 1px solid var(--rule);
}
.goods-item:last-child {
  border-bottom: none;
}
.cover {
  width: 80px;
  height: 80px;
  object-fit: cover;
  border-radius: 8px;
  cursor: pointer;
  flex: none;
}
.cover-ph {
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #c0c4cc;
}
.cat-name {
  font-size: 12px;
}
.goods-info {
  flex: 1;
  min-width: 0;
}
.t {
  font-size: 15px;
  margin: 0 0 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.desc {
  color: var(--faint);
  font-size: 13px;
  margin: 0 0 6px;
}
.gm {
  display: flex;
  align-items: center;
  gap: 10px;
}
.price {
  font-size: 16px;
  font-weight: 700;
}
.goods-actions {
  display: flex;
  gap: 8px;
  flex: none;
}
</style>
