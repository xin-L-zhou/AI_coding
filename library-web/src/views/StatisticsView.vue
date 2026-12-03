<!-- 数据统计页，按统一借出记录口径展示趋势、分类占比和热门图书；无props，不对外触发自定义事件。 -->
<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { getBookCategories } from '../api/book'
import { getBorrowTrend, getCategoryRatio, getHotBooks } from '../api/statistics'

echarts.use([LineChart, PieChart, BarChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer])

/** 初始化筛选时将日期转换为日期输入框格式。 @param {Date} date 日期对象 @returns {string} yyyy-MM-dd格式日期 */
function formatInputDate(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

/** 初始化和重置时生成最近30天的默认统计条件。 @returns {Object} 默认筛选条件 */
function defaultFilters() {
  const endDate = new Date()
  const startDate = new Date()
  startDate.setDate(endDate.getDate() - 29)
  return {
    period: 'DAY',
    categoryId: '',
    startDate: formatInputDate(startDate),
    endDate: formatInputDate(endDate),
    limit: 10,
  }
}

const filters = reactive(defaultFilters())
const categories = ref([])
const trendData = ref([])
const categoryData = ref([])
const hotBooks = ref([])
const loading = ref(false)
const errorMessage = ref('')
const trendChartRef = ref(null)
const categoryChartRef = ref(null)
const hotChartRef = ref(null)
let trendChart
let categoryChart
let hotChart

const totalBorrowCount = computed(() => trendData.value.reduce((total, item) => total + item.borrowCount, 0))
const topBook = computed(() => hotBooks.value[0])

/** 请求统计数据前组合周期、日期和分类参数。 @returns {Object} 统计查询参数 */
function queryParams() {
  return {
    startDate: filters.startDate,
    endDate: filters.endDate,
    categoryId: filters.categoryId || undefined,
  }
}

/** 并行请求趋势、分类占比和热门图书，全部成功后统一渲染图表。 */
async function loadStatistics() {
  errorMessage.value = ''
  if (!filters.startDate || !filters.endDate) {
    errorMessage.value = '请选择统计开始日期和结束日期'
    return
  }
  if (filters.endDate < filters.startDate) {
    errorMessage.value = '统计结束日期不能早于开始日期'
    return
  }

  loading.value = true
  try {
    const params = queryParams()
    const [trend, ratios, hot] = await Promise.all([
      getBorrowTrend({ ...params, period: filters.period }),
      getCategoryRatio(params),
      getHotBooks({ ...params, limit: filters.limit }),
    ])
    trendData.value = trend || []
    categoryData.value = ratios || []
    hotBooks.value = hot || []
    await nextTick()
    renderCharts()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loading.value = false
  }
}

/** 点击重置时恢复最近30天和全部周期、分类条件并重新统计。 */
function resetFilters() {
  Object.assign(filters, defaultFilters())
  loadStatistics()
}

/** 图表横轴渲染时将周期起始日期转换为简短标签。 @param {string} value 周期日期 @returns {string} 图表标签 */
function periodLabel(value) {
  return filters.period === 'MONTH' ? value.slice(0, 7) : value
}

/** 数据更新且DOM就绪后创建或复用ECharts实例，并设置三类图表配置。 */
function renderCharts() {
  trendChart?.setOption({
    animationDuration: 500,
    color: ['#7c3aed'],
    grid: { left: 62, right: 28, top: 34, bottom: 64 },
    tooltip: { trigger: 'axis', valueFormatter: (value) => `${value} 次` },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trendData.value.map((item) => periodLabel(item.periodStart)),
      axisLabel: { color: '#8c8597', rotate: trendData.value.length > 14 ? 35 : 0 },
      axisLine: { lineStyle: { color: '#ddd5e8' } },
    },
    yAxis: {
      type: 'value',
      name: '借出次数',
      minInterval: 1,
      nameTextStyle: { color: '#8c8597' },
      axisLabel: { color: '#8c8597' },
      splitLine: { lineStyle: { color: '#f0ebf5' } },
    },
    series: [{
      name: '借出次数',
      type: 'line',
      data: trendData.value.map((item) => item.borrowCount),
      smooth: true,
      symbolSize: 7,
      lineStyle: { width: 3 },
      areaStyle: { color: 'rgba(124, 58, 237, 0.10)' },
    }],
  }, true)

  categoryChart?.setOption({
    animationDuration: 500,
    color: ['#7c3aed', '#6366f1', '#22c55e', '#f59e0b', '#06b6d4', '#ec4899', '#a855f7', '#84cc16'],
    tooltip: {
      trigger: 'item',
      formatter: (params) => `${params.name}<br/>借阅量：${params.value} 次<br/>占比：${params.data.ratio}%`,
    },
    legend: { type: 'scroll', bottom: 0, textStyle: { color: '#766d82' } },
    series: [{
      name: '分类借阅占比',
      type: 'pie',
      radius: ['38%', '65%'],
      center: ['50%', '43%'],
      avoidLabelOverlap: true,
      itemStyle: { borderColor: '#fff', borderWidth: 3 },
      label: { formatter: (params) => `${params.name}\n${params.data.ratio}%`, color: '#655b70' },
      data: categoryData.value.map((item) => ({
        name: item.categoryName,
        value: item.borrowCount,
        ratio: item.ratio,
      })),
    }],
  }, true)

  hotChart?.setOption({
    animationDuration: 500,
    color: ['#22c55e'],
    grid: { left: 130, right: 58, top: 24, bottom: 42 },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, valueFormatter: (value) => `${value} 次` },
    xAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: { color: '#8c8597' },
      splitLine: { lineStyle: { color: '#f0ebf5' } },
    },
    yAxis: {
      type: 'category',
      inverse: true,
      data: hotBooks.value.map((item) => item.bookName),
      axisLabel: { color: '#655b70', width: 112, overflow: 'truncate' },
      axisLine: { lineStyle: { color: '#ddd5e8' } },
    },
    series: [{
      name: '借阅次数',
      type: 'bar',
      barMaxWidth: 26,
      data: hotBooks.value.map((item) => item.borrowCount),
      label: { show: true, position: 'right', formatter: '{c} 次', color: '#5f556a' },
      itemStyle: { borderRadius: [0, 5, 5, 0] },
    }],
  }, true)
}

/** 浏览器尺寸变化时同步调整三个图表。 */
function resizeCharts() {
  trendChart?.resize()
  categoryChart?.resize()
  hotChart?.resize()
}

// 页面挂载后先加载分类选项，再请求统计并注册窗口尺寸监听。
onMounted(async () => {
  trendChart = echarts.init(trendChartRef.value)
  categoryChart = echarts.init(categoryChartRef.value)
  hotChart = echarts.init(hotChartRef.value)
  window.addEventListener('resize', resizeCharts)
  try {
    categories.value = await getBookCategories() || []
  } catch (error) {
    errorMessage.value = error.message
  }
  await loadStatistics()
})

// 组件卸载前移除窗口监听并销毁图表，避免持有失效DOM。
onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  trendChart?.dispose()
  categoryChart?.dispose()
  hotChart?.dispose()
})
</script>

<template>
  <section class="statistics-page">
    <header class="page-header">
      <div>
        <p class="eyebrow">LIBRARY ANALYTICS</p>
        <h1>数据统计</h1>
        <p>按借出时间统计全部借出记录，归还状态不影响统计结果</p>
      </div>
      <span class="scope-badge">起止日期均包含当天</span>
    </header>

    <section class="filter-panel">
      <form class="filter-form" @submit.prevent="loadStatistics">
        <label>
          <span>统计粒度</span>
          <select v-model="filters.period">
            <option value="DAY">按日</option>
            <option value="WEEK">按周（周一至周日）</option>
            <option value="MONTH">按月</option>
          </select>
        </label>
        <label>
          <span>图书分类</span>
          <select v-model="filters.categoryId">
            <option value="">全馆分类</option>
            <option v-for="category in categories" :key="category.id" :value="category.id">
              {{ category.categoryName }}
            </option>
          </select>
        </label>
        <label><span>开始日期</span><input v-model="filters.startDate" type="date" required /></label>
        <label><span>结束日期</span><input v-model="filters.endDate" type="date" required /></label>
        <label class="limit-field"><span>热门图书 TopN</span><input v-model.number="filters.limit" type="number" min="1" max="50" required /></label>
        <div class="filter-actions">
          <button type="submit" class="primary-button" :disabled="loading">{{ loading ? '统计中...' : '查询统计' }}</button>
          <button type="button" class="secondary-button" :disabled="loading" @click="resetFilters">重置</button>
        </div>
      </form>
    </section>

    <div v-if="errorMessage" class="error-message">{{ errorMessage }}</div>

    <div class="summary-grid">
      <article><span>范围内借出总量</span><strong>{{ totalBorrowCount }} <small>次</small></strong><p>含未归还与已归还记录</p></article>
      <article><span>有借阅的分类</span><strong>{{ categoryData.length }} <small>个</small></strong><p>按图书当前所属分类汇总</p></article>
      <article><span>当前热门榜首</span><strong class="book-name">{{ topBook?.bookName || '暂无数据' }}</strong><p>{{ topBook ? `累计借出 ${topBook.borrowCount} 次` : '当前条件下无借出记录' }}</p></article>
    </div>

    <section class="chart-panel">
      <div class="panel-header">
        <div><span class="title-marker"></span><h2>借阅量趋势</h2></div>
        <span>{{ filters.period === 'DAY' ? '按日' : filters.period === 'WEEK' ? '按周' : '按月' }}汇总 · 无记录周期补零</span>
      </div>
      <div ref="trendChartRef" class="trend-chart"></div>
    </section>

    <div class="chart-grid">
      <section class="chart-panel">
        <div class="panel-header"><div><span class="title-marker"></span><h2>分类借阅占比</h2></div></div>
        <div class="chart-wrapper">
          <div ref="categoryChartRef" class="chart"></div>
          <div v-if="!loading && !categoryData.length" class="chart-empty">当前条件下暂无分类借阅数据</div>
        </div>
      </section>
      <section class="chart-panel">
        <div class="panel-header"><div><span class="title-marker"></span><h2>热门图书 Top {{ filters.limit }}</h2></div></div>
        <div class="chart-wrapper">
          <div ref="hotChartRef" class="chart"></div>
          <div v-if="!loading && !hotBooks.length" class="chart-empty">当前条件下暂无热门图书数据</div>
        </div>
      </section>
    </div>

    <p class="statistics-note">统计说明：周按周一至周日、月按自然月；周/月标签显示周期首日，边界周期仅计入上述日期范围内的记录。续借和归还不重复计数。</p>
  </section>
</template>

<style scoped>
.statistics-page { display: grid; gap: 18px; }
.page-header { display: flex; align-items: center; justify-content: space-between; padding: 4px 2px; }
.eyebrow { margin: 0 0 8px; color: #8b5cf6; font-size: 10px; font-weight: 700; letter-spacing: 2px; }
h1 { margin: 0; color: #3b2762; font-size: 28px; }
.page-header p:last-child { margin: 10px 0 0; color: #8c8597; font-size: 13px; }
.scope-badge { padding: 8px 14px; border: 1px solid #e6dcf4; border-radius: 20px; color: #7c3aed; background: #faf7ff; font-size: 12px; }
.filter-panel, .chart-panel, .summary-grid article { border: 1px solid #e9e2f0; border-radius: 13px; background: #fff; box-shadow: 0 6px 20px rgb(61 42 89 / 4%); }
.filter-panel { padding: 20px 22px; }
.filter-form { display: grid; grid-template-columns: 150px minmax(150px, 1fr) 155px 155px 125px auto; gap: 14px; align-items: end; }
.filter-form label { display: grid; gap: 7px; color: #766d82; font-size: 12px; }
.filter-form input, .filter-form select { box-sizing: border-box; width: 100%; height: 38px; padding: 0 10px; border: 1px solid #ded5e7; border-radius: 7px; outline: none; color: #514563; background: #fff; }
.filter-form input:focus, .filter-form select:focus { border-color: #9a72d2; box-shadow: 0 0 0 3px rgb(124 58 237 / 8%); }
.filter-actions { display: flex; gap: 8px; }
.primary-button, .secondary-button { height: 38px; padding: 0 16px; border: 0; border-radius: 7px; cursor: pointer; white-space: nowrap; }
.primary-button { color: #fff; background: #7c3aed; }
.secondary-button { color: #6f647b; background: #f0ebf5; }
.primary-button:disabled, .secondary-button:disabled { cursor: not-allowed; opacity: .6; }
.error-message { padding: 12px 16px; border: 1px solid #fecaca; border-radius: 8px; color: #b91c1c; background: #fef2f2; font-size: 13px; }
.summary-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 18px; }
.summary-grid article { padding: 20px 22px; }
.summary-grid span { color: #8c8597; font-size: 12px; }
.summary-grid strong { display: block; margin-top: 12px; color: #4b366c; font-size: 28px; }
.summary-grid strong small { font-size: 13px; font-weight: 400; }
.summary-grid .book-name { overflow: hidden; font-size: 20px; text-overflow: ellipsis; white-space: nowrap; }
.summary-grid p { margin: 8px 0 0; color: #a199aa; font-size: 11px; }
.chart-panel { min-width: 0; padding: 20px 22px; }
.panel-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }
.panel-header > div { display: flex; align-items: center; gap: 9px; }
.title-marker { width: 4px; height: 17px; border-radius: 3px; background: #7c3aed; }
.panel-header h2 { margin: 0; color: #514563; font-size: 16px; }
.panel-header > span { color: #9a92a3; font-size: 11px; }
.trend-chart { width: 100%; height: 350px; }
.chart-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 18px; }
.chart-wrapper { position: relative; }
.chart { width: 100%; height: 340px; }
.chart-empty { position: absolute; inset: 0; display: grid; color: #9a92a3; background: rgb(255 255 255 / 82%); font-size: 13px; place-items: center; pointer-events: none; }
.statistics-note { margin: 0; padding: 0 4px; color: #918899; font-size: 12px; line-height: 1.8; }

@media (max-width: 1250px) {
  .filter-form { grid-template-columns: repeat(3, minmax(0, 1fr)); }
  .filter-actions { align-self: end; }
}

@media (max-width: 850px) {
  .summary-grid, .chart-grid { grid-template-columns: 1fr; }
  .filter-form { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}

@media (max-width: 560px) {
  .page-header { align-items: flex-start; }
  .scope-badge { display: none; }
  .filter-form { grid-template-columns: 1fr; }
  .summary-grid { gap: 12px; }
  .chart-panel { padding: 16px 12px; }
  .trend-chart, .chart { height: 310px; }
}
</style>