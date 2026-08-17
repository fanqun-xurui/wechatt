<template>
  <div class="rich-text-editor">
    <div class="editor-toolbar" role="toolbar" aria-label="富文本编辑工具栏">
      <button type="button" title="撤销" @mousedown.prevent @click="runCommand('undo')">↶</button>
      <button type="button" title="重做" @mousedown.prevent @click="runCommand('redo')">↷</button>
      <span class="toolbar-divider"></span>
      <button type="button" title="加粗" @mousedown.prevent @click="runCommand('bold')"><strong>B</strong></button>
      <button type="button" title="斜体" @mousedown.prevent @click="runCommand('italic')"><em>I</em></button>
      <button type="button" title="下划线" @mousedown.prevent @click="runCommand('underline')"><u>U</u></button>
      <button type="button" title="删除线" @mousedown.prevent @click="runCommand('strikeThrough')"><s>S</s></button>
      <span class="toolbar-divider"></span>
      <button type="button" title="左对齐" @mousedown.prevent @click="runCommand('justifyLeft')">左</button>
      <button type="button" title="居中" @mousedown.prevent @click="runCommand('justifyCenter')">中</button>
      <button type="button" title="右对齐" @mousedown.prevent @click="runCommand('justifyRight')">右</button>
      <span class="toolbar-divider"></span>
      <button type="button" title="清除格式" @mousedown.prevent @click="clearFormatting">清除格式</button>
    </div>

    <div
      ref="editorRef"
      class="editor-content"
      contenteditable="true"
      role="textbox"
      aria-multiline="true"
      :data-placeholder="placeholder"
      @input="syncValue"
      @blur="handleBlur"
    ></div>

    <div class="editor-footer">{{ textLength }} 字</div>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref, watch } from 'vue'

defineOptions({
  name: 'RichTextEditor'
})

const props = defineProps({
  modelValue: {
    type: String,
    default: ''
  },
  placeholder: {
    type: String,
    default: '请输入内容'
  }
})

const emit = defineEmits(['update:modelValue', 'change', 'blur'])
const editorRef = ref(null)
const textLength = ref(0)

function normalizeHtml(html) {
  const value = (html || '').trim()
  if (!value || value === '<br>' || value === '<div><br></div>' || value === '<p><br></p>') {
    return ''
  }
  return value
}

function updateTextLength() {
  textLength.value = (editorRef.value?.innerText || '').trim().length
}

function setEditorHtml(value) {
  if (!editorRef.value) return
  const nextValue = value || ''
  if (normalizeHtml(editorRef.value.innerHTML) !== normalizeHtml(nextValue)) {
    editorRef.value.innerHTML = nextValue
  }
  updateTextLength()
}

function syncValue() {
  if (!editorRef.value) return
  const html = normalizeHtml(editorRef.value.innerHTML)
  updateTextLength()
  emit('update:modelValue', html)
  emit('change', html)
}

function runCommand(command, value = null) {
  editorRef.value?.focus()
  document.execCommand(command, false, value)
  syncValue()
}

function clearFormatting() {
  runCommand('removeFormat')
  runCommand('unlink')
}

function handleBlur() {
  syncValue()
  emit('blur')
}

watch(
  () => props.modelValue,
  value => nextTick(() => setEditorHtml(value))
)

onMounted(() => setEditorHtml(props.modelValue))
</script>

<style scoped>
.rich-text-editor {
  width: 100%;
  overflow: hidden;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fff;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.rich-text-editor:focus-within {
  border-color: #409eff;
  box-shadow: 0 0 0 1px #409eff inset;
}

.editor-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
  padding: 8px;
  border-bottom: 1px solid #ebeef5;
  background: #f8f9fb;
}

.editor-toolbar button,
.format-select {
  height: 28px;
  padding: 0 8px;
  border: 1px solid transparent;
  border-radius: 4px;
  background: transparent;
  color: #303133;
  font-size: 12px;
  cursor: pointer;
}

.editor-toolbar button:hover,
.format-select:hover {
  border-color: #c6e2ff;
  background: #ecf5ff;
  color: #409eff;
}

.format-select {
  border-color: #dcdfe6;
  background: #fff;
}

.toolbar-divider {
  width: 1px;
  height: 20px;
  margin: 0 2px;
  background: #dcdfe6;
}

.editor-content {
  min-height: 240px;
  max-height: 420px;
  overflow-y: auto;
  box-sizing: border-box;
  padding: 14px 16px;
  color: #303133;
  font-size: 14px;
  line-height: 1.75;
  outline: none;
  word-break: break-word;
}

.editor-content:empty::before {
  color: #a8abb2;
  content: attr(data-placeholder);
  pointer-events: none;
}

.editor-content :deep(img) {
  max-width: 100%;
  height: auto;
}

.editor-content :deep(blockquote) {
  margin: 10px 0;
  padding: 8px 12px;
  border-left: 4px solid #409eff;
  background: #f5f7fa;
  color: #606266;
}

.editor-footer {
  padding: 4px 10px 6px;
  color: #909399;
  font-size: 11px;
  text-align: right;
}
</style>
