import axios from 'axios'
import { ElMessage, ElLoading } from 'element-plus'
// 创建 axios 实例
const service = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api', // 从环境变量获取基础地址
    timeout: 10000, // 请求超时时间
    headers: {
    'Content-Type': 'application/json;charset=utf-8'
  }
})

// 加载实例
let loadingInstance = null
import Cookies from 'js-cookie';
// 请求拦截器
service.interceptors.request.use(
  (config) => {
    // 显示加载状态
    if (config.showLoading !== false) {
      loadingInstance = ElLoading.service({
        lock: true,
        text: '处理中...',
        background: 'rgba(0, 0, 0, 0.1)'
      })
    }

    // 添加 token
    // const token = localStorage.getItem('token')
    const token = Cookies.get('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    // 关闭加载
    if (loadingInstance) loadingInstance.close()
    ElMessage.error('请求参数错误')
    return Promise.reject(error)
  }
)

// 响应拦截器
service.interceptors.response.use(
  (response) => {
    // 关闭加载
    if (loadingInstance) loadingInstance.close()

    const res = response.data

    // 统一处理业务错误
    if (res.code !== 200) {
      ElMessage.error(res.message || '操作失败')
      return Promise.reject(new Error(res.message || 'Error'))
    }
    return res
  },
  (error) => {
    // 关闭加载
    if (loadingInstance) loadingInstance.close()

    // 处理 HTTP 错误
    if (error.response) {
      switch (error.response.status) {
        case 401:
          ElMessage.error('登录已过期，请重新登录')
          break
        case 403:
          ElMessage.error('没有权限执行该操作')
          break
        case 404:
          ElMessage.error('请求的资源不存在')
          break
        case 500:
          ElMessage.error('服务器内部错误')
          break
        default:
          ElMessage.error(`请求错误: ${error.response.status}`)
      }
    } else {
      ElMessage.error('网络连接异常，请检查网络')
    }
    return Promise.reject(error)
  }
)

// 封装 POST 请求
export const post = (url, data, config = {}) => {
  return service.post(url, data, config)
}

export default service
