<!-- 页面：负责展示与交互逻辑。 -->
<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">配置下载记录</h2>
    </div>

    <div class="page-card">
      <el-table :data="items" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户" width="140" />
        <el-table-column prop="certCn" label="证书CN" min-width="220" />
        <el-table-column prop="createdByAdmin" label="创建管理员" width="140" />
        <el-table-column prop="tokenCreatedAt" label="创建时间" min-width="180" />
        <el-table-column prop="expiresAt" label="过期时间" min-width="180" />
        <el-table-column prop="usedAt" label="使用时间" min-width="180" />
        <el-table-column prop="clientIp" label="客户端IP" width="140" />
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="tagType(row.status)">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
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
import { getDownloadRecords, type DownloadRecordItem } from '../api/download-records'

// 页面加载状态。
const loading = ref(false)
// 列表数据集合。
const items = ref<DownloadRecordItem[]>([])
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
    const data = await getDownloadRecords(page.value, size.value)
    items.value = data.content
    total.value = data.totalElements
  } catch {
    ElMessage.error('加载下载记录失败')
  } finally {
    loading.value = false
  }
}

// 处理分页变化并重新查询。
const onPageChange = (p: number) => {
  page.value = p - 1
  load()
}

// 根据状态返回标签样式。
const tagType = (status: string) => {
  if (status === 'USED') return 'success'
  if (status === 'EXPIRED') return 'warning'
  return 'info'
}

onMounted(load)
</script>
