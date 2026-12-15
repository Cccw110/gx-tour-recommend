<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <h1 class="admin-page__title">用户管理</h1>
      <p class="admin-page__sub">查看注册用户并管理账号启用状态</p>
    </header>

    <section class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.kw"
          placeholder="按账号 / 昵称搜索"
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
        <el-table-column prop="username" label="用户名" min-width="140" show-overflow-tooltip />
        <el-table-column prop="nickname" label="昵称" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.nickname || '—' }}
          </template>
        </el-table-column>
        <el-table-column label="角色" width="110">
          <template #default="{ row }">
            <el-tag :type="row.role === 'ADMIN' ? 'warning' : 'info'" effect="plain">
              {{ row.role === 'ADMIN' ? '管理员' : '普通用户' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" effect="plain">
              {{ row.status === 1 ? '正常' : '已禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-tooltip
              :disabled="row.role !== 'ADMIN'"
              content="管理员账号不可禁用"
              placement="top"
            >
              <span>
                <el-switch
                  v-model="row.status"
                  :active-value="1"
                  :inactive-value="0"
                  :disabled="row.role === 'ADMIN'"
                  active-text="启用"
                  inactive-text="禁用"
                  inline-prompt
                  @change="(val) => onStatusChange(row, val)"
                />
              </span>
            </el-tooltip>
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
import { ElMessage } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import { adminUsers, adminUserStatus } from '@/api'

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
    const data = await adminUsers({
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

const onStatusChange = async (row, val) => {
  if (row.role === 'ADMIN') {
    ElMessage.warning('管理员账号不可禁用')
    return
  }
  try {
    await adminUserStatus(row.id, val)
    ElMessage.success(val === 1 ? '账号已启用' : '账号已禁用')
  } catch (e) {
    row.status = val === 1 ? 0 : 1
  }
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
