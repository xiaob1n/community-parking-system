<template>
  <div class="page-card">
    <div class="toolbar">
      <div style="font-size: 15px; font-weight: 600">名下已绑定车位</div>
      <el-button type="primary" @click="router.push('/owner/applications')">前往申请中心</el-button>
    </div>

    <el-empty v-if="!loading && list.length === 0" description="暂无已绑定车位，可前往空闲车位浏览并发起申请" />

    <el-table v-else :data="list" stripe v-loading="loading">
      <el-table-column prop="spaceNo" label="车位编号" width="110" />
      <el-table-column prop="zoneName" label="所属区域" width="120" />
      <el-table-column label="车位类型" width="120">
        <template #default="{ row }">{{ SPACE_TYPE_MAP[row.spaceType] }}</template>
      </el-table-column>
      <el-table-column prop="plateNo" label="当前绑定车牌" width="130" />
      <el-table-column prop="remark" label="备注" min-width="180" />
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="goApply('CHANGE_VEHICLE', row.id)">申请换车</el-button>
          <el-button link type="warning" @click="goApply('RELEASE_SPACE', row.id)">申请退位</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import api from '../../api'
import { SPACE_TYPE_MAP } from '../../utils/labels'

const router = useRouter()
const list = ref([])
const loading = ref(false)

function goApply(type, spaceId) {
  router.push({ path: '/owner/applications', query: { type, spaceId } })
}

onMounted(async () => {
  loading.value = true
  try { list.value = await api.get('/spaces/mine') } finally { loading.value = false }
})
</script>
