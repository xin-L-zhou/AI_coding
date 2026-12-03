<!-- 系统首页，面向用户展示本月借阅概览、趋势、分类占比和热门图书；无props，不对外触发自定义事件。 -->
<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import * as echarts from 'echarts/core'
import { LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { getBorrowTrend, getCategoryRatio, getHotBooks } from '../api/statistics'
import { hasPermission } from '../utils/permission'

echarts.use([LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])

/** 构造月度统计条件时将日期转换为接口要求的格式。 @param {Date} date 本地日期 @returns {string} yyyy-MM-dd格式日期 */
function formatDate(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const today = new Date()
const monthStart = new Date(today.getFullYear(), today.getMonth(), 1)
const monthLabel = `${today.getFullYear()}年${today.getMonth() + 1}月`
const monthShortLabel = `${today.getFullYear()}.${String(today.getMonth() + 1).padStart(2, '0')}`
const canViewStatistics = computed(() => hasPermission('statistics:view'))
const trendData = ref([])
const categoryData = ref([])
const hotBooks = ref([])
const loading = ref(false)
const errorMessage = ref('')
const trendChartRef = ref(null)
const categoryChartRef = ref(null)
let trendChart
let categoryChart

const totalBorrowCount = computed(() => trendData.value.reduce((total, item) => total + item.borrowCount, 0))
const dailyAverage = computed(() => (totalBorrowCount.value / today.getDate()).toFixed(1))
const topBook = computed(() => hotBooks.value[0])
const peakBorrowCount = computed(() => Math.max(0, ...trendData.value.map((item) => item.borrowCount)))

/** 渲染热门榜时按榜首借阅量计算热度条宽度，避免没有数据时产生除零。 @param {number} borrowCount 当前图书借阅次数 @returns {string} 百分比宽度 */
function heatWidth(borrowCount) {
  const maximum = topBook.value?.borrowCount || 0
  return maximum ? `${Math.max(8, Math.round((borrowCount / maximum) * 100))}%` : '0%'
}

/** 首页挂载和点击重试时并行加载本月趋势、分类占比与热门图书，成功后统一更新图表。 */
async function loadHomeStatistics() {
  loading.value = true
  errorMessage.value = ''
  const params = { startDate: formatDate(monthStart), endDate: formatDate(today) }
  try {
    const [trend, ratios, hot] = await Promise.all([
      getBorrowTrend({ ...params, period: 'DAY' }),
      getCategoryRatio(params),
      getHotBooks({ ...params, limit: 5 }),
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

/** 统计数据返回且图表DOM就绪后设置视觉配置，空数组也由接口原样呈现而不填充模拟数据。 */
function renderCharts() {
  trendChart?.setOption({
    animationDuration: 900,
    grid: { left: 48, right: 22, top: 28, bottom: 42 },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(29, 20, 55, 0.94)',
      borderWidth: 0,
      textStyle: { color: '#fff' },
      valueFormatter: (value) => `${value} 次`,
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trendData.value.map((item) => item.periodStart.slice(5).replace('-', '/')),
      axisLabel: { color: '#968da6', interval: trendData.value.length > 12 ? 3 : 0 },
      axisLine: { lineStyle: { color: '#e5deed' } },
      axisTick: { show: false },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: { color: '#968da6' },
      splitLine: { lineStyle: { color: '#eee8f4', type: 'dashed' } },
    },
    series: [{
      name: '借出次数',
      type: 'line',
      data: trendData.value.map((item) => item.borrowCount),
      smooth: 0.35,
      showSymbol: false,
      symbol: 'circle',
      symbolSize: 8,
      lineStyle: { width: 3, color: '#8b5cf6', shadowColor: 'rgba(124, 58, 237, 0.28)', shadowBlur: 12 },
      itemStyle: { color: '#7c3aed', borderColor: '#fff', borderWidth: 2 },
      areaStyle: {
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [{ offset: 0, color: 'rgba(139, 92, 246, 0.30)' }, { offset: 1, color: 'rgba(139, 92, 246, 0.01)' }],
        },
      },
    }],
  }, true)

  categoryChart?.setOption({
    animationDuration: 900,
    color: ['#7c3aed', '#6366f1', '#06b6d4', '#a855f7', '#f472b6', '#f59e0b', '#22c55e', '#84cc16'],
    tooltip: {
      trigger: 'item',
      formatter: (params) => `${params.name}<br/>借阅量：${params.value} 次<br/>占比：${params.data.ratio}%`,
    },
    legend: {
      type: 'scroll',
      bottom: 0,
      left: 'center',
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 14,
      textStyle: { color: '#766d82', fontSize: 11 },
      formatter: (name) => {
        const item = categoryData.value.find((entry) => entry.categoryName === name)
        return `${name}  ${item?.ratio ?? 0}%`
      },
    },
    series: [{
      name: '本月分类借阅占比',
      type: 'pie',
      radius: ['48%', '68%'],
      center: ['50%', '42%'],
      avoidLabelOverlap: true,
      padAngle: 2,
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
      label: { show: false },
      emphasis: { scaleSize: 7, label: { show: false } },
      data: categoryData.value.map((item) => ({ name: item.categoryName, value: item.borrowCount, ratio: item.ratio })),
    }],
  }, true)
}

/** 浏览器尺寸变化时重绘两张首页图表，防止缩小窗口后内容溢出。 */
function resizeCharts() {
  trendChart?.resize()
  categoryChart?.resize()
}

// 仅统计权限就绪时初始化图表并请求本月数据，读者账号不会触发无权限请求。
onMounted(async () => {
  if (!canViewStatistics.value) return
  trendChart = echarts.init(trendChartRef.value)
  categoryChart = echarts.init(categoryChartRef.value)
  window.addEventListener('resize', resizeCharts)
  await loadHomeStatistics()
})

// 离开首页前释放监听和图表实例，避免再次进入时重复绑定。
onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  trendChart?.dispose()
  categoryChart?.dispose()
})
</script>

<template>
  <div class="home-dashboard">
    <section class="dashboard-hero">
      <div class="hero-grid" aria-hidden="true"></div>
      <div class="hero-copy">
        <p class="eyebrow"><span></span> LIBRARY DATA COCKPIT</p>
        <h1>馆藏有热度，阅读有方向</h1>
        <p class="description">热门图书、分类偏好与借阅趋势一屏尽览，发现本月值得关注的阅读风景。</p>
        <div class="hero-actions">
          <RouterLink v-if="hasPermission('book:list')" class="action" to="/books">探索馆藏 <span aria-hidden="true">→</span></RouterLink>
          <RouterLink v-if="canViewStatistics" class="action secondary-action" to="/statistics">查看完整统计</RouterLink>
        </div>
      </div>
      <div class="hero-visual" aria-hidden="true">
        <div class="orbit orbit-one"></div>
        <div class="orbit orbit-two"></div>
        <div class="data-core">
          <span>{{ canViewStatistics ? monthShortLabel : 'LIBRARY' }}</span>
          <strong>{{ canViewStatistics ? (loading ? '—' : totalBorrowCount) : 'READ' }}</strong>
          <small>{{ canViewStatistics ? '本月借阅 / 次' : '阅读 · 探索 · 成长' }}</small>
        </div>
        <i class="signal signal-one"></i><i class="signal signal-two"></i><i class="signal signal-three"></i>
      </div>
      <span class="hero-month">{{ monthLabel }}阅读观察</span>
    </section>

    <template v-if="canViewStatistics">
      <div class="section-heading">
        <div><p>MONTHLY INSIGHTS</p><h2>本月阅读观察</h2></div>
        <span class="date-badge"><i></i>{{ monthLabel }} · 截至今日</span>
      </div>

      <div v-if="errorMessage" class="error-message">
        <span>{{ errorMessage }}</span><button type="button" @click="loadHomeStatistics">重新加载</button>
      </div>

      <section class="metric-grid" aria-label="本月借阅概览">
        <article class="metric-card">
          <div class="metric-heading"><span>本月借出总量</span><i class="metric-icon">↗</i></div>
          <strong>{{ loading ? '—' : totalBorrowCount }}<small>次</small></strong>
          <p><span class="tiny-dot"></span>每一本书的旅程，都从这里开始</p>
        </article>
        <article class="metric-card cyan-card">
          <div class="metric-heading"><span>日均借阅</span><i class="metric-icon">≈</i></div>
          <strong>{{ loading ? '—' : dailyAverage }}<small>次 / 天</small></strong>
          <p>按本月已过去的天数计算</p>
        </article>
        <article class="metric-card blue-card">
          <div class="metric-heading"><span>活跃图书分类</span><i class="metric-icon">◌</i></div>
          <strong>{{ loading ? '—' : categoryData.length }}<small>个</small></strong>
          <p>本月产生借阅记录的分类</p>
        </article>
        <article class="metric-card pink-card">
          <div class="metric-heading"><span>本月人气榜首</span><i class="metric-icon top-icon">TOP</i></div>
          <strong class="metric-book" :title="topBook?.bookName">{{ loading ? '加载中' : (topBook?.bookName || '暂无数据') }}</strong>
          <p>{{ topBook ? `已被借出 ${topBook.borrowCount} 次` : '等待本月第一次借阅' }}</p>
        </article>
      </section>

      <section class="analytics-grid" aria-label="本月阅读数据可视化">
        <article class="data-panel trend-panel">
          <header class="panel-header">
            <div><span class="panel-kicker">BORROWING PULSE</span><h2>本月借阅趋势</h2></div>
            <span class="panel-badge">单日峰值 {{ peakBorrowCount }} 次</span>
          </header>
          <div class="chart-shell">
            <div ref="trendChartRef" class="trend-chart"></div>
            <div v-if="loading || !totalBorrowCount" class="chart-empty">{{ loading ? '正在汇总本月数据…' : '本月暂无借阅记录' }}</div>
          </div>
        </article>

        <article class="data-panel ratio-panel">
          <header class="panel-header">
            <div><span class="panel-kicker">READING TASTE</span><h2>本月借阅占比</h2></div>
          </header>
          <div class="chart-shell ratio-shell">
            <div ref="categoryChartRef" class="ratio-chart"></div>
            <div v-if="categoryData.length" class="ratio-total"><strong>{{ totalBorrowCount }}</strong><span>总借阅 / 次</span></div>
            <div v-if="loading || !categoryData.length" class="chart-empty">{{ loading ? '正在生成分类画像…' : '暂无分类借阅数据' }}</div>
          </div>
        </article>

        <article class="data-panel hot-panel">
          <header class="panel-header">
            <div><span class="panel-kicker">POPULAR NOW</span><h2>本月热门图书</h2></div>
            <span class="top-five">TOP 5</span>
          </header>
          <ol v-if="hotBooks.length" class="hot-list">
            <li v-for="(book, index) in hotBooks" :key="book.bookId">
              <span class="rank" :class="{ 'top-rank': index < 3 }">{{ String(index + 1).padStart(2, '0') }}</span>
              <div class="hot-book">
                <div class="hot-book-title"><strong :title="book.bookName">{{ book.bookName }}</strong><span>{{ book.borrowCount }} 次</span></div>
                <p>{{ book.categoryName }}</p>
                <div class="heat-track"><i :style="{ width: heatWidth(book.borrowCount) }"></i></div>
              </div>
            </li>
          </ol>
          <div v-else class="hot-empty">{{ loading ? '正在整理热门榜单…' : '本月暂无热门图书' }}</div>
          <p class="hot-note">按本月借出次数排序，归还不影响热度</p>
        </article>
      </section>
      <p class="data-note">数据统计范围为 {{ monthLabel }}1 日至今，借出时计一次，续借和归还不重复计数。</p>
    </template>
  </div>
</template>

<style scoped>
.home-dashboard { --ink: #34254f; --muted: #92899f; }
.dashboard-hero { position: relative; display: flex; overflow: hidden; align-items: center; justify-content: space-between; min-height: 286px; padding: 42px 48px; border: 1px solid rgb(155 125 235 / 25%); border-radius: 18px; color: #fff; background: radial-gradient(circle at 82% 45%, rgb(75 211 255 / 14%), transparent 16rem), radial-gradient(circle at 15% 110%, rgb(168 85 247 / 28%), transparent 25rem), linear-gradient(118deg, #17122e 0%, #2b1854 53%, #171b43 100%); box-shadow: 0 18px 45px rgb(40 23 77 / 18%); }
.dashboard-hero::after { position: absolute; right: 0; bottom: 0; left: 0; height: 2px; background: linear-gradient(90deg, transparent, #8b5cf6 30%, #22d3ee 70%, transparent); content: ""; opacity: .75; }
.hero-grid { position: absolute; inset: 0; background-image: linear-gradient(rgb(255 255 255 / 3%) 1px, transparent 1px), linear-gradient(90deg, rgb(255 255 255 / 3%) 1px, transparent 1px); background-size: 34px 34px; mask-image: linear-gradient(90deg, #000, transparent 80%); }
.hero-copy { position: relative; z-index: 2; max-width: 760px; }
.eyebrow { display: flex; gap: 9px; align-items: center; margin: 0 0 16px; color: #a5f3fc; font-size: 10px; font-weight: 700; letter-spacing: 2.8px; }
.eyebrow span { width: 22px; height: 1px; background: #22d3ee; box-shadow: 0 0 8px #22d3ee; }
h1 { margin: 0; font-size: clamp(30px, 3.2vw, 44px); letter-spacing: 2px; line-height: 1.35; }
.description { max-width: 630px; margin: 17px 0 28px; color: rgb(231 225 245 / 72%); font-size: 14px; line-height: 1.9; }
.hero-actions { display: flex; flex-wrap: wrap; gap: 12px; }
.action { display: inline-flex; gap: 25px; align-items: center; padding: 12px 21px; border: 1px solid rgb(255 255 255 / 10%); border-radius: 9px; color: #fff; background: linear-gradient(110deg, #8b5cf6, #6d28d9); box-shadow: 0 8px 24px rgb(124 58 237 / 30%); font-size: 13px; text-decoration: none; transition: transform .2s, box-shadow .2s; }
.action:hover { box-shadow: 0 10px 28px rgb(124 58 237 / 42%); transform: translateY(-2px); }
.secondary-action { border-color: rgb(165 243 252 / 25%); color: #cffafe; background: rgb(255 255 255 / 6%); box-shadow: none; }
.hero-month { position: absolute; top: 24px; right: 28px; color: rgb(255 255 255 / 38%); font-size: 9px; letter-spacing: 2px; }
.hero-visual { position: relative; z-index: 1; flex-shrink: 0; width: 250px; height: 220px; margin-right: 34px; }
.orbit { position: absolute; border: 1px solid rgb(139 197 255 / 22%); border-radius: 50%; }
.orbit::before { position: absolute; top: 50%; left: -3px; width: 6px; height: 6px; border-radius: 50%; background: #67e8f9; box-shadow: 0 0 13px #22d3ee; content: ""; }
.orbit-one { inset: 3px 18px; animation: orbit-spin 16s linear infinite; }
.orbit-two { inset: 25px 40px; border-style: dashed; animation: orbit-spin 12s linear infinite reverse; }
.data-core { position: absolute; inset: 43px 58px; display: flex; flex-direction: column; align-items: center; justify-content: center; border: 1px solid rgb(165 243 252 / 25%); border-radius: 50%; background: radial-gradient(circle at 40% 30%, rgb(139 92 246 / 32%), rgb(14 17 48 / 88%)); box-shadow: 0 0 45px rgb(34 211 238 / 12%), inset 0 0 28px rgb(139 92 246 / 16%); }
.data-core span { color: #a5f3fc; font-size: 9px; letter-spacing: 2px; }
.data-core strong { margin: 5px 0 2px; font-size: 39px; font-weight: 600; line-height: 1.2; text-shadow: 0 0 20px rgb(165 243 252 / 30%); }
.data-core small { color: rgb(255 255 255 / 48%); font-size: 8px; letter-spacing: 1px; }
.signal { position: absolute; width: 3px; border-radius: 3px; background: linear-gradient(#22d3ee, transparent); }
.signal-one { top: 29px; right: 26px; height: 25px; }.signal-two { top: 16px; right: 17px; height: 38px; opacity: .55; }.signal-three { right: 8px; bottom: 31px; height: 18px; opacity: .35; }
@keyframes orbit-spin { to { transform: rotate(360deg); } }
.section-heading { display: flex; align-items: flex-end; justify-content: space-between; margin: 27px 2px 15px; }
.section-heading p, .panel-kicker { margin: 0 0 5px; color: #8b5cf6; font-size: 8px; font-weight: 700; letter-spacing: 2px; }
.section-heading h2 { margin: 0; color: var(--ink); font-size: 20px; }
.date-badge { display: flex; gap: 7px; align-items: center; padding: 6px 11px; border: 1px solid #e7dcf5; border-radius: 20px; color: #7c6a91; background: #faf7ff; font-size: 10px; }
.date-badge i, .tiny-dot { width: 5px; height: 5px; border-radius: 50%; background: #22c55e; box-shadow: 0 0 7px rgb(34 197 94 / 45%); }
.error-message { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; padding: 11px 15px; border: 1px solid #fecaca; border-radius: 9px; color: #b91c1c; background: #fef2f2; font-size: 12px; }
.error-message button { border: 0; color: #7c3aed; background: transparent; cursor: pointer; }
.metric-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 15px; }
.metric-card { --accent: #8b5cf6; position: relative; overflow: hidden; min-width: 0; padding: 19px 21px 17px; border: 1px solid #e9e2f0; border-radius: 13px; background: linear-gradient(145deg, #fff, #fcfbfe); box-shadow: 0 7px 22px rgb(61 42 89 / 5%); transition: transform .2s, box-shadow .2s; }
.metric-card::before { position: absolute; top: 0; right: 0; left: 0; height: 2px; background: linear-gradient(90deg, var(--accent), transparent 80%); content: ""; }
.metric-card::after { position: absolute; top: -35px; right: -35px; width: 95px; height: 95px; border-radius: 50%; background: var(--accent); content: ""; filter: blur(35px); opacity: .08; }
.metric-card:hover { box-shadow: 0 12px 28px rgb(61 42 89 / 9%); transform: translateY(-3px); }
.cyan-card { --accent: #06b6d4; }.blue-card { --accent: #6366f1; }.pink-card { --accent: #ec4899; }
.metric-heading { display: flex; align-items: center; justify-content: space-between; color: #8c8399; font-size: 11px; }
.metric-icon { display: grid; width: 27px; height: 27px; border-radius: 8px; color: var(--accent); background: color-mix(in srgb, var(--accent) 8%, white); font-size: 17px; font-style: normal; place-items: center; }
.top-icon { font-size: 8px; font-weight: 800; letter-spacing: .5px; }
.metric-card > strong { display: block; overflow: hidden; margin-top: 11px; color: #45345e; font-size: 29px; line-height: 1.35; text-overflow: ellipsis; white-space: nowrap; }
.metric-card > strong small { margin-left: 7px; color: #958bA2; font-size: 11px; font-weight: 400; }
.metric-card > .metric-book { font-size: 19px; line-height: 2.05; }
.metric-card p { display: flex; gap: 6px; align-items: center; overflow: hidden; margin: 7px 0 0; color: #aaa1b4; font-size: 9px; text-overflow: ellipsis; white-space: nowrap; }
.analytics-grid { display: grid; grid-template-columns: minmax(0, 1.35fr) minmax(300px, .95fr) minmax(280px, .8fr); gap: 15px; margin-top: 15px; }
.data-panel { min-width: 0; padding: 20px 20px 16px; border: 1px solid #e9e2f0; border-radius: 14px; background: #fff; box-shadow: 0 7px 22px rgb(61 42 89 / 5%); }
.panel-header { display: flex; align-items: center; justify-content: space-between; min-height: 40px; margin-bottom: 8px; }
.panel-header h2 { margin: 0; color: #4d3e61; font-size: 15px; }
.panel-kicker { font-size: 7px; }
.panel-badge { padding: 5px 9px; border-radius: 6px; color: #806e94; background: #f6f2fa; font-size: 9px; }
.chart-shell { position: relative; }
.trend-chart, .ratio-chart { width: 100%; height: 302px; }
.chart-empty { position: absolute; inset: 0; display: grid; color: #9c93a7; background: rgb(255 255 255 / 82%); font-size: 12px; place-items: center; pointer-events: none; }
.ratio-shell { min-height: 302px; }
.ratio-total { position: absolute; top: 42%; left: 50%; display: flex; flex-direction: column; align-items: center; transform: translate(-50%, -50%); pointer-events: none; }
.ratio-total strong { color: #49355f; font-size: 25px; }.ratio-total span { margin-top: 2px; color: #aaa1b4; font-size: 8px; }
.top-five { color: #a855f7; font-size: 9px; font-weight: 800; letter-spacing: 1.5px; }
.hot-list { display: grid; gap: 16px; margin: 17px 0 0; padding: 0; list-style: none; }
.hot-list li { display: flex; gap: 11px; align-items: flex-start; }
.rank { flex-shrink: 0; width: 24px; padding-top: 2px; color: #b2a8bd; font-size: 12px; font-weight: 700; font-style: italic; }
.top-rank { color: #8b5cf6; }
.hot-book { min-width: 0; flex: 1; }
.hot-book-title { display: flex; gap: 8px; align-items: center; justify-content: space-between; }
.hot-book-title strong { overflow: hidden; color: #58486a; font-size: 12px; text-overflow: ellipsis; white-space: nowrap; }
.hot-book-title span { flex-shrink: 0; color: #8b5cf6; font-size: 10px; font-weight: 700; }
.hot-book p { margin: 4px 0 7px; color: #aaa1b4; font-size: 9px; }
.heat-track { overflow: hidden; height: 3px; border-radius: 4px; background: #f0ebf5; }
.heat-track i { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg, #7c3aed, #c084fc, #67e8f9); box-shadow: 0 0 8px rgb(139 92 246 / 25%); transition: width .7s; }
.hot-empty { display: grid; min-height: 265px; color: #9c93a7; font-size: 12px; place-items: center; }
.hot-note { margin: 18px 0 0; padding-top: 12px; border-top: 1px solid #f1edf5; color: #aaa1b4; font-size: 9px; }
.data-note { margin: 12px 3px 0; color: #aaa1b4; font-size: 10px; line-height: 1.7; }
@media (max-width: 1350px) { .analytics-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }.trend-panel { grid-column: 1 / -1; } }
@media (max-width: 1000px) { .metric-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }.hero-visual { margin-right: 0; transform: scale(.85); } }
@media (max-width: 720px) { .dashboard-hero { min-height: 0; padding: 34px 27px; }.hero-visual { display: none; }.hero-month { top: 16px; right: 18px; }.analytics-grid { grid-template-columns: 1fr; }.trend-panel { grid-column: auto; }.section-heading { align-items: flex-start; }.date-badge { margin-top: 5px; } }
@media (max-width: 480px) { .metric-grid { gap: 10px; }.metric-card { padding: 16px 14px; }.metric-card > strong { font-size: 24px; }.metric-card > .metric-book { font-size: 15px; }.metric-card p { font-size: 8px; }.data-panel { padding: 17px 13px; }.date-badge { display: none; }.trend-chart, .ratio-chart { height: 280px; } }
@media (prefers-reduced-motion: reduce) { .orbit { animation: none; }.action, .metric-card { transition: none; } }
</style>