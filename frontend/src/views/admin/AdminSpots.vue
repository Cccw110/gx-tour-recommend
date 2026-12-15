<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <h1 class="admin-page__title">景点管理</h1>
      <p class="admin-page__sub">维护景区信息、上架状态与主题标签</p>
    </header>

    <section class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.kw"
          placeholder="按景点名称搜索"
          clearable
          class="toolbar__kw"
          @keyup.enter="search"
          @clear="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="query.status" class="toolbar__status" @change="search">
          <el-option label="全部状态" value="" />
          <el-option label="上架" :value="1" />
          <el-option label="下架" :value="0" />
        </el-select>
        <el-button :icon="Refresh" @click="search">刷新</el-button>
        <div class="toolbar__spacer"></div>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增景点</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="封面" width="90">
          <template #default="{ row }">
            <el-image
              v-if="row.coverUrl"
              :src="row.coverUrl"
              fit="cover"
              class="spot-cover"
              :preview-src-list="[row.coverUrl]"
              preview-teleported
            />
            <span v-else class="gx-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="cityName" label="所属城市" width="110" />
        <el-table-column label="等级" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.level" type="warning" effect="plain">{{ row.level }}</el-tag>
            <span v-else class="gx-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="门票" width="90">
          <template #default="{ row }">
            {{ row.ticket == null ? '—' : `¥${row.ticket}` }}
          </template>
        </el-table-column>
        <el-table-column prop="views" label="浏览量" width="100" />
        <el-table-column prop="favoriteCount" label="收藏量" width="100" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              @change="(val) => onStatusChange(row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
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

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑景点' : '新增景点'"
      width="720px"
      top="6vh"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="景点名称" prop="name">
              <el-input v-model="form.name" placeholder="请输入景点名称" maxlength="60" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属城市">
              <el-select v-model="form.cityId" placeholder="请选择城市" clearable style="width: 100%">
                <el-option v-for="c in cities" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="封面图 URL">
          <el-input v-model="form.coverUrl" placeholder="https://..." />
        </el-form-item>

        <el-form-item label="简介">
          <el-input v-model="form.intro" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="最佳季节">
              <el-input v-model="form.bestSeason" placeholder="如：四月至十月" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="季节标签">
              <el-checkbox-group v-model="form.seasonTagsArr">
                <el-checkbox v-for="s in seasonOptions" :key="s" :value="s">{{ s }}</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="门票(元)">
              <el-input-number v-model="form.ticket" :min="0" :precision="2" :step="10" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="景区等级">
              <el-select v-model="form.level" placeholder="请选择等级" clearable style="width: 100%">
                <el-option v-for="l in levelOptions" :key="l" :label="l" :value="l" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="开放时间">
          <el-input v-model="form.openTime" placeholder="如：08:00-18:00" />
        </el-form-item>

        <el-form-item label="交通指引">
          <el-input v-model="form.traffic" placeholder="公共交通 / 自驾提示" />
        </el-form-item>

        <el-form-item label="详细地址">
          <el-input v-model="form.address" placeholder="请输入详细地址" />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="经度">
              <el-input-number v-model="form.lng" :precision="6" :controls="false" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="纬度">
              <el-input-number v-model="form.lat" :precision="6" :controls="false" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="状态">
              <el-select v-model="form.status" style="width: 100%">
                <el-option label="上架" :value="1" />
                <el-option label="下架" :value="0" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="主题标签">
          <el-checkbox-group v-model="form.tagIds">
            <el-checkbox v-for="t in tags" :key="t.id" :value="t.id">{{ t.name }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, Plus, Refresh, Search } from '@element-plus/icons-vue'
import {
  adminDeleteSpot,
  adminSaveSpot,
  adminSpots,
  adminSpotStatus,
  getCities,
  getSpotDetail,
  getTags,
} from '@/api'

const seasonOptions = ['春', '夏', '秋', '冬']
const levelOptions = ['5A', '4A', '3A']

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const query = reactive({ kw: '', status: '' })
const cities = ref([])
const tags = ref([])

const dialogVisible = ref(false)
const formRef = ref(null)

const emptyForm = () => ({
  id: null,
  name: '',
  cityId: null,
  coverUrl: '',
  intro: '',
  bestSeason: '',
  seasonTagsArr: [],
  ticket: 0,
  openTime: '',
  traffic: '',
  address: '',
  level: '',
  lng: null,
  lat: null,
  status: 1,
  tagIds: [],
})
const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请填写景点名称', trigger: 'blur' }],
}

const tagIdByName = computed(() => {
  const map = {}
  tags.value.forEach((t) => {
    map[t.name] = t.id
  })
  return map
})

const loadMeta = async () => {
  const [cityList, tagList] = await Promise.all([
    getCities().catch(() => []),
    getTags().catch(() => []),
  ])
  cities.value = cityList || []
  tags.value = tagList || []
}

const loadList = async () => {
  loading.value = true
  try {
    const data = await adminSpots({
      kw: query.kw?.trim() || undefined,
      status: query.status === '' ? undefined : query.status,
      page: page.value,
      size: size.value,
    })
    list.value = (data?.records || []).map((r) => ({ ...r, status: r.status ?? 1 }))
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

const onPageChange = (p) => {
  page.value = p
  loadList()
}

const onSizeChange = (s) => {
  size.value = s
  page.value = 1
  loadList()
}

const fillForm = (data) => {
  form.id = data.id ?? null
  form.name = data.name || ''
  form.cityId = data.cityId ?? null
  form.coverUrl = data.coverUrl || ''
  form.intro = data.intro || ''
  form.bestSeason = data.bestSeason || ''
  form.seasonTagsArr = data.seasonTags
    ? data.seasonTags.split(',').map((s) => s.trim()).filter(Boolean)
    : []
  form.ticket = data.ticket ?? 0
  form.openTime = data.openTime || ''
  form.traffic = data.traffic || ''
  form.address = data.address || ''
  form.level = data.level || ''
  form.lng = data.lng ?? null
  form.lat = data.lat ?? null
  form.status = data.status ?? 1
  form.tagIds = (data.tags || []).map((name) => tagIdByName.value[name]).filter((id) => id != null)
}

const openCreate = () => {
  Object.assign(form, emptyForm())
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

const openEdit = async (row) => {
  Object.assign(form, emptyForm())
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
  try {
    fillForm(await getSpotDetail(row.id))
  } catch (e) {
    fillForm(row)
  }
}

const submit = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await adminSaveSpot({
      id: form.id,
      name: form.name.trim(),
      cityId: form.cityId,
      coverUrl: form.coverUrl,
      intro: form.intro,
      bestSeason: form.bestSeason,
      seasonTags: form.seasonTagsArr.join(','),
      ticket: form.ticket,
      openTime: form.openTime,
      traffic: form.traffic,
      address: form.address,
      level: form.level,
      lng: form.lng,
      lat: form.lat,
      status: form.status,
      tagIds: form.tagIds,
    })
    ElMessage.success(form.id ? '景点已更新' : '景点已新增')
    dialogVisible.value = false
    loadList()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    saving.value = false
  }
}

const onStatusChange = async (row, val) => {
  try {
    await adminSpotStatus(row.id, val)
    ElMessage.success(val === 1 ? '已上架' : '已下架')
  } catch (e) {
    row.status = val === 1 ? 0 : 1
  }
}

const onDelete = (row) => {
  ElMessageBox.confirm(`确定删除景点「${row.name}」吗？删除后不可恢复。`, '删除确认', {
    type: 'warning',
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
  })
    .then(async () => {
      await adminDeleteSpot(row.id)
      ElMessage.success('景点已删除')
      loadList()
    })
    .catch(() => {})
}

onMounted(() => {
  loadMeta()
  loadList()
})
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
  width: 240px;
}

.toolbar__status {
  width: 140px;
}

.toolbar__spacer {
  flex: 1;
}

.spot-cover {
  width: 60px;
  height: 42px;
  border-radius: 8px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
