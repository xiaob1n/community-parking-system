<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-header">
        <el-icon size="32" color="#2563eb"><Van /></el-icon>
        <h2>小区停车位管理系统</h2>
        <p>数据库设计课程项目 · Spring Boot + MyBatis-Plus</p>
      </div>

      <el-tabs v-model="activeTab" stretch>
        <el-tab-pane label="账号登录" name="login">
          <el-form :model="loginForm" @submit.prevent="handleLogin" label-position="top">
            <el-form-item label="登录账号">
              <el-input v-model="loginForm.username" placeholder="请输入账号" prefix-icon="User" />
            </el-form-item>
            <el-form-item label="登录密码">
              <el-input v-model="loginForm.password" type="password" show-password placeholder="请输入密码" prefix-icon="Lock" />
            </el-form-item>
            <el-button type="primary" :loading="loading" native-type="submit" class="full-btn">登 录</el-button>
          </el-form>
          <div class="demo-tip">
            演示账号：管理员 <code>admin / 123456</code>；业主 <code>zhangsan / 123456</code>
          </div>
        </el-tab-pane>

        <el-tab-pane label="业主注册" name="register">
          <el-form :model="regForm" @submit.prevent="handleRegister" label-position="top">
            <el-form-item label="登录账号">
              <el-input v-model="regForm.username" placeholder="如 chenqi" />
            </el-form-item>
            <el-form-item label="登录密码">
              <el-input v-model="regForm.password" type="password" show-password placeholder="请设置密码" />
            </el-form-item>
            <el-row :gutter="10">
              <el-col :span="12">
                <el-form-item label="真实姓名">
                  <el-input v-model="regForm.realName" placeholder="如 陈七" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="手机号">
                  <el-input v-model="regForm.phone" placeholder="11位手机号" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="10">
              <el-col :span="12">
                <el-form-item label="楼栋号">
                  <el-input v-model="regForm.buildingNo" placeholder="如 2栋" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="房号">
                  <el-input v-model="regForm.roomNo" placeholder="如 401" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-button type="success" :loading="loading" native-type="submit" class="full-btn">注册并登录</el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '../api'
import { setAuth } from '../stores/auth'

const router = useRouter()
const activeTab = ref('login')
const loading = ref(false)

const loginForm = reactive({ username: '', password: '' })
const regForm = reactive({ username: '', password: '', realName: '', phone: '', buildingNo: '', roomNo: '' })

async function handleLogin() {
  loading.value = true
  try {
    const data = await api.post('/auth/login', loginForm)
    setAuth(data.token, data.user)
    ElMessage.success('登录成功')
    router.push(data.user.role === 'ADMIN' ? '/admin/dashboard' : '/owner/spaces')
  } finally {
    loading.value = false
  }
}

async function handleRegister() {
  loading.value = true
  try {
    const data = await api.post('/auth/register', regForm)
    setAuth(data.token, data.user)
    ElMessage.success('注册成功')
    router.push('/owner/spaces')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #e0f2fe 0%, #f1f5f9 50%, #dbeafe 100%);
  padding: 24px;
}
.login-card {
  width: 420px;
  background: #fff;
  border-radius: 14px;
  padding: 32px 28px;
  box-shadow: 0 10px 30px rgba(15, 23, 42, 0.08);
}
.login-header {
  text-align: center;
  margin-bottom: 18px;
}
.login-header h2 {
  margin: 8px 0 4px;
  font-size: 22px;
  color: #0f172a;
}
.login-header p {
  margin: 0;
  font-size: 13px;
  color: #64748b;
}
.full-btn {
  width: 100%;
  margin-top: 6px;
}
.demo-tip {
  margin-top: 14px;
  padding: 10px 12px;
  background: #f8fafc;
  border-radius: 8px;
  font-size: 12px;
  color: #475569;
  text-align: center;
}
.demo-tip code {
  background: #e2e8f0;
  padding: 1px 5px;
  border-radius: 4px;
}
</style>
