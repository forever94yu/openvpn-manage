<!-- 页面：负责展示与交互逻辑。 -->
<template>
  <div class="login-wrap">
    <div class="page-card login-card">
      <h1 class="page-title">管理员登录</h1>

      <el-form v-if="step === 1" :model="form" label-position="top" @submit.prevent>
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="请输入管理员账号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" />
        </el-form-item>
        <el-button type="primary" style="width: 100%" :loading="loading" @click="onPasswordLogin">下一步</el-button>
      </el-form>

      <el-form v-else :model="form" label-position="top" @submit.prevent>
        <el-form-item label="TOTP 验证码">
          <el-input v-model="form.totp" maxlength="6" placeholder="输入 6 位验证码" />
        </el-form-item>
        <el-space fill style="width: 100%">
          <el-button @click="step = 1">返回</el-button>
          <el-button type="primary" :loading="loading" @click="onVerify">完成登录</el-button>
        </el-space>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

// 初始化核心对象。
const router = useRouter()
// 登录状态管理对象。
const auth = useAuthStore()

// 页面加载状态。
const loading = ref(false)
// 当前登录步骤。
const step = ref(1)

// 表单数据。
const form = reactive({
  username: '',
  password: '',
  totp: ''
})

// 校验账号密码并进入二次验证。
const onPasswordLogin = async () => {
  if (!form.username || !form.password) {
    ElMessage.warning('请填写用户名和密码')
    return
  }
  loading.value = true
  try {
    await auth.loginWithPassword(form.username, form.password)
    step.value = 2
    ElMessage.success('密码验证通过，请输入 TOTP')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message ?? '登录失败')
  } finally {
    loading.value = false
  }
}

// 提交双因子验证码完成登录。
const onVerify = async () => {
  if (!/^\d{6}$/.test(form.totp)) {
    ElMessage.warning('请输入 6 位数字验证码')
    return
  }
  loading.value = true
  try {
    await auth.verifyTotp(form.totp)
    ElMessage.success('登录成功')
    await router.replace('/dashboard')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message ?? 'TOTP 验证失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(145deg, #f5f5f7 0%, #e8e8ed 100%);
}

.login-card {
  width: 420px;
}
</style>
