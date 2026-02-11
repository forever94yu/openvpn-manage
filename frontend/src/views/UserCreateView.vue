<!-- 页面：负责展示与交互逻辑。 -->
<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">新建用户</h2>
    </div>

    <div class="page-card" style="max-width: 760px">
      <el-form :model="form" label-width="120px">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="如：alice01" />
        </el-form-item>
        <el-form-item label="显示名称">
          <el-input v-model="form.displayName" placeholder="如：Alice" />
        </el-form-item>
        <el-form-item label="到期时间">
          <el-date-picker
            v-model="form.expiresAt"
            type="datetime"
            value-format="x"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="轮换日(1-28)">
          <el-input-number v-model="form.rotationDay" :min="1" :max="28" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="4" maxlength="255" show-word-limit />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="submit">创建并签发首个配置</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createUser } from '../api/users'

// 页面加载状态。
const loading = ref(false)
// 表单数据。
const form = reactive({
  username: '',
  displayName: '',
  expiresAt: '',
  rotationDay: 1,
  remark: ''
})

// 把毫秒值转换为统一时间文本。
const toIsoUtc = (timestamp: string): string => {
  const ms = Number(timestamp)
  return new Date(ms).toISOString()
}

// 提交表单并创建用户。
const submit = async () => {
  if (!form.username || !form.displayName || !form.expiresAt) {
    ElMessage.warning('请完整填写必填项')
    return
  }
  loading.value = true
  try {
    await createUser({
      ...form,
      expiresAt: toIsoUtc(form.expiresAt)
    })
    ElMessage.success('用户创建成功')
    form.username = ''
    form.displayName = ''
    form.expiresAt = ''
    form.rotationDay = 1
    form.remark = ''
  } catch {
    ElMessage.error('创建失败')
  } finally {
    loading.value = false
  }
}
</script>
