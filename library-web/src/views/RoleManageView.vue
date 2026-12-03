<!-- 角色权限管理页面，提供角色维护和模块功能点权限分配；无props，不对外触发自定义事件。 -->
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  createRole,
  deleteRole,
  getPermissionTree,
  getRoleList,
  getRolePermissions,
  saveRolePermissions,
  updateRole,
} from '../api/role'
import {
  hasPermission,
  loadPermissionContext,
  permissionState,
} from '../utils/permission'

const createFilters = () => ({ roleCode: '', roleName: '' })
const createForm = () => ({ roleCode: '', roleName: '', description: '' })

const router = useRouter()
const roles = ref([])
const filters = reactive(createFilters())
const roleForm = reactive(createForm())
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const submitting = ref(false)
const deletingId = ref(null)
const errorMessage = ref('')
const successMessage = ref('')
const formError = ref('')
const roleModalVisible = ref(false)
const editingId = ref(null)

const permissionModalVisible = ref(false)
const permissionRole = ref(null)
const permissionTree = ref([])
const selectedPermissions = ref([])
const expandedModules = reactive(new Set())
const permissionLoading = ref(false)
const permissionSubmitting = ref(false)
const permissionError = ref('')

const pageCount = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))
const roleModalTitle = computed(() => (editingId.value ? '编辑角色' : '新增角色'))

/** 列表渲染时格式化角色更新时间。 @param {string} value 原始日期时间 @returns {string} 本地日期时间或占位符 */
function formatDateTime(value) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

/** 请求角色列表前组合分页参数并过滤空筛选值。 @returns {Object} 查询参数 */
function buildParams() {
  const params = { pageNum: pageNum.value, pageSize: pageSize.value }
  if (filters.roleCode.trim()) params.roleCode = filters.roleCode.trim()
  if (filters.roleName.trim()) params.roleName = filters.roleName.trim()
  return params
}

/** 初始化、筛选和分页时加载角色列表。 */
async function loadRoles() {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getRoleList(buildParams())
    roles.value = result.list || []
    total.value = result.total || 0
    pageNum.value = result.pageNum
    pageSize.value = result.pageSize
  } catch (error) {
    roles.value = []
    errorMessage.value = error.message
  } finally {
    loading.value = false
  }
}

/** 点击查询时回到第一页加载角色。 */
function handleSearch() {
  pageNum.value = 1
  successMessage.value = ''
  loadRoles()
}

/** 点击重置时清空筛选并恢复默认分页。 */
function resetSearch() {
  Object.assign(filters, createFilters())
  pageNum.value = 1
  successMessage.value = ''
  loadRoles()
}

/** 点击分页时加载有效目标页。 @param {number} page 目标页码 */
function goToPage(page) {
  if (page < 1 || page > pageCount.value || page === pageNum.value) return
  pageNum.value = page
  loadRoles()
}

/** 修改每页条数后回到第一页重新查询。 */
function changePageSize() {
  pageNum.value = 1
  loadRoles()
}

/** 点击新增时打开空白角色表单。 */
function startCreate() {
  editingId.value = null
  Object.assign(roleForm, createForm())
  formError.value = ''
  roleModalVisible.value = true
}

/** 点击编辑时复制角色资料到表单。 @param {Object} role 待编辑角色 */
function startEdit(role) {
  editingId.value = role.id
  Object.assign(roleForm, {
    roleCode: role.roleCode,
    roleName: role.roleName,
    description: role.description || '',
  })
  formError.value = ''
  roleModalVisible.value = true
}

/** 点击取消或遮罩时关闭角色弹窗，提交期间禁止关闭。 */
function closeRoleModal() {
  if (!submitting.value) roleModalVisible.value = false
}

/** 当前登录角色被修改后重新拉取权限上下文。 @param {number} roleId 被修改的角色ID */
async function refreshCurrentRole(roleId) {
  if (permissionState.currentUser?.roleId !== roleId) return
  await loadPermissionContext()
  if (!hasPermission('role:list')) {
    await router.push(permissionState.menus[0]?.path || '/')
  }
}

/** 提交新增或编辑角色表单，并刷新当前用户权限以同步角色变更。 */
async function saveRole() {
  submitting.value = true
  formError.value = ''
  const payload = {
    roleCode: roleForm.roleCode.trim().toUpperCase(),
    roleName: roleForm.roleName.trim(),
    description: roleForm.description.trim() || null,
  }

  try {
    if (editingId.value) {
      await updateRole(editingId.value, payload)
      successMessage.value = '角色修改成功'
    } else {
      await createRole(payload)
      successMessage.value = '角色新增成功，请继续分配权限'
    }
    const savedRoleId = editingId.value
    roleModalVisible.value = false
    errorMessage.value = ''
    await loadRoles()
    await refreshCurrentRole(savedRoleId)
  } catch (error) {
    formError.value = error.message
  } finally {
    submitting.value = false
  }
}

/** 二次确认后删除角色，用户占用等约束由服务端校验。 @param {Object} role 目标角色 */
async function handleDelete(role) {
  if (!window.confirm(`确定删除角色“${role.roleName}”吗？角色下仍有用户时系统将拒绝删除。`)) return
  deletingId.value = role.id
  errorMessage.value = ''
  successMessage.value = ''
  try {
    await deleteRole(role.id)
    successMessage.value = '角色删除成功'
    if (roles.value.length === 1 && pageNum.value > 1) pageNum.value -= 1
    await loadRoles()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    deletingId.value = null
  }
}

/** 打开权限弹窗并并行加载权限树及角色已选权限。 @param {Object} role 目标角色 */
async function openPermissionModal(role) {
  permissionRole.value = role
  permissionModalVisible.value = true
  permissionLoading.value = true
  permissionError.value = ''
  selectedPermissions.value = []
  expandedModules.clear()

  try {
    const [tree, permissionCodes] = await Promise.all([
      getPermissionTree(),
      getRolePermissions(role.id),
    ])
    permissionTree.value = tree || []
    selectedPermissions.value = permissionCodes || []
    permissionTree.value.forEach((module) => expandedModules.add(module.code))
  } catch (error) {
    permissionError.value = error.message
  } finally {
    permissionLoading.value = false
  }
}

/** 点击取消或遮罩时关闭权限弹窗，提交期间禁止关闭。 */
function closePermissionModal() {
  if (!permissionSubmitting.value) permissionModalVisible.value = false
}

/** 权限树渲染时判断模块下功能点是否全部选中。 @param {Object} module 权限模块 @returns {boolean} 是否全选 */
function isModuleChecked(module) {
  return module.children.length > 0
    && module.children.every((item) => selectedPermissions.value.includes(item.code))
}

/** 权限树渲染时判断模块是否仅选中部分功能点。 @param {Object} module 权限模块 @returns {boolean} 是否半选 */
function isModulePartiallyChecked(module) {
  return !isModuleChecked(module)
    && module.children.some((item) => selectedPermissions.value.includes(item.code))
}

/** 点击模块复选框时批量选中或取消全部子功能点。 @param {Object} module 权限模块 */
function toggleModule(module) {
  const selected = new Set(selectedPermissions.value)
  if (isModuleChecked(module)) {
    module.children.forEach((item) => selected.delete(item.code))
  } else {
    module.children.forEach((item) => selected.add(item.code))
  }
  selectedPermissions.value = [...selected]
}

/** 点击模块标题时切换子权限显示状态。 @param {string} moduleCode 模块权限编码 */
function toggleExpanded(moduleCode) {
  if (expandedModules.has(moduleCode)) expandedModules.delete(moduleCode)
  else expandedModules.add(moduleCode)
}

/** 点击全部展开时显示所有模块的子权限。 */
function expandAll() {
  permissionTree.value.forEach((module) => expandedModules.add(module.code))
}

/** 点击全部收起时隐藏所有模块的子权限。 */
function collapseAll() {
  expandedModules.clear()
}

/** 覆盖保存角色权限编码，成功后关闭弹窗并同步当前用户权限。 */
async function submitPermissions() {
  permissionSubmitting.value = true
  permissionError.value = ''
  try {
    await saveRolePermissions(permissionRole.value.id, selectedPermissions.value)
    successMessage.value = `角色“${permissionRole.value.roleName}”权限保存成功`
    const savedRoleId = permissionRole.value.id
    permissionModalVisible.value = false
    await refreshCurrentRole(savedRoleId)
  } catch (error) {
    permissionError.value = error.message
  } finally {
    permissionSubmitting.value = false
  }
}

// 页面挂载后加载角色第一页数据。
onMounted(loadRoles)
</script>

<template>
  <section class="role-page">
    <header class="page-header">
      <div>
        <p class="eyebrow">ROLE & PERMISSION</p>
        <h1>角色权限管理</h1>
        <p>按模块与功能点分配权限，动态控制用户可见菜单和操作按钮</p>
      </div>
      <button v-if="hasPermission('role:create')" type="button" class="primary-button" @click="startCreate">
        ＋ 新增角色
      </button>
    </header>

    <div v-if="successMessage" class="message success">{{ successMessage }}</div>
    <div v-if="errorMessage" class="message error">{{ errorMessage }}</div>

    <section class="filter-panel">
      <form class="filter-form" @submit.prevent="handleSearch">
        <label><span>角色编码</span><input v-model="filters.roleCode" placeholder="如 READER" /></label>
        <label><span>角色名称</span><input v-model="filters.roleName" placeholder="输入角色名称关键字" /></label>
        <div class="filter-actions">
          <button type="submit" class="primary-button">查询</button>
          <button type="button" class="secondary-button" @click="resetSearch">重置</button>
        </div>
      </form>
    </section>

    <section class="table-panel">
      <div class="panel-header">
        <div><span class="title-marker"></span><h2>角色列表</h2><span>共 {{ total }} 条</span></div>
        <button type="button" class="refresh-button" :disabled="loading" @click="loadRoles">
          {{ loading ? '加载中...' : '刷新' }}
        </button>
      </div>
      <div class="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>ID</th><th>角色编码</th><th>角色名称</th><th>说明</th>
              <th>用户数</th><th>创建时间</th><th class="action-column">操作</th>
            </tr>
          </thead>
          <tbody v-if="!loading && roles.length">
            <tr v-for="role in roles" :key="role.id">
              <td>{{ role.id }}</td>
              <td><strong>{{ role.roleCode }}</strong></td>
              <td><span class="role-tag">{{ role.roleName }}</span></td>
              <td class="description-cell" :title="role.description">{{ role.description || '—' }}</td>
              <td><span class="user-count">{{ role.userCount || 0 }}</span></td>
              <td>{{ formatDateTime(role.createTime) }}</td>
              <td class="row-actions">
                <button v-if="hasPermission('role:update')" type="button" @click="startEdit(role)">编辑</button>
                <button
                  v-if="hasPermission('role:permission')"
                  type="button"
                  class="permission-button"
                  @click="openPermissionModal(role)"
                >权限分配</button>
                <button
                  v-if="hasPermission('role:delete')"
                  type="button"
                  class="delete"
                  :disabled="deletingId === role.id"
                  @click="handleDelete(role)"
                >{{ deletingId === role.id ? '删除中' : '删除' }}</button>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-if="loading" class="table-message">正在加载角色列表...</div>
        <div v-else-if="!roles.length" class="table-message">暂无符合条件的角色</div>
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

    <div v-if="roleModalVisible" class="modal-backdrop" @click.self="closeRoleModal">
      <section class="role-modal" role="dialog" aria-modal="true" :aria-label="roleModalTitle">
        <header class="modal-header">
          <div><h2>{{ roleModalTitle }}</h2><p>角色编码保存时自动转换为大写</p></div>
          <button type="button" class="close-button" aria-label="关闭" @click="closeRoleModal">×</button>
        </header>
        <form @submit.prevent="saveRole">
          <div class="form-grid">
            <label><span>角色编码 <em>*</em></span><input v-model="roleForm.roleCode" required minlength="2" maxlength="50" pattern="[A-Za-z][A-Za-z0-9_]+" placeholder="如 LIBRARIAN" /></label>
            <label><span>角色名称 <em>*</em></span><input v-model="roleForm.roleName" required maxlength="50" placeholder="如 馆员" /></label>
            <label class="full-field"><span>角色说明</span><textarea v-model="roleForm.description" maxlength="255" rows="4" placeholder="说明该角色的职责和权限范围"></textarea></label>
          </div>
          <div v-if="formError" class="form-error">{{ formError }}</div>
          <div class="modal-actions">
            <button type="button" class="secondary-button" @click="closeRoleModal">取消</button>
            <button type="submit" class="primary-button" :disabled="submitting">{{ submitting ? '保存中...' : '保存角色' }}</button>
          </div>
        </form>
      </section>
    </div>

    <div v-if="permissionModalVisible" class="modal-backdrop" @click.self="closePermissionModal">
      <section class="role-modal permission-modal" role="dialog" aria-modal="true" aria-label="分配角色权限">
        <header class="modal-header">
          <div>
            <h2>分配权限 · {{ permissionRole?.roleName }}</h2>
            <p>{{ permissionRole?.roleCode }} · 已勾选 {{ selectedPermissions.length }} 个功能点</p>
          </div>
          <button type="button" class="close-button" aria-label="关闭" @click="closePermissionModal">×</button>
        </header>
        <div class="permission-content">
          <div class="permission-toolbar">
            <span>模块可整组勾选，也可展开后选择单个功能点</span>
            <div><button type="button" @click="expandAll">全部展开</button><i>/</i><button type="button" @click="collapseAll">全部收起</button></div>
          </div>
          <div v-if="permissionLoading" class="permission-message">正在加载权限树...</div>
          <div v-else class="permission-tree">
            <section v-for="module in permissionTree" :key="module.code" class="permission-module">
              <header>
                <button type="button" class="expand-button" :aria-label="expandedModules.has(module.code) ? '收起模块' : '展开模块'" @click="toggleExpanded(module.code)">
                  {{ expandedModules.has(module.code) ? '▾' : '▸' }}
                </button>
                <label>
                  <input
                    type="checkbox"
                    :checked="isModuleChecked(module)"
                    :indeterminate="isModulePartiallyChecked(module)"
                    @change="toggleModule(module)"
                  />
                  <strong>{{ module.name }}</strong>
                </label>
                <span>{{ module.children.filter((item) => selectedPermissions.includes(item.code)).length }} / {{ module.children.length }}</span>
              </header>
              <div v-if="expandedModules.has(module.code)" class="permission-children">
                <label v-for="item in module.children" :key="item.code">
                  <input v-model="selectedPermissions" type="checkbox" :value="item.code" />
                  <span>{{ item.name }}</span>
                  <code>{{ item.code }}</code>
                </label>
              </div>
            </section>
          </div>
          <div v-if="permissionError" class="form-error">{{ permissionError }}</div>
          <div class="modal-actions">
            <button type="button" class="secondary-button" @click="closePermissionModal">取消</button>
            <button type="button" class="primary-button" :disabled="permissionLoading || permissionSubmitting" @click="submitPermissions">
              {{ permissionSubmitting ? '保存中...' : '保存权限' }}
            </button>
          </div>
        </div>
      </section>
    </div>
  </section>
</template>

<style scoped>
.role-page {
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
  grid-template-columns: repeat(2, minmax(180px, 1fr)) auto;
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
select,
textarea {
  padding: 0 10px;
  border: 1px solid #e3dce9;
  border-radius: 7px;
  outline: none;
  color: #5c5067;
  background: #fff;
  font: inherit;
  font-size: 11px;
}

input,
select {
  height: 37px;
}

textarea {
  padding-top: 10px;
  resize: vertical;
}

input:focus,
select:focus,
textarea:focus {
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
  min-width: 1000px;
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

td strong {
  color: #5f506b;
  letter-spacing: 0.4px;
}

.role-tag {
  color: #765c91;
  font-weight: 600;
}

.description-cell {
  max-width: 330px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-count {
  display: inline-grid;
  min-width: 25px;
  height: 25px;
  border-radius: 7px;
  color: #765c91;
  background: #f4eff9;
  place-items: center;
}

.action-column {
  min-width: 180px;
}

.row-actions {
  display: flex;
  gap: 5px;
}

.row-actions button {
  padding: 5px 8px;
  border: 1px solid #e1d7eb;
  border-radius: 5px;
  color: #795f91;
  background: #fbf9fd;
  font-size: 10px;
}

.row-actions button.permission-button {
  border-color: #d8c8ee;
  color: #6d28d9;
  background: #f7f2fd;
}

.row-actions button.delete {
  border-color: #efd5dc;
  color: #ba6373;
  background: #fff8fa;
}

.table-message,
.permission-message {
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

.role-modal {
  width: min(650px, 100%);
  max-height: calc(100vh - 48px);
  overflow: auto;
  border: 1px solid rgb(255 255 255 / 55%);
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 24px 70px rgb(31 18 45 / 24%);
}

.permission-modal {
  width: min(820px, 100%);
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

.role-modal > form,
.permission-content {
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

.permission-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
  color: #96899f;
  font-size: 11px;
}

.permission-toolbar > div {
  display: flex;
  gap: 7px;
  align-items: center;
}

.permission-toolbar button {
  padding: 0;
  border: 0;
  color: #7c3aed;
  background: transparent;
  font-size: 11px;
}

.permission-toolbar i {
  color: #d8cde2;
  font-style: normal;
}

.permission-tree {
  display: grid;
  gap: 10px;
  max-height: 430px;
  overflow-y: auto;
  padding-right: 4px;
}

.permission-module {
  overflow: hidden;
  border: 1px solid #ebe3f2;
  border-radius: 9px;
}

.permission-module > header {
  display: flex;
  gap: 8px;
  align-items: center;
  min-height: 46px;
  padding: 8px 13px;
  background: #faf7fc;
}

.permission-module > header > label {
  display: flex;
  gap: 8px;
  align-items: center;
  color: #61506e;
  font-size: 12px;
  cursor: pointer;
}

.permission-module > header > span {
  margin-left: auto;
  color: #a395ae;
  font-size: 10px;
}

.expand-button {
  width: 22px;
  padding: 3px;
  border: 0;
  color: #8c759e;
  background: transparent;
}

.permission-module input[type="checkbox"] {
  width: 15px;
  height: 15px;
  margin: 0;
  accent-color: #7c3aed;
}

.permission-children {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 20px;
  padding: 6px 18px 11px 50px;
}

.permission-children label {
  display: grid;
  grid-template-columns: 16px minmax(80px, 1fr) auto;
  gap: 8px;
  align-items: center;
  min-height: 36px;
  border-bottom: 1px dashed #f0eaf4;
  color: #776a80;
  font-size: 11px;
  cursor: pointer;
}

.permission-children code {
  color: #aa9bb5;
  font-size: 9px;
}

@media (max-width: 700px) {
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
  .form-grid,
  .permission-children {
    grid-template-columns: 1fr;
  }

  .full-field {
    grid-column: auto;
  }

  .modal-backdrop {
    padding: 14px;
  }

  .permission-children {
    padding-left: 30px;
  }
}
</style>