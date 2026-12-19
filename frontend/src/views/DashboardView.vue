<template>
  <div v-loading="loading">
    <section class="welcome-banner">
      <div>
        <p class="banner-kicker">LAB OVERVIEW</p>
        <h2>{{ greeting }}，{{ auth.user?.username }}</h2>
        <p>{{ auth.isAdmin ? '这里是今日实验室运行概况，及时处理待审批申请与设备状态。' : '查找可用设备并提交借用申请，你的实验计划从这里开始。' }}</p>
        <router-link :to="auth.isAdmin && stats.pending ? '/requests' : '/equipment'" class="banner-action">
          {{ auth.isAdmin && stats.pending ? '处理待审批申请' : '查询可用设备' }}<el-icon><Right /></el-icon>
        </router-link>
      </div>
      <div class="banner-visual"><el-icon><Monitor /></el-icon><span class="ring"></span></div>
    </section>

    <section class="stat-grid">
      <article v-for="card in cards" :key="card.label" class="stat-card panel">
        <div class="stat-icon" :class="card.color"><el-icon><component :is="card.icon" /></el-icon></div>
        <div><p>{{ card.label }}</p><strong>{{ card.value }}</strong><small>{{ card.note }}</small></div>
      </article>
    </section>

    <section class="dashboard-grid">
      <div class="panel recent-panel">
        <div class="section-head"><div><h3>{{ auth.isAdmin ? '最新借用动态' : '我的最近申请' }}</h3><p>设备借用流程实时追踪</p></div><router-link :to="auth.isAdmin ? '/requests' : '/my-requests'">查看全部 <el-icon><ArrowRight /></el-icon></router-link></div>
        <el-table :data="requests.slice(0, 6)" @row-click="openDetail">
          <el-table-column label="设备" min-width="160"><template #default="{ row }"><strong>{{ row.equipmentName }}</strong><small class="cell-subtitle">{{ row.equipmentModel }}</small></template></el-table-column>
          <el-table-column v-if="auth.isAdmin" prop="username" label="申请人" width="100" />
          <el-table-column label="借用时段" min-width="180"><template #default="{ row }"><span class="time-range">{{ formatTime(row.startTime) }}<br />至 {{ formatTime(row.endTime) }}</span></template></el-table-column>
          <el-table-column label="状态" width="105"><template #default="{ row }"><el-tag :type="borrowState[row.state]?.type" effect="light">{{ borrowState[row.state]?.label }}</el-tag><el-tag v-if="row.overdue" type="danger" size="small" class="overdue-tag">逾期</el-tag></template></el-table-column>
          <template #empty><div class="empty-hint">暂无借用记录</div></template>
        </el-table>
      </div>
      <div class="side-stack">
        <div class="panel equipment-summary">
          <div class="section-head"><div><h3>设备运行状态</h3><p>当前设备状态分布</p></div></div>
          <div class="donut-wrap">
            <div class="donut" :style="donutStyle"><div><strong>{{ stats.types }}</strong><span>设备种类</span></div></div>
            <div class="legend">
              <div v-for="item in statusSummary" :key="item.label"><span><i :style="{ background: item.color }"></i>{{ item.label }}</span><strong>{{ item.value }}</strong></div>
            </div>
          </div>
        </div>
        <div class="panel availability-card">
          <div><span class="mini-icon"><el-icon><CircleCheck /></el-icon></span><span><strong>当前可借数量</strong><small>全部设备合计</small></span><b>{{ stats.available }}</b></div>
          <el-progress :percentage="availabilityPercent" :stroke-width="7" :show-text="false" color="#52b788" />
        </div>
      </div>
    </section>
    <RequestDetailDrawer v-model="detailVisible" :request="selected" />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { borrowApi, equipmentApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { borrowState, formatTime } from '@/utils/format'
import RequestDetailDrawer from '@/components/RequestDetailDrawer.vue'

const auth = useAuthStore()
const loading = ref(false)
const equipments = ref([])
const requests = ref([])
const detailVisible = ref(false)
const selected = ref(null)
const greeting = new Date().getHours() < 12 ? '上午好' : new Date().getHours() < 18 ? '下午好' : '晚上好'
const stats = reactive({ types: 0, units: 0, available: 0, pending: 0, borrowed: 0, overdue: 0 })
const cards = computed(() => [
  { label: '设备种类', value: stats.types, note: `${stats.units} 台设备纳入管理`, icon: 'Monitor', color: 'blue' },
  { label: auth.isAdmin ? '待审批申请' : '待审批', value: stats.pending, note: stats.pending ? '有申请等待处理' : '暂无待处理申请', icon: 'Stamp', color: 'orange' },
  { label: '当前借用中', value: stats.borrowed, note: `${stats.overdue} 条申请存在逾期`, icon: 'Timer', color: 'green' },
  { label: '当前可用设备', value: stats.available, note: `可用率 ${availabilityPercent.value}%`, icon: 'CircleCheck', color: 'purple' }
])
const availabilityPercent = computed(() => stats.units ? Math.round(stats.available / stats.units * 100) : 0)
const statusSummary = computed(() => [
  { label: '可借用', value: equipments.value.filter(e => e.status === 'AVAILABLE').length, color: '#51b88a' },
  { label: '维护中', value: equipments.value.filter(e => e.status === 'MAINTENANCE').length, color: '#f0ad4e' },
  { label: '已报废', value: equipments.value.filter(e => e.status === 'RETIRED').length, color: '#a2aaba' }
])
const donutStyle = computed(() => {
  const total = Math.max(stats.types, 1)
  const available = statusSummary.value[0].value / total * 100
  const maintenance = statusSummary.value[1].value / total * 100
  return { background: `conic-gradient(#51b88a 0 ${available}%, #f0ad4e ${available}% ${available + maintenance}%, #a2aaba ${available + maintenance}% 100%)` }
})
function openDetail(row) { selected.value = row; detailVisible.value = true }
onMounted(async () => {
  loading.value = true
  try {
    const [equipmentData, requestData] = await Promise.all([
      equipmentApi.list({ page: 1, size: 50 }),
      auth.isAdmin ? borrowApi.list({ page: 1, size: 50 }) : borrowApi.mine({ page: 1, size: 50 })
    ])
    equipments.value = equipmentData.list
    requests.value = requestData.list
    stats.types = equipmentData.total
    stats.units = equipments.value.reduce((sum, item) => sum + item.totalQuantity, 0)
    stats.available = equipments.value.reduce((sum, item) => sum + item.availableQuantity, 0)
    stats.pending = requests.value.filter(item => item.state === 'PENDING').length
    stats.borrowed = requests.value.filter(item => item.state === 'BORROWED').length
    stats.overdue = requests.value.filter(item => item.overdue).length
  } finally { loading.value = false }
})
</script>

<style scoped>
.welcome-banner { min-height: 190px; border-radius: 17px; padding: 30px 36px; position: relative; overflow: hidden; display: flex; justify-content: space-between; color: white; background: radial-gradient(circle at 90% 0, #4768a9, transparent 45%), linear-gradient(110deg, #1c2c4a, #243b63); }
.banner-kicker { color: #8fa8d8; font-size: 9px; letter-spacing: 2px; font-weight: 700; margin: 0 0 9px; }
.welcome-banner h2 { margin: 0 0 10px; font-size: 24px; }
.welcome-banner p:not(.banner-kicker) { color: #afbdd4; margin: 0; font-size: 12px; line-height: 1.8; }
.banner-action { display: inline-flex; align-items: center; gap: 7px; margin-top: 20px; color: #d7e2ff; font-size: 12px; font-weight: 500; }
.banner-visual { width: 145px; display: grid; place-items: center; position: relative; margin-right: 35px; }
.banner-visual > .el-icon { font-size: 65px; color: #b7c9f1; z-index: 1; }
.ring { position: absolute; width: 125px; height: 125px; border: 1px solid #ffffff18; border-radius: 50%; box-shadow: 0 0 0 25px #ffffff06; }
.stat-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 17px; margin: 22px 0; }
.stat-card { padding: 20px; display: flex; align-items: center; gap: 15px; }
.stat-icon { width: 48px; height: 48px; border-radius: 13px; display: grid; place-items: center; font-size: 23px; flex-shrink: 0; }
.stat-icon.blue { color: #5574ed; background: #edf1ff; }.stat-icon.orange { color: #e79a3c; background: #fff5e7; }.stat-icon.green { color: #3cac7b; background: #eaf8f1; }.stat-icon.purple { color: #8869d7; background: #f2edff; }
.stat-card p { color: #8790a3; font-size: 11px; margin: 0 0 3px; }.stat-card strong { font-size: 25px; line-height: 1.2; }.stat-card small { display: block; color: #a3aab8; font-size: 9px; margin-top: 4px; }
.dashboard-grid { display: grid; grid-template-columns: minmax(0, 2fr) minmax(290px, .85fr); gap: 20px; }
.section-head { padding: 20px 22px 15px; display: flex; justify-content: space-between; align-items: center; }
.section-head h3 { margin: 0; font-size: 15px; }.section-head p { margin: 5px 0 0; color: #9ba3b3; font-size: 10px; }.section-head a { color: #667eea; font-size: 11px; }
.recent-panel { overflow: hidden; }.recent-panel :deep(.el-table__row) { cursor: pointer; }.cell-subtitle { display: block; color: #9ba3b3; margin-top: 4px; }.time-range { color: #7d879a; font-size: 10px; line-height: 1.7; }.overdue-tag { margin-left: 4px; }
.side-stack { display: grid; gap: 18px; grid-template-rows: 1fr auto; }
.donut-wrap { display: flex; align-items: center; justify-content: center; gap: 30px; padding: 5px 20px 25px; }
.donut { width: 130px; height: 130px; border-radius: 50%; display: grid; place-items: center; }.donut > div { width: 88px; height: 88px; border-radius: 50%; background: white; display: grid; place-content: center; text-align: center; }.donut strong { font-size: 24px; }.donut span { color: #949dae; font-size: 10px; }
.legend { min-width: 105px; }.legend > div { display: flex; justify-content: space-between; gap: 20px; margin: 15px 0; font-size: 11px; }.legend span { color: #7d8799; }.legend i { display: inline-block; width: 7px; height: 7px; border-radius: 2px; margin-right: 7px; }
.availability-card { padding: 18px 20px; }.availability-card > div { display: flex; align-items: center; gap: 10px; margin-bottom: 16px; }.mini-icon { color: #43ae7d; background: #eaf8f1; width: 36px; height: 36px; border-radius: 10px; display: grid; place-items: center; font-size: 19px; }.availability-card strong, .availability-card small { display: block; }.availability-card strong { font-size: 12px; }.availability-card small { color: #9aa2b2; font-size: 9px; margin-top: 3px; }.availability-card b { margin-left: auto; font-size: 25px; color: #329568; }
@media (max-width: 1200px) { .stat-grid { grid-template-columns: repeat(2, 1fr); } .dashboard-grid { grid-template-columns: 1fr; } }
@media (max-width: 650px) { .stat-grid { grid-template-columns: 1fr; } .banner-visual { display: none; } .welcome-banner { padding: 25px; } }
</style>
