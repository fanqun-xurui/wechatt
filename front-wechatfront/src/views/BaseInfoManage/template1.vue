<template>
  <div class="dialog-example-container">
    <!-- 触发弹窗的按钮 -->
    <el-button type="primary" @click="openDialog">
      点击打开弹窗
      <el-icon><ArrowRight /></el-icon>
    </el-button>

    <!-- 弹窗组件 -->
    <el-dialog
      v-model="dialogVisible"
      title="这是一个弹窗"
      width="500px"
      :before-close="handleClose"
    >
      <div class="dialog-content">
        <p>弹窗内容：123</p>
        <p>这是一个使用 Element Plus 在 Vue3 中实现的弹窗示例</p>
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="dialogVisible = false">确定</el-button>
      </template>
    </el-dialog>
  </div>
  <div class="p-20">
<!--    <CustomSearch-->
<!--      class="mb-20"-->
<!--      :searchConfig="searchConfig"-->
<!--      @updateQueryData="updateQueryData"-->
<!--    ></CustomSearch>-->
    <CustomTable
      :tableConfig="tableConfig"
      :tableData="tableData"
      :total="total"
      @updateQueryData="updateQueryData"
      @handleEdit="handleEdit"
      @handleDelete="handleDelete"
    ></CustomTable>
<!--    <EditDialog-->
<!--      v-model="editVisible"-->
<!--      :rules="rules"-->
<!--      :initialData="formData"-->
<!--      @submitForm="submitForm"-->
<!--    ></EditDialog>-->
  </div>
</template>

<script setup>
 import CustomTable from "@/components/CustomTable/index.vue";
// import CustomSearch from "@/components/CustomSearch/index.vue";
// import EditDialog from "@/components/CustomEditDialog/index.vue";
import { ref } from "vue";
import { tableConfig, searchConfig } from "./tableConfig";

const total = ref(14);
const tableData = [
  {
    date: "2016-05-04",
    name: "张三",
    address: "重庆交通大学",
    pushWayValue: "短信",
    num: 1,
  },
  {
    date: "2016-05-03",
    name: "李四",
    address: "重庆理工大学",
    pushWayValue: "短信",
    num: 3,
  },
  {
    date: "2016-05-02",
    name: "王五",
    address: "重庆工商大学",
    pushWayValue: "钉钉",
    num: 0,
  },
  {
    date: "2016-05-01",
    name: "李阳",
    address: "重庆医科大学",
    pushWayValue: "微信",
    num: 6,
  },
  {
    date: "2016-05-01",
    name: "李阳",
    address: "重庆医科大学",
    pushWayValue: "微信",
    num: 6,
  },
  {
    date: "2016-05-01",
    name: "李阳",
    address: "重庆医科大学",
    pushWayValue: "微信",
    num: 6,
  },
  {
    date: "2016-05-01",
    name: "李阳",
    address: "重庆医科大学",
    pushWayValue: "微信",
    num: 6,
  },
  {
    date: "2016-05-01",
    name: "李阳",
    address: "重庆医科大学",
    pushWayValue: "微信",
    num: 6,
  },
  {
    date: "2016-05-01",
    name: "李阳",
    address: "重庆医科大学",
    pushWayValue: "微信",
    num: 6,
  },
  {
    date: "2016-05-01",
    name: "李阳",
    address: "重庆医科大学",
    pushWayValue: "微信",
    num: 6,
  },
  {
    date: "2016-05-01",
    name: "李阳",
    address: "重庆医科大学",
    pushWayValue: "微信",
    num: 6,
  },
  {
    date: "2016-05-01",
    name: "李阳",
    address: "重庆医科大学",
    pushWayValue: "微信",
    num: 6,
  },
  {
    date: "2016-05-01",
    name: "李阳",
    address: "重庆医科大学",
    pushWayValue: "微信",
    num: 6,
  },
  {
    date: "2016-05-01",
    name: "李阳",
    address: "重庆医科大学",
    pushWayValue: "微信",
    num: 6,
  }
];

const treeData = [
  {
    label: "分组1",
    groupsId: 1,
    children: [
      {
        label: "分组1-1",
        groupsId: 11,
        children: [
          {
            label: "分组1-1-1",
            groupsId: 111,
          },
        ],
      },
    ],
  },
  {
    label: "分组2",
    groupsId: 2,
    children: [
      {
        label: "分组2-1",
        groupsId: 21,
        children: [
          {
            label: "分组2-1-1",
            groupsId: 211,
          },
        ],
      },
      {
        label: "分组2-2",
        groupsId: 22,
        children: [
          {
            label: "分组2-2-1",
            groupsId: 221,
          },
        ],
      },
    ],
  },
  {
    label: "分组3",
    groupsId: 3,
    children: [
      {
        label: "分组3-1",
        groupsId: 31,
        children: [
          {
            label: "分组3-1-1",
            groupsId: 311,
          },
        ],
      },
      {
        label: "分组3-2",
        groupsId: 32,
        children: [
          {
            label: "分组3-2-1",
            groupsId: 321,
          },
        ],
      },
    ],
  },
];
searchConfig[0].data = treeData;

const queryParams = ref({});

// 更新查询参数，如果bool为true则调后台接口
const updateQueryData = (params, bool) => {
  queryParams.value = { ...queryParams.value, ...params };
  console.log(queryParams.value);
};

const editVisible = ref(false);
const rules = {
  name: [{ required: true, message: "请输入姓名", trigger: "blur" }],
  pushWayValue: [{ required: true, message: "请选择推送方式", trigger: "blur" }],
};

const formData = ref({});
// 编辑
const handleEdit = (row) => {
  // 实际项目中，formData建议通过id去重新请求获取
  formData.value = row;
  editVisible.value = true;
};

// 确定
const submitForm = (data) => {
  console.log(data);
  editVisible.value = false;
};

// 删除
const handleDelete = (row) => {
  console.log("删除", row);
};
 import { ArrowRight } from '@element-plus/icons-vue'

 // 控制弹窗显示与隐藏的变量
 const dialogVisible = ref(false)

 // 打开弹窗的方法
 const openDialog = () => {
   dialogVisible.value = true
 }

 // 弹窗关闭前的回调方法
 const handleClose = (done) => {
   // 可以在这里添加关闭前的逻辑，比如确认提示
   done() // 调用done()关闭弹窗
 }
</script>

<style scoped>
.dialog-example-container {
  padding: 20px;
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 300px;
}

.dialog-content {
  margin: 20px 0;
  line-height: 1.6;
}
</style>
