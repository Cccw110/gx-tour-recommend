<template>
  <div class="login-page">
    <div class="login-page__bg" :style="{ backgroundImage: `url(${bgImage})` }" />
    <div class="login-page__mask" />

    <router-link to="/" class="login-page__back">
      <el-icon><ArrowLeft /></el-icon>返回首页
    </router-link>

    <div class="login-card">
      <div class="login-card__brand">
        <svg viewBox="0 0 32 32" width="34" height="34" aria-hidden="true">
          <path d="M3 22 L11 9 L17 19 L21 13 L29 22 Z" fill="currentColor" />
          <circle cx="23" cy="8" r="3.4" fill="#ff7a45" />
        </svg>
        <div>
          <strong>广西风景导览</strong>
          <small>GUANGXI SCENIC GUIDE</small>
        </div>
      </div>

      <el-tabs v-model="tab" stretch class="login-card__tabs">
        <el-tab-pane label="登录" name="login">
          <el-form ref="loginRef" :model="loginForm" :rules="loginRules" @submit.prevent>
            <el-form-item prop="username">
              <el-input v-model="loginForm.username" size="large" placeholder="账号" :prefix-icon="User" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input
                v-model="loginForm.password"
                size="large"
                type="password"
                show-password
                placeholder="密码"
                :prefix-icon="Lock"
                @keyup.enter="doLogin"
              />
            </el-form-item>
            <el-button type="primary" size="large" class="login-card__submit" :loading="loading" @click="doLogin">
              登录
            </el-button>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="注册" name="register">
          <el-form ref="registerRef" :model="registerForm" :rules="registerRules" @submit.prevent>
            <el-form-item prop="username">
              <el-input v-model="registerForm.username" size="large" placeholder="账号（3-20位）" :prefix-icon="User" />
            </el-form-item>
            <el-form-item prop="nickname">
              <el-input v-model="registerForm.nickname" size="large" placeholder="昵称（选填）" :prefix-icon="Avatar" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input
                v-model="registerForm.password"
                size="large"
                type="password"
                show-password
                placeholder="密码（6-32位）"
                :prefix-icon="Lock"
              />
            </el-form-item>
            <el-button type="primary" size="large" class="login-card__submit" :loading="loading" @click="doRegister">
              注册并登录
            </el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>

      <div class="login-card__demo">
        <span>演示账号：</span>
        <button @click="fill('admin')">管理员 admin / 123456</button>
        <button @click="fill('demo')">普通用户 demo / 123456</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Avatar, Lock, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const bgImage =
  'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=' +
  encodeURIComponent('广西桂林漓江喀斯特峰林晨雾山水，青绿色调，宁静悠远，专业风光摄影，竖幅') +
  '&image_size=portrait_4_3'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const tab = ref('login')
const loading = ref(false)
const loginRef = ref()
const registerRef = ref()

const loginForm = reactive({ username: '', password: '' })
const registerForm = reactive({ username: '', nickname: '', password: '' })

const loginRules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const registerRules = {
  username: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { min: 3, max: 20, message: '账号长度需为3-20位', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需为6-32位', trigger: 'blur' },
  ],
}

const fill = (type) => {
  tab.value = 'login'
  loginForm.username = type
  loginForm.password = '123456'
}

const afterLogin = () => {
  ElMessage.success('登录成功，欢迎回来')
  const redirect = route.query.redirect
  router.push(redirect ? decodeURIComponent(redirect) : '/')
}

const doLogin = async () => {
  const valid = await loginRef.value?.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await userStore.login({ username: loginForm.username.trim(), password: loginForm.password })
    afterLogin()
  } finally {
    loading.value = false
  }
}

const doRegister = async () => {
  const valid = await registerRef.value?.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await userStore.register({
      username: registerForm.username.trim(),
      password: registerForm.password,
      nickname: registerForm.nickname.trim(),
    })
    afterLogin()
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  display: grid;
  min-height: 100vh;
  place-items: center;
  padding: 40px 20px;
}

.login-page__bg {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
}

.login-page__mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(140deg, rgba(6, 48, 43, 0.9), rgba(15, 123, 108, 0.62));
}

.login-page__back {
  position: absolute;
  z-index: 3;
  top: 26px;
  left: 30px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: rgba(255, 255, 255, 0.85);
  font-size: 14px;
}

.login-page__back:hover {
  color: #fff;
}

.login-card {
  position: relative;
  z-index: 2;
  width: 100%;
  max-width: 408px;
  padding: 34px 34px 26px;
  border-radius: var(--gx-radius-lg);
  background: #fff;
  box-shadow: var(--gx-shadow-lg);
}

.login-card__brand {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
  color: var(--gx-primary);
}

.login-card__brand strong {
  display: block;
  font-size: 19px;
  color: var(--gx-text);
  letter-spacing: 1px;
}

.login-card__brand small {
  font-size: 10px;
  color: var(--gx-text-muted);
  letter-spacing: 1.6px;
}

.login-card__submit {
  width: 100%;
  margin-top: 4px;
}

.login-card__demo {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px dashed var(--gx-border);
  font-size: 12px;
  color: var(--gx-text-muted);
}

.login-card__demo button {
  padding: 3px 10px;
  border: 1px solid var(--gx-border);
  border-radius: 999px;
  background: var(--gx-bg);
  color: var(--gx-text-sub);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.login-card__demo button:hover {
  border-color: var(--gx-primary);
  color: var(--gx-primary);
}

:deep(.el-tabs__item) {
  font-size: 15px;
}
</style>
