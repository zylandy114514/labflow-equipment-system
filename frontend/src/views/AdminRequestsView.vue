<template>
  <div>
    <div class="page-head"><div><h2>借用申请审批</h2><p>审核设备申请，登记领取与归还，确保资产规范流转</p></div><el-button :icon="Refresh" @click="load">刷新列表</el-button></div>
    <section class="panel filter-panel">
      <el-select v-model="query.state" placeholder="全部状态" clearable style="width: 140px" @change="search"><el-option v-for="(item, key) in borrowState" :key="key" :label="item.label" :value="key" /></el-select>
      <el-select v-model="query.equipmentId" placeholder="全部设备" clearable filterable style="width: 190px" @change="search"><el-option v-for="item in equipments" :key="item.id" :label="`${item.name} · ${item.model}`" :value="item.id" /></el-select>
      <el-input v-model="query.userId" placeholder="申请人 ID" clearable style="width: 140px" @keyup.enter="search" @clear="search" />
      <el-button type="primary" plain :icon="Search" @click="search">查询</el-button><el-button :icon="RefreshLeft" @click="reset">重置</el-button>
    </section>
    <section class="panel table-panel" v-loading="loading">
      <el-table :data="rows" row-key="id">
        <el-table-column label="编号" width="75"><template #default="{ row }"><span class="request-id">#{{ row.id }}</span></template></el-table-column>
        <el-table-column label="设备 / 申请人" min-width="200"><template #default="{ row }"><div class="request-equipment"><strong>{{ row.equipmentName }} <span>× {{ row.quantity }}</span></strong><small>{{ row.equipmentModel }} · {{ row.username }}</small></div></template></el-table-column>
        <el-table-column label="借用时段" min-width="175"><template #default="{ row }"><div class="request-time"><span>{{ formatTime(row.startTime) }}</span><span>至 {{ formatTime(row.endTime) }}</span></div></template></el-table-column>
        <el-table-column prop="purpose" label="用途" min-width="150" show-overflow-tooltip />
        <el-table-column label="状态" width="100"><template #default="{ row }"><el-tag :type="borrowState[row.state]?.type" effect="light">{{ borrowState[row.state]?.label }}</el-tag><el-tag v-if="row.overdue" type="danger" size="small" class="overdue-tag">逾期</el-tag></template></el-table-column>
        <el-table-column label="操作" width="245" fixed="right"><template #default="{ row }"><el-button type="primary" link @click="openDetail(row)">详情</el-button><el-button v-if="row.state === 'PENDING'" type="primary" link :icon="Stamp" @click="openReview(row)">审批</el-button><el-button v-if="row.state === 'APPROVED'" type="success" link :icon="Box" @click="pickup(row)">确认领取</el-button><el-button v-if="row.state === 'BORROWED'" type="warning" link :icon="RefreshLeft" @click="returnEquipment(row)">确认归还</el-button></template></el-table-column>
        <template #empty><div class="empty-hint">当前筛选条件下暂无申请</div></template>
      </el-table>
      <div class="table-footer"><span>共 {{ total }} 条申请记录</span><el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total" :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next" @current-change="load" @size-change="search" /></div>
    </section>

    <el-dialog v-model="reviewDialog" title="审批借用申请" width="520px" destroy-on-close>
      <div v-if="reviewing" class="review-summary"><strong>{{ reviewing.equipmentName }} <span>× {{ reviewing.quantity }}</span></strong><p>{{ reviewing.username }} · {{ formatTime(reviewing.startTime) }} 至 {{ formatTime(reviewing.endTime) }}</p><div>用途：{{ reviewing.purpose }}</div></div>
      <el-form label-width="85px"><el-form-item label="审批结果"><el-radio-group v-model="reviewForm.decision"><el-radio-button value="APPROVED">同意申请</el-radio-button><el-radio-button value="REJECTED">驳回申请</el-radio-button></el-radio-group></el-form-item><el-form-item v-if="reviewForm.decision === 'REJECTED'" label="驳回理由" required><el-input v-model.trim="reviewForm.reason" type="textarea" :rows="4" maxlength="200" show-word-limit placeholder="请填写明确的驳回理由" /></el-form-item></el-form>
      <template #footer><el-button @click="reviewDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="submitReview">确认提交</el-button></template>
    </el-dialog>
    <RequestDetailDrawer v-model="detailVisible" :request="selected" />
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, RefreshLeft, Stamp } from '@element-plus/icons-vue'
import { borrowApi, equipmentApi } from '@/api'
import { borrowState, formatTime } from '@/utils/format'
import RequestDetailDrawer from '@/components/RequestDetailDrawer.vue'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const equipments = ref([])
const total = ref(0)
const query = reactive({ state: '', equipmentId: null, userId: '', page: 1, size: 10 })
const detailVisible = ref(false)
const reviewDialog = ref(false)
const selected = ref(null)
const reviewing = ref(null)
const reviewForm = reactive({ decision: 'APPROVED', reason: '' })
async function load() {
  loading.value = true
  try {
    const data = await borrowApi.list({ ...query, state: query.state || undefined, equipmentId: query.equipmentId || undefined, userId: query.userId || undefined })
    rows.value = data.list
    total.value = data.total
  } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function reset() { Object.assign(query, { state: '', equipmentId: null, userId: '', page: 1 }); load() }
function openDetail(row) { selected.value = row; detailVisible.value = true }
function openReview(row) { reviewing.value = row; Object.assign(reviewForm, { decision: 'APPROVED', reason: '' }); reviewDialog.value = true }
async function submitReview() {
  if (reviewForm.decision === 'REJECTED' && !reviewForm.reason) return ElMessage.warning('驳回申请时必须填写理由')
  saving.value = true
  try {
    await borrowApi.review(reviewing.value.id, { ...reviewForm, reason: reviewForm.decision === 'APPROVED' ? undefined : reviewForm.reason })
    ElMessage.success(reviewForm.decision === 'APPROVED' ? '申请已通过' : '申请已驳回')
    reviewDialog.value = false
    load()
  } finally { saving.value = false }
}
async function pickup(row) {
  await ElMessageBox.confirm(`确认申请人已领取 ${row.quantity} 台「${row.equipmentName}」吗？`, '确认领取', { type: 'info' })
  await borrowApi.pickup(row.id)
  ElMessage.success('设备领取已登记')
  load()
}
async function returnEquipment(row) {
  await ElMessageBox.confirm(`确认 ${row.quantity} 台「${row.equipmentName}」已全部归还吗？`, '确认归还', { type: 'warning' })
  await borrowApi.return(row.id)
  ElMessage.success('设备归还已登记')
  load()
}
onMounted(async () => { load(); equipments.value = (await equipmentApi.list({ page: 1, size: 50 })).list })
</script>
<style scoped>
.request-id { color: #67748e; font-weight: 600; }.request-equipment strong { font-size: 13px; }.request-equipment strong span { color: #5773e8; }.request-equipment small { display: block; color: #939cad; margin-top: 5px; font-size: 10px; }.request-time { color: #657087; font-size: 10px; line-height: 1.8; }.request-time span { display: block; }.overdue-tag { display: block; width: fit-content; margin-top: 4px; }
.review-summary { padding: 16px; background: #f6f8fc; border-radius: 10px; margin-bottom: 22px; }.review-summary strong { font-size: 15px; }.review-summary strong span { color: #4f6ef7; }.review-summary p { color: #7c879a; font-size: 11px; margin: 8px 0; }.review-summary div { color: #4f596e; font-size: 12px; line-height: 1.6; }
</style>
