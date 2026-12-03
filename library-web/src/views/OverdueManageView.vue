<!-- 逾期管理页面，展示待处理与已处理记录，支持归还续借、通知记录和读者本人视图；无props，不对外触发自定义事件。 -->
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createOverdueNotification,
  fetchOverdueContext,
  fetchOverdueNotifications,
  fetchOverdues,
  handleOverdue,
} from '../api/overdue'
import { hasPermission } from '../utils/permission'

const context = ref(null)
const records = ref([])
const notifications = ref([])
const loading = ref(false)
const notificationLoading = ref(false)
const notifyingId = ref(null)
const handleDialogVisible = ref(false)
const handleSubmitting = ref(false)
const handleTarget = ref(null)
const errorMessage = ref('')
const successMessage = ref('')
const dialogError = ref('')

const query = reactive({ userId: null, minOverdueDays: null, maxOverdueDays: null, processStatus: 'PENDING' })
const pagination = reactive({ pageNum: 1, pageSize: 10, total: 0 })
const notificationPagination = reactive({ pageNum: 1, pageSize: 10, total: 0 })
const handleForm = reactive({ handleType: 'RETURN', renewDays: 7, remark: '' })

const canViewAll = computed(() => Boolean(context.value?.canViewAll))
const canReturn = computed(() => hasPermission('borrow:return'))
const canRenew = computed(() => hasPermission('borrow:renew'))
const canHandle = computed(() => hasPermission('overdue:handle') && (canReturn.value || canRenew.value))
const canNotify = computed(() => hasPermission('overdue:notify'))
const maxOverdueDays = computed(() => records.value.reduce((max, item) => Math.max(max, item.overdueDays || 0), 0))
const pageCount = computed(() => Math.max(1, Math.ceil(pagination.total / pagination.pageSize)))
const notificationPageCount = computed(() => Math.max(1, Math.ceil(notificationPagination.total / notificationPagination.pageSize)))
const scopeText = computed(() => canViewAll.value
  ? '馆员 / 管理员可查看全部读者的逾期记录，登记处理并生成站内通知。'
  : '读者视角：仅显示本人的逾期记录和站内通知。')

/** 移除非空判断之外的空筛选值，生成请求参数。 @param {Object} source 原始筛选对象 @returns {Object} 请求参数 */
function buildParams(source) {
  return Object.fromEntries(Object.entries(source).filter(([, value]) => value !== null && value !== ''))
}

/** 按处理状态、读者、逾期区间和分页条件加载逾期清单。 */
async function loadRecords() {
  loading.value = true
  try {
    const data = await fetchOverdues(buildParams({
      ...query,
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
    }))
    records.value = data.list || []
    pagination.total = Number(data.total || 0)
  } catch (error) {
    errorMessage.value = error.message
    records.value = []
  } finally {
    loading.value = false
  }
}

/** 按当前通知页码加载权限范围内的逾期通知记录。 */
async function loadNotifications() {
  notificationLoading.value = true
  try {
    const data = await fetchOverdueNotifications({
      pageNum: notificationPagination.pageNum,
      pageSize: notificationPagination.pageSize,
    })
    notifications.value = data.list || []
    notificationPagination.total = Number(data.total || 0)
  } catch (error) {
    errorMessage.value = error.message
    notifications.value = []
  } finally {
    notificationLoading.value = false
  }
}

/** 页面初始化及处理完成后刷新身份上下文、逾期清单和通知记录。 */
async function loadWorkspace() {
  errorMessage.value = ''
  successMessage.value = ''
  try {
    context.value = await fetchOverdueContext()
    if (!canViewAll.value) query.userId = context.value.currentUser.id
    await Promise.all([loadRecords(), loadNotifications()])
  } catch (error) {
    context.value = null
    errorMessage.value = error.message
  }
}

/** 点击查询时回到第一页并刷新逾期清单。 */
function searchRecords() {
  errorMessage.value = ''
  successMessage.value = ''
  pagination.pageNum = 1
  loadRecords()
}

/** 点击重置时恢复默认筛选、分页和逾期清单。 */
function resetQuery() {
  query.userId = canViewAll.value ? null : context.value.currentUser.id
  query.minOverdueDays = null
  query.maxOverdueDays = null
  query.processStatus = 'PENDING'
  searchRecords()
}

/** 点击清单分页时加载有效目标页。 @param {number} page 目标页码 */
function goToPage(page) {
  if (page < 1 || page > pageCount.value || page === pagination.pageNum) return
  pagination.pageNum = page
  loadRecords()
}

/** 点击通知分页时加载有效目标页。 @param {number} page 目标页码 */
function goToNotificationPage(page) {
  if (page < 1 || page > notificationPageCount.value || page === notificationPagination.pageNum) return
  notificationPagination.pageNum = page
  loadNotifications()
}

/** 打开逾期处理弹窗并初始化默认归还方式。 @param {Object} row 待处理逾期记录 */
function openHandleDialog(row) {
  handleTarget.value = row
  handleForm.handleType = canReturn.value ? 'RETURN' : 'RENEW'
  handleForm.renewDays = context.value.maxRenewDays || 7
  handleForm.remark = ''
  dialogError.value = ''
  handleDialogVisible.value = true
}

/** 点击取消或遮罩时关闭弹窗，提交期间禁止关闭。 */
function closeHandleDialog() {
  if (!handleSubmitting.value) handleDialogVisible.value = false
}

/** 提交逾期归还或续借；续借时校验1至7天，成功后刷新整个工作台。 */
async function submitHandle() {
  if (!handleTarget.value || handleSubmitting.value) return
  handleSubmitting.value = true
  dialogError.value = ''
  try {
    await handleOverdue(handleTarget.value.borrowId, {
      handleType: handleForm.handleType,
      renewDays: handleForm.handleType === 'RENEW' ? handleForm.renewDays : null,
      remark: handleForm.remark.trim() || null,
    })
    successMessage.value = handleForm.handleType === 'RETURN'
      ? '归还处理成功，借阅状态及可借库存已同步。'
      : '续借处理成功，应还日期已更新。'
    errorMessage.value = ''
    handleDialogVisible.value = false
    await loadRecords()
  } catch (error) {
    dialogError.value = error.message
  } finally {
    handleSubmitting.value = false
  }
}

/** 二次确认后为指定逾期记录发送站内通知。 @param {Object} row 逾期清单记录 */
async function sendNotification(row) {
  if (notifyingId.value) return
  notifyingId.value = row.borrowId
  errorMessage.value = ''
  successMessage.value = ''
  try {
    await createOverdueNotification(row.borrowId)
    successMessage.value = `已生成发送给 ${row.readerName} 的站内逾期通知。`
    await Promise.all([loadRecords(), loadNotifications()])
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    notifyingId.value = null
  }
}

/** 列表渲染时格式化日期时间。 @param {string} value 原始日期时间 @returns {string} 本地日期时间或占位符 */
function formatDateTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : '—'
}

/** 清单渲染时格式化应还或处理日期。 @param {string} value 原始日期 @returns {string} 日期或占位符 */
function formatDate(value) {
  return value ? String(value).slice(0, 10) : '—'
}

// 页面挂载后按当前用户权限一次性加载逾期工作台。
onMounted(loadWorkspace)
</script>

<template>
  <section class="overdue-page">
    <header class="page-header">
      <div>
        <p class="eyebrow">OVERDUE REMINDER</p>
        <h1>逾期管理</h1>
        <p>{{ scopeText }}</p>
      </div>
      <div class="session-tip">
        <span>当前登录</span>
        <strong>{{ context?.currentUser?.realName || '身份加载中' }}</strong>
        <small v-if="context">{{ context.currentUser.roleName }}</small>
      </div>
    </header>

    <div v-if="successMessage" class="message success">{{ successMessage }}</div>
    <div v-if="errorMessage" class="message error">{{ errorMessage }}</div>

    <div v-if="!context" class="identity-empty">
      <h2>暂时无法进入逾期工作台</h2>
      <p>当前账号需具有逾期清单查询权限。</p>
      <button type="button" class="secondary-button" @click="loadWorkspace">重新加载</button>
    </div>

    <template v-else>
      <div class="summary-grid">
        <article class="summary-card"><span>当前清单</span><strong>{{ pagination.total }}</strong><small>符合当前筛选条件的记录</small></article>
        <article class="summary-card"><span>站内通知</span><strong>{{ notificationPagination.total }}</strong><small>{{ canViewAll ? '全部通知记录' : '本人的通知记录' }}</small></article>
        <article class="summary-card"><span>本页最长逾期</span><strong class="danger-text">{{ maxOverdueDays }} 天</strong><small>按自然日计算</small></article>
      </div>

      <section class="panel">
        <div class="panel-header">
          <div><span class="title-marker"></span><h2>逾期清单</h2></div>
          <div class="status-tabs">
            <button type="button" :class="{ active: query.processStatus === 'PENDING' }" @click="query.processStatus = 'PENDING'; searchRecords()">待处理</button>
            <button type="button" :class="{ active: query.processStatus === 'PROCESSED' }" @click="query.processStatus = 'PROCESSED'; searchRecords()">已处理</button>
          </div>
        </div>
        <p class="caliber">待处理：应还日期早于今天且借出中；已处理：保留处理时的逾期天数、方式与备注。</p>

        <form class="filter-form" @submit.prevent="searchRecords">
          <label v-if="canViewAll">
            <span>读者</span>
            <select v-model="query.userId">
              <option :value="null">全部读者</option>
              <option v-for="reader in context.readers" :key="reader.id" :value="reader.id">{{ reader.realName }}（{{ reader.username }}）</option>
            </select>
          </label>
          <label><span>逾期天数下限</span><input v-model.number="query.minOverdueDays" type="number" min="0" max="9999" placeholder="如 1" /></label>
          <label><span>逾期天数上限</span><input v-model.number="query.maxOverdueDays" type="number" min="0" max="9999" placeholder="如 30" /></label>
          <div class="filter-actions"><button type="submit" class="primary-button">查询</button><button type="button" class="secondary-button" @click="resetQuery">重置</button></div>
        </form>

        <div class="table-wrapper">
          <table>
            <thead><tr>
              <th>图书信息</th><th v-if="canViewAll">读者</th><th>借出时间</th><th>原应还日期</th><th>逾期天数</th><th>处理状态</th>
              <th v-if="query.processStatus === 'PROCESSED'">处理登记</th><th v-else>通知</th>
              <th v-if="query.processStatus === 'PENDING' && (canHandle || canNotify)">操作</th>
            </tr></thead>
            <tbody v-if="!loading && records.length">
              <tr v-for="row in records" :key="row.borrowId">
                <td class="book-cell"><strong>{{ row.bookName }}</strong><small>{{ row.isbn || `图书ID：${row.bookId}` }}</small></td>
                <td v-if="canViewAll"><strong>{{ row.readerName }}</strong><small>{{ row.username }}</small></td>
                <td>{{ formatDateTime(row.borrowTime) }}</td>
                <td class="due-date">{{ formatDate(row.dueTime) }}</td>
                <td><span class="days-badge">{{ row.overdueDays }} 天</span></td>
                <td><span class="status" :class="row.processStatus === 'PENDING' ? 'pending' : 'processed'">{{ row.processStatus === 'PENDING' ? '待处理' : '已处理' }}</span></td>
                <td v-if="query.processStatus === 'PROCESSED'" class="handle-cell">
                  <strong>{{ row.handleType === 'RETURN' ? '归还' : '续借' }} · {{ formatDateTime(row.handleTime) }}</strong>
                  <small :title="row.handleRemark">备注：{{ row.handleRemark || '无' }}</small>
                  <small v-if="row.returnTime">归还时间：{{ formatDateTime(row.returnTime) }}</small>
                </td>
                <td v-else><span class="notice-status" :class="{ sent: row.notified }">{{ row.notified ? '已通知' : '未通知' }}</span></td>
                <td v-if="query.processStatus === 'PENDING' && (canHandle || canNotify)" class="action-cell">
                  <button v-if="canHandle" type="button" class="handle-button" @click="openHandleDialog(row)">处理</button>
                  <button v-if="canNotify" type="button" class="notify-button" :disabled="row.notified || notifyingId === row.borrowId" @click="sendNotification(row)">
                    {{ notifyingId === row.borrowId ? '生成中...' : row.notified ? '已生成' : '生成通知' }}
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
          <div v-if="loading" class="table-message">正在加载逾期记录...</div>
          <div v-else-if="!records.length" class="table-message">当前筛选条件下没有逾期记录</div>
        </div>

        <div class="pagination">
          <span>共 {{ pagination.total }} 条，每页 <select v-model="pagination.pageSize" @change="searchRecords"><option :value="10">10</option><option :value="20">20</option><option :value="50">50</option></select> 条</span>
          <div><button type="button" :disabled="pagination.pageNum <= 1" @click="goToPage(pagination.pageNum - 1)">上一页</button><span>{{ pagination.pageNum }} / {{ pageCount }}</span><button type="button" :disabled="pagination.pageNum >= pageCount" @click="goToPage(pagination.pageNum + 1)">下一页</button></div>
        </div>
      </section>

      <section class="panel notification-panel">
        <div class="panel-header"><div><span class="title-marker"></span><h2>通知记录（站内）</h2></div><button type="button" class="refresh-button" @click="loadNotifications">{{ notificationLoading ? '刷新中...' : '刷新' }}</button></div>
        <p class="caliber">{{ canViewAll ? '展示全部读者的通知，同一借阅记录仅生成一次。' : '仅展示发送给当前读者的站内逾期通知。' }}</p>
        <div class="table-wrapper">
          <table>
            <thead><tr><th>通知时间</th><th v-if="canViewAll">接收人</th><th>图书</th><th>通知内容</th><th>发送方式</th></tr></thead>
            <tbody v-if="!notificationLoading && notifications.length">
              <tr v-for="notice in notifications" :key="notice.id">
                <td>{{ formatDateTime(notice.notifyTime) }}</td>
                <td v-if="canViewAll"><strong>{{ notice.recipientName }}</strong><small>{{ notice.username }}</small></td>
                <td>{{ notice.bookName }}</td><td class="notice-content" :title="notice.content">{{ notice.content }}</td><td><span class="status processed">站内记录</span></td>
              </tr>
            </tbody>
          </table>
          <div v-if="notificationLoading" class="table-message">正在加载通知记录...</div>
          <div v-else-if="!notifications.length" class="table-message">暂无站内逾期通知</div>
        </div>
        <div class="pagination"><span>共 {{ notificationPagination.total }} 条</span><div><button type="button" :disabled="notificationPagination.pageNum <= 1" @click="goToNotificationPage(notificationPagination.pageNum - 1)">上一页</button><span>{{ notificationPagination.pageNum }} / {{ notificationPageCount }}</span><button type="button" :disabled="notificationPagination.pageNum >= notificationPageCount" @click="goToNotificationPage(notificationPagination.pageNum + 1)">下一页</button></div></div>
      </section>
    </template>

    <div v-if="handleDialogVisible && handleTarget" class="modal-backdrop" @click.self="closeHandleDialog">
      <section class="handle-dialog" role="dialog" aria-modal="true" aria-labelledby="handle-title">
        <header><div><p class="eyebrow">PROCESS REGISTRATION</p><h2 id="handle-title">逾期处理登记</h2></div><button type="button" class="close-button" aria-label="关闭" @click="closeHandleDialog">×</button></header>
        <div class="handle-target"><strong>《{{ handleTarget.bookName }}》</strong><span>{{ handleTarget.readerName }} · 原应还 {{ formatDate(handleTarget.dueTime) }} · 已逾期 {{ handleTarget.overdueDays }} 天</span></div>
        <div v-if="dialogError" class="message error">{{ dialogError }}</div>
        <form @submit.prevent="submitHandle">
          <fieldset><legend>处理方式</legend><div class="type-options"><label :class="{ selected: handleForm.handleType === 'RETURN', disabled: !canReturn }"><input v-model="handleForm.handleType" type="radio" value="RETURN" :disabled="!canReturn" />归还<span>更新归还时间，可借库存 +1</span></label><label :class="{ selected: handleForm.handleType === 'RENEW', disabled: !canRenew }"><input v-model="handleForm.handleType" type="radio" value="RENEW" :disabled="!canRenew" />续借<span>沿用借阅模块续借次数限制</span></label></div></fieldset>
          <label v-if="handleForm.handleType === 'RENEW'" class="form-field"><span>续借天数</span><input v-model.number="handleForm.renewDays" type="number" min="1" :max="context.maxRenewDays || 7" required /><small>逾期续借从当前时间重新计算，每次最多 {{ context.maxRenewDays || 7 }} 天</small></label>
          <label class="form-field"><span>处理备注</span><textarea v-model="handleForm.remark" rows="4" maxlength="500" placeholder="可填写图书状况、沟通情况等处理说明"></textarea><small>{{ handleForm.remark.length }}/500</small></label>
          <p class="reuse-tip">归还与续借均复用借阅模块业务逻辑，保证借阅状态、库存与可借数量同步。</p>
          <footer><button type="button" class="secondary-button" :disabled="handleSubmitting" @click="closeHandleDialog">取消</button><button type="submit" class="primary-button" :disabled="handleSubmitting">{{ handleSubmitting ? '处理中...' : `确认${handleForm.handleType === 'RETURN' ? '归还' : '续借'}` }}</button></footer>
        </form>
      </section>
    </div>
  </section>
</template>

<style scoped>
.overdue-page { overflow: hidden; border: 1px solid var(--border-color); border-radius: 14px; background: #fff; box-shadow: 0 8px 26px rgb(61 42 89 / 5%); }
.page-header, .panel-header, .panel-header > div, .filter-actions, .pagination, .pagination > div { display: flex; align-items: center; }
.page-header { justify-content: space-between; gap: 24px; padding: 25px 29px; border-bottom: 1px solid #eee9f4; background: radial-gradient(circle at 78% 10%, rgb(139 92 246 / 10%), transparent 19rem), linear-gradient(110deg, #fff, #fbf9ff); }
.eyebrow { margin: 0 0 7px; color: #8b5cf6; font-size: 9px; font-weight: 700; letter-spacing: 2px; }
h1, h2, p { margin-top: 0; }
h1 { margin-bottom: 8px; color: #45345f; font-size: 27px; }
.page-header > div > p:last-child { margin-bottom: 0; color: #91899c; font-size: 12px; }
.session-tip { display: grid; flex-shrink: 0; gap: 3px 12px; padding: 10px 15px; border: 1px solid #e7e0ef; border-radius: 9px; background: #faf8fc; }
.session-tip > span { grid-column: 1 / -1; color: #9a90a4; font-size: 10px; }
.session-tip strong { color: #61526f; font-size: 13px; }.session-tip small { color: #8b5cf6; font-size: 11px; }
.message { margin: 16px 24px 0; padding: 11px 14px; border-radius: 7px; font-size: 12px; }.message.success { border: 1px solid #d9eee4; color: #358266; background: #f2faf6; }.message.error { border: 1px solid #f3d8df; color: #b45364; background: #fff8fa; }
.identity-empty { padding: 80px 25px; color: #91899c; text-align: center; }.identity-empty h2 { color: #665473; font-size: 19px; }.identity-empty p { font-size: 12px; }
.summary-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; padding: 20px 24px 0; }.summary-card { display: flex; flex-direction: column; gap: 7px; padding: 17px 19px; border: 1px solid #ece6f3; border-radius: 10px; background: #fcfbfe; }.summary-card > span { color: #91899c; font-size: 11px; }.summary-card strong { color: #514260; font-size: 25px; }.summary-card small { color: #a094aa; font-size: 10px; }.danger-text { color: #c75b6d !important; }
.panel { margin: 20px 24px 0; border: 1px solid #eee9f4; border-radius: 11px; }.panel:last-of-type { margin-bottom: 24px; }.panel-header { justify-content: space-between; gap: 16px; padding: 18px 20px; border-bottom: 1px solid #f0ebf5; }.panel-header > div { gap: 9px; }.panel-header h2 { margin: 0; color: #554562; font-size: 16px; }.title-marker { width: 3px; height: 17px; border-radius: 3px; background: #7c3aed; }.caliber { margin: 0; padding: 11px 20px; color: #9a90a4; background: #fcfbfe; font-size: 11px; }
.status-tabs { gap: 3px; padding: 3px; border-radius: 7px; background: #f3eff8; }.status-tabs button { padding: 6px 15px; border: 0; border-radius: 5px; color: #8b7e96; background: transparent; font-size: 11px; cursor: pointer; }.status-tabs button.active { color: #6d28d9; background: #fff; box-shadow: 0 2px 7px rgb(76 29 149 / 8%); }
.filter-form { display: flex; flex-wrap: wrap; gap: 13px; align-items: flex-end; padding: 17px 20px; border-bottom: 1px solid #f0ebf5; }.filter-form label, .form-field { display: flex; flex-direction: column; gap: 7px; color: #80738b; font-size: 11px; }.filter-form input, .filter-form select, .form-field input, .form-field textarea { min-height: 35px; padding: 7px 10px; border: 1px solid #e3dcea; border-radius: 6px; outline: none; color: #554a60; background: #fff; font-size: 12px; }.filter-form input { width: 130px; }.filter-form select { min-width: 190px; }.filter-form input:focus, .filter-form select:focus, .form-field input:focus, .form-field textarea:focus { border-color: #a78bfa; box-shadow: 0 0 0 3px rgb(139 92 246 / 9%); }
button { font: inherit; cursor: pointer; }button:disabled { cursor: not-allowed; opacity: 0.5; }.primary-button, .secondary-button { min-height: 35px; padding: 7px 17px; border-radius: 7px; font-size: 12px; }.primary-button { border: 1px solid #6d28d9; color: #fff; background: linear-gradient(110deg, #7c3aed, #5b21b6); }.secondary-button { border: 1px solid #e4dcf0; color: #746583; background: #fff; }.filter-actions { gap: 8px; }.refresh-button { padding: 5px; border: 0; color: #927aa7; background: transparent; font-size: 11px; }
.table-wrapper { overflow-x: auto; }table { width: 100%; border-collapse: collapse; white-space: nowrap; }th { padding: 12px 14px; color: #958a9f; background: #fcfbfd; font-size: 10px; font-weight: 500; text-align: left; }td { max-width: 270px; padding: 14px; border-top: 1px solid #f2eef6; color: #716579; font-size: 11px; vertical-align: middle; }td strong, td small { display: block; }td strong { color: #574a63; font-size: 12px; }td small { margin-top: 4px; color: #a195aa; font-size: 10px; }.book-cell { min-width: 155px; }.due-date { color: #b85b69; }.days-badge { display: inline-block; padding: 4px 9px; border-radius: 12px; color: #bd5667; background: #fff2f4; font-weight: 700; }.status, .notice-status { display: inline-block; padding: 4px 8px; border-radius: 5px; font-size: 10px; }.status.pending, .notice-status { color: #b85b69; background: #fff1f3; }.status.processed, .notice-status.sent { color: #43836a; background: #eef8f3; }.handle-cell { min-width: 195px; }.action-cell { min-width: 135px; }.handle-button, .notify-button { padding: 5px 8px; border: 0; border-radius: 5px; font-size: 10px; }.handle-button { color: #6d28d9; background: #f2ecfb; }.notify-button { margin-left: 5px; color: #aa772c; background: #fff7e9; }.notice-content { max-width: 450px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }.table-message { padding: 45px 20px; color: #a195aa; font-size: 12px; text-align: center; }
.pagination { justify-content: space-between; gap: 14px; padding: 15px 20px; border-top: 1px solid #f0ebf5; color: #9a90a4; font-size: 11px; }.pagination > div { gap: 10px; }.pagination button { padding: 5px 10px; border: 1px solid #e6dfed; border-radius: 5px; color: #7d6f88; background: #fff; font-size: 10px; }.pagination select { padding: 3px; border: 1px solid #e6dfed; border-radius: 4px; color: #7d6f88; }.notification-panel { margin-bottom: 24px; }
.modal-backdrop { position: fixed; z-index: 1000; inset: 0; display: grid; overflow-y: auto; padding: 30px 18px; background: rgb(38 25 52 / 45%); backdrop-filter: blur(3px); place-items: center; }.handle-dialog { width: min(540px, 100%); padding: 24px; border: 1px solid #eee7f4; border-radius: 14px; background: #fff; box-shadow: 0 24px 70px rgb(34 20 49 / 25%); }.handle-dialog > header { display: flex; align-items: flex-start; justify-content: space-between; margin-bottom: 18px; }.handle-dialog h2 { margin-bottom: 0; color: #514260; font-size: 20px; }.close-button { width: 30px; height: 30px; border: 0; border-radius: 6px; color: #978a9f; background: #f7f4fa; font-size: 20px; }.handle-target { display: flex; flex-direction: column; gap: 7px; padding: 14px 16px; border-left: 3px solid #7c3aed; border-radius: 5px; background: #faf8fd; }.handle-target strong { color: #554562; }.handle-target span { color: #91849b; font-size: 11px; }.handle-dialog .message { margin: 14px 0 0; }.handle-dialog form { margin-top: 20px; }fieldset { padding: 0; margin: 0 0 18px; border: 0; }legend, .form-field > span { margin-bottom: 9px; color: #706279; font-size: 12px; font-weight: 600; }.type-options { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }.type-options label { display: grid; grid-template-columns: 18px 1fr; gap: 4px 7px; padding: 13px; border: 1px solid #e7dfee; border-radius: 8px; color: #665674; cursor: pointer; font-size: 13px; }.type-options label.selected { border-color: #a78bfa; background: #faf7ff; }.type-options label.disabled { cursor: not-allowed; opacity: 0.45; }.type-options input { grid-row: 1 / 3; margin: 3px 0 0; accent-color: #7c3aed; }.type-options span { color: #9a8fa3; font-size: 10px; }.form-field { margin-bottom: 17px; }.form-field textarea { resize: vertical; line-height: 1.6; }.form-field small { color: #a195aa; font-size: 10px; }.reuse-tip { margin-bottom: 19px; padding: 10px 12px; border-radius: 6px; color: #8a7c94; background: #f8f5fb; font-size: 10px; line-height: 1.6; }.handle-dialog footer { display: flex; justify-content: flex-end; gap: 9px; }
@media (max-width: 800px) { .summary-grid { grid-template-columns: 1fr; }.page-header { align-items: flex-start; flex-direction: column; }.session-tip { display: none; }.panel, .summary-grid { margin-right: 14px; margin-left: 14px; }.summary-grid { padding-right: 0; padding-left: 0; }.filter-form label { flex: 1; }.filter-form input, .filter-form select { width: 100%; min-width: 120px; } }
@media (max-width: 520px) { .type-options { grid-template-columns: 1fr; }.pagination { align-items: flex-start; flex-direction: column; }.page-header { padding: 22px 20px; }.handle-dialog { padding: 19px; } }
</style>