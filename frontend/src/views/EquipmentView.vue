<template>
  <div>
    <div class="page-head">
      <div><h2>{{ auth.isAdmin ? '设备资产与库存' : '实验设备查询' }}</h2><p>按时段查询精准可用数量，在线提交设备借用申请</p></div>
      <el-button v-if="auth.isAdmin" type="primary" class="primary-button" :icon="Plus" @click="openCreate">新增设备</el-button>
    </div>
    <section class="panel filter-panel">
      <el-input v-model="query.keyword" placeholder="搜索设备名称 / 型号" :prefix-icon="Search" clearable style="width: 230px" @keyup.enter="search" @clear="search" />
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 135px" @change="search">
        <el-option v-for="(item, key) in equipmentStatus" :key="key" :label="item.label" :value="key" />
      </el-select>
      <el-select v-model="query.category" placeholder="全部分类" clearable style="width: 130px" @change="search">
        <el-option v-for="item in categories" :key="item" :label="item" :value="item" />
      </el-select>
      <el-date-picker v-model="timeRange" type="datetimerange" range-separator="至" start-placeholder="借用开始时间" end-placeholder="借用结束时间" style="width: 340px" @change="search" />
      <el-button type="primary" plain :icon="Search" @click="search">查询</el-button>
      <el-button :icon="Refresh" @click="reset">重置</el-button>
    </section>

    <section class="panel table-panel" v-loading="loading">
      <el-table :data="rows" row-key="id">
        <el-table-column label="设备信息" min-width="220">
          <template #default="{ row }"><div class="equipment-name"><span class="equipment-icon"><el-icon><Monitor /></el-icon></span><div><strong>{{ row.name }}</strong><small>{{ row.model }}</small></div></div></template>
        </el-table-column>
        <el-table-column prop="category" label="分类" width="110"><template #default="{ row }">{{ row.category || '未分类' }}</template></el-table-column>
        <el-table-column label="设备状态" width="110"><template #default="{ row }"><el-tag :type="equipmentStatus[row.status]?.type" effect="light">{{ equipmentStatus[row.status]?.label }}</el-tag></template></el-table-column>
        <el-table-column label="总数量" width="90" align="center"><template #default="{ row }"><span class="quantity">{{ row.totalQuantity }}</span><span class="muted"> 台</span></template></el-table-column>
        <el-table-column label="可用数量" width="100" align="center"><template #default="{ row }"><span class="quantity" :class="row.availableQuantity ? 'available' : 'empty'">{{ row.availableQuantity }}</span><span class="muted"> 台</span></template></el-table-column>
        <el-table-column prop="remark" label="存放位置 / 备注" min-width="170"><template #default="{ row }"><span class="muted">{{ row.remark || '—' }}</span></template></el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link :icon="Tickets" :disabled="row.status !== 'AVAILABLE' || row.availableQuantity < 1" @click="openBorrow(row)">申请借用</el-button>
            <el-button v-if="auth.isAdmin" type="primary" link :icon="Edit" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint"><el-icon><Box /></el-icon><p>没有找到符合条件的设备</p></div></template>
      </el-table>
      <div class="table-footer"><span>共 {{ total }} 条设备记录{{ timeRange?.length ? ' · 可用量按所选时段计算' : ' · 可用量为当前时刻' }}</span><el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total" :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next" @current-change="load" @size-change="search" /></div>
    </section>

    <el-dialog v-model="equipmentDialog" :title="dialogMode === 'create' ? '新增实验设备' : '编辑设备信息'" width="560px" destroy-on-close>
      <el-form ref="equipmentFormRef" :model="equipmentForm" :rules="equipmentRules" label-width="90px">
        <el-row :gutter="15"><el-col :span="12"><el-form-item label="设备名称" prop="name"><el-input v-model.trim="equipmentForm.name" maxlength="64" placeholder="如：示波器" /></el-form-item></el-col><el-col :span="12"><el-form-item label="设备型号" prop="model"><el-input v-model.trim="equipmentForm.model" maxlength="64" placeholder="如：DS1102Z-E" /></el-form-item></el-col></el-row>
        <el-row :gutter="15"><el-col :span="12"><el-form-item label="设备分类"><el-select v-model="equipmentForm.category" allow-create filterable clearable style="width:100%"><el-option v-for="item in categories" :key="item" :label="item" :value="item" /></el-select></el-form-item></el-col><el-col :span="12"><el-form-item label="总数量" prop="totalQuantity"><el-input-number v-model="equipmentForm.totalQuantity" :min="1" :max="999" style="width:100%" /></el-form-item></el-col></el-row>
        <el-form-item label="设备状态"><el-radio-group v-model="equipmentForm.status"><el-radio-button value="AVAILABLE">可借用</el-radio-button><el-radio-button value="MAINTENANCE">维护中</el-radio-button><el-radio-button v-if="dialogMode === 'edit'" value="RETIRED">已报废</el-radio-button></el-radio-group></el-form-item>
        <el-form-item label="备注"><el-input v-model="equipmentForm.remark" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="存放位置、使用注意事项等" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="equipmentDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveEquipment">保存设备</el-button></template>
    </el-dialog>

    <el-dialog v-model="borrowDialog" title="提交借用申请" width="560px" destroy-on-close>
      <div v-if="borrowForm.equipmentId" class="borrow-equipment"><span class="equipment-icon"><el-icon><Monitor /></el-icon></span><div><strong>{{ borrowForm.equipmentName }}</strong><small>{{ borrowForm.equipmentModel }} · 当前可用 {{ borrowForm.availableQuantity }} 台</small></div></div>
      <el-form ref="borrowFormRef" :model="borrowForm" :rules="borrowRules" label-width="90px">
        <el-form-item label="借用数量" prop="quantity"><el-input-number v-model="borrowForm.quantity" :min="1" :max="borrowForm.totalQuantity" /><span class="form-tip">最多 {{ borrowForm.totalQuantity }} 台</span></el-form-item>
        <el-form-item label="借用时段" prop="timeRange"><el-date-picker v-model="borrowForm.timeRange" type="datetimerange" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间" style="width:100%" /></el-form-item>
        <el-form-item label="借用用途" prop="purpose"><el-input v-model.trim="borrowForm.purpose" type="textarea" :rows="4" maxlength="200" show-word-limit placeholder="请填写实验课程、项目名称及具体用途" /></el-form-item>
        <el-alert title="提交后申请将进入待审批状态，审批通过后即可领取设备。" type="info" :closable="false" show-icon />
      </el-form>
      <template #footer><el-button @click="borrowDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="submitBorrow">确认提交</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Search, Refresh, Tickets, Edit } from '@element-plus/icons-vue'
import { borrowApi, equipmentApi, idempotencyKey } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { defaultBorrowWindow, equipmentStatus, toIso } from '@/utils/format'

const auth = useAuthStore()
const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const timeRange = ref(null)
const categories = ['仪器', '电子', '机械', '计算设备', '耗材', '其他']
const query = reactive({ keyword: '', status: '', category: '', page: 1, size: 10 })
const equipmentDialog = ref(false)
const borrowDialog = ref(false)
const dialogMode = ref('create')
const equipmentFormRef = ref()
const borrowFormRef = ref()
const editingId = ref(null)
let createKey = ''
let borrowKey = ''
const emptyEquipment = { name: '', model: '', category: '仪器', totalQuantity: 1, status: 'AVAILABLE', remark: '' }
const equipmentForm = reactive({ ...emptyEquipment })
const borrowForm = reactive({ equipmentId: null, equipmentName: '', equipmentModel: '', quantity: 1, totalQuantity: 1, availableQuantity: 0, timeRange: defaultBorrowWindow(), purpose: '' })
const equipmentRules = {
  name: [{ required: true, message: '请输入设备名称', trigger: 'blur' }],
  model: [{ required: true, message: '请输入设备型号', trigger: 'blur' }],
  totalQuantity: [{ required: true, message: '请输入设备总数', trigger: 'blur' }]
}
const borrowRules = {
  quantity: [{ required: true, message: '请选择借用数量', trigger: 'blur' }],
  timeRange: [{ required: true, message: '请选择借用时段', trigger: 'change' }],
  purpose: [{ required: true, message: '请填写借用用途', trigger: 'blur' }]
}
async function load() {
  loading.value = true
  try {
    const params = { ...query, keyword: query.keyword || undefined, status: query.status || undefined, category: query.category || undefined }
    if (timeRange.value?.length === 2) {
      params.startTime = toIso(timeRange.value[0])
      params.endTime = toIso(timeRange.value[1])
    }
    const data = await equipmentApi.list(params)
    rows.value = data.list
    total.value = data.total
  } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function reset() { Object.assign(query, { keyword: '', status: '', category: '', page: 1, size: 10 }); timeRange.value = null; load() }
function openCreate() { dialogMode.value = 'create'; editingId.value = null; Object.assign(equipmentForm, emptyEquipment); createKey = idempotencyKey(); equipmentDialog.value = true }
function openEdit(row) { dialogMode.value = 'edit'; editingId.value = row.id; Object.assign(equipmentForm, { name: row.name, model: row.model, category: row.category, totalQuantity: row.totalQuantity, status: row.status, remark: row.remark }); equipmentDialog.value = true }
async function saveEquipment() {
  if (!await equipmentFormRef.value.validate().catch(() => false)) return
  saving.value = true
  try {
    const payload = { ...equipmentForm, category: equipmentForm.category || null, remark: equipmentForm.remark || null }
    if (dialogMode.value === 'create') await equipmentApi.create(payload, createKey)
    else await equipmentApi.update(editingId.value, payload)
    ElMessage.success(dialogMode.value === 'create' ? '设备新增成功' : '设备信息已更新')
    equipmentDialog.value = false
    load()
  } finally { saving.value = false }
}
function openBorrow(row) {
  Object.assign(borrowForm, { equipmentId: row.id, equipmentName: row.name, equipmentModel: row.model, quantity: 1, totalQuantity: row.totalQuantity, availableQuantity: row.availableQuantity, timeRange: defaultBorrowWindow(), purpose: '' })
  borrowKey = idempotencyKey()
  borrowDialog.value = true
}
async function submitBorrow() {
  if (!await borrowFormRef.value.validate().catch(() => false)) return
  saving.value = true
  try {
    await borrowApi.create({ equipmentId: borrowForm.equipmentId, quantity: borrowForm.quantity, startTime: toIso(borrowForm.timeRange[0]), endTime: toIso(borrowForm.timeRange[1]), purpose: borrowForm.purpose }, borrowKey)
    ElMessage.success('借用申请已提交，请等待管理员审批')
    borrowDialog.value = false
    load()
  } finally { saving.value = false }
}
onMounted(load)
</script>

<style scoped>
.borrow-equipment { display: flex; align-items: center; gap: 12px; padding: 14px; background: #f6f8ff; border-radius: 11px; margin-bottom: 24px; }
.borrow-equipment strong, .borrow-equipment small { display: block; }.borrow-equipment small { color: #7e889c; margin-top: 5px; font-size: 11px; }
.form-tip { margin-left: 12px; color: #9aa2b3; font-size: 11px; }
</style>
