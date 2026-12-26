<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMessages, readMessage } from '../api'

const router = useRouter()
const list = ref([])
const onlyUnread = ref(0)
const page = ref(1)
const size = ref(20)
const total = ref(0)
const typeMap = { 1: '下单', 2: '评论', 3: '关注', 4: '评价' }
const typeTag = { 1: 'primary', 2: 'info', 3: 'success', 4: 'warning' }

async function load() {
  const res = await getMessages(onlyUnread.value, page.value, size.value)
  list.value = res.data || []
  total.value = res.total || 0
}

// 按消息类型跳转到对应目标
function goTarget(msg) {
  if (!msg) return
  if ((msg.type === 1 || msg.type === 2) && msg.goodsId) {
    // 下单 / 评论 → 商品详情
    router.push(`/goods/${msg.goodsId}`)
  } else if (msg.type === 3 && msg.fromUserId) {
    // 关注 → 对方主页
    router.push(`/user/${msg.fromUserId}`)
  } else if (msg.type === 4) {
    // 评价 → 优先商品，否则对方主页
    if (msg.goodsId) router.push(`/goods/${msg.goodsId}`)
    else if (msg.fromUserId) router.push(`/user/${msg.fromUserId}`)
  }
}

async function handleClick(msg) {
  if (msg.isRead !== 1) {
    try { await readMessage(msg.id) } catch (e) {}
  }
  goTarget(msg)
}

onMounted(load)
</script>

<template>
  <div>
    <h1 style="margin-bottom: 20px">消息通知</h1>
    <div style="margin-bottom: 16px">
      <el-switch
        v-model="onlyUnread"
        :active-value="1"
        :inactive-value="0"
        active-text="仅看未读"
        inactive-text="全部"
        @change="page = 1; load()"
      />
    </div>
    <el-table :data="list" border @row-click="handleClick" style="cursor: pointer">
      <el-table-column label="类型" width="100">
        <template #default="{ row }">
          <el-tag :type="typeTag[row.type]">{{ typeMap[row.type] || '消息' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="content" label="内容" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.isRead === 1" type="info">已读</el-tag>
          <el-tag v-else type="danger">未读</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="时间" width="180" />
      <el-table-column label="操作" width="90" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click.stop="handleClick(row)">查看</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-model:current-page="page"
      :page-size="size"
      :total="total"
      layout="prev, pager, next, total"
      style="margin-top: 16px; justify-content: flex-end"
      @current-change="load"
    />
    <el-empty v-if="!list.length" description="暂无消息" />
  </div>
</template>
