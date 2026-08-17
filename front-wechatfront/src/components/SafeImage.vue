<template>
  <div class="safe-image" :class="{ 'is-error': failed }" @click="handleClick">
    <img
      v-if="!failed"
      :key="renderKey"
      :src="renderedSrc"
      :alt="alt"
      :style="{ objectFit: fit }"
      @load="handleLoad"
      @error="handleError"
    />
    <button v-else type="button" class="image-error" @click.stop="retry">
      <span>图片暂时无法加载</span>
      <small>点击重试</small>
    </button>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'

defineOptions({
  name: 'SafeImage'
})

const props = defineProps({
  src: {
    type: String,
    default: ''
  },
  alt: {
    type: String,
    default: '图片'
  },
  fit: {
    type: String,
    default: 'contain'
  }
})

const emit = defineEmits(['click', 'load', 'error'])
const renderedSrc = ref(props.src)
const renderKey = ref(0)
const retryCount = ref(0)
const failed = ref(!props.src)

watch(
  () => props.src,
  source => reset(source),
  { immediate: true }
)

function reset(source) {
  renderedSrc.value = source || ''
  retryCount.value = 0
  failed.value = !source
  renderKey.value++
}

function withCacheBuster(source) {
  if (!source) return ''
  const separator = source.includes('?') ? '&' : '?'
  return `${source}${separator}_image_retry=${Date.now()}`
}

function handleError(event) {
  if (retryCount.value === 0) {
    retryCount.value = 1
    renderedSrc.value = withCacheBuster(props.src)
    renderKey.value++
    return
  }
  failed.value = true
  emit('error', event)
}

function handleLoad(event) {
  failed.value = false
  emit('load', event)
}

function retry() {
  retryCount.value = 0
  failed.value = false
  renderedSrc.value = withCacheBuster(props.src)
  renderKey.value++
}

function handleClick(event) {
  if (!failed.value) emit('click', event)
}
</script>

<style scoped>
.safe-image {
  width: 100%;
  height: 100%;
  overflow: hidden;
  border-radius: inherit;
  background: #f0f2f5;
}

.safe-image img {
  display: block;
  width: 100%;
  height: 100%;
}

.image-error {
  display: flex;
  width: 100%;
  height: 100%;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 4px;
  border: 0;
  background: #eef1f5;
  color: #7c8798;
  cursor: pointer;
}

.image-error small {
  color: #409eff;
}
</style>
