<template>
  <div class="gx-container plan-page">
    <div class="plan-head">
      <h1 class="gx-section-title">行程编排</h1>
      <p class="gx-section-sub">把心动的景点排进每一天，生成属于你的广西之旅</p>
    </div>

    <!-- 未登录 -->
    <el-empty v-if="!userStore.isLoggedIn" description="登录后才能编排并保存你的行程">
      <el-button type="primary" round @click="goLogin">去登录</el-button>
    </el-empty>

    <div v-else class="plan-layout">
      <!-- ============ 左侧：行程单 ============ -->
      <section class="plan-main gx-card">
        <header class="plan-main__head">
          <h2>行程单</h2>
          <span class="gx-muted" v-if="planStore.items.length">
            共 {{ planStore.count }} 个景点 · {{ planStore.days }} 天
          </span>
        </header>

        <div v-if="planStore.items.length" class="plan-list">
          <article v-for="(item, index) in planStore.items" :key="item.spotId" class="plan-item">
            <img class="plan-item__cover" :src="item.coverUrl" :alt="item.name" loading="lazy" />
            <div class="plan-item__info">
              <div class="plan-item__top">
                <strong>{{ item.name }}</strong>
                <span class="gx-muted">{{ item.cityName }}</span>
              </div>
              <div class="plan-item__controls">
                <el-select
                  :model-value="item.dayIndex"
                  size="small"
                  class="plan-item__day"
                  @change="(val) => planStore.updateDay(item.spotId, val)"
                >
                  <el-option v-for="d in dayOptions" :key="d" :label="`第 ${d} 天`" :value="d" />
                </el-select>
                <el-input
                  :model-value="item.note"
                  size="small"
                  class="plan-item__note"
                  placeholder="添加备注，如：建议早上去"
                  @change="(val) => planStore.updateNote(item.spotId, val)"
                />
              </div>
            </div>
            <div class="plan-item__ops">
              <el-button
                size="small"
                text
                :icon="Top"
                :disabled="index === 0"
                title="上移"
                @click="planStore.move(index, -1)"
              />
              <el-button
                size="small"
                text
                :icon="Bottom"
                :disabled="index === planStore.items.length - 1"
                title="下移"
                @click="planStore.move(index, 1)"
              />
              <el-button size="small" text type="danger" :icon="Delete" title="删除" @click="planStore.remove(item.spotId)" />
            </div>
          </article>
        </div>

        <el-empty v-else description="还没有添加景点">
          <el-button type="primary" round @click="$router.push('/explore')">去探索景点</el-button>
        </el-empty>
      </section>

      <!-- ============ 右侧：保存表单 / 预览 / 快速添加 ============ -->
      <aside class="plan-side">
        <div class="plan-form gx-card">
          <h2 class="plan-form__title">保存到我的线路</h2>
          <el-form label-position="top">
            <el-form-item label="线路标题" required>
              <el-input v-model="form.title" maxlength="30" show-word-limit placeholder="给这条线路起个名字" />
            </el-form-item>
            <el-form-item label="行程天数">
              <el-input :model-value="`${planStore.days} 天`" disabled />
            </el-form-item>
            <el-form-item label="线路简介">
              <el-input
                v-model="form.intro"
                type="textarea"
                :rows="3"
                maxlength="120"
                show-word-limit
                placeholder="简单描述这条线路的看点"
              />
            </el-form-item>
          </el-form>
          <div class="plan-form__actions">
            <el-button type="primary" round :loading="saving" :icon="Check" @click="onSave">
              保存到我的线路
            </el-button>
            <el-button round :icon="Delete" @click="onClear">清空行程</el-button>
          </div>
        </div>

        <div class="plan-preview gx-card">
          <h3 class="plan-block__title">按天分组预览</h3>
          <el-timeline v-if="grouped.length">
            <el-timeline-item
              v-for="day in grouped"
              :key="day.dayIndex"
              type="primary"
              :timestamp="`第 ${day.dayIndex} 天 · ${day.items.length} 个景点`"
            >
              <div class="preview-day">
                <span v-for="item in day.items" :key="item.spotId" class="gx-tag">{{ item.name }}</span>
              </div>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-else description="添加景点后可在此核对" :image-size="60" />
        </div>

        <div class="plan-hot gx-card">
          <h3 class="plan-block__title">从热门景点快速添加</h3>
          <div v-loading="hotLoading" class="hot-list">
            <button v-for="spot in hotSpots" :key="spot.id" class="hot-item" @click="quickAdd(spot)">
              <img :src="spot.coverUrl" :alt="spot.name" loading="lazy" />
              <span class="hot-item__name">{{ spot.name }}</span>
              <el-icon class="hot-item__add"><Plus /></el-icon>
            </button>
          </div>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Bottom, Check, Delete, Plus, Top } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getSpots, saveRoute } from '@/api'
import { useUserStore } from '@/stores/user'
import { usePlanStore } from '@/stores/plan'

const router = useRouter()
const userStore = useUserStore()
const planStore = usePlanStore()

const dayOptions = Array.from({ length: 10 }, (_, i) => i + 1)

const form = reactive({ title: '', intro: '' })
const saving = ref(false)

const hotSpots = ref([])
const hotLoading = ref(false)

/** 按 dayIndex 分组，便于核对 */
const grouped = computed(() => {
  const map = new Map()
  for (const item of planStore.items) {
    const day = item.dayIndex || 1
    if (!map.has(day)) map.set(day, [])
    map.get(day).push(item)
  }
  return [...map.entries()]
    .sort((a, b) => a[0] - b[0])
    .map(([dayIndex, items]) => ({ dayIndex, items }))
})

const goLogin = () => router.push({ path: '/login', query: { redirect: '/plan' } })

const onSave = async () => {
  if (!planStore.items.length) {
    ElMessage.warning('请先添加景点')
    return
  }
  if (!form.title.trim()) {
    ElMessage.warning('请填写线路标题')
    return
  }
  saving.value = true
  try {
    await saveRoute({
      title: form.title.trim(),
      days: planStore.days,
      intro: form.intro.trim(),
      items: planStore.items.map((i, idx) => ({
        spotId: i.spotId,
        dayIndex: i.dayIndex,
        sort: idx,
        note: i.note,
      })),
    })
    ElMessage.success('线路已保存到我的线路')
    router.push('/mine')
  } finally {
    saving.value = false
  }
}

const onClear = async () => {
  try {
    await ElMessageBox.confirm('确定清空当前行程单吗？', '清空确认', {
      type: 'warning',
      confirmButtonText: '确定清空',
      cancelButtonText: '取消',
    })
  } catch (e) {
    return
  }
  planStore.clear()
  ElMessage.success('已清空行程')
}

const quickAdd = (spot) => {
  const ok = planStore.add(spot)
  ElMessage[ok ? 'success' : 'info'](ok ? '已加入行程单' : '该景点已在行程单中')
}

const loadHot = async () => {
  hotLoading.value = true
  try {
    const data = await getSpots({ page: 1, size: 8, sort: 'hot' })
    hotSpots.value = data.records || []
  } finally {
    hotLoading.value = false
  }
}

if (userStore.isLoggedIn) {
  loadHot()
}
</script>

<style scoped>
.plan-page {
  padding-top: 32px;
  padding-bottom: 24px;
}

.plan-head {
  margin-bottom: 20px;
}

.plan-head .gx-section-sub {
  margin-top: 6px;
}

.plan-layout {
  display: grid;
  gap: 20px;
  grid-template-columns: minmax(0, 1.6fr) minmax(320px, 1fr);
  align-items: start;
}

/* ---------------- 左侧行程单 ---------------- */
.plan-main {
  padding: 20px 22px;
}

.plan-main__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 14px;
  border-bottom: 1px dashed var(--gx-border);
}

.plan-main__head h2 {
  margin: 0;
  font-size: 19px;
}

.plan-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-top: 16px;
}

.plan-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px;
  border: 1px solid var(--gx-border);
  border-radius: var(--gx-radius);
  background: var(--gx-bg);
  transition: box-shadow 0.2s ease;
}

.plan-item:hover {
  box-shadow: var(--gx-shadow-sm);
}

.plan-item__cover {
  width: 84px;
  height: 62px;
  flex-shrink: 0;
  border-radius: var(--gx-radius-sm);
  object-fit: cover;
}

.plan-item__info {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}

.plan-item__top {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.plan-item__top strong {
  font-size: 15.5px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.plan-item__top .gx-muted {
  font-size: 12.5px;
  flex-shrink: 0;
}

.plan-item__controls {
  display: flex;
  gap: 10px;
}

.plan-item__day {
  width: 108px;
  flex-shrink: 0;
}

.plan-item__note {
  flex: 1;
  min-width: 0;
}

.plan-item__ops {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
  gap: 2px;
}

/* ---------------- 右侧面板 ---------------- */
.plan-side {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.plan-form,
.plan-preview,
.plan-hot {
  padding: 20px 22px;
}

.plan-form__title {
  margin: 0 0 4px;
  font-size: 19px;
}

.plan-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

.plan-form__actions {
  display: flex;
  gap: 12px;
}

.plan-block__title {
  margin: 0 0 16px;
  font-size: 16px;
  font-weight: 700;
}

.preview-day {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.hot-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-height: 80px;
}

.hot-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px;
  border: 1px solid var(--gx-border);
  border-radius: var(--gx-radius-sm);
  background: var(--gx-surface);
  cursor: pointer;
  transition: background 0.2s ease, transform 0.2s ease;
}

.hot-item:hover {
  background: var(--gx-primary-light);
  transform: translateX(3px);
}

.hot-item img {
  width: 54px;
  height: 40px;
  flex-shrink: 0;
  border-radius: 8px;
  object-fit: cover;
}

.hot-item__name {
  flex: 1;
  font-size: 14px;
  text-align: left;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.hot-item__add {
  color: var(--gx-primary);
}

/* ---------------- 响应式 ---------------- */
@media (max-width: 900px) {
  .plan-page {
    padding-top: 20px;
  }

  .plan-layout {
    grid-template-columns: 1fr;
  }

  .plan-main {
    padding: 16px;
  }

  .plan-item {
    flex-wrap: wrap;
  }

  .plan-item__ops {
    flex-direction: row;
    margin-left: auto;
  }
}
</style>
