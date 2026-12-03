<!-- 分类管理页面，维护树形图书分类并提供展开、选择、新增编辑和删除；无props，不对外触发自定义事件。 -->
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createCategory,
  deleteCategory,
  getCategoryTree,
  updateCategory,
} from '../api/category'
import { hasPermission } from '../utils/permission'

const createForm = () => ({ categoryName: '', parentId: '', sortNo: 0, description: '' })

const categoryTree = ref([])
const allCategoryTree = ref([])
const expandedIds = reactive(new Set())
const filters = reactive({ categoryName: '', parentId: '' })
const form = reactive(createForm())
const editingId = ref(null)
const loading = ref(false)
const submitting = ref(false)
const deleting = ref(false)
const errorMessage = ref('')
const formError = ref('')
const successMessage = ref('')

/** 递归查找分类节点。 @param {Array} nodes 分类树节点 @param {number} id 分类ID @returns {Object|null} 匹配节点 */
function findNode(nodes, id) {
  for (const node of nodes) {
    if (node.id === id) return node
    const matched = findNode(node.children || [], id)
    if (matched) return matched
  }
  return null
}

/** 将分类树展开为带层级的表格行。 @param {Array} nodes 分类节点 @param {number} level 当前层级 @param {Array} result 累积结果 @returns {Array} 扁平化节点 */
function flattenAll(nodes, level = 0, result = []) {
  nodes.forEach((node) => {
    result.push({ node, level })
    flattenAll(node.children || [], level + 1, result)
  })
  return result
}

const allNodes = computed(() => flattenAll(allCategoryTree.value))
const categoryCount = computed(() => allNodes.value.length)
const selectedNode = computed(() => (
  editingId.value ? findNode(allCategoryTree.value, editingId.value) : null
))

const visibleNodes = computed(() => {
  const result = []
  function visit(nodes, level) {
    nodes.forEach((node) => {
      result.push({ node, level })
      if (expandedIds.has(node.id)) visit(node.children || [], level + 1)
    })
  }
  visit(categoryTree.value, 0)
  return result
})

const excludedParentIds = computed(() => {
  const ids = new Set()
  function collect(node) {
    if (!node) return
    ids.add(node.id)
    ;(node.children || []).forEach(collect)
  }
  collect(selectedNode.value)
  return ids
})

const parentOptions = computed(() => allNodes.value.map(({ node, level }) => ({
  id: node.id,
  label: `${'　'.repeat(level)}${node.categoryName}`,
  disabled: excludedParentIds.value.has(node.id),
})))

const formTitle = computed(() => (editingId.value ? '编辑分类' : '新增分类'))

/** 点击全部展开时展开所有父子分类节点。 */
function expandAll() {
  expandedIds.clear()
  function collect(nodes) {
    nodes.forEach((node) => {
      if (node.children?.length) expandedIds.add(node.id)
      collect(node.children || [])
    })
  }
  collect(categoryTree.value)
}

/** 点击全部收起时仅保留根分类节点。 */
function collapseAll() {
  expandedIds.clear()
}

/** 点击展开图标时切换节点展开状态。 @param {number} id 分类ID */
function toggleNode(id) {
  if (expandedIds.has(id)) expandedIds.delete(id)
  else expandedIds.add(id)
}

/** 选中分类时同步右侧编辑表单。 @param {Object} node 分类节点 */
function fillForm(node) {
  editingId.value = node.id
  Object.assign(form, {
    categoryName: node.categoryName,
    parentId: node.parentId ?? '',
    sortNo: node.sortNo,
    description: node.description || '',
  })
  formError.value = ''
}

/** 点击分类行时选中节点并填充编辑表单。 @param {Object} node 分类节点 */
function selectNode(node) {
  successMessage.value = ''
  fillForm(node)
}

/** 点击新增时初始化空白表单并指定父分类。 @param {number|string} parentId 父分类ID，根节点为空 */
function startCreate(parentId = '') {
  editingId.value = null
  Object.assign(form, createForm(), { parentId })
  formError.value = ''
  successMessage.value = ''
}

/** 初始化或保存后重新加载分类树，并优先恢复指定节点。 @param {number|null} preferredId 需要选中的分类ID */
async function loadCategories(preferredId = null) {
  loading.value = true
  errorMessage.value = ''
  const params = {}
  if (filters.categoryName.trim()) params.categoryName = filters.categoryName.trim()
  if (filters.parentId !== '') params.parentId = filters.parentId

  try {
    const filteredTree = await getCategoryTree(params)
    categoryTree.value = filteredTree
    allCategoryTree.value = Object.keys(params).length ? await getCategoryTree() : filteredTree
    expandAll()

    const targetId = preferredId || editingId.value
    if (targetId) {
      const current = findNode(allCategoryTree.value, targetId)
      if (current) fillForm(current)
      else startCreate()
    }
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loading.value = false
  }
}

/** 点击查询时按分类名称重新加载分类树。 */
function handleSearch() {
  successMessage.value = ''
  loadCategories()
}

/** 点击重置时清空分类名称并恢复完整分类树。 */
function resetSearch() {
  Object.assign(filters, { categoryName: '', parentId: '' })
  successMessage.value = ''
  loadCategories()
}

/** 提交新增或编辑分类表单，成功后刷新树并选中当前节点。 */
async function saveCategory() {
  submitting.value = true
  formError.value = ''
  const payload = {
    categoryName: form.categoryName.trim(),
    parentId: form.parentId === '' ? null : Number(form.parentId),
    sortNo: Number(form.sortNo),
    description: form.description.trim() || null,
  }

  try {
    let savedId = editingId.value
    if (savedId) {
      await updateCategory(savedId, payload)
      successMessage.value = '分类修改成功'
    } else {
      savedId = await createCategory(payload)
      successMessage.value = '分类新增成功'
    }
    await loadCategories(savedId)
  } catch (error) {
    formError.value = error.message
  } finally {
    submitting.value = false
  }
}

/** 二次确认后删除当前分类，服务端负责校验子分类和图书占用。 */
async function handleDelete() {
  if (!selectedNode.value) return
  if (!window.confirm(`确定删除分类“${selectedNode.value.categoryName}”吗？`)) return

  deleting.value = true
  formError.value = ''
  try {
    await deleteCategory(selectedNode.value.id)
    startCreate()
    successMessage.value = '分类删除成功'
    await loadCategories()
  } catch (error) {
    formError.value = error.message
  } finally {
    deleting.value = false
  }
}

// 页面挂载后加载完整分类树及默认选中节点。
onMounted(loadCategories)
</script>

<template>
  <section class="category-page">
    <header class="page-header">
      <div>
        <p class="eyebrow">CATEGORY MANAGEMENT</p>
        <h1>分类管理</h1>
        <p>通过上级分类构建树形目录，并维护分类排序与说明</p>
      </div>
      <button v-if="hasPermission('category:create')" type="button" class="primary-button" @click="startCreate()">＋ 新增顶级分类</button>
    </header>

    <div v-if="successMessage" class="operation-message success">{{ successMessage }}</div>
    <div v-if="errorMessage" class="operation-message error">{{ errorMessage }}</div>

    <div class="category-layout">
      <aside class="panel tree-panel">
        <div class="panel-header">
          <div class="panel-title"><span class="title-marker"></span><h2>分类树</h2></div>
          <span class="count-badge">{{ categoryCount }} 个分类</span>
        </div>

        <form class="tree-search" @submit.prevent="handleSearch">
          <label>
            <span>分类名称</span>
            <input v-model="filters.categoryName" placeholder="输入分类名称" />
          </label>
          <label>
            <span>上级分类</span>
            <select v-model="filters.parentId">
              <option value="">全部上级分类</option>
              <option :value="0">仅查询顶级分类</option>
              <option v-for="{ node, level } in allNodes" :key="node.id" :value="node.id">
                {{ '　'.repeat(level) }}{{ node.categoryName }}
              </option>
            </select>
          </label>
          <div class="search-actions">
            <button type="submit" class="primary-button small">查询</button>
            <button type="button" class="secondary-button small" @click="resetSearch">重置</button>
          </div>
        </form>

        <div class="tree-toolbar">
          <span>分类层级</span>
          <div><button type="button" @click="expandAll">展开</button><i>/</i><button type="button" @click="collapseAll">收起</button></div>
        </div>

        <div v-if="loading" class="tree-message">正在加载分类...</div>
        <div v-else-if="visibleNodes.length" class="tree-list" role="tree">
          <div
            v-for="{ node, level } in visibleNodes"
            :key="node.id"
            class="tree-row"
            :class="{ selected: editingId === node.id }"
            :style="{ paddingLeft: `${10 + level * 22}px` }"
            role="treeitem"
            :aria-level="level + 1"
          >
            <button
              v-if="node.children?.length"
              type="button"
              class="expand-button"
              :aria-label="expandedIds.has(node.id) ? '收起子分类' : '展开子分类'"
              @click="toggleNode(node.id)"
            >{{ expandedIds.has(node.id) ? '▾' : '▸' }}</button>
            <span v-else class="expand-placeholder"></span>
            <button type="button" class="node-button" @click="selectNode(node)">
              <span class="folder-icon" aria-hidden="true"></span>
              <span class="node-name">{{ node.categoryName }}</span>
              <span class="book-count">{{ node.bookCount || 0 }} 本</span>
            </button>
          </div>
        </div>
        <div v-else class="tree-message empty">暂无符合条件的分类</div>
      </aside>

      <section class="panel editor-panel">
        <div class="panel-header editor-header">
          <div>
            <p class="section-kicker">CATEGORY PROFILE</p>
            <h2>{{ formTitle }}</h2>
          </div>
          <span v-if="editingId" class="editing-badge">ID: {{ editingId }}</span>
          <span v-else class="editing-badge new">NEW</span>
        </div>

        <form class="category-form" @submit.prevent="saveCategory">
          <div v-if="selectedNode" class="category-summary">
            <span>当前分类图书数量</span>
            <strong>{{ selectedNode.bookCount || 0 }} 本</strong>
            <small>删除前需先移出该分类下的图书和子分类</small>
          </div>

          <div class="form-grid">
            <label class="form-field">
              <span>分类名称 <em>*</em></span>
              <input v-model="form.categoryName" required maxlength="100" placeholder="请输入分类名称" />
            </label>
            <label class="form-field">
              <span>上级分类</span>
              <select v-model="form.parentId">
                <option value="">顶级分类</option>
                <option
                  v-for="option in parentOptions"
                  :key="option.id"
                  :value="option.id"
                  :disabled="option.disabled"
                >{{ option.label }}</option>
              </select>
            </label>
            <label class="form-field">
              <span>排序号</span>
              <input v-model.number="form.sortNo" type="number" step="1" required />
              <small>数值越小，分类排序越靠前</small>
            </label>
            <label class="form-field description-field">
              <span>分类说明</span>
              <textarea v-model="form.description" maxlength="255" rows="5" placeholder="请输入分类用途或收录范围"></textarea>
              <small>{{ form.description.length }} / 255</small>
            </label>
          </div>

          <p v-if="formError" class="form-error">{{ formError }}</p>

          <div class="form-actions">
            <button
              v-if="hasPermission(editingId ? 'category:update' : 'category:create')"
              type="submit"
              class="primary-button"
              :disabled="submitting || deleting"
            >{{ submitting ? '保存中...' : '保存分类' }}</button>
            <button v-if="editingId && hasPermission('category:create')" type="button" class="secondary-button" @click="startCreate(editingId)">新增子分类</button>
            <button type="button" class="secondary-button" @click="startCreate()">清空表单</button>
            <button
              v-if="editingId && hasPermission('category:delete')"
              type="button"
              class="danger-button"
              :disabled="deleting || submitting"
              @click="handleDelete"
            >{{ deleting ? '删除中...' : '删除分类' }}</button>
          </div>
        </form>

        <div class="editor-note">
          <strong>维护提示</strong>
          <p>上级分类可为空，表示顶级分类；修改时不能将当前分类或其子分类设为上级分类。</p>
        </div>
      </section>
    </div>
  </section>
</template>

<style scoped>
.category-page {
  overflow: hidden;
  border: 1px solid var(--border-color);
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 8px 26px rgb(61 42 89 / 5%);
}

.page-header,
.panel-header,
.panel-title,
.search-actions,
.form-actions {
  display: flex;
  align-items: center;
}

.page-header {
  justify-content: space-between;
  padding: 25px 29px;
  border-bottom: 1px solid #eee9f4;
  background: radial-gradient(circle at 88% 10%, rgb(139 92 246 / 10%), transparent 18rem), linear-gradient(110deg, #fff, #fbf9ff);
}

.eyebrow,
.section-kicker {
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
  letter-spacing: 1px;
}

.page-header > div > p:last-child {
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
.secondary-button,
.danger-button {
  min-height: 37px;
  padding: 8px 17px;
  border-radius: 7px;
  font-size: 12px;
  transition: transform 0.2s, background 0.2s;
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

.secondary-button {
  border: 1px solid #e4dcf0;
  color: #746583;
  background: #fff;
}

.secondary-button:hover:not(:disabled) {
  background: #faf7fe;
}

.danger-button {
  margin-left: auto;
  border: 1px solid #efcbd4;
  color: #bf5b70;
  background: #fff8fa;
}

.small {
  min-height: 33px;
  padding: 6px 14px;
}

.operation-message {
  margin: 16px 24px 0;
  padding: 11px 14px;
  border-radius: 7px;
  font-size: 12px;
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

.category-layout {
  display: grid;
  grid-template-columns: minmax(330px, 0.85fr) minmax(480px, 1.5fr);
  min-height: 590px;
}

.panel {
  min-width: 0;
}

.tree-panel {
  border-right: 1px solid #eee9f4;
  background: #fdfcfe;
}

.panel-header {
  justify-content: space-between;
  min-height: 70px;
  padding: 17px 23px;
  border-bottom: 1px solid #f0eaf5;
}

.panel-title {
  gap: 10px;
}

.title-marker {
  width: 3px;
  height: 17px;
  border-radius: 2px;
  background: linear-gradient(#8b5cf6, #6d28d9);
}

.panel-header h2 {
  margin: 0;
  color: #58466f;
  font-size: 16px;
}

.count-badge,
.editing-badge {
  padding: 4px 9px;
  border-radius: 999px;
  color: #8b5cf6;
  background: #f3edfc;
  font-size: 10px;
}

.tree-search {
  display: grid;
  gap: 13px;
  padding: 19px 22px;
  border-bottom: 1px solid #f0eaf5;
}

.tree-search label,
.form-field {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.tree-search label > span,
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
  height: 37px;
  padding: 0 11px;
}

textarea {
  padding: 10px 11px;
  line-height: 1.7;
  resize: vertical;
}

input:focus,
select:focus,
textarea:focus {
  border-color: #a78bfa;
  box-shadow: 0 0 0 3px rgb(139 92 246 / 9%);
}

.search-actions {
  justify-content: flex-end;
  gap: 8px;
}

.tree-toolbar {
  display: flex;
  justify-content: space-between;
  padding: 12px 22px;
  color: #aaa1b3;
  font-size: 10px;
}

.tree-toolbar div {
  display: flex;
  gap: 6px;
}

.tree-toolbar button {
  padding: 0;
  border: 0;
  color: #8b72a4;
  background: transparent;
  font-size: 10px;
}

.tree-toolbar i {
  color: #ddd5e5;
  font-style: normal;
}

.tree-list {
  max-height: 455px;
  overflow-y: auto;
  padding: 0 12px 18px;
}

.tree-row {
  display: flex;
  align-items: center;
  min-height: 41px;
  padding-right: 9px;
  border: 1px solid transparent;
  border-radius: 7px;
  transition: background 0.15s, border-color 0.15s;
}

.tree-row:hover {
  background: #f7f3fb;
}

.tree-row.selected {
  border-color: #e4d7f5;
  background: #f1e9fb;
}

.expand-button,
.expand-placeholder {
  flex: 0 0 24px;
  width: 24px;
}

.expand-button {
  padding: 0;
  border: 0;
  color: #8f7ca3;
  background: transparent;
  font-size: 15px;
}

.node-button {
  display: flex;
  flex: 1;
  gap: 8px;
  align-items: center;
  min-width: 0;
  padding: 9px 0;
  border: 0;
  color: #6a5c78;
  background: transparent;
  text-align: left;
}

.folder-icon {
  position: relative;
  flex: 0 0 15px;
  width: 15px;
  height: 11px;
  border: 1px solid #b7a4ce;
  border-radius: 2px;
  background: #eee6f8;
}

.folder-icon::before {
  position: absolute;
  top: -4px;
  left: -1px;
  width: 7px;
  height: 4px;
  border: 1px solid #b7a4ce;
  border-bottom: 0;
  border-radius: 2px 2px 0 0;
  background: #eee6f8;
  content: "";
}

.node-name {
  overflow: hidden;
  font-size: 12px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.book-count {
  flex-shrink: 0;
  margin-left: auto;
  color: #a295af;
  font-size: 10px;
}

.tree-message {
  padding: 60px 20px;
  color: #958ba0;
  font-size: 12px;
  text-align: center;
}

.tree-message.empty {
  color: #b0a8b8;
}

.editor-panel {
  background: #fff;
}

.editor-header {
  min-height: 89px;
  padding: 19px 28px;
}

.editor-header .section-kicker {
  margin-bottom: 6px;
}

.editor-header h2 {
  font-size: 20px;
}

.editing-badge.new {
  color: #648573;
  background: #eff7f2;
}

.category-form {
  padding: 25px 28px 27px;
}

.category-summary {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 6px 16px;
  margin-bottom: 23px;
  padding: 15px 17px;
  border: 1px solid #e9e0f4;
  border-radius: 9px;
  background: #faf7fe;
}

.category-summary span {
  color: #786985;
  font-size: 12px;
}

.category-summary strong {
  color: #7c3aed;
  font-size: 14px;
}

.category-summary small {
  grid-column: 1 / -1;
  color: #a297ac;
  font-size: 10px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 21px 22px;
}

.form-field em {
  color: #d56c7f;
  font-style: normal;
}

.form-field small {
  color: #aaa1b2;
  font-size: 10px;
}

.description-field {
  grid-row: span 2;
}

.description-field small {
  align-self: flex-end;
}

.form-error {
  margin: 19px 0 0;
  padding: 11px 13px;
  border-radius: 7px;
  font-size: 12px;
}

.form-actions {
  gap: 10px;
  margin-top: 28px;
  padding-top: 21px;
  border-top: 1px solid #f0eaf5;
}

.editor-note {
  margin: 0 28px 26px;
  padding: 14px 16px;
  border-left: 3px solid #d4c1ee;
  border-radius: 0 7px 7px 0;
  background: #faf8fc;
}

.editor-note strong {
  color: #857590;
  font-size: 11px;
}

.editor-note p {
  margin: 6px 0 0;
  color: #a298aa;
  font-size: 11px;
  line-height: 1.7;
}

@media (max-width: 960px) {
  .category-layout {
    grid-template-columns: 1fr;
  }

  .tree-panel {
    border-right: 0;
    border-bottom: 1px solid #eee9f4;
  }

  .tree-list {
    max-height: 360px;
  }
}

@media (max-width: 620px) {
  .page-header {
    gap: 18px;
    align-items: flex-start;
    flex-direction: column;
    padding: 22px 20px;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }

  .description-field {
    grid-row: auto;
  }

  .category-form,
  .panel-header {
    padding-right: 20px;
    padding-left: 20px;
  }

  .form-actions {
    flex-wrap: wrap;
  }

  .danger-button {
    margin-left: 0;
  }

  .editor-note {
    margin-right: 20px;
    margin-left: 20px;
  }
}
</style>