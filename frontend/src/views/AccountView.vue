<!-- 页面：账号设置 -->
<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">账号设置</h2>
    </div>

    <div class="page-card" style="max-width: 760px">
      <el-alert
        title="修改用户名或密码后将退出登录，请使用新凭据重新登录。"
        type="warning"
        :closable="false"
        show-icon
        style="margin-bottom: 16px"
      />

      <el-divider content-position="left">修改用户名</el-divider>
      <el-form :model="usernameForm" label-width="120px">
        <el-form-item label="新用户名">
          <el-input v-model="usernameForm.username" placeholder="例如：admin" />
        </el-form-item>
        <el-form-item label="当前密码">
          <el-input v-model="usernameForm.currentPassword" type="password" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingUsername" @click="saveUsername">保存</el-button>
        </el-form-item>
      </el-form>

      <el-divider content-position="left">修改密码</el-divider>
      <el-form :model="passwordForm" label-width="120px">
        <el-form-item label="当前密码">
          <el-input v-model="passwordForm.currentPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="passwordForm.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认新密码">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingPassword" @click="savePassword">保存</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import axios from 'axios'
import { updateMyPassword, updateMyUsername } from '../api/admin'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()

const savingUsername = ref(false)
const savingPassword = ref(false)

const usernameForm = reactive({
  username: auth.username,
  currentPassword: ''
})

const passwordForm = reactive({
  currentPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const logoutAndRelogin = async () => {
  await auth.logoutAll()
  await router.replace('/login')
}

const saveUsername = async () => {
  if (!usernameForm.username || !usernameForm.currentPassword) {
    ElMessage.warning('请填写新用户名和当前密码')
    return
  }

  savingUsername.value = true
  try {
    await updateMyUsername(usernameForm.username, usernameForm.currentPassword)
    ElMessage.success('用户名已更新，请重新登录')
    await logoutAndRelogin()
  } catch (err) {
    const message = axios.isAxiosError(err) ? (err.response?.data?.message as string) : ''
    ElMessage.error(message || '更新失败')
  } finally {
    savingUsername.value = false
  }
}

const savePassword = async () => {
  if (!passwordForm.currentPassword || !passwordForm.newPassword) {
    ElMessage.warning('请填写当前密码和新密码')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }

  savingPassword.value = true
  try {
    await updateMyPassword(passwordForm.currentPassword, passwordForm.newPassword)
    ElMessage.success('密码已更新，请重新登录')
    await logoutAndRelogin()
  } catch (err) {
    const message = axios.isAxiosError(err) ? (err.response?.data?.message as string) : ''
    ElMessage.error(message || '更新失败')
  } finally {
    savingPassword.value = false
  }
}
</script>
