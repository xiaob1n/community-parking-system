<template>
  <div>
    <el-row :gutter="16" class="kpi-row">
      <el-col :xs="12" :sm="6" v-for="card in cards" :key="card.label">
        <div class="kpi-card">
          <div class="kpi-label">{{ card.label }}</div>
          <div class="kpi-value" :style="{ color: card.color }">{{ card.value }}</div>
        </div>
      </el-col>
    </el-row>

    <div class="page-card" style="margin-top: 16px">
      <div class="toolbar" style="margin-bottom: 12px">
        <div class="section-title" style="margin-bottom: 0">各区域车位占用统计</div>
        <el-button type="primary" size="small" @click="exportCsv">导出区域统计报表 (CSV)</el-button>
      </div>
      <el-table :data="overview.zoneStats" stripe>
        <el-table-column prop="zoneCode" label="区域编码" width="120" />
        <el-table-column prop="zoneName" label="区域名称" min-width="140" />
        <el-table-column label="位置类型" width="100">
          <template #default="{ row }">{{ LOCATION_TYPE_MAP[row.locationType] || row.locationType }}</template>
        </el-table-column>
        <el-table-column prop="total" label="总车位" width="90" align="center" />
        <el-table-column prop="occupied" label="已分配" width="90" align="center" />
        <el-table-column prop="available" label="空闲" width="90" align="center" />
        <el-table-column prop="maintenance" label="维修中" width="90" align="center" />
        <el-table-column label="占用率" min-width="180">
          <template #default="{ row }">
            <el-progress :percentage="row.occupancyRate" :stroke-width="12" />
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import api from '../../api'
import { authState } from '../../stores/auth'
import { LOCATION_TYPE_MAP } from '../../utils/labels'

const overview = reactive({
  totalSpaces: 0,
  availableSpaces: 0,
  occupiedSpaces: 0,
  maintenanceSpaces: 0,
  ownerCount: 0,
  vehicleCount: 0,
  pendingApplications: 0,
  zoneStats: []
})

const cards = computed(() => [
  { label: '车位总数', value: overview.totalSpaces, color: '#0f172a' },
  { label: '空闲车位', value: overview.availableSpaces, color: '#16a34a' },
  { label: '已分配车位', value: overview.occupiedSpaces, color: '#2563eb' },
  { label: '维修禁用', value: overview.maintenanceSpaces, color: '#d97706' },
  { label: '注册业主数', value: overview.ownerCount, color: '#0284c7' },
  { label: '登记车辆数', value: overview.vehicleCount, color: '#4f46e5' },
  { label: '待审批申请', value: overview.pendingApplications, color: '#dc2626' }
])

onMounted(async () => {
  Object.assign(overview, await api.get('/dashboard/overview'))
})

async function exportCsv() {
  const res = await axios.get('/api/dashboard/report/csv', {
    responseType: 'blob',
    headers: { Authorization: `Bearer ${authState.token}` }
  })
  const url = URL.createObjectURL(res.data)
  const a = document.createElement('a')
  a.href = url
  a.download = 'zone_occupancy_report.csv'
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('报表已导出')
}
</script>

<style scoped>
.kpi-row {
  row-gap: 14px;
}
.kpi-card {
  background: #fff;
  border-radius: 10px;
  padding: 18px 20px;
  box-shadow: 0 1px 4px rgba(15, 23, 42, 0.06);
}
.kpi-label {
  font-size: 13px;
  color: #64748b;
}
.kpi-value {
  margin-top: 8px;
  font-size: 28px;
  font-weight: 700;
}
.section-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 12px;
}
</style>
