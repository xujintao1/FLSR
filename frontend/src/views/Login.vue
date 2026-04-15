<template>
  <div class="login-container">
    <!-- Logo背景（居中显示） -->
    <div class="logo-background">
      <div class="logo-content">
        <!-- 左侧SVG图标 -->
        <svg class="logo-icon" viewBox="0 0 400 400" preserveAspectRatio="xMidYMid meet">
          <g transform="translate(0,400) scale(0.1,-0.1)" fill="#1E5BA8" stroke="none">
            <path d="M1566 3782 c10 -10 -18 3 684 -307 294 -131 713 -316 930 -412 217
            -96 399 -177 405 -180 5 -3 -195 200 -445 451 l-455 456 -564 0 c-311 0 -561
            -4 -555 -8z"/>
            <path d="M1320 3729 c0 -3 -77 -349 -170 -769 -94 -420 -169 -764 -167 -766 1
            -2 214 208 472 466 l470 470 -303 302 c-166 167 -302 300 -302 297z"/>
            <path d="M715 3200 l-479 -479 274 -278 c150 -153 288 -293 306 -312 l32 -33
            10 48 c6 27 86 382 176 788 91 407 164 741 163 742 -2 2 -219 -212 -482 -476z"/>
            <path d="M1740 3473 c107 -109 610 -615 1118 -1124 l922 -924 -2 629 -3 628
            -360 160 c-198 88 -691 306 -1095 485 -404 179 -744 330 -755 336 -11 5 68
            -80 175 -190z"/>
            <path d="M213 2385 c4 -109 7 -392 7 -630 l0 -432 148 -65 c81 -37 448 -200
            817 -363 369 -163 801 -355 961 -426 160 -71 295 -129 300 -129 8 0 -2215
            2232 -2230 2239 -6 2 -7 -76 -3 -194z"/>
            <path d="M2645 1449 c-264 -264 -471 -479 -460 -476 11 3 358 86 770 183 413
            98 752 180 755 181 2 2 -128 136 -290 298 l-295 295 -480 -481z"/>
            <path d="M2890 1032 c-426 -102 -777 -187 -780 -189 -2 -2 132 -140 298 -306
            l302 -302 492 493 c271 270 486 492 478 491 -8 -1 -364 -85 -790 -187z"/>
            <path d="M740 775 c184 -181 387 -380 451 -442 l115 -113 563 2 562 3 -328
            142 c-311 135 -1049 455 -1473 640 -107 46 -202 87 -210 91 -8 3 136 -142 320
            -323z"/>
          </g>
        </svg>
        <!-- 右侧文字 -->
        <div class="logo-text">
          <div class="logo-text-cn">中恒集团</div>
          <div class="logo-text-en">ZHONGHENG GROUP</div>
        </div>
      </div>
    </div>
    
    <!-- 登录表单（悬浮在右侧） -->
    <div class="login-box">
      <div class="login-header">
        <h1 class="title">文件共享管理系统</h1>
        <p class="subtitle">{{ ssoChecking ? '正在检测登录状态...' : '统一身份认证登录' }}</p>
      </div>
      
      <!-- SSO检测中 -->
      <div v-if="ssoChecking" class="sso-loading">
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>正在检测OA登录状态...</span>
      </div>
      
      <!-- 登录表单 -->
      <el-form v-else ref="formRef" :model="form" :rules="rules" class="login-form">
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="请输入用户名"
            prefix-icon="User"
            size="large"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            prefix-icon="Lock"
            size="large"
            show-password
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            size="large"
            :loading="loading"
            class="login-btn"
            @click="handleLogin"
          >
            登 录
          </el-button>
        </el-form-item>
      </el-form>
      
      <div class="login-footer">
        <p>使用OA系统账号登录</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { useUserStore } from '@/utils/store'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)
const ssoChecking = ref(false)

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

// 尝试SSO自动登录
const tryAutoLogin = async () => {
  const ssoToken = localStorage.getItem('sso_token')
  if (!ssoToken) return false
  
  ssoChecking.value = true
  try {
    await userStore.ssoAutoLogin(ssoToken)
    ElMessage.success('自动登录成功')
    const redirect = route.query.redirect || '/'
    router.push(redirect)
    return true
  } catch (e) {
    console.log('SSO自动登录失败，切换到手动登录')
  } finally {
    ssoChecking.value = false
  }
  return false
}

// SSO登录（对接OA系统）
const handleLogin = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await userStore.ssoLogin(form.username, form.password)
    ElMessage.success('登录成功')
    const redirect = route.query.redirect || '/'
    router.push(redirect)
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  // 页面加载时尝试自动登录
  tryAutoLogin()
})
</script>

<style lang="scss" scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  padding-right: 10%;
  background: #ffffff;
  position: relative;
  overflow: hidden;
}

// Logo背景容器
.logo-background {
  position: absolute;
  top: 0;
  left: 0;
  width: 55%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  pointer-events: none;
}

.logo-content {
  display: flex;
  align-items: center;
  gap: 20px;
}

.logo-icon {
  width: 80px;
  height: 80px;
  flex-shrink: 0;
}

.logo-text {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.logo-text-cn {
  font-size: 36px;
  font-weight: 700;
  color: #1E5BA8;
  letter-spacing: 4px;
  line-height: 1.2;
}

.logo-text-en {
  font-size: 14px;
  font-weight: 500;
  color: #1E5BA8;
  letter-spacing: 2px;
  opacity: 0.8;
}

// 登录框
.login-box {
  position: relative;
  z-index: 10;
  width: 420px;
  min-height: 450px;
  padding: 60px 45px;
  background: rgba(255, 255, 255, 0.98);
  border-radius: 16px;
  box-shadow: 0 20px 60px rgba(37, 99, 235, 0.15);
  backdrop-filter: blur(10px);
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.login-header {
  text-align: center;
  margin-bottom: 40px;

  .title {
    font-size: 26px;
    font-weight: 700;
    color: #333;
    margin: 0 0 8px 0;
  }

  .subtitle {
    font-size: 14px;
    color: #999;
    margin: 0;
  }
}

.sso-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  padding: 40px 0;
  color: #666;
  
  .el-icon {
    font-size: 32px;
    color: #1E5BA8;
  }
}

.login-form {
  .login-btn {
    width: 100%;
    height: 48px;
    font-size: 16px;
    border-radius: 8px;
    background: #1E5BA8;
    border: none;
    
    &:hover {
      background: #174a8c;
    }
  }
}

.login-footer {
  text-align: center;
  margin-top: 24px;
  
  p {
    color: #999;
    font-size: 12px;
  }
}

// 响应式适配
@media (max-width: 768px) {
  .login-container {
    justify-content: center;
    padding-right: 0;
  }
  
  .logo-background {
    display: none;
  }
  
  .login-box {
    width: 90%;
    max-width: 360px;
    padding: 40px 30px;
  }
}
</style>
