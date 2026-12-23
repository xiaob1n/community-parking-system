<template>
  <div class="page-card">
    <div class="toolbar">
      <div style="font-size: 15px; font-weight: 600">我的车位申请记录</div>
      <el-button type="primary" @click="openCreate()">发起新申请</el-button>
    </div>

    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="applicationNo" label="申请单号" width="170" />
      <el-table-column label="申请类型" width="115">
        <template #default="{ row }">{{ APPLY_TYPE_MAP[row.applyType] }}</template>
      </el-table-column>
      <el-table-column label="目标车位" width="100">
        <template #default="{ row }">{{ row.targetSpaceNo || '待管理员指派' }}</template>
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
      <el-table-column label="操作" width="90" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 'PENDING'" link type="danger" @click="cancel(row)">撤回</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager-wrap">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @current-change="load"
        @size-change="() => { page = 1; load() }"
      />
    </div>

    <el-dialog v-model="dialogVisible" title="发起车位申请" width="480px">
      <el-form :model="form" label-width="95px">
        <el-form-item label="申请类型">
          <el-select v-model="form.applyType" style="width: 100%" @change="form.targetSpaceId = null">
            <el-option label="新申请车位" value="NEW_SPACE" />
            <el-option label="更换绑定车辆" value="CHANGE_VEHICLE" />
            <el-option label="退位申请" value="RELEASE_SPACE" />
          </el-select>
        </el-form-item>

        <el-form-item label="意向车位" v-if="form.applyType === 'NEW_SPACE'">
          <el-select v-model="form.targetSpaceId" clearable style="width: 100%" placeholder="可选空闲车位，也可留空由物业指派">
            <el-option v-for="s in availableSpaces" :key="s.id" :label="`${s.spaceNo} (${s.zoneName})`" :value="s.id" />
          </el-select>
        </el-form-item>

        <el-form-item label="目标车位" v-else>
          <el-select v-model="form.targetSpaceId" style="width: 100%" placeholder="选择本人名下车位">
            <el-option v-for="s in mySpaces" :key="s.id" :label="`${s.spaceNo} (${s.plateNo || ''})`" :value="s.id" />
          </el-select>
        </el-form-item>

        <el-form-item label="绑定车辆" v-if="form.applyType !== 'RELEASE_SPACE'">
          <el-select v-model="form.newVehicleId" style="width: 100%" placeholder="选择本人名下车辆">
            <el-option v-for="v in myVehicles" :key="v.id" :label="`${v.plateNo} (${v.brandModel || ''})`" :value="v.id" />
          </el-select>
        </el-form-item>

        <el-form-item label="申请说明">
          <el-input v-model="form.applyReason" type="textarea" rows="3" placeholder="请输入申请原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../../api'
import { APPLY_STATUS_MAP, APPLY_TYPE_MAP } from '../../utils/labels'

const route = useRoute()
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const availableSpaces = ref([])
const mySpaces = ref([])
const myVehicles = ref([])
const loading = ref(false)
const dialogVisible = ref(false)

const form = reactive({ applyType: 'NEW_SPACE', targetSpaceId: null, newVehicleId: null, applyReason: '' })

async function load() {
  loading.value = true
  try {
    const res = await api.get('/applications', { params: { page: page.value, size: size.value } })
    list.value = res.records
    total.value = res.total
    availableSpaces.value = (await api.get('/spaces/available', { params: { page: 1, size: 100 } })).records
    mySpaces.value = await api.get('/spaces/mine')
    myVehicles.value = (await api.get('/vehicles', { params: { page: 1, size: 50 } })).records
  } finally { loading.value = false }
}

function openCreate(type = 'NEW_SPACE', spaceId = null) {
  form.applyType = type
  form.targetSpaceId = spaceId ? Number(spaceId) : null
  form.newVehicleId = null
  form.applyReason = ''
  dialogVisible.value = true
}

async function submit() {
  await api.post('/applications', form)
  ElMessage.success('申请已提交，请等待物业审批')
  dialogVisible.value = false
  load()
}

async function cancel(row) {
  await ElMessageBox.confirm('确认撤回该待审批申请？', '提示', { type: 'warning' })
  await api.post(`/applications/${row.id}/cancel`)
  ElMessage.success('已撤回')
  load()
}

onMounted(async () => {
  await load()
  if (route.query.type) {
    openCreate(String(route.query.type), route.query.spaceId)
  }
})
</script>
