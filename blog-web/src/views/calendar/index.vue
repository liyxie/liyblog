<template>
  <div class="calendar-container">
    <!-- 左侧事件详情区域 -->
    <div class="event-panel">
      <div v-if="selectedEvent" class="event-details">
        <h3>{{ isNewEvent ? '创建新事件' : '编辑事件' }}</h3>
        <el-form 
          ref="eventFormRef" 
          :model="selectedEvent" 
          :rules="formRules" 
          label-position="top"
        >
          <el-form-item label="标题" prop="title">
            <el-input 
              v-model="selectedEvent.title" 
              placeholder="事件标题" 
              maxlength="100"
              show-word-limit
            />
          </el-form-item>
          <el-form-item label="开始时间" prop="start">
            <el-date-picker
              v-model="selectedEvent.start"
              type="datetime"
              placeholder="选择开始时间"
              format="YYYY-MM-DD HH:mm"
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="结束时间" prop="end">
            <el-date-picker
              v-model="selectedEvent.end"
              type="datetime"
              placeholder="选择结束时间"
              format="YYYY-MM-DD HH:mm"
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="内容">
            <el-input
              v-model="selectedEvent.content"
              type="textarea"
              rows="4"
              placeholder="事件内容描述"
              maxlength="1000"
              show-word-limit
            />
          </el-form-item>
          <el-form-item label="背景颜色">
            <el-color-picker 
              v-model="selectedEvent.bgcolor" 
              :predefine="predefinedColors"
            />
          </el-form-item>
          <el-form-item label="全天事件">
            <el-switch 
              v-model="selectedEvent.allDay" 
              active-value="1"
              inactive-value="0"
            />
          </el-form-item>
          <div class="form-actions">
            <el-button 
              type="primary" 
              @click="saveEvent"
              :loading="saveLoading"
              :disabled="saveLoading || deleteLoading"
            >
              保存
            </el-button>
            <el-button 
              v-if="!isNewEvent && selectedEvent.deletable === '1'"
              type="danger" 
              @click="deleteEvent"
              :loading="deleteLoading"
              :disabled="saveLoading || deleteLoading"
            >
              删除
            </el-button>
            <el-button 
              @click="cancelEdit"
              :disabled="saveLoading || deleteLoading"
            >
              取消
            </el-button>
          </div>
        </el-form>
      </div>
      <div v-else class="no-event-selected">
        <el-empty description="选择或创建一个事件" class="empty">
          <el-button type="primary" @click="createNewEvent()">创建新事件</el-button>
        </el-empty>
        
        <!-- 快捷键帮助 -->
        <div class="keyboard-shortcuts">
          <h4>快捷键</h4>
          <div class="shortcut-list">
            <div class="shortcut-item">
              <kbd>Ctrl + N</kbd> <span>创建新事件</span>
            </div>
            <div class="shortcut-item">
              <kbd>Ctrl + S</kbd> <span>保存事件</span>
            </div>
            <div class="shortcut-item">
              <kbd>Esc</kbd> <span>取消编辑</span>
            </div>
            <div class="shortcut-item">
              <span>双击日期</span> <span>快速创建事件</span>
            </div>
            <div class="shortcut-item">
              <span>拖拽事件</span> <span>移动时间</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 右侧日历区域 -->
    <div class="calendar-panel" style="position: relative;">
      <!-- 加载覆盖层 -->
      <div v-if="calendarLoading" class="loading-overlay">
        <!-- <el-loading-icon size="large" /> -->
        <span style="margin-left: 8px;">加载中...</span>
      </div>
      
      <vue-cal
        v-bind="calendarConfig"
        locale="zh-cn"
        :dark="siteStore.isDark"
        :events="events"
        @event-click="handleEventClick"
        @event-dblclick="handleEventClick"
        @cell-dblclick="handleCellDblclick"
        @event-create="handleDragCreate"
        @event-drop="updateEventTime"
        @event-resize-end="updateEventTime"
      >
        <template #event="{ event }">
          <div class="vuecal__event-title">{{ event.title }}</div>
          <div class="vuecal__event-time">{{ formatTime(event.start) }} – {{ formatTime(event.end) }}</div>
          <div class="vuecal__event-content">{{ event.content }}</div>
        </template>
      </vue-cal>
    </div>

  </div>
</template>

<script setup name="Calendar">
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { VueCal } from 'vue-cal'
import { useSiteStore } from '@/store/moudel/site.js'
import { ElMessage, ElMessageBox } from 'element-plus'
import { 
  getUserCalendarList, 
  addCalendar, 
  updateCalendar, 
  deleteCalendar 
} from '@/api/calendar.js'

// 引入样式文件
import './index.scss' 

import 'vue-cal/style'
const siteStore = useSiteStore()
const eventFormRef = ref(null)

// 事件列表
const events = ref([])

// 当前选中的事件
const selectedEvent = ref(null)
// 是否为新事件
const isNewEvent = ref(false)
// 保存和删除按钮的加载状态
const saveLoading = ref(false)
const deleteLoading = ref(false)
// 日历数据加载状态
const calendarLoading = ref(false)

// 预定义颜色
const predefinedColors = ref([
  '#1976D2', '#42A5F5', '#66BB6A', '#FF7043', 
  '#AB47BC', '#26A69A', '#FFA726', '#EC407A'
])

// 表单验证规则
const formRules = {
  title: [
    { required: true, message: '请输入事件标题', trigger: 'blur' },
    { min: 1, max: 100, message: '标题长度在 1 到 100 个字符', trigger: 'blur' }
  ],
  start: [
    { required: true, message: '请选择开始时间', trigger: 'change' }
  ],
  end: [
    { required: true, message: '请选择结束时间', trigger: 'change' }
  ]
}

// Vue Cal配置
const calendarConfig = {
  views: ['year', 'month', 'week', 'day'],
  view: 'week',
  weekNumbers: true,
  eventsOnMonthView: true,
  editableEvents: { drag: true, resize: true, create: true, delete: false },
  eventCreateMinDrag: 20
}

// 组件挂载后加载数据
onMounted(() => {
  loadCalendarEvents()
  // 添加键盘快捷键支持
  document.addEventListener('keydown', handleKeydown)
})

// 组件卸载时清理事件监听
onUnmounted(() => {
  document.removeEventListener('keydown', handleKeydown)
})

// 键盘快捷键处理
const handleKeydown = (event) => {
  // Ctrl/Cmd + N: 创建新事件
  if ((event.ctrlKey || event.metaKey) && event.key === 'n') {
    event.preventDefault()
    createNewEvent()
  }
  // ESC: 取消编辑
  else if (event.key === 'Escape' && selectedEvent.value) {
    cancelEdit()
  }
  // Ctrl/Cmd + S: 保存事件
  else if ((event.ctrlKey || event.metaKey) && event.key === 's' && selectedEvent.value) {
    event.preventDefault()
    saveEvent()
  }
}

// 加载日历事件
const loadCalendarEvents = async () => {
  try {
    calendarLoading.value = true
    const response = await getUserCalendarList()
    if (response.code === 200) {
      // 转换数据格式以适配Vue Cal
      events.value = response.data.map(item => ({
        id: item.id,
        start: parseLocalDate(item.start),
        end: parseLocalDate(item.end),
        title: item.title,
        content: item.content || '',
        backgroundColor: item.bgcolor || '#1976D2',
        draggable: item.draggable === '1',
        resizable: item.resizable === '1',
        deletable: item.deletable === '1',
        allDay: item.allDay === '1',
        class: item.className || ''
      }))
    } else {
      ElMessage.error(response.message || '获取日历事件失败')
    }
  } catch (error) {
    console.error('加载日历事件失败:', error)
    if (error.response?.status === 401) {
      ElMessage.error('请先登录')
    } else if (error.response?.status === 403) {
      ElMessage.error('无权限访问')
    } else {
      ElMessage.error('网络错误，请检查网络连接')
    }
  } finally {
    calendarLoading.value = false
  }
}

// 创建新事件
const createNewEvent = (start = new Date(), end = new Date(start.getTime() + 60 * 60 * 1000)) => {

  selectedEvent.value = {
    title: '',
    start: formatDateTime(start),
    end: formatDateTime(end),
    content: '',
    bgcolor: generateRandomColor(),
    allDay: '0',
    draggable: '1',
    resizable: '1',
    deletable: '1'
  }
  isNewEvent.value = true
  
  // 自动聚焦到标题输入框
  nextTick(() => {
    const titleInput = document.querySelector('.event-details .el-input__inner')
    if (titleInput) {
      titleInput.focus()
    }
  })
}

function handleEventClick({ e, event }) {
  e.stopPropagation()
  selectedEvent.value = {
    id: event.id,
    title: event.title,
    start: formatDateTime(event.start),
    end: formatDateTime(event.end),
    content: event.content,
    bgcolor: event.backgroundColor,
    allDay: event.allDay ? '1' : '0',
    draggable: event.draggable ? '1' : '0',
    resizable: event.resizable ? '1' : '0',
    deletable: event.deletable ? '1' : '0'
  }
  isNewEvent.value = false
}

function handleCellDblclick({ cursor, cell }) {
  createNewEvent(cursor.date ?? cell.start)
}

function handleDragCreate({ event, resolve }) {
  resolve(false)
  createNewEvent(event.start, event.end)
}

async function updateEventTime({ event, external }) {
  if (external || saveLoading.value || !event.id || event.start >= event.end) return false
  const times = { start: formatDateTime(event.start), end: formatDateTime(event.end) }
  saveLoading.value = true
  try {
    await updateCalendar({ id: event.id, ...times })
    if (event.id === selectedEvent.value?.id) Object.assign(selectedEvent.value, times)
    ElMessage.success('事件时间已更新')
    return true
  } catch {
    ElMessage.error('更新时间失败，已恢复原位置')
    return false
  } finally {
    saveLoading.value = false
  }
}

// 保存事件
const saveEvent = async () => {
  if (!eventFormRef.value || saveLoading.value || deleteLoading.value) return
  saveLoading.value = true
  
  try {
    const valid = await eventFormRef.value.validate().catch(() => false)
    if (!valid) return

    // 验证时间
    const startDate = parseLocalDate(selectedEvent.value.start)
    const endDate = parseLocalDate(selectedEvent.value.end)
    
    if (startDate >= endDate) {
      ElMessage.error('结束时间必须晚于开始时间')
      return
    }

    // 检查时间是否过于久远
    const now = new Date()
    const oneYearFromNow = new Date(now.getFullYear() + 1, now.getMonth(), now.getDate())
    if (startDate > oneYearFromNow) {
      const result = await ElMessageBox.confirm(
        '事件时间超过一年，确定要创建吗？',
        '时间提醒',
        {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }
      ).catch(() => false)
      
      if (!result) return
    }

    const eventData = {
      title: selectedEvent.value.title.trim(),
      start: selectedEvent.value.start,
      end: selectedEvent.value.end,
      content: selectedEvent.value.content?.trim() || '',
      bgcolor: selectedEvent.value.bgcolor || '#1976D2',
      allDay: selectedEvent.value.allDay,
      draggable: selectedEvent.value.draggable,
      resizable: selectedEvent.value.resizable,
      deletable: selectedEvent.value.deletable
    }

    let response
    if (isNewEvent.value) {
      response = await addCalendar(eventData)
    } else {
      response = await updateCalendar({
        id: selectedEvent.value.id,
        ...eventData
      })
    }

    if (response.code === 200) {
      ElMessage.success({
        message: isNewEvent.value ? '事件创建成功！' : '事件更新成功！',
        type: 'success',
        duration: 2000
      })
      selectedEvent.value = null
      await loadCalendarEvents()
    } else {
      ElMessage.error(response.message || '保存失败，请重试')
    }
  } catch (error) {
    console.error('保存事件失败:', error)
    if (error === 'cancel') return
    
    if (error.response?.status === 401) {
      ElMessage.error('登录已过期，请重新登录')
    } else if (error.response?.status === 403) {
      ElMessage.error('无权限执行此操作')
    } else if (error.response?.status === 400) {
      ElMessage.error('数据格式错误，请检查输入内容')
    } else {
      ElMessage.error('保存失败，请检查网络连接后重试')
    }
  } finally {
    saveLoading.value = false
  }
}

// 删除事件
const deleteEvent = async () => {
  try {
    await ElMessageBox.confirm(
      `确定要删除事件"${selectedEvent.value.title}"吗？此操作不可恢复！`,
      '删除确认',
      {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning',
        customClass: 'delete-confirm-dialog'
      }
    )

    deleteLoading.value = true
    const response = await deleteCalendar([selectedEvent.value.id])
    
    if (response.code === 200) {
      ElMessage.success({
        message: '事件删除成功！',
        type: 'success',
        duration: 2000
      })
      selectedEvent.value = null
      await loadCalendarEvents()
    } else {
      ElMessage.error(response.message || '删除失败，请重试')
    }
  } catch (error) {
    if (error === 'cancel') return
    
    console.error('删除事件失败:', error)
    if (error.response?.status === 401) {
      ElMessage.error('登录已过期，请重新登录')
    } else if (error.response?.status === 403) {
      ElMessage.error('无权限删除此事件')
    } else if (error.response?.status === 404) {
      ElMessage.error('事件不存在或已被删除')
      selectedEvent.value = null
      await loadCalendarEvents()
    } else {
      ElMessage.error('删除失败，请检查网络连接后重试')
    }
  } finally {
    deleteLoading.value = false
  }
}

// 取消编辑
const cancelEdit = () => {
  selectedEvent.value = null
  isNewEvent.value = false
}

// 接口与日期选择器都使用没有时区后缀的本地日期时间，保留用户选中的时分。
function parseLocalDate(value) {
  return value instanceof Date ? value : new Date(value.replace(' ', 'T'))
}
function pad(value) {
  return String(value).padStart(2, '0')
}
function formatTime(date) {
  return pad(date.getHours()) + ':' + pad(date.getMinutes())
}
function formatDateTime(date) {
  const day = [date.getFullYear(), pad(date.getMonth() + 1), pad(date.getDate())].join('-')
  return day + ' ' + formatTime(date) + ':' + pad(date.getSeconds())
}

// 生成随机颜色
const generateRandomColor = () => {
  const colors = predefinedColors.value
  return colors[Math.floor(Math.random() * colors.length)]
}

</script>
<style lang="scss"> /* 这里不再需要 `scoped` 了 */
/* 组件内部的其他非模块化样式 */
</style>
