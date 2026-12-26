<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getGoodsDetail, createOrder, seckill, addFavorite, removeFavorite, isFavorite,
  getComments, addComment, getGoodsUv, getMe, offlineGoods, resolveImage, BASE_URL,
  follow, isFollow
} from '../api'
import { coverClass } from '../utils/cover'

const route = useRoute()
const router = useRouter()

const goods = ref(null)
const images = ref([])
const favorited = ref(false)
const sellerFollowed = ref(false)
const uv = ref(0)
const comments = ref([])
const commentText = ref('')
const consulting = ref(false)
const question = ref('')
const answer = ref('')
const currentUserId = ref(null)
const reward = ref(0)

const isSeller = computed(() => goods.value && currentUserId.value && goods.value.sellerId === currentUserId.value)

const discountPrice = computed(() => {
  if (!goods.value || !reward.value) return null
  const price = Number(goods.value.price)
  const discount = Math.min(reward.value, Math.floor(price))
  if (discount <= 0) return null
  return (price - discount).toFixed(2)
})

async function load() {
  const res = await getGoodsDetail(route.params.id)
  goods.value = res.data
  images.value = (res.data.images || '').split(',').filter(Boolean).map(resolveImage)
  if (!localStorage.getItem('token')) return
  loadCurrentUser()
  loadUv()
  loadComments()
  loadFavorite()
  loadSellerFollow()
}

async function loadCurrentUser() {
  try {
    const res = await getMe()
    currentUserId.value = res.data?.id
    reward.value = res.data?.reward || 0
  } catch (e) {}
}

async function loadUv() {
  try {
    const res = await getGoodsUv(route.params.id)
    uv.value = res.data
  } catch (e) {}
}

async function loadFavorite() {
  try {
    const res = await isFavorite(route.params.id)
    favorited.value = !!res.data
  } catch (e) {}
}

async function loadSellerFollow() {
  try {
    if (goods.value?.sellerId) {
      const res = await isFollow(goods.value.sellerId)
      sellerFollowed.value = !!res.data
    }
  } catch (e) {}
}

async function toggleFollowSeller() {
  if (!goods.value?.sellerId) return
  await follow(goods.value.sellerId, !sellerFollowed.value)
  ElMessage.success(sellerFollowed.value ? '已取消关注' : '已关注卖家')
  sellerFollowed.value = !sellerFollowed.value
}

async function loadComments() {
  try {
    const res = await getComments(route.params.id)
    comments.value = res.data || []
  } catch (e) {}
}

const purchasing = ref(false)

async function handleBuy() {
  if (purchasing.value) return
  purchasing.value = true
  try {
    const purchase = goods.value.isHot === 1 ? seckill : createOrder
    await purchase(goods.value.id)
    ElMessage.success('下单成功')
    await router.push('/orders')
  } finally {
    purchasing.value = false
  }
}

async function toggleFavorite() {
  if (favorited.value) {
    await removeFavorite(goods.value.id)
    ElMessage.success('已取消收藏')
  } else {
    await addFavorite(goods.value.id)
    ElMessage.success('已收藏')
  }
  favorited.value = !favorited.value
}

async function submitComment() {
  if (!commentText.value.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }
  await addComment({ goodsId: goods.value.id, parentId: 0, content: commentText.value })
  ElMessage.success('评论成功')
  commentText.value = ''
  loadComments()
}

async function handleConsult() {
  if (!question.value) {
    ElMessage.warning('请输入你想咨询的问题')
    return
  }
  consulting.value = true
  answer.value = ''
  try {
    const url = `${BASE_URL}/agent/consult/stream/${goods.value.id}?question=${encodeURIComponent(question.value)}`
    const resp = await fetch(url, { headers: { authorization: localStorage.getItem('token') || '' } })
    if (!resp.ok || !resp.body) {
      answer.value = 'AI 服务暂不可用，请稍后再试'
      return
    }
    const reader = resp.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop()
      for (const line of lines) {
        if (line.startsWith('data:')) {
          const data = line.slice(5).trim()
          if (data && data !== '[DONE]') answer.value += data
        }
      }
    }
  } catch (e) {
    answer.value = 'AI 服务暂不可用，请稍后再试'
  } finally {
    consulting.value = false
  }
}

async function handleDelete() {
  await ElMessageBox.confirm('确定下架该商品吗？下架后商品信息保留，可从「我的」重新查看。', '提示', { type: 'warning' })
  await offlineGoods(goods.value.id)
  ElMessage.success('已下架')
  router.push('/home')
}

function goBack() {
  // 回到来源页（首页/附近好物等）；若无历史则回首页
  if (window.history.state && window.history.state.back) {
    router.back()
  } else {
    router.push('/home')
  }
}

onMounted(load)
</script>

<template>
  <div v-if="goods" class="detail">
    <div class="detail-head">
      <el-button round @click="goBack">← 返回</el-button>
    </div>
    <!-- 主卡片 -->
    <el-card :body-style="{ padding: '24px' }">
      <div v-if="images.length" class="gallery">
        <el-image
          v-for="(img, i) in images"
          :key="i"
          :src="img"
          :preview-src-list="images"
          :initial-index="i"
          fit="cover"
          class="gallery-img"
          preview-teleported
        />
      </div>
      <div v-else class="gallery cover-ph" :class="coverClass(goods.category)">
        <span class="cat-name">{{ goods.category }}</span>
        <span class="cat-sub">校园二手</span>
      </div>

      <div class="title-row">
        <h2>{{ goods.title }}</h2>
        <el-tag v-if="goods.isHot === 1" type="danger" effect="dark">限时抢购</el-tag>
      </div>

      <div class="price-row">
        <span class="price price-lg num">￥{{ goods.price }}</span>
        <span v-if="discountPrice" class="discount-price num">抵扣后 ￥{{ discountPrice }}</span>
        <span class="price-suffix">可小刀，面交优先</span>
      </div>

      <div class="info-grid">
        <div class="info-item"><span class="label">分类</span><span class="val">{{ goods.category }}</span></div>
        <div class="info-item"><span class="label">成色</span><span class="val">{{ goods.conditionDesc || '未说明' }}</span></div>
        <div class="info-item"><span class="label">位置</span><span class="val">{{ goods.location }}</span></div>
        <div class="info-item"><span class="label">库存</span><span class="val">{{ goods.stock }}</span></div>
        <div class="info-item"><span class="label">浏览量</span><span class="val">{{ goods.viewCount }}</span></div>
        <div class="info-item"><span class="label">UV 浏览</span><span class="val">{{ uv }}</span></div>
      </div>

      <el-divider />

      <div class="desc-title">商品描述</div>
      <p class="desc">{{ goods.description }}</p>

      <div class="actions">
        <el-button v-if="!isSeller" :type="goods.isHot === 1 ? 'danger' : 'primary'" size="large" round
          :loading="purchasing" :disabled="goods.status !== 1 || goods.stock < 1" @click="handleBuy">
          {{ goods.status !== 1 || goods.stock < 1 ? '暂不可购' : goods.isHot === 1 ? '抢购' : '立即购买' }}
        </el-button>
        <el-button size="large" round :type="favorited ? 'warning' : 'default'" @click="toggleFavorite">
          {{ favorited ? '已收藏' : '收藏' }}
        </el-button>
        <el-button v-if="!isSeller" size="large" round :type="sellerFollowed ? 'default' : 'primary'" plain @click="toggleFollowSeller">
          {{ sellerFollowed ? '已关注卖家' : '关注卖家' }}
        </el-button>
        <el-button v-if="isSeller" size="large" round type="info" @click="handleDelete">下架商品</el-button>
      </div>
    </el-card>

    <!-- 评论区 -->
    <el-card style="margin-top: 20px" :body-style="{ padding: '24px' }">
      <h3 style="margin-bottom: 16px">评论区</h3>
      <div class="comment-input">
        <el-input v-model="commentText" placeholder="说点什么..." @keyup.enter="submitComment" />
        <el-button type="primary" @click="submitComment">发表</el-button>
      </div>
      <el-empty v-if="!comments.length" description="暂无评论" />
      <div v-for="c in comments" :key="c.id" class="comment-item">
        <div class="avatar">{{ (c.nickname || '友')[0] }}</div>
        <div class="comment-main">
          <div class="comment-head">
            <span class="comment-user">{{ c.nickname }}</span>
            <span class="comment-time">{{ c.createTime }}</span>
          </div>
          <div class="comment-content">{{ c.content }}</div>
        </div>
      </div>
    </el-card>

    <!-- AI 议价助手 -->
    <el-card style="margin-top: 20px" :body-style="{ padding: '24px' }">
      <h3 style="margin-bottom: 8px">AI 议价助手</h3>
      <p class="tip">问问 AI：这个价格值不值得买？（流式输出）</p>
      <div class="consult-row">
        <el-input v-model="question" placeholder="例如：这台 iPad 卖 1800 值吗？" @keyup.enter="handleConsult" />
        <el-button type="primary" :loading="consulting" @click="handleConsult">咨询</el-button>
      </div>
      <el-alert v-if="answer" :title="answer" type="success" :closable="false" style="margin-top: 16px; white-space: pre-wrap" />
    </el-card>
  </div>
</template>

<style scoped>
.detail {
  width: 100%;
}
.detail-head {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}
.gallery {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
  flex-wrap: wrap;
  border-radius: var(--radius-card);
  overflow: hidden;
  height: 220px;
  align-items: center;
  justify-content: center;
}
.gallery-img {
  width: 220px;
  height: 220px;
  border-radius: var(--radius-card);
  cursor: zoom-in;
}
.title-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}
.price-row {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 20px;
}
.price-suffix {
  color: var(--faint);
  font-size: 13px;
}
.discount-price {
  color: var(--brand);
  font-size: 15px;
  font-weight: 600;
}
.info-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
  margin-bottom: 8px;
}
.info-item {
  display: flex;
  align-items: center;
  gap: 8px;
}
.label {
  color: var(--faint);
  font-size: 13px;
  flex: none;
}
.val {
  color: var(--text);
  font-weight: 500;
}
.desc-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 8px;
}
.desc {
  color: var(--muted);
  margin-bottom: 24px;
  white-space: pre-wrap;
}
.actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}
.tip {
  color: var(--faint);
  font-size: 13px;
  margin-bottom: 12px;
}
.consult-row {
  display: flex;
  gap: 12px;
}
.comment-input {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}
.comment-item {
  display: flex;
  gap: 12px;
  padding: 14px 0;
  border-bottom: 1px solid var(--rule);
}
.avatar {
  width: 36px;
  height: 36px;
  flex: none;
  border-radius: 50%;
  background: var(--brand-soft);
  color: var(--brand);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  font-size: 15px;
}
.comment-main {
  flex: 1;
}
.comment-head {
  display: flex;
  justify-content: space-between;
  margin-bottom: 4px;
}
.comment-user {
  font-weight: 600;
  color: var(--text);
  font-size: 14px;
}
.comment-time {
  font-size: 12px;
  color: var(--faint);
}
.comment-content {
  color: var(--muted);
  font-size: 14px;
}
</style>
