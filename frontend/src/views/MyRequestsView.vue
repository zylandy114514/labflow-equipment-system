<template>
  <div>
    <div class="page-head"><div><h2>我的借用记录</h2><p>追踪申请进度，查看审批结果与设备归还状态</p></div><router-link to="/equipment"><el-button type="primary" class="primary-button" :icon="Plus">申请新借用</el-button></router-link></div>
    <section class="panel filter-panel">
      <el-select v-model="query.state" placeholder="全部申请状态" clearable style="width: 180px" @change="search"><el-option v-for="(item, key) in borrowState" :key="key" :label="item.label" :value="key" /></el-select>
      <el-button type="primary" plain :icon="Search" @click="search">查询</el-button><el-button :icon="Refresh" @click="reset">重置</el-button>
      <span class="filter-note"><el-icon><InfoFilled /></el-icon> 待审批和待领取的申请可以取消</span>
    </section>
    <section class="panel table-panel" v-loading="loading">
      <el-table :data="rows" row-key="id">
        <el-table-column label="申请编号" width="95"><template #default="{ row }"><span class="request-id">#{{ row.id }}</span></template></el-table-column>
        <el-table-column label="设备信息" min-width="180"><template #default="{ row }"><div class="equipment-name"><span class="equipment-icon"><el-icon><Monitor /></el-icon></span><div><strong>{{ row.equipmentName }}</strong><small>{{ row.equipmentModel }}</small></div></div></template></el-table-column>
        <el-table-column label="数量" width="70" align="center"><template #default="{ row }">{{ row.quantity }} 台</template></el-table-column>
        <el-table-column label="借用时段" min-width="180"><template #default="{ row }"><div class="request-time"><span>{{ formatTime(row.startTime) }}</span><span>至 {{ formatTime(row.endTime) }}</span></div></template></el-table-column>
        <el-table-column label="申请状态" width="115"><template #default="{ row }"><el-tag :type="borrowState[row.state]?.type" effect="light">{{ borrowState[row.state]?.label }}</el-tag><el-tag v-if="row.overdue" type="danger" size="small" class="overdue-tag">逾期{{ row.overdueDays }}天</el-tag></template></el-table-column>
        <el-table-column label="操作" width="155" fixed="right"><template #default="{ row }"><el-button type="primary" link @click="openDetail(row)">详情</el-button><el-button v-if="['PENDING', 'APPROVED'].includes(row.state)" type="danger" link @click="cancelRequest(row)">取消申请</el-button></template></el-table-column>
        <template #empty><div class="empty-hint">暂无申请记录，去设备查询页提交第一条借用申请吧</div></template>
      </el-table>
      <div class="table-footer"><span>共 {{ total }} 条申请记录</span><el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total" :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next" @current-change="load" @size-change="search" /></div>
    </section>
    <RequestDetailDrawer v-model="detailVisible" :request="selected" />
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Refresh } from '@element-plus/icons-vue'
import { borrowApi } from '@/api'
import { borrowState, formatTime } from '@/utils/format'
import RequestDetailDrawer from '@/components/RequestDetailDrawer.vue'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ state: '', page: 1, size: 10 })
const detailVisible = ref(false)
const selected = ref(null)
async function load() {
  loading.value = true
  try {
    const data = await borrowApi.mine({ ...query, state: query.state || undefined })
    rows.value = data.list
    total.value = data.total
  } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function reset() { query.state = ''; query.page = 1; load() }
function openDetail(row) { selected.value = row; detailVisible.value = true }
async function cancelRequest(row) {
  await ElMessageBox.confirm(`确定取消对「${row.equipmentName}」的借用申请吗？取消后名额将立即释放。`, '取消申请', { type: 'warning', confirmButtonText: '确认取消', cancelButtonText: '暂不' })
  await borrowApi.cancel(row.id)
  ElMessage.success('申请已取消')
  load()
}
onMounted(load)
</script>
<style scoped>
.filter-note { margin-left: auto; color: #929bad; font-size: 11px; display: flex; align-items: center; gap: 5px; }
.request-id { color: #67748e; font-weight: 600; }.request-time { color: #657087; font-size: 11px; line-height: 1.8; }.request-time span { display: block; }.overdue-tag { display: block; width: fit-content; margin-top: 5px; }
</style>
