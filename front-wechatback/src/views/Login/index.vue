<template>
  <div class="login-container flex">
    <img src="/img/login-left.png" class="login-left" />
    <div class="login-right flex flex-col">
      <div class="fz-20 text-center text-bold">欢迎登录管理平台</div>
      <div class="text-center mb-20"></div>
      <el-form :model="form" :rules="rules" ref="ruleForm" @keyup.enter="onSubmit">
        <el-form-item class="login-input flex" prop="name">
          <el-icon class="flex1"><User /></el-icon>
          <el-input class="login-input-right" v-model="form.name" placeholder="请输入账号" />
        </el-form-item>
        <el-form-item class="login-input flex" prop="password">
          <el-icon class="flex1"><Lock /></el-icon>
          <el-input class="login-input-right" v-model="form.password" type="password" placeholder="请输入密码" />
        </el-form-item>
        <el-form-item>
          <el-button class="login-btn w-p-100" type="primary" @click="onSubmit" :loading="loading">立即登录</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { Lock, User } from '@element-plus/icons-vue'
import { post } from '@/utils/request.js'
import { ElMessage } from 'element-plus'
import { clearSession, getDefaultPath, loadCurrentUser } from '@/utils/permissions.js'

const loading = ref(false)
const ruleForm = ref(null)
const form = reactive({ name: '', password: '' })
const rules = {
  name: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const onSubmit = () => {
  ruleForm.value.validate(async (valid) => {
    if (!valid) return
    clearSession()
    loading.value = true
    try {
      const res = await post('/login/manage', { userName: form.name, password: form.password })
      if (res.code === 200) {
        localStorage.setItem('token', res.data)
        const user = await loadCurrentUser(true)
        ElMessage.success('登录成功')
        window.location.href = getDefaultPath(user.role)
      }
    } catch (e) {
      ElMessage.error('登录失败，请重试')
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.login-container { width: 100vw; height: 100vh; background: url("/img/login.png") no-repeat; background-size: cover; }
.login-left { width: 58%; height: 100%; }
.login-right { width: 25%; height: 56%; background-color: #fff; margin: auto; border-radius: 10px; box-shadow: #b3d2fb 1px 1px 15px 1px; padding: 40px 30px; }
.login-input { height: 50px; border: 1px solid #b3d2fb; border-radius: 5px; background: rgba(231, 241, 253, 0.4); }
.login-input-right { width: 80%; height: 60%; border-left: 1px solid #ccc; }
.login-btn { height: 40px; }
</style>
<style>
.login-input-right .el-input__wrapper { border: none !important; box-shadow: none !important; background: transparent; }
</style>
