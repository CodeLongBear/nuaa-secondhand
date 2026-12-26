<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { sign, getSignCount, getMe } from '../api'

const count = ref(0)
const reward = ref(0)

async function load() {
  const res = await getSignCount()
  count.value = res.data
  try {
    const me = await getMe()
    reward.value = me.data?.reward || 0
  } catch (e) {}
}

async function handleSign() {
  const res = await sign()
  if (res.data === 1) {
    ElMessage.success('签到成功')
  } else {
    ElMessage.info('今日已签')
  }
  load()
}

onMounted(load)
</script>

<template>
  <div class="sign-wrap">
    <h1 style="margin-bottom: 28px">每日签到</h1>
    <p class="count num">{{ count }} <span class="unit">天</span></p>
    <p class="hint">已连续签到</p>
    <div class="reward-box">
      <span class="reward-label">当前奖励金</span>
      <span class="reward-value num">￥{{ reward }}</span>
      <span class="reward-hint">购买商品时可抵扣</span>
    </div>
    <el-button type="primary" size="large" @click="handleSign">立即签到</el-button>
  </div>
</template>

<style scoped>
.sign-wrap {
  max-width: 420px;
  margin: 40px auto;
  text-align: center;
}
.count {
  font-size: 32px;
  font-weight: 600;
  color: var(--accent);
  margin-bottom: 4px;
}
.unit {
  font-size: 16px;
  font-weight: 400;
  color: var(--muted);
}
.hint {
  color: var(--muted);
  margin-bottom: 24px;
}
.reward-box {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-bottom: 24px;
  padding: 14px;
  background: var(--brand-soft);
  border-radius: var(--radius-card);
}
.reward-label {
  color: var(--muted);
  font-size: 14px;
}
.reward-value {
  font-size: 22px;
  font-weight: 700;
  color: var(--brand);
}
.reward-hint {
  color: var(--faint);
  font-size: 12px;
}
</style>
