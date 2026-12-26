<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getMyOrders, updateOrderStatus, createReview } from '../api'

const orders = ref([])
const role = ref('buyer')
const busy = ref(false)
const page = ref(1)
const size = ref(20)
const total = ref(0)
let requestId = 0
const statusMap = { 1: '已拍', 2: '面交中', 3: '已完成', 4: '已取消' }
const statusType = { 1: 'warning', 2: 'primary', 3: 'success', 4: 'info' }

const reviewDialog = ref(false)
const reviewForm = ref({ orderId: null, score: 5, content: '' })

async function load() {
  const current = ++requestId
  busy.value = true
  try {
    const res = await getMyOrders(role.value === 'seller', page.value, size.value)
    if (current === requestId) {
      orders.value = res.data || []
      total.value = res.total || 0
    }
  } finally {
    if (current === requestId) busy.value = false
  }
}

function switchRole() {
  orders.value = []
  page.value = 1
  load()
}

async function changeStatus(order, status) {
  if (busy.value) return
  busy.value = true
  try {
    await updateOrderStatus(order.id, status)
    ElMessage.success('状态已更新')
  } finally {
    await load()
  }
}

function openReview(order) {
  reviewForm.value = { orderId: order.id, score: 5, content: '' }
  reviewDialog.value = true
}

async function submitReview() {
  await createReview(reviewForm.value)
  ElMessage.success('评价成功')
  reviewDialog.value = false
  load()
}

onMounted(load)
</script>

<template>
  <div>
    <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 20px">
      <h1>我的订单</h1>
      <el-button :loading="busy" @click="load">刷新订单</el-button>
    </div>
    <el-tabs v-model="role" @tab-change="switchRole">
      <el-tab-pane label="我买到的" name="buyer" />
      <el-tab-pane label="我卖出的" name="seller" />
    </el-tabs>
    <el-table v-loading="busy" :data="orders" border empty-text="暂无订单">
      <el-table-column prop="orderNo" label="订单号" width="190" />
      <el-table-column prop="goodsTitle" label="商品" />
      <el-table-column prop="price" label="价格" width="120">
        <template #default="{ row }">￥{{ row.price }}</template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="statusType[row.status]">{{ statusMap[row.status] }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="下单时间" />
      <el-table-column label="操作" width="240">
        <template #default="{ row }">
          <el-button v-if="role === 'seller' && row.status === 1" size="small" type="primary" @click="changeStatus(row, 2)">
            确认面交
          </el-button>
          <el-button v-if="role === 'buyer' && row.status === 2" size="small" type="success" @click="changeStatus(row, 3)">
            完成交易
          </el-button>
          <el-button v-if="row.status === 1" size="small" @click="changeStatus(row, 4)">取消</el-button>
          <el-button v-if="row.status === 3" size="small" type="warning" @click="openReview(row)">评价</el-button>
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

    <el-dialog v-model="reviewDialog" title="评价订单" width="420px">
      <el-form label-width="60px">
        <el-form-item label="评分">
          <el-rate v-model="reviewForm.score" />
        </el-form-item>
        <el-form-item label="评价">
          <el-input v-model="reviewForm.content" type="textarea" :rows="3" placeholder="说说交易体验..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialog = false">取消</el-button>
        <el-button type="primary" @click="submitReview">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>
