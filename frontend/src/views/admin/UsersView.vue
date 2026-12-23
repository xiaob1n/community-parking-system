<template>
  <div class="page-card">
    <div class="toolbar">
      <div class="toolbar-left">
        <el-input v-model="keyword" placeholder="搜索账号/姓名/手机号" clearable style="width: 240px" @keyup.enter="search" />
        <el-button @click="search">查询</el-button>
      </div>
      <el-button type="primary" @click="openDialog()">新增业主</el-button>
    </div>

    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="username" label="账号" width="130" />
      <el-table-column prop="realName" label="姓名" width="110" />
      <el-table-column prop="phone" label="手机号" width="140" />
      <el-table-column prop="buildingNo" label="楼栋" width="90" />
      <el-table-column prop="roomNo" label="房号" width="90" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="160" />
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
          <el-button link :type="row.status === 1 ? 'danger' : 'success'" @click="toggleStatus(row)">
            {{ row.status === 1 ? '禁用' : '启用' }}
          </el-button>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑业主' : '新增业主'" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="登录账号"><el-input v-model="form.username" :disabled="!!form.id" /></el-form-item>
        <el-form-item :label="form.id ? '重置密码' : '初始密码'">
          <el-input v-model="form.password" type="password" show-password :placeholder="form.id ? '不修改请留空' : '默认 123456'" />
        </el-form-item>
        <el-form-item label="真实姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="楼栋号"><el-input v-model="form.buildingNo" placeholder="如 1栋" /></el-form-item>
        <el-form-item label="房号"><el-input v-model="form.roomNo" placeholder="如 101" /></el-form-item>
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
import { ElMessage } from 'element-plus'
import api from '../../api'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const keyword = ref('')
const dialogVisible = ref(false)
const form = reactive({ id: null, username: '', password: '', realName: '', phone: '', buildingNo: '', roomNo: '' })

function search() {
  page.value = 1
  load()
}

async function load() {
  loading.value = true
  try {
    const res = await api.get('/users', { params: { keyword: keyword.value || undefined, page: page.value, size: size.value } })
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

function openDialog(row) {
  if (row) Object.assign(form, { ...row, password: '' })
  else Object.assign(form, { id: null, username: '', password: '', realName: '', phone: '', buildingNo: '', roomNo: '' })
  dialogVisible.value = true
}

async function save() {
  if (form.id) await api.put(`/users/${form.id}`, form)
  else await api.post('/users', form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

async function toggleStatus(row) {
  await api.put(`/users/${row.id}/status`, { status: row.status === 1 ? 0 : 1 })
  ElMessage.success('状态已更新')
  load()
}

onMounted(load)
</script>
