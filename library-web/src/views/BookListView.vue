<!-- 图书管理页面，提供图书检索、新增编辑、删除、上下架和库存调整；无props，不对外触发自定义事件。 -->
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  changeBookStock,
  createBook,
  deleteBook,
  getBookCategories,
  getBookList,
  updateBook,
  updateBookStatus,
} from '../api/book'
import { hasPermission } from '../utils/permission'

const createQuery = () => ({ bookName: '', author: '', isbn: '', categoryId: '', status: '' })
const createBookForm = () => ({
  categoryId: '',
  bookName: '',
  author: '',
  isbn: '',
  publisher: '',
  publishDate: '',
  price: '',
  totalQuantity: 1,
  availableQuantity: 1,
  location: '',
  status: 1,
})

const books = ref([])
const categories = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const errorMessage = ref('')
const successMessage = ref('')
const query = reactive(createQuery())

const formVisible = ref(false)
const editingId = ref(null)
const submitting = ref(false)
const formError = ref('')
const bookForm = reactive(createBookForm())

const stockVisible = ref(false)
const stockSubmitting = ref(false)
const stockError = ref('')
const selectedBook = ref(null)
const stockForm = reactive({ changeType: 'INBOUND', quantity: 1, reason: '' })

const pageCount = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))
const formTitle = computed(() => (editingId.value ? '编辑图书' : '新增图书'))
const hasBookActions = computed(() => ['book:update', 'book:stock', 'book:status', 'book:delete']
  .some((permissionCode) => hasPermission(permissionCode)))

/** 页面初始化、查询和分页时加载图书，并同步服务端分页信息。 */
async function loadBooks() {
  loading.value = true
  errorMessage.value = ''
  const params = { pageNum: pageNum.value, pageSize: pageSize.value }
  Object.entries(query).forEach(([key, value]) => {
    if (value !== '') params[key] = value
  })

  try {
    const result = await getBookList(params)
    books.value = result.list || []
    total.value = result.total || 0
    pageNum.value = result.pageNum
    pageSize.value = result.pageSize
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loading.value = false
  }
}

/** 页面初始化时加载分类选项，供筛选和图书表单使用。 */
async function loadCategories() {
  try {
    categories.value = await getBookCategories()
  } catch (error) {
    errorMessage.value = error.message
  }
}

/** 点击查询时回到第一页并清空上次操作提示。 */
function handleSearch() {
  pageNum.value = 1
  successMessage.value = ''
  loadBooks()
}

/** 点击重置时清空筛选并恢复默认分页。 */
function resetSearch() {
  Object.assign(query, createQuery())
  pageNum.value = 1
  pageSize.value = 10
  successMessage.value = ''
  loadBooks()
}

/** 点击分页时加载有效目标页。 @param {number} page 目标页码 */
function goToPage(page) {
  if (page < 1 || page > pageCount.value || page === pageNum.value) return
  pageNum.value = page
  loadBooks()
}

/** 修改每页条数后回到第一页重新查询。 */
function changePageSize() {
  pageNum.value = 1
  loadBooks()
}

/** 点击新增时清空编辑ID并恢复默认图书表单。 */
function openCreateDialog() {
  editingId.value = null
  Object.assign(bookForm, createBookForm())
  formError.value = ''
  formVisible.value = true
}

/** 打开编辑弹窗并复制图书数据，避免直接修改列表行。 @param {Object} book 待编辑图书 */
function openEditDialog(book) {
  editingId.value = book.id
  Object.assign(bookForm, {
    categoryId: book.categoryId,
    bookName: book.bookName,
    author: book.author,
    isbn: book.isbn || '',
    publisher: book.publisher || '',
    publishDate: book.publishDate || '',
    price: book.price ?? '',
    totalQuantity: book.totalQuantity,
    availableQuantity: book.availableQuantity,
    location: book.location || '',
    status: book.status,
  })
  formError.value = ''
  formVisible.value = true
}

/** 点击取消或遮罩时关闭图书弹窗，提交期间禁止关闭。 */
function closeFormDialog() {
  if (!submitting.value) formVisible.value = false
}

/** 提交图书表单；编辑时保留可借库存输入，新增时以总库存初始化可借库存。 */
async function saveBook() {
  submitting.value = true
  formError.value = ''
  const payload = {
    categoryId: Number(bookForm.categoryId),
    bookName: bookForm.bookName.trim(),
    author: bookForm.author.trim(),
    isbn: bookForm.isbn.trim() || null,
    publisher: bookForm.publisher.trim() || null,
    publishDate: bookForm.publishDate || null,
    price: bookForm.price === '' ? null : Number(bookForm.price),
    totalQuantity: Number(bookForm.totalQuantity),
    availableQuantity: editingId.value
      ? Number(bookForm.availableQuantity)
      : Number(bookForm.totalQuantity),
    location: bookForm.location.trim() || null,
    status: Number(bookForm.status),
  }

  try {
    if (editingId.value) {
      await updateBook(editingId.value, payload)
      successMessage.value = '图书资料修改成功'
    } else {
      await createBook(payload)
      successMessage.value = '图书新增成功'
    }
    formVisible.value = false
    await loadBooks()
  } catch (error) {
    formError.value = error.message
  } finally {
    submitting.value = false
  }
}

/** 二次确认后删除图书；删除当前页最后一条时回退页码。 @param {Object} book 待删除图书 */
async function handleDelete(book) {
  if (!window.confirm(`确定删除《${book.bookName}》吗？`)) return
  successMessage.value = ''
  try {
    await deleteBook(book.id)
    if (books.value.length === 1 && pageNum.value > 1) pageNum.value -= 1
    successMessage.value = '图书删除成功'
    await loadBooks()
  } catch (error) {
    errorMessage.value = error.message
  }
}

/** 切换上下架状态；下架时必须先填写原因。 @param {Object} book 目标图书 */
async function handleStatus(book) {
  const targetStatus = book.status === 1 ? 0 : 1
  let reason = ''
  if (targetStatus === 0) {
    const input = window.prompt('请输入下架原因')
    if (input === null) return
    reason = input.trim()
    if (!reason) {
      window.alert('下架原因不能为空')
      return
    }
  }

  successMessage.value = ''
  try {
    await updateBookStatus(book.id, { status: targetStatus, reason })
    successMessage.value = targetStatus === 1 ? '图书上架成功' : '图书下架成功'
    await loadBooks()
  } catch (error) {
    errorMessage.value = error.message
  }
}

/** 打开库存弹窗并重置为入库一条。 @param {Object} book 目标图书 */
function openStockDialog(book) {
  selectedBook.value = book
  Object.assign(stockForm, { changeType: 'INBOUND', quantity: 1, reason: '' })
  stockError.value = ''
  stockVisible.value = true
}

/** 点击取消或遮罩时关闭库存弹窗，提交期间禁止关闭。 */
function closeStockDialog() {
  if (!stockSubmitting.value) stockVisible.value = false
}

/** 提交入库或出库数量和原因，成功后关闭弹窗并刷新库存。 */
async function saveStock() {
  stockSubmitting.value = true
  stockError.value = ''
  try {
    await changeBookStock(selectedBook.value.id, {
      changeType: stockForm.changeType,
      quantity: Number(stockForm.quantity),
      reason: stockForm.reason.trim(),
    })
    successMessage.value = '库存变动成功，库存流水已记录'
    stockVisible.value = false
    await loadBooks()
  } catch (error) {
    stockError.value = error.message
  } finally {
    stockSubmitting.value = false
  }
}

/** 列表渲染时格式化人民币价格。 @param {number|null} price 图书价格 @returns {string} 价格或占位符 */
function formatPrice(price) {
  return price === null || price === undefined ? '—' : `¥${Number(price).toFixed(2)}`
}

/** 列表渲染时将状态编码转换为上下架文案。 @param {number} status 图书状态编码 @returns {string} 状态文案 */
function statusText(status) {
  return status === 1 ? '已上架' : '已下架'
}

// 页面挂载后并行准备分类选项和图书第一页数据。
onMounted(() => {
  loadCategories()
  loadBooks()
})
</script>

<template>
  <section class="page-card">
    <div class="page-header">
      <div>
        <p class="eyebrow">BOOK COLLECTION</p>
        <h1>图书管理</h1>
        <p class="page-description">维护图书资料、上下架状态及馆藏库存</p>
      </div>
      <div class="header-actions">
        <button type="button" class="secondary-button" :disabled="loading" @click="loadBooks">
          <span class="refresh-icon" :class="{ spinning: loading }" aria-hidden="true">↻</span>
          {{ loading ? '加载中' : '刷新' }}
        </button>
        <button v-if="hasPermission('book:create')" type="button" class="primary-button" @click="openCreateDialog">＋ 新增图书</button>
      </div>
    </div>

    <form class="search-panel" @submit.prevent="handleSearch">
      <div class="search-grid">
        <label><span>书名</span><input v-model="query.bookName" placeholder="输入书名关键字" /></label>
        <label><span>作者</span><input v-model="query.author" placeholder="输入作者关键字" /></label>
        <label><span>ISBN</span><input v-model="query.isbn" placeholder="输入完整 ISBN" /></label>
        <label>
          <span>分类</span>
          <select v-model="query.categoryId">
            <option value="">全部分类</option>
            <option v-for="category in categories" :key="category.id" :value="category.id">
              {{ category.categoryName }}
            </option>
          </select>
        </label>
        <label>
          <span>上架状态</span>
          <select v-model="query.status">
            <option value="">全部状态</option>
            <option :value="1">已上架</option>
            <option :value="0">已下架</option>
          </select>
        </label>
      </div>
      <div class="search-actions">
        <button type="submit" class="primary-button">查询</button>
        <button type="button" class="secondary-button" @click="resetSearch">重置</button>
      </div>
    </form>

    <div class="list-toolbar">
      <div class="list-title">
        <span class="title-marker" aria-hidden="true"></span>
        <strong>图书列表</strong>
        <span class="record-count">共 {{ total }} 条</span>
      </div>
      <span class="data-caption">BOOK INFORMATION</span>
    </div>

    <div v-if="successMessage" class="operation-message success">{{ successMessage }}</div>
    <div v-if="errorMessage" class="operation-message error">{{ errorMessage }}</div>

    <div v-if="loading && books.length === 0 && !errorMessage" class="message">正在加载图书数据...</div>
    <div v-else-if="books.length === 0 && !errorMessage" class="message empty">
      <span class="empty-icon" aria-hidden="true">BOOK</span>
      <strong>暂无符合条件的图书</strong>
      <p>{{ hasPermission('book:create') ? '可以调整查询条件，或点击“新增图书”录入馆藏。' : '可以调整查询条件后重新查询。' }}</p>
    </div>

    <div v-else-if="books.length > 0" class="table-wrapper">
      <table>
        <thead>
          <tr>
            <th>ID</th>
            <th>ISBN</th>
            <th>书名</th>
            <th>作者</th>
            <th>分类</th>
            <th>出版社</th>
            <th>价格</th>
            <th>馆藏 / 可借</th>
            <th>书架位置</th>
            <th>状态</th>
            <th v-if="hasBookActions" class="operation-column">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="book in books" :key="book.id">
            <td class="book-id">{{ book.id }}</td>
            <td>{{ book.isbn || '—' }}</td>
            <td class="book-name">{{ book.bookName }}</td>
            <td>{{ book.author }}</td>
            <td>{{ book.categoryName || '未分类' }}</td>
            <td>{{ book.publisher || '—' }}</td>
            <td>{{ formatPrice(book.price) }}</td>
            <td><span class="stock-number">{{ book.totalQuantity }}</span> / {{ book.availableQuantity }}</td>
            <td>{{ book.location || '—' }}</td>
            <td>
              <span class="status-badge" :class="{ offline: book.status !== 1 }">
                {{ statusText(book.status) }}
              </span>
            </td>
            <td v-if="hasBookActions" class="row-actions">
              <button v-if="hasPermission('book:update')" type="button" class="text-button" @click="openEditDialog(book)">编辑</button>
              <button v-if="hasPermission('book:stock')" type="button" class="text-button" @click="openStockDialog(book)">库存</button>
              <button v-if="hasPermission('book:status')" type="button" class="text-button" @click="handleStatus(book)">
                {{ book.status === 1 ? '下架' : '上架' }}
              </button>
              <button v-if="hasPermission('book:delete')" type="button" class="text-button danger" @click="handleDelete(book)">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="table-footer">
      <span>共 {{ total }} 条记录</span>
      <div class="pagination">
        <button type="button" class="page-button" :disabled="pageNum <= 1" @click="goToPage(pageNum - 1)">上一页</button>
        <span>{{ pageNum }} / {{ pageCount }}</span>
        <button type="button" class="page-button" :disabled="pageNum >= pageCount" @click="goToPage(pageNum + 1)">下一页</button>
        <select v-model.number="pageSize" aria-label="每页条数" @change="changePageSize">
          <option :value="10">10 条/页</option>
          <option :value="20">20 条/页</option>
          <option :value="50">50 条/页</option>
        </select>
      </div>
    </div>
  </section>

  <Teleport to="body">
    <div v-if="formVisible" class="modal-mask" @mousedown.self="closeFormDialog">
      <section class="modal-card" role="dialog" aria-modal="true" :aria-label="formTitle">
        <header class="modal-header">
          <div><p class="eyebrow">BOOK PROFILE</p><h2>{{ formTitle }}</h2></div>
          <button type="button" class="close-button" aria-label="关闭" @click="closeFormDialog">×</button>
        </header>
        <form @submit.prevent="saveBook">
          <div class="form-grid">
            <label class="form-field"><span>书名 <em>*</em></span><input v-model="bookForm.bookName" required maxlength="200" /></label>
            <label class="form-field"><span>作者 <em>*</em></span><input v-model="bookForm.author" required maxlength="100" /></label>
            <label class="form-field"><span>ISBN</span><input v-model="bookForm.isbn" maxlength="20" placeholder="填写后不可与其他图书重复" /></label>
            <label class="form-field">
              <span>所属分类 <em>*</em></span>
              <select v-model="bookForm.categoryId" required>
                <option value="" disabled>请选择分类</option>
                <option v-for="category in categories" :key="category.id" :value="category.id">{{ category.categoryName }}</option>
              </select>
            </label>
            <label class="form-field"><span>出版社</span><input v-model="bookForm.publisher" maxlength="100" /></label>
            <label class="form-field"><span>出版日期</span><input v-model="bookForm.publishDate" type="date" /></label>
            <label class="form-field"><span>价格</span><input v-model.number="bookForm.price" type="number" min="0" step="0.01" /></label>
            <label v-if="!editingId" class="form-field"><span>初始总库存 <em>*</em></span><input v-model.number="bookForm.totalQuantity" type="number" min="0" required /></label>
            <label v-else class="form-field"><span>当前总库存</span><input :value="bookForm.totalQuantity" disabled /></label>
            <label v-if="editingId" class="form-field"><span>当前可借库存</span><input :value="bookForm.availableQuantity" disabled /></label>
            <label v-if="!editingId" class="form-field">
              <span>初始状态</span>
              <select v-model.number="bookForm.status"><option :value="1">已上架</option><option :value="0">已下架</option></select>
            </label>
            <label class="form-field full-width"><span>馆藏位置</span><input v-model="bookForm.location" maxlength="100" placeholder="例如：一楼 A 区 01 架" /></label>
          </div>
          <p class="form-tip">新增时可借库存与初始总库存一致；后续库存请通过“库存”操作调整。</p>
          <p v-if="formError" class="form-error">{{ formError }}</p>
          <footer class="modal-footer">
            <button type="button" class="secondary-button" @click="closeFormDialog">取消</button>
            <button type="submit" class="primary-button" :disabled="submitting">{{ submitting ? '保存中...' : '保存' }}</button>
          </footer>
        </form>
      </section>
    </div>

    <div v-if="stockVisible" class="modal-mask" @mousedown.self="closeStockDialog">
      <section class="modal-card stock-modal" role="dialog" aria-modal="true" aria-label="库存变动">
        <header class="modal-header">
          <div><p class="eyebrow">STOCK CHANGE</p><h2>库存变动</h2></div>
          <button type="button" class="close-button" aria-label="关闭" @click="closeStockDialog">×</button>
        </header>
        <form @submit.prevent="saveStock">
          <div class="stock-book">
            <strong>{{ selectedBook?.bookName }}</strong>
            <span>当前总库存 {{ selectedBook?.totalQuantity }}，可借库存 {{ selectedBook?.availableQuantity }}</span>
          </div>
          <div class="form-grid single-column">
            <label class="form-field">
              <span>变动类型 <em>*</em></span>
              <select v-model="stockForm.changeType" required>
                <option value="INBOUND">入库（增加总库存和可借库存）</option>
                <option value="OUTBOUND">出库（减少总库存和可借库存）</option>
                <option value="DAMAGE">报损（减少总库存和可借库存）</option>
              </select>
            </label>
            <label class="form-field"><span>变动数量 <em>*</em></span><input v-model.number="stockForm.quantity" type="number" min="1" required /></label>
            <label class="form-field"><span>变动原因 <em>*</em></span><textarea v-model="stockForm.reason" required maxlength="500" rows="3" placeholder="请填写本次库存变动原因"></textarea></label>
          </div>
          <p class="form-tip">操作人暂记为“系统管理员”，变动前后数量和操作时间将写入库存流水。</p>
          <p v-if="stockError" class="form-error">{{ stockError }}</p>
          <footer class="modal-footer">
            <button type="button" class="secondary-button" @click="closeStockDialog">取消</button>
            <button type="submit" class="primary-button" :disabled="stockSubmitting">{{ stockSubmitting ? '提交中...' : '确认变动' }}</button>
          </footer>
        </form>
      </section>
    </div>
  </Teleport>
</template>

<style scoped>
.page-card {
  overflow: hidden;
  border: 1px solid var(--border-color);
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 8px 26px rgb(61 42 89 / 5%);
}

.page-header,
.header-actions,
.list-toolbar,
.list-title,
.table-footer,
.pagination,
.modal-header,
.modal-footer {
  display: flex;
  align-items: center;
}

.page-header {
  justify-content: space-between;
  padding: 25px 29px;
  border-bottom: 1px solid #eee9f4;
  background: radial-gradient(circle at 88% 10%, rgb(139 92 246 / 10%), transparent 18rem), linear-gradient(110deg, #fff, #fbf9ff);
}

.eyebrow {
  margin: 0 0 7px;
  color: #8b5cf6;
  font-size: 9px;
  font-weight: 700;
  letter-spacing: 2px;
}

h1,
h2 {
  margin: 0;
  color: #45345f;
}

h1 {
  margin-bottom: 8px;
  font-size: 27px;
  letter-spacing: 1px;
}

h2 {
  font-size: 21px;
}

.page-description {
  margin: 0;
  color: #91899c;
  font-size: 12px;
}

.header-actions,
.search-actions,
.modal-footer {
  gap: 10px;
}

button {
  font: inherit;
  cursor: pointer;
}

button:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.primary-button,
.secondary-button,
.page-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 36px;
  padding: 8px 16px;
  border-radius: 7px;
  font-size: 12px;
  transition: background 0.2s, border-color 0.2s, transform 0.2s;
}

.primary-button {
  border: 1px solid #6d28d9;
  color: #fff;
  background: linear-gradient(110deg, #7c3aed, #5b21b6);
  box-shadow: 0 4px 12px rgb(109 40 217 / 16%);
}

.primary-button:hover:not(:disabled) {
  transform: translateY(-1px);
}

.secondary-button,
.page-button {
  border: 1px solid #e4dcf0;
  color: #746583;
  background: #fff;
}

.secondary-button:hover:not(:disabled),
.page-button:hover:not(:disabled) {
  border-color: #cdbce6;
  background: #faf7fe;
}

.refresh-icon {
  margin-right: 6px;
  font-size: 16px;
}

.spinning {
  display: inline-block;
  animation: spin 0.9s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.search-panel {
  padding: 20px 26px;
  border-bottom: 1px solid #eee9f4;
  background: #fdfcfe;
}

.search-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(120px, 1fr));
  gap: 14px;
}

.search-grid label,
.form-field {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.search-grid label > span,
.form-field > span {
  color: #756a81;
  font-size: 11px;
  font-weight: 600;
}

input,
select,
textarea {
  width: 100%;
  border: 1px solid #e3dce9;
  border-radius: 7px;
  outline: none;
  color: #564b62;
  background: #fff;
  font: inherit;
  font-size: 12px;
  transition: border-color 0.2s, box-shadow 0.2s;
}

input,
select {
  height: 36px;
  padding: 0 11px;
}

textarea {
  padding: 10px 11px;
  line-height: 1.6;
  resize: vertical;
}

input:focus,
select:focus,
textarea:focus {
  border-color: #a78bfa;
  box-shadow: 0 0 0 3px rgb(139 92 246 / 9%);
}

input:disabled {
  color: #9a929f;
  background: #f6f4f8;
}

.search-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.list-toolbar {
  justify-content: space-between;
  padding: 17px 26px;
  border-bottom: 1px solid #f0ecf5;
}

.list-title {
  gap: 10px;
}

.title-marker {
  width: 3px;
  height: 16px;
  border-radius: 2px;
  background: linear-gradient(#8b5cf6, #6d28d9);
}

.list-title strong {
  color: #5a4d6c;
  font-size: 14px;
}

.record-count {
  padding: 3px 8px;
  border-radius: 999px;
  color: #8b5cf6;
  background: #f5f0fd;
  font-size: 10px;
}

.data-caption {
  color: #b0a7bc;
  font-size: 8px;
  font-weight: 700;
  letter-spacing: 1.5px;
}

.operation-message {
  margin: 14px 24px 0;
  padding: 11px 14px;
  border-radius: 7px;
  font-size: 12px;
  overflow-wrap: anywhere;
}

.operation-message.success {
  border: 1px solid #d9eee4;
  color: #358266;
  background: #f2faf6;
}

.operation-message.error,
.form-error {
  border: 1px solid #f3d8df;
  color: #b45364;
  background: #fff8fa;
}

.message {
  padding: 56px 24px;
  color: #8e869a;
  font-size: 13px;
  text-align: center;
}

.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.empty-icon {
  display: grid;
  width: 58px;
  height: 58px;
  margin-bottom: 16px;
  border: 1px solid #e9e0f5;
  border-radius: 15px;
  color: #a78bca;
  background: #faf7fe;
  font-size: 9px;
  font-weight: 700;
  letter-spacing: 1px;
  place-items: center;
}

.empty strong {
  color: #6c5b7d;
  font-size: 14px;
}

.empty p {
  margin: 9px 0 0;
  color: #aaa2b3;
  font-size: 11px;
}

.table-wrapper {
  overflow-x: auto;
}

table {
  width: 100%;
  min-width: 1360px;
  border-collapse: collapse;
  font-size: 12px;
}

th,
td {
  padding: 14px 13px;
  border-bottom: 1px solid #f0ecf5;
  text-align: left;
  white-space: nowrap;
}

th:first-child,
td:first-child {
  padding-left: 24px;
}

th {
  color: #81728f;
  background: #faf8fc;
  font-size: 11px;
  font-weight: 600;
}

td {
  color: #7f778a;
}

tbody tr:hover {
  background: #fcfaff;
}

.book-id {
  color: #aaa1b4;
}

.book-name {
  max-width: 180px;
  overflow: hidden;
  color: #58466f;
  font-weight: 700;
  text-overflow: ellipsis;
}

.stock-number {
  color: #7c3aed;
  font-weight: 700;
}

.status-badge {
  display: inline-flex;
  padding: 4px 9px;
  border: 1px solid #d9eee4;
  border-radius: 999px;
  color: #428269;
  background: #f2faf6;
  font-size: 10px;
}

.status-badge.offline {
  border-color: #e5dfe9;
  color: #8f8797;
  background: #f7f5f8;
}

.operation-column {
  min-width: 180px;
}

.row-actions {
  display: flex;
  gap: 10px;
}

.text-button {
  padding: 2px 0;
  border: 0;
  color: #7c3aed;
  background: transparent;
  font-size: 11px;
}

.text-button:hover {
  text-decoration: underline;
}

.text-button.danger {
  color: #cf6b7e;
}

.table-footer {
  justify-content: space-between;
  min-height: 58px;
  padding: 12px 24px;
  color: #a39baa;
  background: #fdfcfe;
  font-size: 11px;
}

.pagination {
  gap: 10px;
}

.pagination select {
  width: auto;
  height: 32px;
}

.page-button {
  min-height: 32px;
  padding: 6px 11px;
}

.modal-mask {
  position: fixed;
  z-index: 1000;
  inset: 0;
  display: grid;
  overflow-y: auto;
  padding: 30px 18px;
  background: rgb(32 21 46 / 45%);
  backdrop-filter: blur(3px);
  place-items: center;
}

.modal-card {
  width: min(720px, 100%);
  max-height: calc(100vh - 60px);
  overflow-y: auto;
  border: 1px solid #eee6f6;
  border-radius: 15px;
  background: #fff;
  box-shadow: 0 24px 70px rgb(31 18 48 / 24%);
}

.stock-modal {
  width: min(520px, 100%);
}

.modal-header {
  justify-content: space-between;
  padding: 22px 25px;
  border-bottom: 1px solid #f0eaf5;
  background: linear-gradient(110deg, #fff, #faf7ff);
}

.modal-card form {
  padding: 24px 25px 0;
}

.close-button {
  width: 32px;
  height: 32px;
  border: 0;
  border-radius: 7px;
  color: #9a8da6;
  background: #f5f1f8;
  font-size: 22px;
  line-height: 1;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 17px;
}

.form-grid.single-column {
  grid-template-columns: 1fr;
  margin-top: 18px;
}

.full-width {
  grid-column: 1 / -1;
}

.form-field em {
  color: #d56c7f;
  font-style: normal;
}

.form-tip {
  margin: 17px 0 0;
  color: #a098a8;
  font-size: 11px;
  line-height: 1.7;
}

.form-error {
  margin: 14px 0 0;
  padding: 10px 12px;
  border-radius: 7px;
  font-size: 12px;
}

.modal-footer {
  justify-content: flex-end;
  margin: 22px -25px 0;
  padding: 16px 25px;
  border-top: 1px solid #f0eaf5;
  background: #fdfcfe;
}

.stock-book {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 15px 17px;
  border: 1px solid #e9e0f4;
  border-radius: 9px;
  background: #faf7fe;
}

.stock-book strong {
  color: #5b466f;
  font-size: 14px;
}

.stock-book span {
  color: #8d8198;
  font-size: 12px;
}

@media (max-width: 1100px) {
  .search-grid { grid-template-columns: repeat(3, minmax(140px, 1fr)); }
}

@media (max-width: 720px) {
  .page-header { gap: 18px; align-items: flex-start; padding: 22px 20px; }
  .header-actions { flex-wrap: wrap; justify-content: flex-end; }
  .search-grid { grid-template-columns: repeat(2, minmax(120px, 1fr)); }
  .search-panel, .list-toolbar { padding-right: 18px; padding-left: 18px; }
  .data-caption { display: none; }
  .table-footer { gap: 12px; align-items: flex-start; flex-direction: column; }
  .pagination { flex-wrap: wrap; }
}

@media (max-width: 520px) {
  .page-header { flex-direction: column; }
  .header-actions { justify-content: flex-start; }
  .search-grid, .form-grid { grid-template-columns: 1fr; }
  .full-width { grid-column: auto; }
  .modal-mask { padding: 12px; }
  .modal-card { max-height: calc(100vh - 24px); }
}
</style>