<!-- 页面：负责展示与交互逻辑。 -->
<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">仪表盘</h2>
    </div>

    <el-row :gutter="16">
      <el-col :span="6" v-for="item in cards" :key="item.label">
        <div class="page-card metric">
          <div class="metric-label">{{ item.label }}</div>
          <div class="metric-value">{{ item.value }}</div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getDashboardSummary } from '../api/dashboard'
import type { DashboardSummary } from '../api/types'

// 页面状态数据。
const summary = ref<DashboardSummary>({
  totalUsers: 0,
  activeUsers: 0,
  expiresIn7Days: 0,
  expiresIn30Days: 0,
  todayRotationTasks: 0
})

// 组装首页统计卡片数据。
const cards = computed(() => [
  { label: '总用户数', value: summary.value.totalUsers },
  { label: '活跃用户', value: summary.value.activeUsers },
  { label: '7天内到期', value: summary.value.expiresIn7Days },
  { label: '今日轮换任务', value: summary.value.todayRotationTasks }
])

onMounted(async () => {
  try {
    summary.value = await getDashboardSummary()
  } catch {
    ElMessage.error('加载仪表盘失败')
  }
})
</script>

<style scoped>
.metric {
  text-align: center;
}

.metric-label {
  color: #86868b;
  margin-bottom: 8px;
}

.metric-value {
  font-size: 34px;
  font-weight: 600;
  color: #1d1d1f;
}
</style>
