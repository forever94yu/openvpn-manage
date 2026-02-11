<!-- 页面：负责展示与交互逻辑。 -->
<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">系统审计日志</h2>
    </div>

    <div class="page-card">
      <el-table :data="items" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="actor" label="操作者" width="140" />
        <el-table-column prop="action" label="动作" width="180" />
        <el-table-column prop="targetType" label="目标类型" width="150" />
        <el-table-column prop="targetId" label="目标ID" width="100" />
        <el-table-column prop="ip" label="IP" width="150" />
        <el-table-column prop="result" label="结果" width="100" />
        <el-table-column prop="createdAt" label="时间" min-width="200" />
      </el-table>

      <div style="margin-top: 16px; display: flex; justify-content: flex-end">
        <el-pagination
          background
          layout="prev, pager, next, total"
          :total="total"
          :page-size="size"
          :current-page="page + 1"
          @current-change="onPageChange"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getAuditLogs } from '../api/audit'
import type { AuditItem } from '../api/types'

// 页面加载状态。
const loading = ref(false)
// 列表数据集合。
const items = ref<AuditItem[]>([])
// 列表总条数。
const total = ref(0)
// 当前页码。
const page = ref(0)
// 每页条数。
const size = ref(20)

// 加载并刷新页面数据。
const load = async () => {
  loading.value = true
  try {
    const data = await getAuditLogs(page.value, size.value)
    items.value = data.content
    total.value = data.totalElements
  } catch {
    ElMessage.error('加载审计日志失败')
  } finally {
    loading.value = false
  }
}

// 处理分页变化并重新查询。
const onPageChange = (p: number) => {
  page.value = p - 1
  load()
}

onMounted(load)
</script>
