<template>
  <div class="login-page">
    <section class="login-visual">
      <div class="visual-content">
        <div class="login-brand"><span class="logo"><el-icon><Cpu /></el-icon></span><strong>LabFlow</strong></div>
        <div class="hero-copy">
          <p class="hero-kicker">SMARTER LAB. BETTER SCIENCE.</p>
          <h1>让每一台设备，<br />都发挥更大价值。</h1>
          <p>覆盖设备查询、借用审批、领用归还的全流程数字化管理，让实验室协作更简单。</p>
        </div>
        <div class="feature-row">
          <div><el-icon><Search /></el-icon><span><strong>实时查询</strong><small>时段可用量一目了然</small></span></div>
          <div><el-icon><Stamp /></el-icon><span><strong>高效审批</strong><small>规范流转每一个申请</small></span></div>
          <div><el-icon><DataAnalysis /></el-icon><span><strong>全程可溯</strong><small>设备使用记录清晰可查</small></span></div>
        </div>
      </div>
      <div class="orb orb-one"></div><div class="orb orb-two"></div>
    </section>
    <section class="login-form-side">
      <div class="login-box">
        <div class="mobile-brand"><el-icon><Cpu /></el-icon> LabFlow</div>
        <p class="welcome">WELCOME BACK</p>
        <h2>欢迎回来</h2>
        <p class="subtitle">登录您的账号，进入实验设备管理平台</p>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @keyup.enter="submit">
          <el-form-item label="用户名" prop="username">
            <el-input v-model.trim="form.username" placeholder="请输入用户名" :prefix-icon="User" autocomplete="username" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" :prefix-icon="Lock" autocomplete="current-password" />
          </el-form-item>
          <el-button type="primary" class="login-button" :loading="loading" @click="submit">登 录<el-icon><Right /></el-icon></el-button>
        </el-form>
        <div class="demo-title"><span>演示账号 · 点击快速填充</span></div>
        <div class="demo-accounts">
          <button @click="fillAccount('stu_a', 'StuA@12345')"><el-icon><User /></el-icon><span><strong>学生账号</strong><small>stu_a</small></span></button>
          <button @click="fillAccount('admin', 'Admin@12345')"><el-icon><Setting /></el-icon><span><strong>管理员账号</strong><small>admin</small></span></button>
        </div>
        <p class="copyright">© 2026 LabFlow · 实验室数字化管理平台</p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }, { min: 4, max: 32, message: '用户名长度为4到32位', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }, { min: 6, max: 64, message: '密码长度为6到64位', trigger: 'blur' }]
}
function fillAccount(username, password) {
  form.username = username
  form.password = password
}
async function submit() {
  if (!await formRef.value.validate().catch(() => false)) return
  loading.value = true
  try {
    await auth.login(form)
    ElMessage.success(`欢迎回来，${auth.user.username}`)
    router.replace(route.query.redirect || '/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page { min-height: 100vh; display: grid; grid-template-columns: minmax(460px, 1.1fr) minmax(480px, .9fr); background: white; }
.login-visual { position: relative; overflow: hidden; padding: 55px 70px; color: white; background: radial-gradient(circle at 70% 20%, #334c8c 0, transparent 38%), linear-gradient(145deg, #172640, #111b31 65%, #172645); }
.visual-content { position: relative; z-index: 2; height: 100%; display: flex; flex-direction: column; }
.login-brand { display: flex; gap: 12px; align-items: center; font-size: 24px; }
.logo { width: 42px; height: 42px; border-radius: 12px; background: #5575f7; display: grid; place-items: center; }
.hero-copy { margin: auto 0; max-width: 560px; }
.hero-kicker { font-size: 11px; letter-spacing: 3px; color: #8fa9e9; font-weight: 600; }
.hero-copy h1 { font-size: clamp(38px, 4vw, 58px); line-height: 1.28; letter-spacing: -2px; margin: 20px 0 24px; }
.hero-copy > p:last-child { color: #aab6ce; line-height: 1.9; font-size: 15px; max-width: 470px; }
.feature-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; padding-top: 28px; border-top: 1px solid #ffffff18; }
.feature-row > div { display: flex; gap: 10px; }
.feature-row .el-icon { color: #7f9bfa; font-size: 20px; margin-top: 2px; }
.feature-row strong, .feature-row small { display: block; }
.feature-row strong { font-size: 13px; }
.feature-row small { color: #8190ac; font-size: 10px; margin-top: 5px; white-space: nowrap; }
.orb { position: absolute; border-radius: 50%; border: 1px solid #8aa4ff15; }
.orb-one { width: 420px; height: 420px; right: -150px; top: 25%; box-shadow: 0 0 0 60px #8aa4ff05, 0 0 0 120px #8aa4ff03; }
.orb-two { width: 180px; height: 180px; left: -70px; bottom: 20%; }
.login-form-side { display: grid; place-items: center; padding: 45px; }
.login-box { width: 100%; max-width: 400px; }
.welcome { color: #5572e9; font-size: 10px; letter-spacing: 2px; font-weight: 700; margin: 0 0 10px; }
.login-box h2 { margin: 0; font-size: 31px; color: #17233c; }
.subtitle { color: #8a93a6; font-size: 13px; margin: 10px 0 34px; }
.login-button { width: 100%; height: 46px; background: #4f6ef7; border: 0; border-radius: 9px; margin-top: 10px; }
.login-button .el-icon { margin-left: 8px; }
.demo-title { display: flex; align-items: center; gap: 12px; color: #a1a8b6; font-size: 11px; margin: 30px 0 16px; }
.demo-title::before, .demo-title::after { content: ''; height: 1px; background: #ebedf2; flex: 1; }
.demo-accounts { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.demo-accounts button { border: 1px solid #e5e9f2; background: #fafbfc; border-radius: 10px; padding: 12px; display: flex; align-items: center; gap: 9px; text-align: left; cursor: pointer; color: #68738a; transition: .2s; }
.demo-accounts button:hover { border-color: #91a5f5; background: #f4f6ff; color: #4f6ef7; }
.demo-accounts strong, .demo-accounts small { display: block; }
.demo-accounts strong { color: #34405a; font-size: 12px; }
.demo-accounts small { font-size: 10px; margin-top: 3px; }
.copyright { text-align: center; color: #b1b7c3; font-size: 10px; margin-top: 45px; }
.mobile-brand { display: none; }
@media (max-width: 960px) { .login-page { grid-template-columns: 1fr; } .login-visual { display: none; } .mobile-brand { display: flex; align-items: center; gap: 8px; color: #4f6ef7; font-size: 20px; font-weight: 700; margin-bottom: 50px; } }
</style>
