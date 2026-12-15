<template>
  <div class="explore">
    <!-- 页头 + 大搜索框 -->
    <header class="explore-hero">
      <div class="gx-container">
        <h1 class="explore-hero__title">探索广西景点</h1>
        <p class="explore-hero__sub">14 个地市 · 山海边关 · 一网打尽</p>
        <div class="explore-search">
          <el-input
            v-model="kw"
            size="large"
            clearable
            placeholder="搜索景点 / 目的地，如：桂林、漓江、德天瀑布"
            @keyup.enter="onSearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-button type="primary" size="large" round :icon="Search" @click="onSearch">
            搜索
          </el-button>
        </div>
      </div>
    </header>

    <div class="gx-container">
      <!-- 筛选区 -->
      <section class="filter-card gx-card">
        <div v-if="cities.length" class="filter-row">
          <span class="filter-label">地市</span>
          <div class="chips">
            <button class="chip" :class="{ 'is-on': !cityKey }" @click="selectCity('')">全部</button>
            <button
              v-for="c in cities"
              :key="c.id"
              class="chip"
              :class="{ 'is-on': cityKey === c.mapPathKey }"
              @click="selectCity(c.mapPathKey)"
            >
              {{ c.name }}<em v-if="c.spotCount">{{ c.spotCount }}</em>
            </button>
          </div>
        </div>

        <div v-if="tags.length" class="filter-row">
          <span class="filter-label">主题</span>
          <div class="chips">
            <button class="chip" :class="{ 'is-on': !tagId }" @click="selectTag(null)">全部</button>
            <button
              v-for="t in tags"
              :key="t.id"
              class="chip"
              :class="{ 'is-on': tagId === t.id }"
              @click="selectTag(t.id)"
            >
              {{ t.name }}
            </button>
          </div>
        </div>

        <div v-if="seasons.length" class="filter-row">
          <span class="filter-label">季节</span>
          <div class="chips">
            <button class="chip" :class="{ 'is-on': !season }" @click="selectSeason('')">全部</button>
            <button
              v-for="s in seasons"
              :key="s.value"
              class="chip"
              :class="{ 'is-on': season === s.value }"
              @click="selectSeason(s.value)"
            >
              {{ s.label }}<em v-if="s.count">{{ s.count }}</em>
            </button>
          </div>
        </div>

        <div class="filter-row">
          <span class="filter-label">排序</span>
          <div class="chips">
            <el-select v-model="sort" class="sort-select" @change="applyFilters">
              <el-option v-for="o in sortOptions" :key="o.value" :label="o.label" :value="o.value" />
            </el-select>
          </div>
        </div>
      </section>

      <!-- 结果区 -->
      <section class="gx-section">
        <div class="gx-section-head">
          <div>
            <h2 class="gx-section-title">景点列表</h2>
            <p class="gx-section-sub">共找到 {{ total }} 个景点</p>
          </div>
        </div>

        <div v-loading="loading" class="results-body">
          <el-empty
            v-if="!loading && !records.length"
            description="没有符合条件的景点，换个筛选条件试试吧"
          />
          <div v-else class="gx-grid">
            <SpotCard
              v-for="s in records"
              :key="s.id"
              :spot="s"
              @favorite="onFavorite"
              @add-plan="onAddPlan"
            />
          </div>
        </div>

        <div v-if="total > pageSize" class="pager">
          <el-pagination
            background
            layout="prev, pager, next"
            :page-size="pageSize"
            :total="total"
            :current-page="page"
            @current-change="onPageChange"
          />
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { getCities, getSeasons, getSpots, getTags, toggleFavorite } from '@/api'
import SpotCard from '@/components/SpotCard.vue'
import { useUserStore } from '@/stores/user'
import { usePlanStore } from '@/stores/plan'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const planStore = usePlanStore()

const cities = ref([])
const tags = ref([])
const seasons = ref([])

const records = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 12
const loading = ref(false)

const kw = ref('')
const cityKey = ref('')
const tagId = ref(null)
const season = ref('')
const sort = ref('hot')

const sortOptions = [
  { value: 'hot', label: '综合热度' },
  { value: 'favorite', label: '收藏最多' },
  { value: 'new', label: '最新上架' },
  { value: 'ticketAsc', label: '票价从低到高' },
  { value: 'ticketDesc', label: '票价从高到低' },
]

const syncQuery = () => {
  const query = {}
  if (kw.value) query.kw = kw.value
  if (cityKey.value) query.cityKey = cityKey.value
  if (tagId.value) query.tagId = String(tagId.value)
  if (season.value) query.season = season.value
  if (sort.value && sort.value !== 'hot') query.sort = sort.value
  if (page.value > 1) query.page = String(page.value)
  router.replace({ query })
}

const fetchSpots = async () => {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize, sort: sort.value }
    if (kw.value) params.kw = kw.value
    if (cityKey.value) params.cityKey = cityKey.value
    if (tagId.value) params.tagId = tagId.value
    if (season.value) params.season = season.value
    const data = await getSpots(params)
    records.value = data?.records || []
    total.value = data?.total || 0
  } finally {
    loading.value = false
  }
}

/** 任何筛选变化：回到第 1 页 + 同步 URL + 重新请求 */
const applyFilters = () => {
  page.value = 1
  syncQuery()
  fetchSpots()
}

const onSearch = () => applyFilters()

const selectCity = (key) => {
  cityKey.value = key || ''
  applyFilters()
}

const selectTag = (id) => {
  tagId.value = id || null
  applyFilters()
}

const selectSeason = (value) => {
  season.value = value || ''
  applyFilters()
}

const onPageChange = (p) => {
  page.value = p
  syncQuery()
  fetchSpots()
}

const onFavorite = async (spot) => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }
  const res = await toggleFavorite(spot.id)
  spot.favorited = res?.favorited
  ElMessage.success(res?.favorited ? '已加入收藏' : '已取消收藏')
}

const onAddPlan = (spot) => {
  planStore.add(spot)
  ElMessage.success('已加入行程单')
}

onMounted(async () => {
  kw.value = route.query.kw || ''
  cityKey.value = route.query.cityKey || ''
  tagId.value = route.query.tagId ? Number(route.query.tagId) : null
  season.value = route.query.season || ''
  sort.value = route.query.sort || 'hot'
  page.value = route.query.page ? Number(route.query.page) : 1

  const [cRes, tRes, sRes] = await Promise.allSettled([getCities(), getTags(), getSeasons()])
  if (cRes.status === 'fulfilled') cities.value = cRes.value || []
  if (tRes.status === 'fulfilled') tags.value = tRes.value || []
  if (sRes.status === 'fulfilled') seasons.value = sRes.value || []

  await fetchSpots()
})

/** 顶栏搜索等外部跳转会改变 query（组件复用），此处同步并刷新 */
watch(
  () => route.query,
  (q) => {
    const nk = q.kw || ''
    const nc = q.cityKey || ''
    const nt = q.tagId ? Number(q.tagId) : null
    const ns = q.season || ''
    const nsort = q.sort || 'hot'
    const np = q.page ? Number(q.page) : 1
    if (
      nk === kw.value &&
      nc === cityKey.value &&
      nt === tagId.value &&
      ns === season.value &&
      nsort === sort.value &&
      np === page.value
    ) {
      return
    }
    kw.value = nk
    cityKey.value = nc
    tagId.value = nt
    season.value = ns
    sort.value = nsort
    page.value = np
    fetchSpots()
  },
)
</script>

<style scoped>
.explore-hero {
  padding: 56px 0 40px;
  background: linear-gradient(135deg, var(--gx-primary-light), #ffffff 70%);
  border-bottom: 1px solid var(--gx-border);
}

.explore-hero__title {
  margin: 0;
  font-size: 34px;
  font-weight: 800;
  letter-spacing: 1px;
  color: var(--gx-primary-dark);
}

.explore-hero__sub {
  margin: 8px 0 24px;
  color: var(--gx-text-sub);
  font-size: 15px;
}

.explore-search {
  display: flex;
  gap: 12px;
  max-width: 620px;
}

.explore-search :deep(.el-input__wrapper) {
  border-radius: 999px;
  padding-left: 18px;
  box-shadow: var(--gx-shadow-sm);
}

/* ---------------- 筛选区 ---------------- */
.filter-card {
  margin-top: -22px;
  padding: 8px 24px;
  position: relative;
  z-index: 2;
}

.filter-row {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 14px 0;
  border-bottom: 1px dashed var(--gx-border);
}

.filter-row:last-child {
  border-bottom: none;
}

.filter-label {
  flex-shrink: 0;
  width: 44px;
  padding-top: 5px;
  font-size: 14px;
  color: var(--gx-text-sub);
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 14px;
  border: 1px solid var(--gx-border);
  border-radius: 999px;
  background: var(--gx-surface);
  color: var(--gx-text-sub);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.chip:hover {
  color: var(--gx-primary);
  border-color: var(--gx-primary-light);
}

.chip.is-on {
  background: var(--gx-primary);
  border-color: var(--gx-primary);
  color: #fff;
}

.chip em {
  font-style: normal;
  font-size: 11px;
  opacity: 0.75;
}

.sort-select {
  width: 180px;
}

/* ---------------- 结果区 ---------------- */
.results-body {
  min-height: 200px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 32px;
}

@media (max-width: 900px) {
  .explore-hero {
    padding: 36px 0 26px;
  }

  .explore-hero__title {
    font-size: 26px;
  }

  .explore-search {
    flex-direction: column;
  }

  .filter-row {
    flex-direction: column;
    gap: 10px;
  }

  .filter-label {
    width: auto;
    padding-top: 0;
  }
}
</style>
