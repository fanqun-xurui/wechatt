<template>
  <div class="data-table-container">
    <el-card class="table-card">
      <!-- 表格工具栏 -->
      <div class="table-toolbar">
        <el-button
          type="primary"
          @click="openNewDialog"
          :loading="loading"
        >
          新建账号
        </el-button>
      </div>
      <el-dialog v-model="dialogFormVisible" title="新增账号" width="500">
        <el-form :model="addUserForm" ref="addCompanyFormRef" :rules="addCompanyFormRules">
          <el-form-item label="用户名称：" :label-width="formLabelWidth">
            <el-input v-model="addUserForm.userName" autocomplete="off" placeholder="请输入手机号"
                      style="width: 300px"/>
          </el-form-item>
          <el-form-item label="真实姓名：" :label-width="formLabelWidth">
            <el-input v-model="addUserForm.realName" autocomplete="off" placeholder="请输入姓名" style="width: 300px"/>
          </el-form-item>
          <!--          <el-form-item label="公司名称：" :label-width="formLabelWidth">-->
          <!--            <el-select v-model="companyValue" placeholder="请选择" @change="handleChangeCompany" style="width: 300px ">-->
          <!--              <el-option-->
          <!--                v-for="item in companyOptions"-->
          <!--                :key="item.id"-->
          <!--                :label="item.name"-->
          <!--                :value="item.id"-->
          <!--              />-->
          <!--            </el-select>-->
          <!--          </el-form-item>-->
          <!--          <el-form-item label="部门名称：" :label-width="formLabelWidth">-->
          <!--            <el-select v-model="departmentValue" placeholder="请选择" style="width: 300px">-->
          <!--              <el-option-->
          <!--                v-for="item in departmentOptions"-->
          <!--                :key="item.id"-->
          <!--                :label="item.name"-->
          <!--                :value="item.id"-->
          <!--              />-->
          <!--            </el-select>-->
          <!--          </el-form-item>-->
          <el-form-item label="分配权限：" :label-width="formLabelWidth">
            <el-select v-model="value" placeholder="请选择" style="width: 300px">
              <el-option
                v-for="item in options"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <!--          <el-form-item label="分配角色：" :label-width="formLabelWidth">-->
          <!--            <el-select v-model="value2" placeholder="请选择" style="width: 300px">-->
          <!--              <el-option-->
          <!--                v-for="item in options2"-->
          <!--                :key="item.value"-->
          <!--                :label="item.label"-->
          <!--                :value="item.value"-->
          <!--              />-->
          <!--            </el-select>-->
          <!--          </el-form-item>-->
        </el-form>
        <template #footer>
          <div class="dialog-footer">
            <el-button @click="dialogFormVisible = false ">取消</el-button>
            <el-button type="primary" @click="sendAddUser">
              确认
            </el-button>
          </div>
        </template>
      </el-dialog>
      <!-- 表格内容 -->
      <el-table
        :data="tableData"
        border
        stripe
        v-loading="loading"
        element-loading-text="加载中..."
        element-loading-spinner="el-icon-loading"
        element-loading-background="rgba(255, 255, 255, 0.8)"
        empty-text="暂无数据"
        :header-cell-style="{ backgroundColor: '#f5f7fa' }"
      >
        <!--        <el-table-column prop="id" label="序号" width="80" align="center"></el-table-column>-->
        <el-table-column
          type="index"
          label="序号"
          width="80"
          fixed="left"
          :index="getIndex"
        >
          <template #default="scope">
            <span class="serial-number">{{ scope.$index + 1 + (currentPage - 1) * pageSize }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="userName" label="用户名" min-width="120"></el-table-column>
        <el-table-column prop="realName" label="姓名" width="120"></el-table-column>
        <!--        <el-table-column prop="companyName" label="所属公司" width="180"></el-table-column>-->
        <!--        <el-table-column prop="departmentName" label="所属部门" width="180"></el-table-column>-->
        <!--        <el-table-column prop="permission" label="权限" width="120"></el-table-column>-->
        <el-table-column
          prop="permission"
          label="权限"
          width="120"
          align="center"
        >
          <template #default="scope">
            {{ scope.row.permission === 'normal' ? '普通用户' : scope.row.permission === 'manage' ? '管理员' : '超级管理员' }}
          </template>
        </el-table-column>
        <!--        <el-table-column prop="role" label="角色" width="120"></el-table-column>-->
        <!--        <el-table-column-->
        <!--          prop="role"-->
        <!--          label="角色"-->
        <!--          width="120"-->
        <!--          align="center"-->
        <!--        >-->
        <!--          <template #default="scope">-->
        <!--            {{ scope.row.role === '0' ? '值班人员' : scope.row.role === '1' ? '上级领导' : '上级领导' }}-->
        <!--          </template>-->
        <!--        </el-table-column>-->
        <el-table-column prop="createdAt" label="创建时间" width="180"></el-table-column>
        <el-table-column label="操作" fixed="right" width="280" align="center">
          <template #default="scope">
            <el-button
              size="small"
              type="primary"
              @click="handleEdit(scope.row)"
            >
              编辑
            </el-button>
            <el-button
              size="small"
              type="danger"
              @click="handleDelete(scope.row)"
            >
              删除
            </el-button>
            <el-button
              size="small"
              type="warning"
              @click="handleReset(scope.row)"
            >
              重置密码
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页控件 -->
      <div class="pagination-container" v-if="total >= 0">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50]"
          :total="total"
          :disabled="loading"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>
    <el-dialog v-model="updateDialogFormVisible" title="修改账号" width="500">
      <el-form :model="updateUserForm" ref="addCompanyFormRef" :rules="addCompanyFormRules">
        <el-form-item label="用户名称：" :label-width="formLabelWidth">
          <el-input v-model="updateUserForm.userName" autocomplete="off" placeholder="请输入手机号"
                    style="width: 300px"/>
        </el-form-item>
        <el-form-item label="真实姓名：" :label-width="formLabelWidth">
          <el-input v-model="updateUserForm.realName" autocomplete="off" placeholder="请输入姓名" style="width: 300px"/>
        </el-form-item>
        <!--        <el-form-item label="公司名称：" :label-width="formLabelWidth">-->
        <!--          <el-select v-model="updateCompanyValue" placeholder="请选择" @change="handleChangeCompanyUpdate"-->
        <!--                     style="width: 300px ">-->
        <!--            <el-option-->
        <!--              v-for="item in companyOptions"-->
        <!--              :key="item.id"-->
        <!--              :label="item.name"-->
        <!--              :value="item.id"-->
        <!--            />-->
        <!--          </el-select>-->
        <!--        </el-form-item>-->
        <!--        <el-form-item label="部门名称：" :label-width="formLabelWidth">-->
        <!--          <el-select v-model="updateDepartmentValue" placeholder="请选择" style="width: 300px">-->
        <!--            <el-option-->
        <!--              v-for="item in departmentOptions"-->
        <!--              :key="item.id"-->
        <!--              :label="item.name"-->
        <!--              :value="item.id"-->
        <!--            />-->
        <!--          </el-select>-->
        <!--        </el-form-item>-->
        <el-form-item label="分配权限：" :label-width="formLabelWidth">
          <el-select v-model="updateValue" placeholder="请选择" style="width: 300px">
            <el-option
              v-for="item in options"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <!--        <el-form-item label="分配角色：" :label-width="formLabelWidth">-->
        <!--          <el-select v-model="updateValue2" placeholder="请选择" style="width: 300px">-->
        <!--            <el-option-->
        <!--              v-for="item in options2"-->
        <!--              :key="item.value"-->
        <!--              :label="item.label"-->
        <!--              :value="item.value"-->
        <!--            />-->
        <!--          </el-select>-->
        <!--        </el-form-item>-->
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="updateDialogFormVisible = false ">取消</el-button>
          <el-button type="primary" @click="sendUpdateUser">
            确认
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import {ref, onMounted, reactive} from 'vue';
import {ElMessage, ElMessageBox} from 'element-plus';
import {Search} from '@element-plus/icons-vue';
import axios from 'axios';
//import {post} from "@/utils/request.js"; // 确保已安装axios: npm install axios
import {post} from '@/utils/request'
// 表格数据相关
const tableData = ref([]);
const total = ref(0);
const currentPage = ref(1);
const pageSize = ref(10);
const loading = ref(false);
const searchQuery = ref('');
import {useRouter} from 'vue-router'; // 从 vue-router 导入
const router2 = useRouter();
// 从API获取数据
const fetchData = async () => {
  // 显示加载状态
  loading.value = true;

  try {
    // 构建请求参数
    const params = {
      page: currentPage.value,
      pageSize: pageSize.value,
      // 只有当搜索词存在时才添加到参数中
      ...(searchQuery.value && {name: searchQuery.value})
    };
    const token = Cookies.get('token');
    const headers = {
      'Authorization': 'Bearer ' + token,
    };
    // axios.get('/api/v1/user/list',{headers:headers,params:params})
    //   .then(response => {
    //     console.log(response.data);
    //     // 处理你的数据
    //   })
    //   .catch(error => {
    //     console.error('There was an error!', error);
    //   });
    // 实际项目中替换为你的API地址
    const response = await axios.get('/api/v1/user/list', {headers: headers, params: params});

    // 假设接口返回格式: { code: 200, data: { list: [], total: 0 } }
    if (response.data.code === 200) {
      tableData.value = response.data.data.list || [];
      total.value = response.data.data.total || 0;
    } else if (response.data.code === 401) {
      Cookies.remove('token', {
        domain: import.meta.env.VITE_COOKIE_DOMAIN || undefined, // 必须与设置时的domain一致（如无则省略，但要确认）
        path: '/'
      });
      ElMessage.error('非法访问');
      // 跳转到登录页（带当前页面地址，方便登录后返回）
      router2.push('/login');
    } else {
      console.log(response.data);
      ElMessage.error(`获取数据失败: ${response.data.msg || '未知错误'}`);
      tableData.value = [];
      total.value = 0;
    }
  } catch (error) {
    const {response} = error;
    // 捕获 401 错误
    if (response && response.status === 401) {
      // 清除无效的 Token
      Cookies.remove('token', {
        domain: import.meta.env.VITE_COOKIE_DOMAIN || undefined, // 必须与设置时的domain一致（如无则省略，但要确认）
        path: '/'
      });
      // 显示错误提示
      ElMessage.error('登录已过期，请重新登录');
      // 跳转到登录页（带当前页面地址，方便登录后返回）
      router2.push('/login');
    } else {
      // 其他错误提示
      ElMessage.error('网络错误，无法获取数据');
    }
    console.error('请求错误:', error);
    ElMessage.error('网络错误，无法获取数据');
    tableData.value = [];
    total.value = 0;
  } finally {
    // 隐藏加载状态
    loading.value = false;
  }
};

// 分页事件处理
const handleSizeChange = (size) => {
  pageSize.value = size;
  currentPage.value = 1; // 重置为第一页
  fetchData();
};

const handleCurrentChange = (page) => {
  currentPage.value = page;
  fetchData();
};

// 清除搜索
const handleClearSearch = () => {
  if (searchQuery.value) {
    searchQuery.value = '';
    currentPage.value = 1;
    fetchData();
  }
};
const updateDialogFormVisible = ref(false)
const updateValue = ref('')
const updateValue2 = ref('')
const updateCompanyValue = ref('')
const updateDepartmentValue = ref('')
const updateUserForm = reactive({
  userName: '',
  realName: ''
})
const selectedUser = ref(null);
// 编辑操作
const handleEdit = (row) => {
  //ElMessage.info(`编辑数据: ${row.companyId}`);
  selectedUser.value = row.id;
  updateDialogFormVisible.value = true;
  updateUserForm.userName = row.userName;
  updateUserForm.realName = row.realName;
  // updateCompanyValue.value = row.companyId;
  // updateDepartmentValue.value = row.departmentId;
  updateValue.value = row.permission;
  // updateValue2.value = row.role;
  // fetchOptionsCompany();
  // fetchOptionsDepartment(row.companyId);
  // 实际项目中打开编辑对话框
};

// 删除操作
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除用户 ${row.userName} 吗?`,
      '确认删除',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    );

    // 模拟删除API请求
    loading.value = true;
    const token = Cookies.get('token');
    const headers = {
      'Authorization': 'Bearer ' + token,
    };
    const response = await axios.delete(`/api/v1/user/deleteUser/${row.id}`, {headers: headers});
    if (response.data.code === 200) {
      ElMessage.success('删除成功');
      // 重新加载当前页数据
      fetchData();
    } else {
      ElMessage.error('删除失败，该用户已有合同绑定，请先删除对应合同！');
      loading.value = false;
    }
  } catch (error) {
    if (error === 'cancel') {
      // 用户取消删除
      return;
    }
    console.error('删除失败:', error);
    ElMessage.error('删除失败，请重试');
    loading.value = false;
  }
};
const handleReset = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要重置用户 ${row.userName} 密码吗?`,
      '确认删除',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    );

    // 模拟删除API请求
    loading.value = true;
    const token = Cookies.get('token');
    const headers = {
      'Authorization': 'Bearer ' + token,
    };
    await axios.get(`/api/v1/user/resetPassword/${row.id}`, {headers: headers});
    ElMessage.success('重置成功');

    // 重新加载当前页数据
    fetchData();
  } catch (error) {
    if (error === 'cancel') {
      // 用户取消删除
      return;
    }
    console.error('重置失败:', error);
    ElMessage.error('重置失败，请重试');
    loading.value = false;
  }
};

// 组件挂载时加载数据
onMounted(() => {
  fetchData();
});
const addUserForm = reactive({
  userName: '',
  realName: '',
  companyId: '',
  departmentId: '',
  permission: '',
  role: ''
})
const dialogFormVisible = ref(false)
const openNewDialog = () => {
  dialogFormVisible.value = true;
  addUserForm.userName = '';
  addUserForm.realName = '';
  companyValue.value = '';
  departmentValue.value = '';
  value.value = '';
  value2.value = '';
  // fetchOptionsCompany();
};

const value = ref('')
const value2 = ref('')
const companyValue = ref('')
const departmentValue = ref('')

const options = [
  {
    value: 'normal',
    label: '普通用户',
  },
  {
    value: 'operation',
    label: '运营人员',
  },
  {
    value: 'manage',
    label: '管理员',
  },
  {
    value: 'out',
    label: '禁止登录',
  }
]
const options2 = [
  {
    value: '0',
    label: '值班人员',
  },
  {
    value: '1',
    label: '上级领导',
  }
]

// 定义响应式数据
const companyOptions = ref([]); // 存储下拉选项数据

// 获取数据的方法
const fetchOptionsCompany = async () => {
  try {
    // 发起 GET 请求（替换为实际接口地址）
    const token = Cookies.get('token');
    const headers = {
      'Authorization': 'Bearer ' + token,
    };
    const response = await axios.get('/api/v1/company/getAllList', {headers: headers});
    // 假设接口返回格式：{ code: 200, data: [{ id: 1, name: '选项1' }, ...] }
    companyOptions.value = response.data.data;
  } catch (error) {
    console.error('数据获取失败：', error);
    // 可添加错误提示（如使用 UI 库的消息组件）
  }
};
// 定义响应式数据
const departmentOptions = ref([]); // 存储下拉选项数据

// 获取数据的方法
const fetchOptionsDepartment = async (value) => {
  const params = {
    companyId: value
  };
  try {
    // 发起 GET 请求（替换为实际接口地址）
    const token = Cookies.get('token');
    const headers = {
      'Authorization': 'Bearer ' + token,
    };
    const response = await axios.get('/api/v1/department/getAllList', {headers: headers, params: params});
    // 假设接口返回格式：{ code: 200, data: [{ id: 1, name: '选项1' }, ...] }
    departmentOptions.value = response.data.data;
  } catch (error) {
    console.error('数据获取失败：', error);
    // 可添加错误提示（如使用 UI 库的消息组件）
  }
};
const handleChangeCompany = (value) => {
  departmentValue.value = '';
  fetchOptionsDepartment(value);
  // 可添加选中后的业务逻辑（如联动其他数据）
};
const handleChangeCompanyUpdate = (value) => {
  updateDepartmentValue.value = '';
  fetchOptionsDepartment(value);
  // 可添加选中后的业务逻辑（如联动其他数据）
};
const sendAddUser = async () => {
  try {
    // 调用登录接口
    const response = await sendAddUser2({
      userName: addUserForm.userName,
      realName: addUserForm.realName,
      // companyId: companyValue.value,
      // departmentId: departmentValue.value,
      permission: value.value,
      // role: value2.value
    })

    ElMessage.success('添加成功')
    dialogFormVisible.value = false;
    fetchData();
  } catch (error) {
    console.error('添加失败:', error)
    // 错误处理已在拦截器中统一处理
  }
  // 实际项目中打开编辑对话框
}
const sendAddUser2 = (data) => {
  return post('/v1/user/addUser', data)
}
const sendUpdateUser = async () => {
  try {
    // 调用登录接口
    const response = await sendUpdateUser2({
      id: selectedUser.value,
      userName: updateUserForm.userName,
      realName: updateUserForm.realName,
      // companyId: updateCompanyValue.value,
      // departmentId: updateDepartmentValue.value,
      permission: updateValue.value,
      // role: updateValue2.value
    })

    ElMessage.success('修改成功')
    updateDialogFormVisible.value = false;
    fetchData();
  } catch (error) {
    console.error('修改失败:', error)
    // 错误处理已在拦截器中统一处理
  }
  // 实际项目中打开编辑对话框
}
const sendUpdateUser2 = (data) => {
  return post('/v1/user/editUser', data)
}
</script>

<style scoped>
.data-table-container {
  padding: 20px;
  background-color: #f9fafb;
  min-height: 100vh;
}

.table-card {
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
  overflow: hidden;
}

.table-toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
  align-items: center;
}

.search-input {
  width: 240px;
}

.pagination-container {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

/* 表格行悬停效果 */
::v-deep .el-table__row:hover {
  background-color: #f0f7ff !important;
}
</style>
addCustomer
