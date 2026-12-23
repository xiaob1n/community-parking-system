<template>
  <div class="page-card">
    <div class="toolbar">
      <div style="font-size: 15px; font-weight: 600">当前可申请的空闲车位</div>
      <el-button @click="load">刷新</el-button>
    </div>

    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="spaceNo" label="车位编号" width="110" />
      <el-table-column prop="zoneName" label="所属区域" width="130" />
      <el-table-column label="车位类型" width="130">
        <template #default="{ row }">{{ SPACE_TYPE_MAP[row.spaceType] }}</template>
      </el-table-column>
      <el-table-column prop="remark" label="备注说明" min-width="200" />
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="applySpace(row.id)">申请此车位</el-button>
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
        @size-change="() => { page = 1; load() }"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import api from '../../api'
import { SPACE_TYPE_MAP } from '../../utils/labels'

const router = useRouter()
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await api.get('/spaces/available', { params: { page: page.value, size: size.value } })
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

function applySpace(spaceId) {
  router.push({ path: '/owner/applications', query: { type: 'NEW_SPACE', spaceId } })
}

onMounted(load)
</script>
