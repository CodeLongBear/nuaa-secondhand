<script setup>
import { ref, onActivated } from 'vue'
import { useRouter } from 'vue-router'
import { getNearby, resolveImage } from '../api'
import { coverClass } from '../utils/cover'

const router = useRouter()
const goodsList = ref([])
const longitude = ref(118.79)
const latitude = ref(31.9388)
const radius = ref(10)
const page = ref(1)
const size = ref(20)
const total = ref(0)

async function load() {
  const res = await getNearby({
    longitude: longitude.value,
    latitude: latitude.value,
    radius: radius.value,
    page: page.value,
    size: size.value
  })
  goodsList.value = res.data || []
  total.value = res.total || 0
}

function search() {
  page.value = 1
  load()
}

onActivated(load)
</script>

<template>
  <div>
    <h1 style="margin-bottom: 20px">附近好物</h1>
    <div class="search-bar">
      <span>经度</span>
      <el-input-number v-model="longitude" :precision="4" :step="0.01" />
      <span>纬度</span>
      <el-input-number v-model="latitude" :precision="4" :step="0.01" />
      <span>半径</span>
      <el-input-number v-model="radius" :min="1" :max="50" />
      <span>公里</span>
      <el-button type="primary" @click="search">查询</el-button>
    </div>
    <el-row :gutter="16">
      <el-col v-for="g in goodsList" :key="g.id" :span="6" style="margin-bottom: 16px">
        <el-card style="cursor: pointer" @click="router.push(`/goods/${g.id}`)">
          <img v-if="g.images" :src="resolveImage(g.images.split(',')[0])" class="cover" />
          <div v-else class="cover cover-ph" :class="coverClass(g.category)">
            <span class="cat-name">{{ g.category }}</span>
            <span class="cat-sub">校园二手</span>
          </div>
          <h3>{{ g.title }}</h3>
          <p class="desc">{{ g.location }}</p>
          <span class="price num">￥{{ g.price }}</span>
        </el-card>
      </el-col>
    </el-row>
    <el-pagination
      v-model:current-page="page"
      :page-size="size"
      :total="total"
      layout="prev, pager, next, total"
      style="margin-top: 16px; justify-content: flex-end"
      @current-change="load"
    />
    <el-empty v-if="!goodsList.length" description="附近暂无商品" />
  </div>
</template>

<style scoped>
.search-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}
.cover {
  width: 100%;
  height: 130px;
  object-fit: cover;
  border-radius: 8px;
  margin-bottom: 8px;
}
.desc {
  color: var(--faint);
  font-size: 13px;
  margin: 8px 0;
}
.price {
  color: var(--price);
  font-weight: 700;
}
</style>
