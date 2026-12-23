<template>
  <div class="page-card">
    <div class="toolbar">
      <div class="toolbar-left">
        <el-button type="primary" @click="openDialog()">新增区域</el-button>
      </div>
    </div>

    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="zoneCode" label="区域编码" width="120" />
      <el-table-column prop="zoneName" label="区域名称" min-width="140" />
      <el-table-column label="位置类型" width="100">
        <template #default="{ row }">{{ LOCATION_TYPE_MAP[row.locationType] }}</template>
      </el-table-column>
      <el-table-column prop="description" label="区域说明" min-width="200" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑区域' : '新增区域'" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="区域编码"><el-input v-model="form.zoneCode" placeholder="如 B1-C" /></el-form-item>
        <el-form-item label="区域名称"><el-input v-model="form.zoneName" placeholder="如 地下C区" /></el-form-item>
        <el-form-item label="位置类型">
          <el-select v-model="form.locationType" style="width: 100%">
            <el-option label="地下" value="UNDERGROUND" />
            <el-option label="地面" value="GROUND" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="区域说明"><el-input v-model="form.description" type="textarea" rows="2" /></el-form-item>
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
import { LOCATION_TYPE_MAP } from '../../utils/labels'

const list = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const form = reactive({ id: null, zoneCode: '', zoneName: '', locationType: 'UNDERGROUND', description: '', status: 1 })

async function load() {
  loading.value = true
  try { list.value = await api.get('/zones') } finally { loading.value = false }
}

function openDialog(row) {
  Object.assign(form, row || { id: null, zoneCode: '', zoneName: '', locationType: 'UNDERGROUND', description: '', status: 1 })
  dialogVisible.value = true
}

async function save() {
  if (form.id) await api.put(`/zones/${form.id}`, form)
  else await api.post('/zones', form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除区域「${row.zoneName}」？`, '提示', { type: 'warning' })
  await api.delete(`/zones/${row.id}`)
  ElMessage.success('删除成功')
  load()
}

onMounted(load)
</script>
