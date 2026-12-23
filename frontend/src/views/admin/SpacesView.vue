<template>
  <div class="page-card">
    <div class="toolbar">
      <div class="toolbar-left">
        <el-input v-model="query.keyword" placeholder="车位编号" clearable style="width: 150px" @keyup.enter="search" />
        <el-select v-model="query.zoneId" placeholder="全部区域" clearable style="width: 140px" @change="search">
          <el-option v-for="z in zones" :key="z.id" :label="z.zoneName" :value="z.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="search">
          <el-option v-for="(v, k) in SPACE_STATUS_MAP" :key="k" :label="v.label" :value="k" />
        </el-select>
        <el-button @click="search">查询</el-button>
      </div>
      <el-button type="primary" @click="openEdit()">新增车位</el-button>
    </div>

    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="spaceNo" label="车位编号" width="100" />
      <el-table-column prop="zoneName" label="所属区域" width="110" />
      <el-table-column label="车位类型" width="110">
        <template #default="{ row }">{{ SPACE_TYPE_MAP[row.spaceType] }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="SPACE_STATUS_MAP[row.status]?.type">{{ SPACE_STATUS_MAP[row.status]?.label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="绑定业主" width="110">
        <template #default="{ row }">{{ row.ownerName || '-' }}</template>
      </el-table-column>
      <el-table-column label="绑定车牌" width="120">
        <template #default="{ row }">{{ row.plateNo || '-' }}</template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="140" />
      <el-table-column label="操作" width="280" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="success" v-if="row.status !== 'MAINTENANCE'" @click="openAssign(row)">
            {{ row.status === 'OCCUPIED' ? '调整' : '分配' }}
          </el-button>
          <el-button link type="warning" v-if="row.status === 'OCCUPIED'" @click="release(row)">释放</el-button>
          <el-button link type="info" v-if="row.status !== 'OCCUPIED'" @click="toggleMaint(row)">
            {{ row.status === 'MAINTENANCE' ? '恢复空闲' : '设为维修' }}
          </el-button>
          <el-button link type="danger" v-if="row.status !== 'OCCUPIED'" @click="remove(row)">删除</el-button>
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

    <el-dialog v-model="editVisible" :title="editForm.id ? '编辑车位' : '新增车位'" width="440px">
      <el-form :model="editForm" label-width="90px">
        <el-form-item label="车位编号"><el-input v-model="editForm.spaceNo" placeholder="如 A-005" /></el-form-item>
        <el-form-item label="所属区域">
          <el-select v-model="editForm.zoneId" style="width: 100%">
            <el-option v-for="z in zones" :key="z.id" :label="z.zoneName" :value="z.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="车位类型">
          <el-select v-model="editForm.spaceType" style="width: 100%">
            <el-option v-for="(label, k) in SPACE_TYPE_MAP" :key="k" :label="label" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="editForm.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="assignVisible" :title="`分配/调整车位 ${assignTarget?.spaceNo || ''}`" width="460px">
      <el-form :model="assignForm" label-width="90px">
        <el-form-item label="选择业主">
          <el-select v-model="assignForm.ownerId" filterable style="width: 100%" @change="onOwnerChange">
            <el-option v-for="u in owners" :key="u.id" :label="`${u.realName} (${u.phone})`" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="绑定车辆">
          <el-select v-model="assignForm.vehicleId" style="width: 100%" placeholder="请先选择业主">
            <el-option v-for="v in ownerVehicles" :key="v.id" :label="`${v.plateNo} (${v.brandModel || ''})`" :value="v.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注说明"><el-input v-model="assignForm.remark" placeholder="选填，将写入变更日志" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAssign">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../../api'
import { SPACE_STATUS_MAP, SPACE_TYPE_MAP } from '../../utils/labels'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const zones = ref([])
const owners = ref([])
const ownerVehicles = ref([])
const loading = ref(false)
const query = reactive({ keyword: '', zoneId: null, status: '' })

const editVisible = ref(false)
const editForm = reactive({ id: null, spaceNo: '', zoneId: null, spaceType: 'NORMAL', remark: '' })

const assignVisible = ref(false)
const assignTarget = ref(null)
const assignForm = reactive({ ownerId: null, vehicleId: null, remark: '' })

function search() {
  page.value = 1
  load()
}

async function load() {
  loading.value = true
  try {
    const params = {
      keyword: query.keyword || undefined,
      zoneId: query.zoneId || undefined,
      status: query.status || undefined,
      page: page.value,
      size: size.value
    }
    const res = await api.get('/spaces', { params })
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

async function initMeta() {
  zones.value = await api.get('/zones')
  owners.value = (await api.get('/users', { params: { page: 1, size: 100 } })).records
}

function openEdit(row) {
  Object.assign(editForm, row || { id: null, spaceNo: '', zoneId: zones.value[0]?.id || null, spaceType: 'NORMAL', remark: '' })
  editVisible.value = true
}

async function saveEdit() {
  if (editForm.id) await api.put(`/spaces/${editForm.id}`, editForm)
  else await api.post('/spaces', editForm)
  ElMessage.success('保存成功')
  editVisible.value = false
  load()
}

async function openAssign(row) {
  assignTarget.value = row
  assignForm.ownerId = row.ownerId || null
  assignForm.vehicleId = row.vehicleId || null
  assignForm.remark = ''
  ownerVehicles.value = row.ownerId ? (await api.get('/vehicles', { params: { ownerId: row.ownerId, page: 1, size: 50 } })).records : []
  assignVisible.value = true
}

async function onOwnerChange(ownerId) {
  assignForm.vehicleId = null
  ownerVehicles.value = ownerId ? (await api.get('/vehicles', { params: { ownerId, page: 1, size: 50 } })).records : []
}

async function submitAssign() {
  await api.post(`/spaces/${assignTarget.value.id}/assign`, assignForm)
  ElMessage.success('分配成功')
  assignVisible.value = false
  load()
}

async function release(row) {
  await ElMessageBox.confirm(`确认释放车位「${row.spaceNo}」并解除当前绑定？`, '提示', { type: 'warning' })
  await api.post(`/spaces/${row.id}/release`, { remark: '管理员手动释放' })
  ElMessage.success('已释放')
  load()
}

async function toggleMaint(row) {
  const target = row.status === 'MAINTENANCE' ? 'AVAILABLE' : 'MAINTENANCE'
  await api.put(`/spaces/${row.id}/status`, { status: target, remark: target === 'MAINTENANCE' ? '标记维修禁用' : '维修完成恢复空闲' })
  ElMessage.success('状态已更新')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除车位「${row.spaceNo}」？`, '提示', { type: 'warning' })
  await api.delete(`/spaces/${row.id}`)
  ElMessage.success('删除成功')
  load()
}

onMounted(async () => {
  await initMeta()
  await load()
})
</script>
