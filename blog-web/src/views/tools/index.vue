<template>
  <main class="tools-page">
    <h1>文本处理</h1>
    <form class="text-tool" @submit.prevent="processText">
      <fieldset>
        <legend>处理方式</legend>
        <div class="operations">
          <label><input v-model="operations" type="checkbox" value="newline" /> 将 \n 替换为换行</label>
          <label><input v-model="operations" type="checkbox" value="python" /> Python 字典转 JSON</label>
          <label><input v-model="operations" type="checkbox" value="pretty" /> JSON 美化</label>
        </div>
        <p class="hint">可多选，按上方顺序执行。与 JSON 操作组合时，字符串里的 \n 会保留为转义。</p>
      </fieldset>

      <div class="editors">
        <div class="editor">
          <div class="editor-heading">
            <label for="tool-text-input">输入文本</label>
            <label class="file-picker">
              读取文本文件
              <input type="file" accept=".txt,.json,.py,.md,.csv,.log,.tsv,text/*" @change="readTextFile" />
            </label>
          </div>
          <textarea id="tool-text-input" v-model="input" placeholder="粘贴要处理的文本" spellcheck="false"></textarea>
        </div>
        <label class="editor">
          处理结果
          <textarea v-model="output" readonly placeholder="处理后的文本会显示在这里" spellcheck="false"></textarea>
        </label>
      </div>

      <div class="actions">
        <button type="submit" :disabled="!input || !operations.length">处理文本</button>
        <button type="button" :disabled="!output" @click="copyResult">复制结果</button>
      </div>
      <p v-if="error" class="feedback error" role="alert">{{ error }}</p>
      <p class="feedback" role="status">{{ status }}</p>
    </form>
  </main>
</template>

<script setup>
import { nextTick, ref, watch } from 'vue'
import { transformText } from './textTransform.js'

const operations = ref([])
const input = ref('')
const output = ref('')
const error = ref('')
const status = ref('')
let latestFileRead = 0

watch([input, operations], () => {
  output.value = ''
  error.value = ''
  status.value = ''
})

function processText() {
  try {
    output.value = transformText(input.value, operations.value)
    error.value = ''
    status.value = '处理完成'
  } catch (failure) {
    output.value = ''
    error.value = failure.message
    status.value = ''
  }
}

async function copyResult() {
  try {
    await navigator.clipboard.writeText(output.value)
    status.value = '已复制结果'
  } catch {
    status.value = '自动复制失败，请选中结果后手动复制'
  }
}

async function readTextFile(event) {
  const picker = event.currentTarget
  const [file] = picker.files
  if (!file) return
  picker.value = ''
  const readId = ++latestFileRead
  const previousInput = input.value

  try {
    const text = new TextDecoder('utf-8', { fatal: true }).decode(await file.arrayBuffer())
    if (readId !== latestFileRead || input.value !== previousInput) return
    input.value = text
    await nextTick()
    if (readId === latestFileRead) {
      status.value = '已读取 ' + file.name
      error.value = ''
    }
  } catch {
    if (readId === latestFileRead) {
      error.value = '文件读取失败，请选择 UTF-8 编码的文本文件'
      status.value = ''
    }
  }
}
</script>

<style scoped>
.tools-page {
  width: min(100% - 2rem, 72rem);
  margin: calc(var(--header-height) + 24px) auto 2rem;
  color: var(--text-color1);
}

h1 {
  margin: 0 0 1rem;
}

.text-tool {
  padding: clamp(1rem, 3vw, 2rem);
  border: 1px solid var(--pagination-border-color);
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  background: var(--background-color);
}

fieldset {
  min-width: 0;
  margin: 0 0 1rem;
  padding: 0;
  border: 0;
}

legend,
.editor {
  font-weight: 600;
}

.operations,
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem 1.25rem;
  margin-top: 0.75rem;
}

.operations label {
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
}

.hint,
.feedback {
  margin: 0.75rem 0 0;
  font-size: 0.875rem;
}

.feedback:empty {
  margin: 0;
}

.editors {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 1rem;
}

.editor {
  display: grid;
  grid-template-rows: 2rem 1fr;
  gap: 0.5rem;
}

.editor-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
}

.file-picker {
  display: inline-flex;
  align-items: center;
  width: fit-content;
  padding: 0.4rem 0.7rem;
  border: 1px solid var(--pagination-border-color);
  border-radius: 6px;
  color: inherit;
  font-size: 0.875rem;
  font-weight: 400;
  cursor: pointer;
}

.file-picker input {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  opacity: 0;
}

.file-picker:focus-within {
  outline: 2px solid var(--theme-color);
}

textarea {
  box-sizing: border-box;
  display: block;
  width: 100%;
  min-height: 18rem;
  resize: vertical;
  padding: 0.75rem;
  border: 1px solid var(--pagination-border-color);
  border-radius: 8px;
  background: var(--background-color);
  color: inherit;
  font: 0.9rem/1.6 ui-monospace, Consolas, monospace;
}

textarea[readonly] {
  background: var(--text-color3);
}

button {
  padding: 0.5rem 0.9rem;
  border: 1px solid var(--theme-color);
  border-radius: 6px;
  background: var(--background-color);
  color: inherit;
  font: inherit;
  cursor: pointer;
}

button:disabled {
  opacity: 0.55;
  cursor: default;
}

.error {
  color: #bc303d;
}

:global([data-theme='dark']) .error {
  color: #ff929c;
}

@media (max-width: 680px) {
  .editors {
    grid-template-columns: 1fr;
  }

  textarea {
    min-height: 12rem;
  }
}
</style>
