import { ref } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const MAX_IMAGE_SIZE = 2 * 1024 * 1024

export function parseStoredImages(record) {
  const urls = []
  const append = image => {
    const url = typeof image === 'string'
      ? image.trim()
      : (image?.url || image?.imageUrl || '').trim()
    if (url && !urls.includes(url)) urls.push(url)
  }
  const appendField = value => {
    if (Array.isArray(value)) {
      value.forEach(append)
      return
    }
    if (typeof value !== 'string' || !value.trim()) return
    try {
      const parsed = JSON.parse(value)
      if (Array.isArray(parsed)) parsed.forEach(append)
      else append(value)
    } catch {
      append(value)
    }
  }

  append(record?.coverImage || record?.cover || record?.photo)
  appendField(record?.imageUrls)
  appendField(record?.images)
  return urls
}

export function useMinioImages(folder, maxCount = 5) {
  const formImages = ref([])
  const fileInput = ref(null)
  const draggedImageIndex = ref(-1)
  const dragOverImageIndex = ref(-1)

  function setImages(images) {
    const uniqueImages = []
    for (const image of images || []) {
      const url = typeof image === 'string' ? image.trim() : image?.url?.trim()
      if (url && !uniqueImages.includes(url)) uniqueImages.push(url)
    }
    formImages.value = uniqueImages.slice(0, maxCount)
  }

  function removeImage(index) {
    formImages.value.splice(index, 1)
  }

  function handleImageDragStart(event, index) {
    draggedImageIndex.value = index
    dragOverImageIndex.value = index
    event.dataTransfer.effectAllowed = 'move'
    event.dataTransfer.setData('text/plain', String(index))
  }

  function handleImageDragOver(event, index) {
    event.preventDefault()
    event.dataTransfer.dropEffect = 'move'
    dragOverImageIndex.value = index
  }

  function handleImageDrop(event, targetIndex) {
    event.preventDefault()
    const sourceIndex = draggedImageIndex.value
    if (sourceIndex >= 0 && targetIndex >= 0 && sourceIndex !== targetIndex) {
      const sourceImage = formImages.value[sourceIndex]
      formImages.value[sourceIndex] = formImages.value[targetIndex]
      formImages.value[targetIndex] = sourceImage
    }
    resetImageDrag()
  }

  function resetImageDrag() {
    draggedImageIndex.value = -1
    dragOverImageIndex.value = -1
  }

  function imageDragStyle(index) {
    if (draggedImageIndex.value === index) {
      return { opacity: 0.45, transform: 'scale(0.96)' }
    }
    if (draggedImageIndex.value >= 0 && dragOverImageIndex.value === index) {
      return { borderColor: '#409eff', boxShadow: '0 0 0 3px rgba(64, 158, 255, 0.2)' }
    }
    return {}
  }

  async function handleFileChange(event) {
    const input = event.target
    const files = Array.from(input.files || [])
    if (!files.length) return

    try {
      const remaining = maxCount - formImages.value.length
      if (files.length > remaining) {
        ElMessage.error(`最多只能上传${maxCount}张照片，当前还剩${remaining}张额度`)
        return
      }
      for (const file of files) {
        if (!file.type.startsWith('image/')) {
          ElMessage.error('只能上传图片')
          return
        }
        if (file.size > MAX_IMAGE_SIZE) {
          ElMessage.error('图片不能超过2MB，建议200KB以内')
          return
        }
      }

      let successCount = 0
      for (const file of files) {
        const formData = new FormData()
        formData.append('file', file)
        formData.append('folder', folder)
        try {
          const { data: response } = await axios.post('/api/v1/files/upload', formData, {
            headers: {
              Authorization: `Bearer ${localStorage.getItem('token') || ''}`
            }
          })
          if (response.code === 200 && response.data?.url) {
            formImages.value.push(response.data.url)
            successCount++
          } else {
            ElMessage.error(response.message || `${file.name} 上传失败`)
          }
        } catch {
          ElMessage.error(`${file.name} 上传失败`)
        }
      }

      if (successCount > 0) {
        ElMessage.success(`成功上传 ${successCount} 张图片`)
      } else {
        ElMessage.error('图片上传失败，请检查 MinIO 服务')
      }
    } finally {
      input.value = ''
    }
  }

  return {
    fileInput,
    formImages,
    handleImageDragStart,
    handleImageDragOver,
    handleImageDrop,
    resetImageDrag,
    imageDragStyle,
    handleFileChange,
    removeImage,
    setImages
  }
}
