<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <h1 class="admin-page__title">评论管理</h1>
      <p class="admin-page__sub">审核用户评论，显示、隐藏或删除不当内容</p>
    </header>

    <section class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.kw"
          placeholder="按评论内容搜索"
          clearable
          class="toolbar__kw"
          @keyup.enter="search"
          @clear="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" :icon="Search" @click="search">搜索</el-button>
        <el-button :icon="Refresh" @click="refresh">刷新</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="spotName" label="景点名" min-width="140" show-overflow-tooltip />
        <el-table-column prop="nickname" label="用户" width="130" show-overflow-tooltip />
        <el-table-column label="评分" width="140">
          <template #default="{ row }">
            <el-rate :model-value="row.rating || 0" disabled />
          </template>
        </el-table-column>
        <el-table-column prop="content" label="内容" min-width="220" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
              {{ row.status === 1 ? '显示' : '隐藏' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="160">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="onToggleStatus(row)">
              {{ row.status === 1 ? '隐藏' : '显示' }}
            </el-button>
            <el-button link type="danger" :icon="Delete" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next"
          :total="total"
          :current-page="page"
          :page-size="size"
          :page-sizes="[10, 20, 50]"
          @current-change="onPageChange"
          @size-change="onSizeChange"
        />
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Refresh, Search } from '@element-plus/icons-vue'
import { adminComments, adminCommentStatus, adminDeleteComment } from '@/api'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const query = reactive({ kw: '' })

const formatTime = (value) => {
  if (!value) return '—'
  if (Array.isArray(value)) {
    const [y, mo, d, h, mi] = value
    const pad = (n) => String(n ?? 0).padStart(2, '0')
    return `${y}-${pad(mo)}-${pad(d)} ${pad(h)}:${pad(mi)}`
  }
  return String(value).replace('T', ' ').slice(0, 16)
}

const loadList = async () => {
  loading.value = true
  try {
    const data = await adminComments({
      kw: query.kw?.trim() || undefined,
      page: page.value,
      size: size.value,
    })
    list.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const search = () => {
  page.value = 1
  loadList()
}

const refresh = () => {
  query.kw = ''
  search()
}

const onPageChange = (p) => {
  page.value = p
  loadList()
}

const onSizeChange = (s) => {
  size.value = s
  page.value = 1
  loadList()
}

const onToggleStatus = async (row) => {
  const next = row.status === 1 ? 0 : 1
  try {
    await adminCommentStatus(row.id, next)
    row.status = next
    ElMessage.success(next === 1 ? '评论已显示' : '评论已隐藏')
  } catch (e) {
    /* 拦截器已提示 */
  }
}

const onDelete = (row) => {
  ElMessageBox.confirm('确定删除这条评论吗？删除后不可恢复。', '删除确认', {
    type: 'warning',
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
  })
    .then(async () => {
      await adminDeleteComment(row.id)
      ElMessage.success('评论已删除')
      loadList()
    })
    .catch(() => {})
}

onMounted(loadList)
</script>

<style scoped>
.admin-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.admin-page__head {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.admin-page__title {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
}

.admin-page__sub {
  margin: 0;
  color: var(--gx-text-sub);
  font-size: 13px;
}

.panel {
  padding: 18px 20px;
  background: var(--gx-surface);
  border: 1px solid var(--gx-border);
  border-radius: var(--gx-radius);
  box-shadow: var(--gx-shadow-sm);
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.toolbar__kw {
  width: 260px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
