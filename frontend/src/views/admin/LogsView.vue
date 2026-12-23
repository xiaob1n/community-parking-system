<template>
  <div class="page-card">
    <div class="toolbar">
      <div class="toolbar-left">
        <el-select v-model="actionType" placeholder="全部操作类型" clearable style="width: 160px" @change="search">
          <el-option v-for="(v, k) in ACTION_TYPE_MAP" :key="k" :label="v.label" :value="k" />
        </el-select>
        <el-button @click="load">刷新</el-button>
      </div>
    </div>

    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="createdAt" label="操作时间" width="165" />
      <el-table-column prop="spaceNo" label="车位编号" width="100" />
      <el-table-column prop="zoneName" label="区域" width="100" />
      <el-table-column label="操作类型" width="120">
        <template #default="{ row }">
          <el-tag :type="ACTION_TYPE_MAP[row.actionType]?.type || 'info'">
            {{ ACTION_TYPE_MAP[row.actionType]?.label || row.actionType }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="业主变更" min-width="150">
        <template #default="{ row }">{{ row.beforeOwnerName || '空' }} → {{ row.afterOwnerName || '空' }}</template>
      </el-table-column>
      <el-table-column label="车辆变更" min-width="190">
        <template #default="{ row }">{{ row.beforePlateNo || '空' }} → {{ row.afterPlateNo || '空' }}</template>
      </el-table-column>
      <el-table-column label="状态变更" min-width="140">
        <template #default="{ row }">
          {{ SPACE_STATUS_MAP[row.beforeStatus]?.label || row.beforeStatus }} → {{ SPACE_STATUS_MAP[row.afterStatus]?.label || row.afterStatus }}
        </template>
      </el-table-column>
      <el-table-column prop="operatorName" label="操作人" width="95" />
      <el-table-column prop="remark" label="备注说明" min-width="200" />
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
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import api from '../../api'
import { ACTION_TYPE_MAP, SPACE_STATUS_MAP } from '../../utils/labels'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const actionType = ref('')

function search() {
  page.value = 1
  load()
}

async function load() {
  loading.value = true
  try {
    const res = await api.get('/logs', { params: { actionType: actionType.value || undefined, page: page.value, size: size.value } })
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

onMounted(load)
</script>
