<script setup>
import { ref, onActivated } from 'vue'
import { useRouter } from 'vue-router'
import { getGoodsList, getSearchHot, getSearchHistory, resolveImage } from '../api'
import { coverClass } from '../utils/cover'
import { CATEGORY_ICONS } from '../utils/category'

const router = useRouter()
const goodsList = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(12)
const keyword = ref('')
const category = ref('')
const sort = ref('')
const priceMin = ref(null)
const priceMax = ref(null)
const condition = ref('')
const hotWords = ref([])
const historyWords = ref([])
const categories = ['数码', '书籍', '生活用品', '服饰', '运动', '其他']
const conditions = ['全新', '九成新', '八成新', '七成新及以下']

async function load() {
  const res = await getGoodsList({
    page: page.value,
    size: size.value,
    keyword: keyword.value,
    category: category.value,
    sort: sort.value,
    priceMin: priceMin.value,
    priceMax: priceMax.value,
    condition: condition.value
  })
  goodsList.value = res.data
  total.value = res.total
}

async function loadHot() {
  try {
    const res = await getSearchHot()
    hotWords.value = res.data || []
  } catch (e) {}
}

async function loadHistory() {
  if (!localStorage.getItem('token')) {
    historyWords.value = []
    return
  }
  try {
    const res = await getSearchHistory()
    historyWords.value = res.data || []
  } catch (e) {}
}

function search() {
  page.value = 1
  load()
  loadHistory()
  loadHot()
}

function searchByWord(w) {
  keyword.value = w
  search()
}

function pickCategory(c) {
  category.value = c
  search()
}

function goDetail(id) {
  router.push(`/goods/${id}`)
}

onActivated(() => {
  load()
  loadHot()
  loadHistory()
})
</script>

<template>
  <div>
    <!-- 搜索卡片 -->
    <div class="search-card">
      <div class="search-row">
        <el-input
          v-model="keyword"
          placeholder="搜索商品标题 / 描述"
          clearable
          size="large"
          @keyup.enter="search"
          class="search-input"
        >
          <template #prefix><span class="icon-search">🔍</span></template>
        </el-input>
        <el-button type="primary" size="large" @click="search">搜索</el-button>
      </div>
      <div class="filter-row">
        <el-select v-model="condition" placeholder="成色" clearable style="width: 130px" @change="search">
          <el-option v-for="c in conditions" :key="c" :label="c" :value="c" />
        </el-select>
        <el-select v-model="sort" placeholder="排序" clearable style="width: 150px" @change="search">
          <el-option label="最新发布" value="" />
          <el-option label="价格从低到高" value="price" />
          <el-option label="价格从高到低" value="price_desc" />
        </el-select>
        <el-input-number v-model="priceMin" :min="0" placeholder="最低价" :controls="false" style="width: 100px" @change="search" />
        <span class="range-sep">—</span>
        <el-input-number v-model="priceMax" :min="0" placeholder="最高价" :controls="false" style="width: 100px" @change="search" />
        <div class="word-chips">
          <template v-if="hotWords.length">
            <span class="word-label">热门</span>
            <el-tag v-for="w in hotWords" :key="'h' + w" class="word-tag" @click="searchByWord(w)">{{ w }}</el-tag>
          </template>
          <template v-if="historyWords.length">
            <span class="word-label">历史</span>
            <el-tag v-for="w in historyWords" :key="'s' + w" type="info" class="word-tag" @click="searchByWord(w)">{{ w }}</el-tag>
          </template>
        </div>
      </div>
      <!-- 分类 chips（点评式分类导航） -->
      <div class="category-chips">
        <span
          class="cat-chip"
          :class="{ on: category === '' }"
          @click="pickCategory('')"
        >全部</span>
        <span
          v-for="c in categories"
          :key="c"
          class="cat-chip"
          :class="{ on: category === c }"
          @click="pickCategory(c)"
        ><span class="chip-icon">{{ CATEGORY_ICONS[c] }}</span>{{ c }}</span>
      </div>
    </div>

    <!-- 商品网格 -->
    <el-row :gutter="16">
      <el-col v-for="g in goodsList" :key="g.id" :span="6" style="margin-bottom: 16px">
        <el-card class="goods-card" :body-style="{ padding: '0' }" @click="goDetail(g.id)">
          <img v-if="g.images" :src="resolveImage(g.images.split(',')[0])" class="cover" />
          <div v-else class="cover cover-ph" :class="coverClass(g.category)">
            <span class="cat-name">{{ g.category }}</span>
            <span class="cat-sub">校园二手</span>
          </div>
          <div class="goods-body">
            <h3 class="goods-title">{{ g.title }}</h3>
            <p class="goods-desc">{{ g.description }}</p>
            <div class="goods-meta">
              <span class="price num">￥{{ g.price }}</span>
              <el-tag v-if="g.isHot === 1" type="danger" size="small" effect="dark">抢购</el-tag>
              <span class="location">{{ g.location }}</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-empty v-if="!goodsList.length" description="暂无商品" />

    <el-pagination
      v-if="total > size"
      v-model:current-page="page"
      :page-size="size"
      :total="total"
      layout="prev, pager, next, total"
      @current-change="load"
      style="margin-top: 8px; justify-content: center"
    />
  </div>
</template>

<style scoped>
/* 搜索卡片：白面圆角 */
.search-card {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
  padding: 16px;
  margin-bottom: 20px;
}
.search-row {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
}
.search-input {
  flex: 1;
  max-width: 420px;
}
.icon-search {
  font-size: 14px;
}
.filter-row {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
}
.range-sep {
  color: var(--faint);
}
.word-chips {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.word-label {
  font-size: 13px;
  color: var(--faint);
}
.word-tag {
  cursor: pointer;
}
.category-chips {
  display: flex;
  gap: 8px;
  margin-top: 12px;
  flex-wrap: wrap;
}
.cat-chip {
  padding: 6px 16px;
  font-size: 13px;
  color: var(--muted);
  background: var(--raised);
  border-radius: 999px;
  cursor: pointer;
  transition: all 0.15s;
}
.cat-chip:hover {
  color: var(--brand);
}
.cat-chip.on {
  color: var(--brand);
  font-weight: 600;
  background: var(--brand-soft);
}
.chip-icon {
  margin-right: 5px;
}

/* 商品卡片 */
.cover {
  width: 100%;
  height: 150px;
  object-fit: cover;
  border-radius: var(--radius-card) var(--radius-card) 0 0;
}
.cover-ph {
  height: 150px;
  border-radius: var(--radius-card) var(--radius-card) 0 0;
}
.goods-body {
  padding: 12px 14px 14px;
}
.goods-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.goods-desc {
  color: var(--faint);
  font-size: 13px;
  height: 38px;
  overflow: hidden;
  margin-bottom: 12px;
  line-height: 1.5;
}
.goods-meta {
  display: flex;
  align-items: center;
  gap: 8px;
}
.price {
  font-size: 20px;
}
.location {
  color: var(--faint);
  font-size: 12px;
  margin-left: auto;
}
</style>
