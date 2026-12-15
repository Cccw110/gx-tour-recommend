<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <h1 class="admin-page__title">线路管理</h1>
      <p class="admin-page__sub">维护官方推荐线路与用户自建线路</p>
    </header>

    <section class="panel">
      <div class="toolbar">
        <el-button :icon="Refresh" @click="loadList">刷新</el-button>
        <div class="toolbar__spacer"></div>
        <el-button type="primary" :icon="Plus" @click="openCreate">新建推荐线路</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="封面" width="90">
          <template #default="{ row }">
            <el-image
              v-if="row.coverUrl"
              :src="row.coverUrl"
              fit="cover"
              class="route-cover"
              :preview-src-list="[row.coverUrl]"
              preview-teleported
            />
            <span v-else class="gx-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="160" show-overflow-tooltip />
        <el-table-column prop="days" label="天数" width="80">
          <template #default="{ row }">{{ row.days || 1 }} 天</template>
        </el-table-column>
        <el-table-column label="途经城市" min-width="180">
          <template #default="{ row }">
            <template v-if="row.cityNames && row.cityNames.length">
              <el-tag v-for="city in row.cityNames" :key="city" class="city-tag" effect="plain">
                {{ city }}
              </el-tag>
            </template>
            <span v-else class="gx-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="spotCount" label="景点数" width="90" />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <el-tag :type="row.isOfficial === 1 ? 'success' : 'info'" effect="plain">
              {{ row.isOfficial === 1 ? '官方推荐' : '用户自建' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="views" label="浏览量" width="100" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="danger" :icon="Delete" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="dialogVisible" title="新建推荐线路" width="640px" top="8vh" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="线路标题" prop="title">
          <el-input v-model="form.title" placeholder="如：桂林山水三日游" maxlength="60" />
        </el-form-item>
        <el-form-item label="行程天数">
          <el-input-number v-model="form.days" :min="1" :max="30" style="width: 160px" />
        </el-form-item>
        <el-form-item label="线路简介">
          <el-input v-model="form.intro" type="textarea" :rows="3" maxlength="300" show-word-limit />
        </el-form-item>
        <el-form-item label="主题标签">
          <el-input v-model="form.tags" placeholder="多个标签用英文逗号分隔，如：山水风光,古镇古村" maxlength="128" />
        </el-form-item>
        <el-form-item label="参考预算">
          <el-input-number v-model="form.budget" :min="0" :max="10000" :step="100" style="width: 160px" />
          <span class="form-tip">元 / 人</span>
        </el-form-item>
        <el-form-item label="适宜人群">
          <el-input v-model="form.crowd" placeholder="多个用英文逗号分隔，如：亲子,情侣" maxlength="64" />
        </el-form-item>
        <el-form-item label="所属城市">
          <el-select v-model="form.cityId" clearable filterable placeholder="请选择主要目的地城市" style="width: 100%">
            <el-option v-for="city in cityOptions" :key="city.id" :label="city.name" :value="city.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="官方推荐">
          <el-switch v-model="form.isOfficial" />
        </el-form-item>
        <el-form-item label="选择景点" prop="spotIds">
          <el-select
            v-model="form.spotIds"
            multiple
            filterable
            placeholder="请选择途经景点（按顺序）"
            style="width: 100%"
          >
            <el-option
              v-for="opt in spotOptions"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">创建线路</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Plus, Refresh } from '@element-plus/icons-vue'
import { adminDeleteRoute, adminRoutes, adminSaveRoute, getCities, getSpots } from '@/api'

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const spotOptions = ref([])
const cityOptions = ref([])

const dialogVisible = ref(false)
const formRef = ref(null)

const emptyForm = () => ({
  title: '',
  days: 1,
  intro: '',
  tags: '',
  budget: null,
  crowd: '',
  cityId: null,
  isOfficial: true,
  spotIds: [],
})
const form = reactive(emptyForm())

const rules = {
  title: [{ required: true, message: '请填写线路标题', trigger: 'blur' }],
  spotIds: [{ required: true, type: 'array', min: 1, message: '请至少选择一个景点', trigger: 'change' }],
}

const loadList = async () => {
  loading.value = true
  try {
    list.value = (await adminRoutes()) || []
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

const loadSpotOptions = async () => {
  try {
    const data = await getSpots({ page: 1, size: 60 })
    spotOptions.value = (data?.records || []).map((s) => ({
      value: s.id,
      label: `${s.cityName || '未知城市'} · ${s.name}`,
    }))
  } catch (e) {
    spotOptions.value = []
  }
}

const loadCityOptions = async () => {
  try {
    cityOptions.value = (await getCities()) || []
  } catch (e) {
    cityOptions.value = []
  }
}

const openCreate = () => {
  Object.assign(form, emptyForm())
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

const submit = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await adminSaveRoute({
      title: form.title.trim(),
      days: form.days,
      intro: form.intro,
      tags: form.tags,
      budget: form.budget,
      crowd: form.crowd,
      cityId: form.cityId,
      isOfficial: form.isOfficial ? 1 : 0,
      spotIds: form.spotIds,
    })
    ElMessage.success('线路已创建')
    dialogVisible.value = false
    loadList()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    saving.value = false
  }
}

const onDelete = (row) => {
  ElMessageBox.confirm(`确定删除线路「${row.title}」吗？删除后不可恢复。`, '删除确认', {
    type: 'warning',
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
  })
    .then(async () => {
      await adminDeleteRoute(row.id)
      ElMessage.success('线路已删除')
      loadList()
    })
    .catch(() => {})
}

onMounted(() => {
  loadList()
  loadSpotOptions()
  loadCityOptions()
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
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.toolbar__spacer {
  flex: 1;
}

.route-cover {
  width: 60px;
  height: 42px;
  border-radius: 8px;
}

.city-tag {
  margin: 2px 6px 2px 0;
}

.form-tip {
  margin-left: 8px;
  color: var(--gx-text-sub);
  font-size: 12px;
}
</style>
