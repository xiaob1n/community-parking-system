<template>
  <div class="page-card">
    <div class="toolbar">
      <div style="font-size: 15px; font-weight: 600">我的车辆登记</div>
      <el-button type="primary" @click="openDialog()">新增车辆</el-button>
    </div>

    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="plateNo" label="车牌号" width="130" />
      <el-table-column prop="brandModel" label="品牌型号" min-width="160" />
      <el-table-column prop="color" label="车身颜色" width="100" />
      <el-table-column label="车辆类型" width="110">
        <template #default="{ row }">
          <el-tag :type="row.vehicleType === 'EV' ? 'success' : 'info'">{{ VEHICLE_TYPE_MAP[row.vehicleType] }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="160" />
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑车辆' : '登记新车辆'" width="440px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="车牌号"><el-input v-model="form.plateNo" placeholder="如 浙A·88888" /></el-form-item>
        <el-form-item label="品牌型号"><el-input v-model="form.brandModel" placeholder="如 比亚迪 宋PLUS" /></el-form-item>
        <el-form-item label="车身颜色"><el-input v-model="form.color" placeholder="如 白色" /></el-form-item>
        <el-form-item label="车辆类型">
          <el-select v-model="form.vehicleType" style="width: 100%">
            <el-option label="燃油车" value="FUEL" />
            <el-option label="新能源" value="EV" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../../api'
import { VEHICLE_TYPE_MAP } from '../../utils/labels'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const dialogVisible = ref(false)
const form = reactive({ id: null, plateNo: '', brandModel: '', color: '', vehicleType: 'FUEL', remark: '' })

async function load() {
  loading.value = true
  try {
    const res = await api.get('/vehicles', { params: { page: page.value, size: size.value } })
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

function openDialog(row) {
  Object.assign(form, row || { id: null, plateNo: '', brandModel: '', color: '', vehicleType: 'FUEL', remark: '' })
  dialogVisible.value = true
}

async function save() {
  if (form.id) await api.put(`/vehicles/${form.id}`, form)
  else await api.post('/vehicles', form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除车辆「${row.plateNo}」？`, '提示', { type: 'warning' })
  await api.delete(`/vehicles/${row.id}`)
  ElMessage.success('删除成功')
  load()
}

onMounted(load)
</script>
