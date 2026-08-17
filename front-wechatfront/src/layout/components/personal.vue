<template>
  <div>
    <el-dropdown
      placement="bottom-end"
      class="h-p-100 flex-center"
    >
      <div class="flex-center">
        欢迎您
        <el-icon size="18" color="#409efc">
          <Avatar/>
        </el-icon>
      </div>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item @click="openPersonal"
          ><span class="fz-12">个人中心</span></el-dropdown-item
          >
          <el-dropdown-item @click="passWordDialogVisible = true"
          ><span class="fz-12">修改密码</span></el-dropdown-item
          >
          <el-dropdown-item @click="loginOut"
          ><span class="fz-12">退出</span></el-dropdown-item
          >
        </el-dropdown-menu>
      </template>
    </el-dropdown>

    <el-dialog
      v-model="passWordDialogVisible"
      title="修改密码"
      width="500"
      align-center
      center
    >
      <el-form
        ref="ruleFormRef"
        style="max-width: 600px"
        :model="ruleForm"
        status-icon
        :rules="rules"
        label-width="auto"
        class="demo-ruleForm"
      >
        <el-form-item label="原密码" prop="oldpass">
          <el-input v-model="ruleForm.oldpass" type="password" show-password autocomplete="off"/>
        </el-form-item>
        <el-form-item label="新密码" prop="pass">
          <el-input v-model="ruleForm.pass" type="password" show-password autocomplete="off"/>
        </el-form-item>
        <el-form-item label="确认新密码" prop="checkPass">
          <el-input
            v-model="ruleForm.checkPass"
            type="password"
            show-password
            autocomplete="off"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="passWordDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitForm()">
            确定
          </el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="dialogFormVisibleDetail" title="个人中心" width="300">
      <el-form :model="detailCompanyForm" ref="addCompanyFormRef">
        <el-form-item label="用户名：" style="width: 500px">
          <el-text class="mx-1">{{ detailCompanyForm.userName }}</el-text>
        </el-form-item>
        <el-form-item label="真实姓名：" style="width: 500px">
          <el-text class="mx-1">{{ detailCompanyForm.realName }}</el-text>
        </el-form-item>
      </el-form>
    </el-dialog>
  </div>
</template>

<script setup>
import {reactive, ref} from 'vue'
import Cookies from "js-cookie";
import {post} from "@/utils/request.js";
import {ElMessage} from "element-plus";
import {useRouter} from 'vue-router';
import axios from "axios";
import { Avatar } from '@element-plus/icons-vue'

const passWordDialogVisible = ref(false)
const ruleFormRef = ref()
const dialogFormVisibleDetail=ref(false);
const router2 = useRouter();

const ruleForm = reactive({
  oldpass: '',
  pass: '',
  checkPass: ''
})
const detailCompanyForm = reactive({
  userName: '',
  realName: ''
})

const validatePass = (rule, value, callback) => {
  if (value === '') {
    callback(new Error('请再次输入新密码'))
  } else if (value !== ruleForm.pass) {
    callback(new Error("两次密码不一致！"))
  } else {
    callback()
  }
}

const rules = reactive({
  pass: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    {
      pattern: /^(?=.*[a-zA-Z])(?=.*\d)(?=.*[^a-zA-Z\d]).+$/,
      message: '密码必须包含字母、数字和特殊字符',
      trigger: 'blur'
    }
  ],
  checkPass: [{ required: true, validator: validatePass, trigger: 'blur' }],
  oldpass: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
})

const sendUpdatePassword2 = (data) => {
  return post('/v1/user/updatePassword', data)
}

const submitForm = () => {
  ruleFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        const response = await sendUpdatePassword2({
          pass: ruleForm.pass,
          checkPass: ruleForm.checkPass,
          oldPass: ruleForm.oldpass
        })

        if (response.code === 200) {
          ElMessage.success('修改成功，请重新登录')
          passWordDialogVisible.value = false;
          Cookies.remove('token');
          router2.push('/login');
        } else {
          ElMessage.error('修改失败，原密码错误')
        }
      } catch (error) {
        console.error('修改失败:', error)
      }
    }
  })
}

const openPersonal = async () => {
  const token = Cookies.get('token');
  const headers = {
    'Authorization': 'Bearer ' + token,
  };
  const response = await axios.get(`/api/v1/user/getUserInfo`, {headers: headers});
  if (response.data.code === 200) {
    detailCompanyForm.userName = response.data.data.userName;
    detailCompanyForm.realName = response.data.data.realName;
    dialogFormVisibleDetail.value = true;
  } else {
    ElMessage.error(`获取数据失败: ${response.data.msg || '未知错误'}`);
  }
}

const loginOut = () => {
  Cookies.remove('token');
  router2.push('/login');
}
</script>

<style scoped>
/* 可以在此处添加样式 */
</style>
