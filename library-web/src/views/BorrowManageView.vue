<!-- 借阅管理页面，按角色展示读者或管理员工台并处理借出、归还和续借；无props，不对外触发自定义事件。 -->
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createBorrow,
  getBorrowContext,
  getBorrowRecords,
  renewBorrow,
  returnBorrow,
} from '../api/borrow'
import { hasPermission } from '../utils/permission'

const createFilters = () => ({
  readerKeyword: '',
  bookKeyword: '',
  status: '',
  startDate: '',
  endDate: '',
})

const context = ref(null)
const records = ref([])
const filters = reactive(createFilters())
const borrowForm = reactive({ userId: '', bookId: '', borrowDays: 30, remark: '' })
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const identityLoading = ref(false)
const listLoading = ref(false)
const submitting = ref(false)
const returningId = ref(null)
const renewingId = ref(null)
const errorMessage = ref('')
const successMessage = ref('')

const canViewAllRecords = computed(() => hasPermission('borrow:view-all'))
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))
const activeCount = computed(() => context.value?.currentBorrowCount || 0)
const maxBorrowCount = computed(() => context.value?.maxBorrowCount || 5)

/** 列表渲染时格式化日期时间。 @param {string} value 原始日期时间 @returns {string} 本地日期时间或占位符 */
function formatDateTime(value) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

/** 列表渲染时统一借出状态文案。 @param {string} status 服务端状态文案 @returns {string} 页面状态文案 */
function statusText(status) {
  return status === '借阅中' ? '借出中' : status
}

/** 根据归还状态和应还日期生成行状态样式。 @param {Object} record 借阅记录 @returns {string} CSS类名 */
function statusClass(record) {
  if (record.status === '已逾期') return 'status overdue'
  if (record.status === '已归还') return 'status returned'
  return 'status borrowing'
}

/** 请求借阅记录前组合分页参数并过滤空筛选值。 @returns {Object} 查询参数 */
function buildParams() {
  const params = { pageNum: pageNum.value, pageSize: pageSize.value }
  Object.entries(filters).forEach(([key, value]) => {
    if (value !== '') params[key] = value
  })
  if (!canViewAllRecords.value) delete params.readerKeyword
  return params
}

/** 查询、分页及借还操作完成后刷新当前借阅记录。 */
async function loadRecords() {
  if (!context.value) return
  listLoading.value = true
  try {
    const result = await getBorrowRecords(buildParams())
    records.value = result.list || []
    total.value = result.total || 0
    pageNum.value = result.pageNum
    pageSize.value = result.pageSize
  } catch (error) {
    errorMessage.value = error.message
    records.value = []
  } finally {
    listLoading.value = false
  }
}

/** 加载借阅上下文和记录，读者身份变化时可重置筛选。 @param {boolean} resetFilters 是否恢复默认筛选 */
async function loadWorkspace(resetFilters = false) {
  identityLoading.value = true
  errorMessage.value = ''
  if (resetFilters) {
    Object.assign(filters, createFilters())
    pageNum.value = 1
  }

  try {
    const data = await getBorrowContext()
    context.value = data
    borrowForm.borrowDays = data.defaultBorrowDays || 30

    if (data.roleType === 'READER') {
      borrowForm.userId = data.currentUser.id
    } else if (!data.readers.some((reader) => reader.id === Number(borrowForm.userId))) {
      borrowForm.userId = ''
    }
    if (!data.availableBooks.some((book) => book.id === Number(borrowForm.bookId))) {
      borrowForm.bookId = ''
    }
    await loadRecords()
  } catch (error) {
    context.value = null
    records.value = []
    total.value = 0
    errorMessage.value = error.message
  } finally {
    identityLoading.value = false
  }
}

/** 点击查询时回到第一页刷新借阅记录。 */
function handleSearch() {
  pageNum.value = 1
  successMessage.value = ''
  errorMessage.value = ''
  loadRecords()
}

/** 点击重置时恢复默认筛选并刷新借阅工作台。 */
function resetSearch() {
  Object.assign(filters, createFilters())
  pageNum.value = 1
  successMessage.value = ''
  errorMessage.value = ''
  loadRecords()
}

/** 点击分页时加载有效目标页。 @param {number} page 目标页码 */
function goToPage(page) {
  if (page < 1 || page > pageCount.value || page === pageNum.value) return
  pageNum.value = page
  loadRecords()
}

/** 修改每页条数后回到第一页重新查询。 */
function changePageSize() {
  pageNum.value = 1
  loadRecords()
}

/** 借出成功或切换读者时清空借出表单。 */
function resetBorrowForm() {
  Object.assign(borrowForm, {
    userId: canViewAllRecords.value ? '' : context.value.currentUser.id,
    bookId: '',
    borrowDays: context.value.defaultBorrowDays || 30,
    remark: '',
  })
}

/** 管理员提交借出表单，成功后重置表单并刷新工作台。 */
async function submitBorrow() {
  submitting.value = true
  errorMessage.value = ''
  successMessage.value = ''
  try {
    const result = await createBorrow({
      userId: Number(borrowForm.userId),
      bookId: Number(borrowForm.bookId),
      borrowDays: Number(borrowForm.borrowDays),
      remark: borrowForm.remark.trim() || null,
    })
    successMessage.value = `借出成功，应还时间：${formatDateTime(result.dueTime)}`
    resetBorrowForm()
    await loadWorkspace()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    submitting.value = false
  }
}

/** 二次确认后归还指定记录。 @param {Object} record 借阅记录 */
async function handleReturn(record) {
  if (!window.confirm(`确定归还《${record.bookName}》吗？`)) return
  returningId.value = record.id
  errorMessage.value = ''
  successMessage.value = ''
  try {
    const result = await returnBorrow(record.id)
    successMessage.value = result.overdueDays > 0
      ? `归还成功，已逾期 ${result.overdueDays} 天`
      : '归还成功，未逾期'
    await loadWorkspace()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    returningId.value = null
  }
}

/** 输入1至7天续借天数并提交，空输入使用服务端默认值。 @param {Object} record 借阅记录 */
async function handleRenew(record) {
  const input = window.prompt('请输入续借天数（1-7天）', '7')
  if (input === null) return
  const renewDays = Number(input)
  if (!Number.isInteger(renewDays) || renewDays < 1 || renewDays > 7) {
    errorMessage.value = '每次续借天数必须在1到7天之间'
    return
  }

  renewingId.value = record.id
  errorMessage.value = ''
  successMessage.value = ''
  try {
    const result = await renewBorrow(record.id, renewDays)
    successMessage.value = `续借成功，新应还时间：${formatDateTime(result.dueTime)}`
    await loadWorkspace()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    renewingId.value = null
  }
}

// 页面挂载后恢复当前用户身份、可借图书和借阅记录。
onMounted(() => {
  loadWorkspace(true)
})
</script>

<template>
  <section class="borrow-page">
    <header class="page-header">
      <div>
        <p class="eyebrow">CIRCULATION MANAGEMENT</p>
        <h1>借阅管理</h1>
        <p>办理图书借出与归还，实时掌握借阅状态和逾期天数</p>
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
      <div class="empty-icon" aria-hidden="true">···</div>
      <h2>{{ identityLoading ? '正在加载借阅工作台' : '暂时无法进入借阅工作台' }}</h2>
      <p>当前账号需具有借阅记录查询权限。</p>
      <button v-if="!identityLoading" type="button" class="secondary-button" @click="loadWorkspace(true)">重新加载</button>
      <div class="permission-hints">
        <span>管理员、馆员：按权限查看记录并办理借还</span>
        <span>读者：仅查询本人借阅记录</span>
      </div>
    </div>

    <template v-else>
      <div class="summary-grid">
        <article class="summary-card identity-card">
          <span class="summary-label">当前身份</span>
          <strong>{{ context.currentUser.realName }}</strong>
          <small>{{ context.currentUser.username }} · {{ context.currentUser.roleName }}</small>
          <span class="role-badge" :class="{ reader: !canViewAllRecords }">{{ context.currentUser.roleName }}</span>
        </article>
        <article class="summary-card">
          <span class="summary-label">当前借出</span>
          <strong>{{ activeCount }} <small>/ {{ maxBorrowCount }} 本</small></strong>
          <span class="summary-note">逾期未还图书仍计入可借数量</span>
        </article>
        <article class="summary-card">
          <span class="summary-label">默认借期</span>
          <strong>{{ context.defaultBorrowDays }} <small>天</small></strong>
          <span class="summary-note">续借最多 {{ context.maxRenewCount }} 次，每次 1–{{ context.maxRenewDays }} 天</span>
        </article>
        <article class="summary-card">
          <span class="summary-label">当前可借图书</span>
          <strong>{{ context.availableBooks.length }} <small>种</small></strong>
          <span class="summary-note">仅展示在架且有可借库存的图书</span>
        </article>
      </div>

      <section v-if="hasPermission('borrow:create')" class="panel borrow-panel">
        <div class="panel-header">
          <div><span class="title-marker"></span><h2>借出登记</h2></div>
          <span class="panel-tip">借出成功后自动扣减可借库存</span>
        </div>
        <form class="borrow-form" @submit.prevent="submitBorrow">
          <label>
            <span>借阅人 <em>*</em></span>
            <select v-model="borrowForm.userId" required :disabled="!canViewAllRecords">
              <option value="" disabled>请选择读者</option>
              <option
                v-for="reader in context.readers"
                :key="reader.id"
                :value="reader.id"
                :disabled="reader.status !== 1"
              >{{ reader.realName }}（{{ reader.username }}）{{ reader.status !== 1 ? ' - 已冻结' : '' }}</option>
            </select>
          </label>
          <label class="book-select">
            <span>图书 <em>*</em></span>
            <select v-model="borrowForm.bookId" required>
              <option value="" disabled>请选择在架图书</option>
              <option v-for="book in context.availableBooks" :key="book.id" :value="book.id">
                {{ book.bookName }}（可借 {{ book.availableQuantity }} 本）
              </option>
            </select>
          </label>
          <label class="days-field">
            <span>借期天数 <em>*</em></span>
            <input v-model.number="borrowForm.borrowDays" type="number" min="1" max="365" required />
          </label>
          <label class="remark-field">
            <span>备注</span>
            <input v-model="borrowForm.remark" maxlength="500" placeholder="可不填" />
          </label>
          <div class="borrow-actions">
            <button type="submit" class="primary-button" :disabled="submitting || identityLoading">
              {{ submitting ? '办理中...' : '确认借出' }}
            </button>
            <button type="button" class="secondary-button" @click="resetBorrowForm">重置</button>
          </div>
        </form>
      </section>

      <section class="panel records-panel">
        <div class="panel-header">
          <div><span class="title-marker"></span><h2>借阅记录</h2><span class="record-total">共 {{ total }} 条</span></div>
          <button type="button" class="refresh-button" :disabled="listLoading" @click="loadWorkspace()">
            {{ listLoading ? '刷新中...' : '刷新数据' }}
          </button>
        </div>

        <form class="filter-form" @submit.prevent="handleSearch">
          <label v-if="canViewAllRecords">
            <span>读者</span>
            <input v-model="filters.readerKeyword" placeholder="姓名或用户名" />
          </label>
          <label>
            <span>图书</span>
            <input v-model="filters.bookKeyword" placeholder="书名或 ISBN" />
          </label>
          <label>
            <span>状态</span>
            <select v-model="filters.status">
              <option value="">全部状态</option>
              <option value="借阅中">借出中</option>
              <option value="已逾期">已逾期</option>
              <option value="已归还">已归还</option>
            </select>
          </label>
          <label>
            <span>借阅开始日期</span>
            <input v-model="filters.startDate" type="date" />
          </label>
          <label>
            <span>借阅结束日期</span>
            <input v-model="filters.endDate" type="date" />
          </label>
          <div class="filter-actions">
            <button type="submit" class="primary-button">查询</button>
            <button type="button" class="secondary-button" @click="resetSearch">重置</button>
          </div>
        </form>

        <div class="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>读者</th><th>图书</th><th>借阅时间</th><th>应还时间</th>
                <th>归还时间</th><th>状态</th><th>逾期天数</th><th>备注</th><th>操作</th>
              </tr>
            </thead>
            <tbody v-if="!listLoading && records.length">
              <tr v-for="record in records" :key="record.id">
                <td><strong>{{ record.readerName }}</strong><small>{{ record.username }}</small></td>
                <td class="book-cell"><strong>{{ record.bookName }}</strong><small>{{ record.isbn || '无 ISBN' }}</small></td>
                <td>{{ formatDateTime(record.borrowTime) }}</td>
                <td :class="{ 'due-overdue': record.status === '已逾期' }">{{ formatDateTime(record.dueTime) }}</td>
                <td>{{ formatDateTime(record.returnTime) }}</td>
                <td>
                  <span :class="statusClass(record)">{{ statusText(record.status) }}</span>
                  <small v-if="!record.returnTime" class="renew-count">
                    续借 {{ record.renewCount || 0 }}/{{ context.maxRenewCount }} 次
                  </small>
                </td>
                <td>
                  <strong v-if="record.overdueDays > 0" class="overdue-days">{{ record.overdueDays }} 天</strong>
                  <span v-else class="not-overdue">未逾期</span>
                </td>
                <td class="remark-cell" :title="record.remark">{{ record.remark || '—' }}</td>
                <td>
                  <button
                    v-if="hasPermission('borrow:renew') && !record.returnTime && record.status === '借阅中' && (record.renewCount || 0) < context.maxRenewCount"
                    type="button"
                    class="renew-button"
                    :disabled="renewingId === record.id"
                    @click="handleRenew(record)"
                  >{{ renewingId === record.id ? '续借中...' : '续借' }}</button>
                  <button
                    v-if="hasPermission('borrow:return') && !record.returnTime"
                    type="button"
                    class="return-button"
                    :disabled="returningId === record.id"
                    @click="handleReturn(record)"
                  >{{ returningId === record.id ? '归还中...' : '归还' }}</button>
                  <span v-else-if="record.returnTime" class="completed-text">已完成</span>
                  <span v-else class="completed-text">只读</span>
                </td>
              </tr>
            </tbody>
          </table>
          <div v-if="listLoading" class="table-message">正在加载借阅记录...</div>
          <div v-else-if="!records.length" class="table-message">暂无符合条件的借阅记录</div>
        </div>

        <div class="pagination">
          <span>共 {{ total }} 条，每页
            <select v-model="pageSize" @change="changePageSize"><option :value="10">10</option><option :value="20">20</option><option :value="50">50</option></select>
            条
          </span>
          <div>
            <button type="button" :disabled="pageNum <= 1" @click="goToPage(pageNum - 1)">上一页</button>
            <span>{{ pageNum }} / {{ pageCount }}</span>
            <button type="button" :disabled="pageNum >= pageCount" @click="goToPage(pageNum + 1)">下一页</button>
          </div>
        </div>
      </section>
    </template>
  </section>
</template>

<style scoped>
.borrow-page {
  overflow: hidden;
  border: 1px solid var(--border-color);
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 8px 26px rgb(61 42 89 / 5%);
}

.page-header,
.panel-header,
.panel-header > div,
.borrow-actions,
.filter-actions,
.pagination,
.pagination > div {
  display: flex;
  align-items: center;
}

.page-header {
  justify-content: space-between;
  gap: 24px;
  padding: 25px 29px;
  border-bottom: 1px solid #eee9f4;
  background: radial-gradient(circle at 78% 10%, rgb(139 92 246 / 10%), transparent 19rem), linear-gradient(110deg, #fff, #fbf9ff);
}

.eyebrow {
  margin: 0 0 7px;
  color: #8b5cf6;
  font-size: 9px;
  font-weight: 700;
  letter-spacing: 2px;
}

h1,
h2,
p {
  margin-top: 0;
}

h1 {
  margin-bottom: 8px;
  color: #45345f;
  font-size: 27px;
}

.page-header > div > p:last-child {
  margin-bottom: 0;
  color: #91899c;
  font-size: 12px;
}

.session-tip {
  display: grid;
  flex-shrink: 0;
  gap: 3px 12px;
  align-items: center;
  padding: 10px 15px;
  border: 1px solid #e7e0ef;
  border-radius: 9px;
  background: #faf8fc;
}

.session-tip > span {
  grid-column: 1 / -1;
  color: #9a90a4;
  font-size: 10px;
}

.session-tip strong {
  color: #61526f;
  font-size: 13px;
}

.session-tip small {
  color: #8b5cf6;
  font-size: 11px;
}

.refresh-button {
  padding: 5px;
  border: 0;
  color: #927aa7;
  background: transparent;
  font-size: 11px;
}

button {
  font: inherit;
  cursor: pointer;
}

button:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.primary-button,
.secondary-button {
  min-height: 37px;
  padding: 8px 17px;
  border-radius: 7px;
  font-size: 12px;
  white-space: nowrap;
}

.primary-button {
  border: 1px solid #6d28d9;
  color: #fff;
  background: linear-gradient(110deg, #7c3aed, #5b21b6);
  box-shadow: 0 4px 12px rgb(109 40 217 / 16%);
}

.secondary-button {
  border: 1px solid #e4dcf0;
  color: #746583;
  background: #fff;
}

.message {
  margin: 16px 24px 0;
  padding: 11px 14px;
  border-radius: 7px;
  font-size: 12px;
}

.message.success {
  border: 1px solid #d9eee4;
  color: #358266;
  background: #f2faf6;
}

.message.error {
  border: 1px solid #f3d8df;
  color: #b45364;
  background: #fff8fa;
}

.identity-empty {
  padding: 80px 25px 95px;
  color: #9a90a4;
  text-align: center;
}

.empty-icon {
  display: grid;
  width: 54px;
  height: 54px;
  margin: 0 auto 19px;
  border: 1px solid #e1d5ef;
  border-radius: 15px;
  color: #8b5cf6;
  background: #f5effc;
  font-size: 15px;
  font-weight: 700;
  place-items: center;
}

.identity-empty h2 {
  margin-bottom: 10px;
  color: #665473;
  font-size: 19px;
}

.identity-empty p {
  font-size: 12px;
}

.permission-hints {
  display: flex;
  justify-content: center;
  gap: 24px;
  margin-top: 25px;
  color: #aa9db5;
  font-size: 11px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  padding: 22px 24px;
  background: #fcfafd;
}

.summary-card {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 112px;
  padding: 17px 18px;
  border: 1px solid #ece5f3;
  border-radius: 10px;
  background: #fff;
}

.summary-label {
  margin-bottom: 10px;
  color: #9c91a7;
  font-size: 10px;
}

.summary-card > strong {
  color: #5b4670;
  font-size: 23px;
}

.summary-card > strong small {
  color: #9c8aab;
  font-size: 12px;
  font-weight: 500;
}

.summary-card > small,
.summary-note {
  margin-top: 7px;
  color: #aa9fb4;
  font-size: 10px;
}

.role-badge {
  position: absolute;
  top: 15px;
  right: 15px;
  padding: 4px 8px;
  border-radius: 999px;
  color: #7c3aed;
  background: #f1e9fb;
  font-size: 9px;
}

.role-badge.reader {
  color: #388169;
  background: #edf7f2;
}

.panel {
  margin: 0 24px 22px;
  overflow: hidden;
  border: 1px solid #ece5f3;
  border-radius: 11px;
}

.panel-header {
  justify-content: space-between;
  min-height: 59px;
  padding: 13px 19px;
  border-bottom: 1px solid #f0eaf5;
  background: #fdfbfe;
}

.panel-header > div {
  gap: 9px;
}

.title-marker {
  width: 3px;
  height: 16px;
  border-radius: 2px;
  background: #7c3aed;
}

.panel-header h2 {
  margin: 0;
  color: #5c4a6d;
  font-size: 15px;
}

.panel-tip,
.record-total {
  color: #aa9fb4;
  font-size: 10px;
}

.borrow-form {
  display: grid;
  grid-template-columns: 1.2fr 1.6fr 0.65fr 1.25fr auto;
  gap: 13px;
  align-items: end;
  padding: 19px;
}

.borrow-form label,
.filter-form label {
  display: flex;
  flex-direction: column;
  gap: 7px;
  min-width: 0;
}

.borrow-form label > span,
.filter-form label > span {
  color: #7f728a;
  font-size: 10px;
  font-weight: 600;
}

em {
  color: #ce667a;
  font-style: normal;
}

input,
select {
  height: 37px;
  padding: 0 10px;
  border: 1px solid #e3dce9;
  border-radius: 7px;
  outline: none;
  color: #5c5067;
  background: #fff;
  font: inherit;
  font-size: 11px;
}

input:focus,
select:focus {
  border-color: #a78bfa;
  box-shadow: 0 0 0 3px rgb(139 92 246 / 9%);
}

select:disabled {
  color: #8b7e96;
  background: #f7f4f9;
}

.borrow-actions,
.filter-actions {
  gap: 7px;
}

.records-panel {
  margin-bottom: 24px;
}

.filter-form {
  display: grid;
  grid-template-columns: repeat(5, minmax(120px, 1fr)) auto;
  gap: 12px;
  align-items: end;
  padding: 17px 19px;
  border-bottom: 1px solid #f0eaf5;
}

.table-wrapper {
  overflow-x: auto;
}

table {
  width: 100%;
  min-width: 1120px;
  border-collapse: collapse;
  color: #756a7f;
  font-size: 11px;
}

th {
  padding: 12px 13px;
  color: #9b90a5;
  background: #fcfafd;
  font-size: 10px;
  font-weight: 600;
  text-align: left;
  white-space: nowrap;
}

td {
  padding: 14px 13px;
  border-bottom: 1px solid #f3eef6;
  white-space: nowrap;
}

tbody tr:hover {
  background: #fdfbff;
}

td > strong,
td > small {
  display: block;
}

td > strong {
  color: #5f506b;
  font-size: 11px;
}

td > small {
  margin-top: 5px;
  color: #afa4b8;
  font-size: 9px;
}

.book-cell {
  max-width: 190px;
}

.book-cell strong,
.remark-cell {
  overflow: hidden;
  text-overflow: ellipsis;
}

.status {
  display: inline-block;
  padding: 4px 8px;
  border-radius: 999px;
  font-size: 9px;
}

.status.borrowing {
  color: #6d50b2;
  background: #f0eafb;
}

.status.overdue,
.overdue-days,
.due-overdue {
  color: #c35f70;
}

.status.overdue {
  background: #fff0f3;
}

.status.returned {
  color: #4a876f;
  background: #edf7f2;
}

.not-overdue,
.completed-text {
  color: #aaa0b2;
  font-size: 10px;
}

.remark-cell {
  max-width: 130px;
}

.renew-count {
  margin-top: 6px;
  color: #a295ae;
}

.return-button,
.renew-button {
  padding: 5px 10px;
  border: 1px solid #d9c8ec;
  border-radius: 5px;
  color: #76549a;
  background: #faf6fe;
  font-size: 10px;
}

.renew-button {
  margin-right: 5px;
  border-color: #d5e5dd;
  color: #4d856e;
  background: #f3faf6;
}

.table-message {
  padding: 55px 20px;
  color: #a99eb2;
  font-size: 12px;
  text-align: center;
}

.pagination {
  justify-content: space-between;
  padding: 14px 19px;
  color: #a296ac;
  font-size: 10px;
}

.pagination > div {
  gap: 12px;
}

.pagination button {
  padding: 5px 10px;
  border: 1px solid #e6deed;
  border-radius: 5px;
  color: #81708e;
  background: #fff;
  font-size: 10px;
}

.pagination select {
  width: 56px;
  height: 28px;
  margin: 0 4px;
}

@media (max-width: 1250px) {
  .summary-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .borrow-form {
    grid-template-columns: repeat(2, 1fr);
  }

  .borrow-actions {
    justify-content: flex-end;
  }

  .filter-form {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 720px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
    padding: 22px 20px;
  }

  .session-tip {
    width: 100%;
    box-sizing: border-box;
  }

  .permission-hints {
    align-items: center;
    flex-direction: column;
    gap: 8px;
  }

  .summary-grid,
  .borrow-form,
  .filter-form {
    grid-template-columns: 1fr;
  }

  .summary-grid {
    padding: 18px;
  }

  .panel {
    margin-right: 18px;
    margin-left: 18px;
  }
}
</style>