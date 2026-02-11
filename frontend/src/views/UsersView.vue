<!-- 页面：负责展示与交互逻辑。 -->
<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">用户管理</h2>
      <el-space>
        <el-input v-model="query.keyword" placeholder="搜索用户名" style="width: 220px" clearable @keyup.enter="load" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 150px">
          <el-option label="ACTIVE" value="ACTIVE" />
          <el-option label="EXPIRED" value="EXPIRED" />
          <el-option label="REVOKED" value="REVOKED" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
      </el-space>
    </div>

    <div class="page-card">
      <el-table :data="users" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户名" width="160" />
        <el-table-column prop="displayName" label="显示名" width="180" />
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="expiresAt" label="到期时间" min-width="200" />
        <el-table-column prop="rotationDay" label="轮换日" width="100" />
        <el-table-column label="操作" width="340">
          <template #default="{ row }">
            <el-space>
              <el-button size="small" @click="openEdit(row)">编辑</el-button>
              <el-button size="small" type="warning" @click="doRotate(row.id)">轮换</el-button>
              <el-button size="small" type="danger" @click="doRevoke(row.id)">吊销</el-button>
              <el-button size="small" type="danger" plain @click="doDelete(row.id, row.username)">删除</el-button>
              <el-button size="small" type="success" @click="makeToken(row.id, row.username)">下载配置</el-button>
            </el-space>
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

    <el-dialog v-model="editDialog" title="编辑用户" width="520px">
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="到期时间">
          <el-date-picker
            v-model="editForm.expiresAt"
            type="datetime"
            value-format="x"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="editForm.status" style="width: 100%">
            <el-option label="ACTIVE" value="ACTIVE" />
            <el-option label="EXPIRED" value="EXPIRED" />
            <el-option label="REVOKED" value="REVOKED" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="editForm.remark" type="textarea" :rows="3" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialog = false">取消</el-button>
        <el-button type="primary" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createDownloadToken, deleteUser, getUsers, revokeUser, rotateUser, updateUser } from '../api/users'
import type { UserItem, UserStatus } from '../api/types'

// 页面加载状态。
const loading = ref(false)
// 用户列表数据。
const users = ref<UserItem[]>([])
// 列表总条数。
const total = ref(0)
// 当前页码。
const page = ref(0)
// 每页条数。
const size = ref(10)

// 查询筛选条件。
const query = reactive<{ keyword: string; status?: UserStatus }>({
  keyword: '',
  status: undefined
})

// 编辑弹窗显示状态。
const editDialog = ref(false)
// 当前操作记录标识。
const currentId = ref<number | null>(null)
// 编辑表单数据。
const editForm = reactive<{ expiresAt?: string; status?: UserStatus; remark?: string }>({})

// 把时间文本转换为毫秒值字符串。
const toEpochMsString = (iso?: string): string | undefined => {
  if (!iso) return undefined
  const ms = Date.parse(iso)
  if (Number.isNaN(ms)) return undefined
  return String(ms)
}

// 把毫秒值转换为统一时间文本。
const toIsoUtc = (epochMs?: string): string | undefined => {
  if (!epochMs) return undefined
  const ms = Number(epochMs)
  if (Number.isNaN(ms)) return undefined
  return new Date(ms).toISOString()
}

// 加载并刷新页面数据。
const load = async () => {
  loading.value = true
  try {
    const data = await getUsers({
      page: page.value,
      size: size.value,
      keyword: query.keyword,
      status: query.status
    })
    users.value = data.content
    total.value = data.totalElements
  } catch {
    ElMessage.error('加载用户失败')
  } finally {
    loading.value = false
  }
}

// 处理分页变化并重新查询。
const onPageChange = (p: number) => {
  page.value = p - 1
  load()
}

// 打开编辑弹窗并回填表单。
const openEdit = (row: UserItem) => {
  currentId.value = row.id
  editForm.expiresAt = toEpochMsString(row.expiresAt)
  editForm.status = row.status
  editForm.remark = row.remark
  editDialog.value = true
}

// 提交编辑并刷新列表。
const saveEdit = async () => {
  if (!currentId.value) {
    return
  }
  try {
    await updateUser(currentId.value, {
      expiresAt: toIsoUtc(editForm.expiresAt),
      status: editForm.status,
      remark: editForm.remark
    })
    ElMessage.success('更新成功')
    editDialog.value = false
    load()
  } catch {
    ElMessage.error('更新失败')
  }
}

// 吊销用户证书并刷新列表。
const doRevoke = async (id: number) => {
  await ElMessageBox.confirm('确认吊销该用户当前证书？', '警告', { type: 'warning' })
  try {
    await revokeUser(id, 'MANUAL_REVOKE')
    ElMessage.success('已吊销')
    load()
  } catch {
    ElMessage.error('吊销失败')
  }
}

// 删除用户并刷新列表。
const doDelete = async (id: number, username?: string) => {
  const display = username ? `用户 ${username}` : `ID=${id}`
  await ElMessageBox.confirm(
    `确认删除${display}？该操作会吊销证书并删除相关数据，且不可恢复。`,
    '危险操作',
    { type: 'warning' }
  )
  try {
    await deleteUser(id)
    ElMessage.success('已删除')
    load()
  } catch {
    ElMessage.error('删除失败')
  }
}

// 轮换用户证书并刷新列表。
const doRotate = async (id: number) => {
  try {
    await rotateUser(id)
    ElMessage.success('轮换成功')
    load()
  } catch {
    ElMessage.error('轮换失败')
  }
}

// 下载一次性配置文件。
const downloadOvpn = (url: string, filename?: string) => {
  const link = document.createElement('a')
  link.href = url
  if (filename) {
    link.download = filename
  }
  link.style.display = 'none'
  document.body.appendChild(link)
  link.click()
  link.remove()
}

// 生成一次性下载令牌并直接下载。
const makeToken = async (id: number, username?: string) => {
  try {
    const data = await createDownloadToken(id)
    const safeUsername = username && username.trim() ? username.trim() : 'client'
    const downloadUrl = data.url && data.url.trim() ? data.url : `/api/download/${data.token}`
    downloadOvpn(downloadUrl, `${safeUsername}.ovpn`)
    ElMessage.success('已开始下载（一次性，60 秒有效）')
  } catch (e: any) {
    const message = e?.response?.data?.message ?? e?.message ?? '下载失败'
    ElMessage.error(message)
  }
}

// 根据状态返回标签样式。
const statusTag = (status: UserStatus) => {
  if (status === 'ACTIVE') {
    return 'success'
  }
  if (status === 'EXPIRED') {
    return 'warning'
  }
  return 'danger'
}

onMounted(load)
</script>
