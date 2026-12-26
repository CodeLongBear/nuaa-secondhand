<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getUserDetail, getUserGoods, getUserReviews, isFollow, follow, resolveImage } from '../api'
import { coverClass } from '../utils/cover'

const route = useRoute()
const router = useRouter()
const user = ref(null)
const goodsList = ref([])
const followed = ref(false)
const reviews = ref([])
const goodsPage = ref(1)
const reviewsPage = ref(1)
const size = ref(20)
const goodsTotal = ref(0)
const reviewsTotal = ref(0)

async function load() {
  const id = route.params.id
  const [u, g, f, r] = await Promise.all([
    getUserDetail(id),
    getUserGoods(id, goodsPage.value, size.value),
    isFollow(id),
    getUserReviews(id, reviewsPage.value, size.value)
  ])
  user.value = u.data
  goodsList.value = g.data || []
  goodsTotal.value = g.total || 0
  followed.value = !!f.data
  reviews.value = r.data || []
  reviewsTotal.value = r.total || 0
}

async function toggleFollow() {
  await follow(user.value.id, !followed.value)
  ElMessage.success(followed.value ? '已取消关注' : '已关注')
  followed.value = !followed.value
}

function goDetail(id) {
  router.push(`/goods/${id}`)
}

onMounted(load)
// 切换到别的用户主页时重新加载
watch(() => route.params.id, load)
</script>

<template>
  <div v-if="user">
    <el-card style="margin-bottom: 20px">
      <div class="head">
        <div class="avatar">{{ (user.nickname || '?').charAt(0) }}</div>
        <div class="info">
          <h2>{{ user.nickname }}</h2>
          <p class="sub">{{ user.school || '未知学院' }}</p>
          <div class="rating-line">
            <el-rate :model-value="Number(user.rating || 0)" disabled allow-half size="small" />
            <span class="rating-score">{{ user.reviewCount ? Number(user.rating).toFixed(1) : '暂无评分' }}</span>
            <span class="rating-count" v-if="user.reviewCount">{{ user.reviewCount }} 条评价 · 好评率 {{ user.positiveRate }}%</span>
          </div>
        </div>
        <el-button :type="followed ? 'default' : 'primary'" @click="toggleFollow">
          {{ followed ? '已关注' : '关注 TA' }}
        </el-button>
      </div>
    </el-card>

    <el-card style="margin-bottom: 20px">
      <h3 style="margin-bottom: 16px">收到的评价</h3>
      <el-empty v-if="!reviews.length" description="暂无评价" />
      <div v-for="r in reviews" :key="r.id" class="review-item">
        <div class="review-head">
          <span class="review-name">{{ r.reviewerName }}</span>
          <el-rate :model-value="r.score" disabled size="small" />
          <span class="review-time">{{ r.createTime }}</span>
        </div>
        <div class="review-content">{{ r.content || '（无文字评价）' }}</div>
      </div>
      <el-pagination
        v-model:current-page="reviewsPage"
        :page-size="size"
        :total="reviewsTotal"
        layout="prev, pager, next, total"
        style="margin-top: 12px; justify-content: flex-end"
        @current-change="load"
      />
    </el-card>

    <h3 style="margin-bottom: 16px">TA 的在售商品</h3>
    <el-row :gutter="16">
      <el-col v-for="g in goodsList" :key="g.id" :span="6" style="margin-bottom: 16px">
        <el-card class="goods-card" @click="goDetail(g.id)">
          <img v-if="g.images" :src="resolveImage(g.images.split(',')[0])" class="cover" />
          <div v-else class="cover cover-ph" :class="coverClass(g.category)">
            <span class="cat-name">{{ g.category }}</span>
            <span class="cat-sub">校园二手</span>
          </div>
          <h4 class="t">{{ g.title }}</h4>
          <div class="gm">
            <span class="price num">￥{{ g.price }}</span>
            <el-tag size="small" type="info">{{ g.category }}</el-tag>
          </div>
        </el-card>
      </el-col>
    </el-row>
    <el-pagination
      v-model:current-page="goodsPage"
      :page-size="size"
      :total="goodsTotal"
      layout="prev, pager, next, total"
      style="margin-top: 16px; justify-content: flex-end"
      @current-change="load"
    />
    <el-empty v-if="!goodsList.length" description="TA 还没有在售商品" />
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
  margin-top: 4px;
}
.rating-line {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
}
.rating-score {
  color: var(--rating);
  font-weight: 600;
  font-size: 14px;
}
.rating-count {
  color: var(--faint);
  font-size: 13px;
}
.review-item {
  padding: 12px 0;
  border-bottom: 1px solid var(--rule);
}
.review-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 4px;
}
.review-name {
  font-weight: 600;
  color: var(--text);
  font-size: 14px;
}
.review-time {
  margin-left: auto;
  font-size: 12px;
  color: var(--faint);
}
.review-content {
  color: var(--muted);
  font-size: 14px;
}
.cover {
  width: 100%;
  height: 130px;
  object-fit: cover;
  border-radius: 8px;
  margin-bottom: 8px;
}
.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #c0c4cc;
  background: #f5f7fa;
}
.goods-card {
  cursor: pointer;
  height: 100%;
}
.t {
  font-size: 14px;
  margin: 0 0 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.gm {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.price {
  font-size: 17px;
  font-weight: 700;
}
</style>
