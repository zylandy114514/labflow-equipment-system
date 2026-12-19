<template>
  <el-drawer :model-value="modelValue" title="借用申请详情" size="460px" @update:model-value="$emit('update:modelValue', $event)">
    <div v-if="request" class="detail-content">
      <div class="detail-heading">
        <div class="equipment-icon"><el-icon><Monitor /></el-icon></div>
        <div><h3>{{ request.equipmentName }}</h3><p>{{ request.equipmentModel }}</p></div>
        <el-tag :type="borrowState[request.state]?.type" effect="light">{{ borrowState[request.state]?.label }}</el-tag>
      </div>
      <el-alert v-if="request.overdue" title="该申请存在逾期" type="error" :closable="false" show-icon>
        <template #default>已逾期 {{ request.overdueDays }} 天，请尽快处理</template>
      </el-alert>
      <el-alert v-if="request.state === 'REJECTED'" title="申请已驳回" :description="request.rejectReason" type="error" :closable="false" show-icon />
      <el-descriptions :column="1" border class="detail-descriptions">
        <el-descriptions-item label="申请编号">#{{ request.id }}</el-descriptions-item>
        <el-descriptions-item label="申请人">{{ request.username }}（ID: {{ request.userId }}）</el-descriptions-item>
        <el-descriptions-item label="借用数量">{{ request.quantity }} 台</el-descriptions-item>
        <el-descriptions-item label="开始时间">{{ formatTime(request.startTime) }}</el-descriptions-item>
        <el-descriptions-item label="结束时间">{{ formatTime(request.endTime) }}</el-descriptions-item>
        <el-descriptions-item label="借用用途">{{ request.purpose }}</el-descriptions-item>
        <el-descriptions-item label="审批人">{{ request.reviewerName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="审批时间">{{ formatTime(request.reviewTime) }}</el-descriptions-item>
        <el-descriptions-item label="领取时间">{{ formatTime(request.pickupTime) }}</el-descriptions-item>
        <el-descriptions-item label="归还时间">{{ formatTime(request.returnTime) }}</el-descriptions-item>
      </el-descriptions>
      <p class="created-at">申请创建于 {{ formatTime(request.createdAt) }}</p>
    </div>
  </el-drawer>
</template>
<script setup>
import { borrowState, formatTime } from '@/utils/format'
defineProps({ modelValue: Boolean, request: Object })
defineEmits(['update:modelValue'])
</script>
<style scoped>
.detail-heading { display: flex; align-items: center; gap: 12px; margin-bottom: 22px; }
.detail-heading h3 { margin: 0 0 5px; font-size: 18px; }
.detail-heading p { margin: 0; color: #8790a2; font-size: 12px; }
.detail-heading .el-tag { margin-left: auto; }
.detail-content .el-alert { margin-bottom: 18px; }
.detail-descriptions { margin-top: 20px; }
.created-at { color: #a0a7b5; font-size: 11px; text-align: center; margin-top: 20px; }
</style>
