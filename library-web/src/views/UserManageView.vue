<!-- 用户管理页面，提供用户筛选、增改删、冻结解冻和注销；无props，不对外触发自定义事件。 -->
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createUser,
  deleteUser,
  getRoleOptions,
  getUserList,
  updateUser,
  updateUserStatus,
} from '../api/user'
import { hasPermission } from '../utils/permission'

const createFilters = () => ({ realName: '', username: '', phone: '', status: '' })
const createForm = () => ({
  roleId: '',
  username: '',
  password: '',
  realName: '',
  gender: 0,
  phone: '',
  email: '',
})

const users = ref([])
const roles = ref([])
const filters = reactive(createFilters())
const form = reactive(createForm())
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const submitting = ref(false)
const actionKey = ref('')
const modalVisible = ref(false)
const editingId = ref(null)
const errorMessage = ref('')
const formError = ref('')
const successMessage = ref('')

const pageCount = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))
const modalTitle = computed(() => (editingId.value ? '编辑用户' : '新增用户'))

/** 列表渲染时将性别编码转换为文案。 @param {number} gender 性别编码 @returns {string} 性别文案 */
function genderText(gender) {
  return gender === 1 ? '男' : gender === 2 ? '女' : '未知'
}

/** 列表渲染时将账号状态编码转换为文案。 @param {number} status 用户状态编码 @returns {string} 状态文案 */
function statusText(status) {
  if (status === 1) return '正常'
  if (status === 0) return '冻结'
  if (status === 2) return '注销'
  return '未知'
}

/** 列表渲染时根据账号状态选择徽标样式。 @param {number} status 用户状态编码 @returns {string} CSS类名 */
function statusClass(status) {
  if (status === 1) return 'status normal'
  if (status === 0) return 'status frozen'
  return 'status cancelled'
}

/** 列表渲染时格式化用户更新时间。 @param {string} value 原始日期时间 @returns {string} 本地日期时间或占位符 */
function formatDateTime(value) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

/** 请求用户列表前组合分页参数并过滤空筛选值。 @returns {Object} 查询参数 */
function buildParams() {
  const params = { pageNum: pageNum.value, pageSize: pageSize.value }
  if (filters.realName.trim()) params.realName = filters.realName.trim()
  if (filters.username.trim()) params.username = filters.username.trim()
  if (filters.phone.trim()) params.phone = filters.phone.trim()
  if (filters.status !== '') params.status = Number(filters.status)
  return params
}

/** 初始化、筛选和分页时加载用户列表。 */
async function loadUsers() {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getUserList(buildParams())
    users.value = result.list || []
    total.value = result.total || 0
    pageNum.value = result.pageNum
    pageSize.value = result.pageSize
  } catch (error) {
    users.value = []
    errorMessage.value = error.message
  } finally {
    loading.value = false
  }
}

/** 页面初始化时加载角色选项，供用户表单分配角色。 */
async function loadRoles() {
  try {
    roles.value = await getRoleOptions()
  } catch (error) {
    errorMessage.value = error.message
  }
}

/** 点击查询时回到第一页加载用户。 */
function handleSearch() {
  pageNum.value = 1
  successMessage.value = ''
  loadUsers()
}

/** 点击重置时清空用户筛选并恢复默认分页。 */
function resetSearch() {
  Object.assign(filters, createFilters())
  pageNum.value = 1
  successMessage.value = ''
  loadUsers()
}

/** 点击分页时加载有效目标页。 @param {number} page 目标页码 */
function goToPage(page) {
  if (page < 1 || page > pageCount.value || page === pageNum.value) return
  pageNum.value = page
  loadUsers()
}

/** 修改每页条数后回到第一页重新查询。 */
function changePageSize() {
  pageNum.value = 1
  loadUsers()
}

/** 点击新增时打开空白用户表单并默认正常状态。 */
function startCreate() {
  editingId.value = null
  Object.assign(form, createForm())
  formError.value = ''
  modalVisible.value = true
}

/** 打开用户编辑弹窗并复制表单字段，密码始终留空。 @param {Object} user 待编辑用户 */
function startEdit(user) {
  editingId.value = user.id
  Object.assign(form, {
    roleId: user.roleId,
    username: user.username,
    password: '',
    realName: user.realName,
    gender: user.gender ?? 0,
    phone: user.phone || '',
    email: user.email || '',
  })
  formError.value = ''
  modalVisible.value = true
}

function closeModal() {
  if (!submitting.value) modalVisible.value = false
}

/** 提交新增或编辑用户表单，编辑时密码留空表示不修改。 */
async function saveUser() {
  formError.value = ''
  const username = form.username.trim()
  // 提交前拦截非数字编号，避免发起必然被后端拒绝的请求。
  if (!/^\d+$/.test(username)) {
    formError.value = '学号/工号只能输入数字'
    return
  }
  submitting.value = true
  const payload = {
    roleId: Number(form.roleId),
    username,
    password: form.password || null,
    realName: form.realName.trim(),
    gender: Number(form.gender),
    phone: form.phone.trim() || null,
    email: form.email.trim() || null,
  }

  try {
    if (editingId.value) {
      await updateUser(editingId.value, payload)
      successMessage.value = '用户修改成功'
    } else {
      await createUser(payload)
      successMessage.value = '用户新增成功，初始状态为正常'
    }
    modalVisible.value = false
    errorMessage.value = ''
    await loadUsers()
  } catch (error) {
    formError.value = error.message
  } finally {
    submitting.value = false
  }
}

/** 二次确认后冻结或启用用户。 @param {Object} user 目标用户 @param {number} status 目标状态编码 */
async function handleStatus(user, status) {
  const actionName = status === 0 ? '冻结' : status === 1 ? '解冻' : '注销'
  const warning = status === 2
    ? '注销后不可恢复且不能登录，历史借阅记录会保留。确定继续吗？'
    : `确定${actionName}用户“${user.realName}”吗？`
  if (!window.confirm(warning)) return

  actionKey.value = `${user.id}-${status}`
  errorMessage.value = ''
  successMessage.value = ''
  try {
    await updateUserStatus(user.id, status)
    successMessage.value = `用户${actionName}成功`
    await loadUsers()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    actionKey.value = ''
  }
}

/** 二次确认后删除用户，并在当前页清空时回退页码。 @param {Object} user 目标用户 */
async function handleDelete(user) {
  if (!window.confirm(`确定永久删除用户“${user.realName}”吗？存在未归还或历史借阅时将拒绝删除。`)) return
  actionKey.value = `${user.id}-delete`
  errorMessage.value = ''
  successMessage.value = ''
  try {
    await deleteUser(user.id)
    successMessage.value = '用户删除成功'
    if (users.value.length === 1 && pageNum.value > 1) pageNum.value -= 1
    await loadUsers()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    actionKey.value = ''
  }
}

onMounted(() => {
  loadRoles()
  loadUsers()
})
</script>

<template>
  <section class="user-page">
    <header class="page-header">
      <div>
        <p class="eyebrow">USER MANAGEMENT</p>
        <h1>用户管理</h1>
        <p>维护读者与管理员账号，管理正常、冻结和注销状态</p>
      </div>
      <button v-if="hasPermission('user:create')" type="button" class="primary-button create-button" @click="startCreate">＋ 新增用户</button>
    </header>

    <div v-if="successMessage" class="message success">{{ successMessage }}</div>
    <div v-if="errorMessage" class="message error">{{ errorMessage }}</div>

    <section class="filter-panel">
      <form class="filter-form" @submit.prevent="handleSearch">
        <label>
          <span>姓名</span>
          <input v-model="filters.realName" placeholder="输入姓名关键字" />
        </label>
        <label>
          <span>学号/工号</span>
          <input v-model="filters.username" placeholder="输入学号或工号" />
        </label>
        <label>
          <span>手机号</span>
          <input v-model="filters.phone" placeholder="输入手机号" />
        </label>
        <label>
          <span>状态</span>
          <select v-model="filters.status">
            <option value="">全部状态</option>
            <option value="1">正常</option>
            <option value="0">冻结</option>
            <option value="2">注销</option>
          </select>
        </label>
        <div class="filter-actions">
          <button type="submit" class="primary-button">查询</button>
          <button type="button" class="secondary-button" @click="resetSearch">重置</button>
        </div>
      </form>
    </section>

    <section class="table-panel">
      <div class="panel-header">
        <div><span class="title-marker"></span><h2>用户列表</h2><span>共 {{ total }} 条</span></div>
        <button type="button" class="refresh-button" :disabled="loading" @click="loadUsers">
          {{ loading ? '加载中...' : '刷新' }}
        </button>
      </div>
      <div class="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>ID</th><th>学号/工号</th><th>姓名</th><th>性别</th><th>角色</th>
              <th>手机号</th><th>邮箱</th><th>状态</th><th>创建时间</th><th class="action-column">操作</th>
            </tr>
          </thead>
          <tbody v-if="!loading && users.length">
            <tr v-for="user in users" :key="user.id" :class="{ 'disabled-row': user.status === 2 }">
              <td>{{ user.id }}</td>
              <td><strong>{{ user.username }}</strong></td>
              <td>{{ user.realName }}</td>
              <td>{{ genderText(user.gender) }}</td>
              <td><span class="role-tag">{{ user.roleName }}</span></td>
              <td>{{ user.phone || '—' }}</td>
              <td class="email-cell" :title="user.email">{{ user.email || '—' }}</td>
              <td><span :class="statusClass(user.status)">{{ statusText(user.status) }}</span></td>
              <td>{{ formatDateTime(user.createTime) }}</td>
              <td class="row-actions">
                <button v-if="hasPermission('user:update')" type="button" @click="startEdit(user)">编辑</button>
                <button
                  v-if="hasPermission('user:status') && user.status === 1"
                  type="button"
                  :disabled="actionKey === `${user.id}-0`"
                  @click="handleStatus(user, 0)"
                >{{ actionKey === `${user.id}-0` ? '处理中' : '冻结' }}</button>
                <button
                  v-if="hasPermission('user:status') && user.status === 0"
                  type="button"
                  class="unfreeze"
                  :disabled="actionKey === `${user.id}-1`"
                  @click="handleStatus(user, 1)"
                >{{ actionKey === `${user.id}-1` ? '处理中' : '解冻' }}</button>
                <button
                  v-if="hasPermission('user:status') && user.status !== 2"
                  type="button"
                  class="cancel"
                  :disabled="actionKey === `${user.id}-2`"
                  @click="handleStatus(user, 2)"
                >注销</button>
                <button
                  v-if="hasPermission('user:delete')"
                  type="button"
                  class="delete"
                  :disabled="actionKey === `${user.id}-delete`"
                  @click="handleDelete(user)"
                >删除</button>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-if="loading" class="table-message">正在加载用户列表...</div>
        <div v-else-if="!users.length" class="table-message">暂无符合条件的用户</div>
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

    <div v-if="modalVisible" class="modal-backdrop" @click.self="closeModal">
      <section class="user-modal" role="dialog" aria-modal="true" :aria-label="modalTitle">
        <header class="modal-header">
          <div><h2>{{ modalTitle }}</h2><p>{{ editingId ? '修改用户资料，状态请通过列表操作调整' : '新增用户默认状态为正常' }}</p></div>
          <button type="button" class="close-button" aria-label="关闭" @click="closeModal">×</button>
        </header>
        <form @submit.prevent="saveUser">
          <div class="form-grid">
            <label>
              <span>学号/工号 <em>*</em></span>
              <input
                v-model="form.username"
                type="text"
                inputmode="numeric"
                pattern="[0-9]+"
                required
                maxlength="50"
                placeholder="请输入纯数字学号或工号"
              />
            </label>
            <label>
              <span>姓名 <em>*</em></span>
              <input v-model="form.realName" required maxlength="50" placeholder="请输入真实姓名" />
            </label>
            <label>
              <span>角色 <em>*</em></span>
              <select v-model="form.roleId" required>
                <option value="" disabled>请选择角色</option>
                <option v-for="role in roles" :key="role.id" :value="role.id">{{ role.roleName }}</option>
              </select>
            </label>
            <label>
              <span>性别</span>
              <select v-model="form.gender"><option :value="0">未知</option><option :value="1">男</option><option :value="2">女</option></select>
            </label>
            <label>
              <span>手机号</span>
              <input v-model="form.phone" maxlength="20" placeholder="可不填" />
            </label>
            <label>
              <span>邮箱</span>
              <input v-model="form.email" type="email" maxlength="100" placeholder="可不填" />
            </label>
            <label class="full-field">
              <span>登录密码 <em v-if="!editingId">*</em></span>
              <input
                v-model="form.password"
                type="password"
                :required="!editingId"
                minlength="6"
                maxlength="50"
                autocomplete="new-password"
                :placeholder="editingId ? '留空表示不修改原密码' : '请输入6到50个字符'"
              />
            </label>
          </div>
          <div v-if="formError" class="form-error">{{ formError }}</div>
          <div class="modal-actions">
            <button type="button" class="secondary-button" @click="closeModal">取消</button>
            <button type="submit" class="primary-button" :disabled="submitting">
              {{ submitting ? '保存中...' : '保存用户' }}
            </button>
          </div>
        </form>
      </section>
    </div>
  </section>
</template>

<style scoped>
.user-page {
  overflow: hidden;
  border: 1px solid var(--border-color);
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 8px 26px rgb(61 42 89 / 5%);
}

.page-header,
.panel-header,
.panel-header > div,
.filter-actions,
.pagination,
.pagination > div,
.modal-header,
.modal-actions {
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

.page-header > div > p:last-child,
.modal-header p {
  margin-bottom: 0;
  color: #91899c;
  font-size: 12px;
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

.message.error,
.form-error {
  border: 1px solid #f3d8df;
  color: #b45364;
  background: #fff8fa;
}

.filter-panel,
.table-panel {
  margin: 22px 24px 0;
  overflow: hidden;
  border: 1px solid #ece5f3;
  border-radius: 11px;
}

.filter-form {
  display: grid;
  grid-template-columns: repeat(4, minmax(140px, 1fr)) auto;
  gap: 14px;
  align-items: end;
  padding: 18px;
}

.filter-form label,
.form-grid label {
  display: flex;
  flex-direction: column;
  gap: 7px;
  min-width: 0;
}

.filter-form label > span,
.form-grid label > span {
  color: #7f728a;
  font-size: 10px;
  font-weight: 600;
}

.filter-actions {
  gap: 7px;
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

.panel-header > div > span:last-child {
  color: #aa9fb4;
  font-size: 10px;
}

.refresh-button {
  padding: 5px;
  border: 0;
  color: #927aa7;
  background: transparent;
  font-size: 11px;
}

.table-wrapper {
  overflow-x: auto;
}

table {
  width: 100%;
  min-width: 1250px;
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

.disabled-row {
  color: #aaa1b1;
  background: #fdfcfd;
}

td strong {
  color: #5f506b;
  font-size: 11px;
}

.role-tag {
  color: #765c91;
}

.status {
  display: inline-block;
  padding: 4px 9px;
  border-radius: 999px;
  font-size: 9px;
}

.status.normal {
  color: #40816a;
  background: #edf7f2;
}

.status.frozen {
  color: #a7783f;
  background: #fff7e9;
}

.status.cancelled {
  color: #8f8697;
  background: #f1eef3;
}

.email-cell {
  max-width: 170px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.action-column {
  min-width: 205px;
}

.row-actions {
  display: flex;
  gap: 4px;
}

.row-actions button {
  padding: 5px 7px;
  border: 1px solid #e1d7eb;
  border-radius: 5px;
  color: #795f91;
  background: #fbf9fd;
  font-size: 10px;
}

.row-actions button.unfreeze {
  border-color: #d6e8df;
  color: #458069;
  background: #f4faf7;
}

.row-actions button.cancel {
  color: #a07643;
}

.row-actions button.delete {
  border-color: #efd5dc;
  color: #ba6373;
  background: #fff8fa;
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

.table-panel {
  margin-bottom: 24px;
}

.modal-backdrop {
  position: fixed;
  z-index: 100;
  inset: 0;
  display: grid;
  padding: 24px;
  background: rgb(35 23 48 / 42%);
  backdrop-filter: blur(3px);
  place-items: center;
}

.user-modal {
  width: min(680px, 100%);
  overflow: hidden;
  border: 1px solid rgb(255 255 255 / 55%);
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 24px 70px rgb(31 18 45 / 24%);
}

.modal-header {
  justify-content: space-between;
  padding: 22px 24px;
  border-bottom: 1px solid #eee8f3;
  background: linear-gradient(110deg, #fff, #faf7fe);
}

.modal-header h2 {
  margin-bottom: 7px;
  color: #564268;
  font-size: 19px;
}

.modal-header p {
  font-size: 10px;
}

.close-button {
  padding: 4px 8px;
  border: 0;
  color: #9c8faa;
  background: transparent;
  font-size: 25px;
}

.user-modal form {
  padding: 23px 24px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 17px;
}

.full-field {
  grid-column: 1 / -1;
}

em {
  color: #ce667a;
  font-style: normal;
}

.form-error {
  margin-top: 17px;
  padding: 10px 12px;
  border-radius: 7px;
  font-size: 11px;
}

.modal-actions {
  justify-content: flex-end;
  gap: 9px;
  margin-top: 23px;
  padding-top: 18px;
  border-top: 1px solid #f0eaf5;
}

@media (max-width: 1100px) {
  .filter-form {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 640px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
    padding: 22px 20px;
  }

  .filter-panel,
  .table-panel {
    margin-right: 16px;
    margin-left: 16px;
  }

  .filter-form,
  .form-grid {
    grid-template-columns: 1fr;
  }

  .full-field {
    grid-column: auto;
  }

  .modal-backdrop {
    padding: 14px;
  }
}
</style>