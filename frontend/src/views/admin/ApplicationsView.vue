<template>
  <div class="page-card">
    <div class="toolbar">
      <div class="toolbar-left">
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 140px" @change="search">
          <el-option v-for="(v, k) in APPLY_STATUS_MAP" :key="k" :label="v.label" :value="k" />
        </el-select>
        <el-button @click="load">刷新</el-button>
      </div>
    </div>

    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="applicationNo" label="申请单号" width="170" />
      <el-table-column prop="ownerName" label="申请业主" width="100" />
      <el-table-column label="申请类型" width="115">
        <template #default="{ row }">{{ APPLY_TYPE_MAP[row.applyType] }}</template>
      </el-table-column>
      <el-table-column label="车位" width="90">
        <template #default="{ row }">{{ row.targetSpaceNo || '待指派' }}</template>
      </el-table-column>
      <el-table-column label="车辆信息" min-width="160">
        <template #default="{ row }">
          <span v-if="row.applyType === 'CHANGE_VEHICLE'">{{ row.oldPlateNo }} → {{ row.newPlateNo }}</span>
          <span v-else-if="row.applyType === 'NEW_SPACE'">{{ row.newPlateNo }}</span>
          <span v-else>{{ row.oldPlateNo || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="applyReason" label="申请说明" min-width="160" />
      <el-table-column label="状态" width="95">
        <template #default="{ row }">
          <el-tag :type="APPLY_STATUS_MAP[row.status]?.type">{{ APPLY_STATUS_MAP[row.status]?.label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reviewRemark" label="审批意见" min-width="140" />
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <template v-if="row.status === 'PENDING'">
            <el-button link type="success" @click="openReview(row, 'approve')">通过</el-button>
            <el-button link type="danger" @click="openReview(row, 'reject')">驳回</el-button>
          </template>
          <span v-else style="color: #94a3b8; font-size: 12px">{{ row.reviewerName || '已处理' }}</span>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager-wrap">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="load"
        @size-change="search"
      />
    </div>

    <el-dialog v-model="reviewVisible" :title="reviewMode === 'approve' ? '审批通过' : '驳回申请'" width="460px">
      <el-form :model="reviewForm" label-width="95px">
        <el-form-item label="申请单号">{{ currentApp?.applicationNo }}</el-form-item>
        <el-form-item label="指派车位" v-if="reviewMode === 'approve' && currentApp?.applyType === 'NEW_SPACE'">
          <el-select v-model="reviewForm.assignedSpaceId" style="width: 100%" placeholder="选择要分配的空闲车位">
            <el-option v-for="s in availableSpaces" :key="s.id" :label="`${s.spaceNo} (${s.zoneName})`" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="审批意见">
          <el-input v-model="reviewForm.reviewRemark" type="textarea" rows="3" placeholder="请输入审批意见" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button :type="reviewMode === 'approve' ? 'success' : 'danger'" @click="submitReview">
          {{ reviewMode === 'approve' ? '确认通过' : '确认驳回' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../../api'
import { APPLY_STATUS_MAP, APPLY_TYPE_MAP } from '../../utils/labels'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const availableSpaces = ref([])
const loading = ref(false)
const statusFilter = ref('')

const reviewVisible = ref(false)
const reviewMode = ref('approve')
const currentApp = ref(null)
const reviewForm = reactive({ assignedSpaceId: null, reviewRemark: '' })

function search() {
  page.value = 1
  load()
}

async function load() {
  loading.value = true
  try {
    const res = await api.get('/applications', { params: { status: statusFilter.value || undefined, page: page.value, size: size.value } })
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

async function openReview(row, mode) {
  currentApp.value = row
  reviewMode.value = mode
  reviewForm.reviewRemark = ''
  reviewForm.assignedSpaceId = row.targetSpaceId || null
  if (mode === 'approve' && row.applyType === 'NEW_SPACE') {
    availableSpaces.value = (await api.get('/spaces/available', { params: { page: 1, size: 100 } })).records
  }
  reviewVisible.value = true
}

async function submitReview() {
  if (reviewMode.value === 'approve') {
    await api.post(`/applications/${currentApp.value.id}/approve`, reviewForm)
    ElMessage.success('已通过并更新车位状态')
  } else {
    await api.post(`/applications/${currentApp.value.id}/reject`, { reviewRemark: reviewForm.reviewRemark })
    ElMessage.success('已驳回该申请')
  }
  reviewVisible.value = false
  load()
}

onMounted(load)
</script>
