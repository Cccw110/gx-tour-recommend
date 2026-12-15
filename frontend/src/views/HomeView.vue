<template>
  <div class="home">
    <!-- ============ 首屏 ============ -->
    <section class="hero">
      <div class="hero__bg" :style="{ backgroundImage: `url(${heroImage})` }" />
      <div class="hero__mask" />
      <div class="gx-container hero__inner">
        <p class="hero__eyebrow">GUANGXI · 山水甲天下</p>
        <h1 class="hero__title">览八桂风光<br />一步一景 走遍广西</h1>
        <p class="hero__desc">
          从桂林漓江的喀斯特峰林，到北部湾的碧海银滩，再到中越边关的跨国瀑布——
          在地图上点亮十四座城市，收藏心动的风景，编排属于你的壮乡之旅。
        </p>

        <div class="hero__search">
          <el-icon :size="18"><Search /></el-icon>
          <input v-model="keyword" placeholder="搜索景点、地市或关键词，如：漓江 / 涠洲岛 / 瀑布" @keyup.enter="goSearch" />
          <el-button type="primary" round @click="goSearch">开始探索</el-button>
        </div>

        <div class="hero__quick">
          <span class="hero__quick-label">热门：</span>
          <button v-for="word in quickWords" :key="word" @click="quickSearch(word)">{{ word }}</button>
        </div>

        <ul class="hero__stats">
          <li v-for="stat in statCards" :key="stat.label">
            <strong>{{ stat.value }}</strong>
            <span>{{ stat.label }}</span>
          </li>
        </ul>
      </div>
    </section>

    <div class="gx-container">
      <!-- ============ 地图导览 ============ -->
      <section class="gx-section">
        <div class="gx-section-head">
          <div>
            <h2 class="gx-section-title">广西地图导览</h2>
            <p class="gx-section-sub">点击地图上的地市，查看该市精选景点；颜色越深代表景点越丰富</p>
          </div>
          <el-button text type="primary" @click="$router.push('/explore')">
            查看全部景点<el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>

        <div class="map-layout">
          <div class="map-panel gx-card">
            <GuangxiMap
              :city-stats="cities"
              :markers="visibleSpots"
              :active-key="activeCityKey"
              @select="onSelectCity"
              @marker-click="goSpot"
            />
          </div>

          <aside class="map-side gx-card">
            <header class="map-side__head">
              <div>
                <h3>{{ activeCity ? activeCity.name : '广西壮族自治区' }}</h3>
                <p class="gx-muted">
                  {{ activeCity ? activeCity.intro : '共 14 个地级市，点击左侧地图选择目的地' }}
                </p>
              </div>
              <el-tag v-if="activeCity" type="success" effect="plain" round>
                {{ activeCity.spotCount }} 个景点
              </el-tag>
            </header>

            <div v-loading="spotLoading" class="map-side__list">
              <div
                v-for="spot in sideSpots"
                :key="spot.id"
                class="map-side__item"
                @click="goSpot(spot)"
              >
                <img :src="spot.coverUrl" :alt="spot.name" loading="lazy" />
                <div class="map-side__info">
                  <strong>{{ spot.name }}</strong>
                  <span class="gx-muted">{{ spot.cityName }} · {{ spot.level || '景区' }}</span>
                  <span class="map-side__price">{{ ticketText(spot) }}</span>
                </div>
                <el-icon class="map-side__arrow"><ArrowRight /></el-icon>
              </div>
              <el-empty v-if="!spotLoading && !sideSpots.length" description="暂无景点数据" :image-size="70" />
            </div>

            <el-button v-if="activeCity" class="map-side__more" text type="primary" @click="goExploreCity">
              查看 {{ activeCity.name }} 全部景点<el-icon><ArrowRight /></el-icon>
            </el-button>
          </aside>
        </div>
      </section>

      <!-- ============ 热门榜单 ============ -->
      <section class="gx-section">
        <div class="gx-section-head">
          <div>
            <h2 class="gx-section-title">热门景点榜</h2>
            <p class="gx-section-sub">根据真实浏览量与人气收藏实时排序</p>
          </div>
          <el-radio-group v-model="hotType" size="small" @change="loadHot">
            <el-radio-button value="views">按浏览量</el-radio-button>
            <el-radio-button value="favorite">按收藏量</el-radio-button>
          </el-radio-group>
        </div>

        <div v-loading="hotLoading" class="gx-grid">
          <SpotCard
            v-for="(spot, index) in hotSpots"
            :key="spot.id"
            :spot="spot"
            :class="{ 'rank-top': index < 3 }"
            @favorite="onFavorite"
            @add-plan="onAddPlan"
          />
        </div>
      </section>

      <!-- ============ 精选线路 ============ -->
      <section class="gx-section">
        <div class="gx-section-head">
          <div>
            <h2 class="gx-section-title">精选线路攻略</h2>
            <p class="gx-section-sub">官方为你规划好的行程，一键参考出游</p>
          </div>
          <el-button text type="primary" @click="$router.push('/routes')">
            全部线路<el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>

        <div class="route-grid">
          <article
            v-for="route in routes"
            :key="route.id"
            class="route-card gx-card"
            @click="$router.push(`/route/${route.id}`)"
          >
            <div class="route-card__cover">
              <img :src="route.coverUrl" :alt="route.title" loading="lazy" />
              <span class="route-card__days">{{ route.days }} 天行程</span>
            </div>
            <div class="route-card__body">
              <h3>{{ route.title }}</h3>
              <p>{{ route.intro }}</p>
              <div class="route-card__foot">
                <span class="gx-muted">{{ route.spotCount }} 个景点</span>
                <span class="gx-tag">{{ (route.cityNames || []).join(' · ') }}</span>
              </div>
            </div>
          </article>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import GuangxiMap from '@/components/GuangxiMap.vue'
import SpotCard from '@/components/SpotCard.vue'
import { getCities, getHotSpots, getOfficialRoutes, getOverview, getSpots, toggleFavorite } from '@/api'
import { useUserStore } from '@/stores/user'
import { usePlanStore } from '@/stores/plan'

const router = useRouter()
const userStore = useUserStore()
const planStore = usePlanStore()

const heroImage =
  'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=' +
  encodeURIComponent(
    '广西桂林漓江喀斯特山水全景，清晨薄雾中峰林倒映江面，竹筏渔翁，青绿色调，专业风光摄影，超高清宽幅',
  ) +
  '&image_size=landscape_16_9'

const quickWords = ['漓江', '涠洲岛', '德天瀑布', '龙脊梯田', '银滩']

const keyword = ref('')
const cities = ref([])
const overview = ref({})
const activeCityKey = ref('')
const citySpots = ref([])
const defaultSpots = ref([])
const spotLoading = ref(false)

const hotType = ref('views')
const hotSpots = ref([])
const hotLoading = ref(false)
const routes = ref([])

const activeCity = computed(() => cities.value.find((c) => c.mapPathKey === activeCityKey.value) || null)

/** 地图上的标记与右侧列表数据 */
const visibleSpots = computed(() => (activeCityKey.value ? citySpots.value : defaultSpots.value))
const sideSpots = computed(() => visibleSpots.value.slice(0, 6))

const statCards = computed(() => [
  { label: '地级市', value: cities.value.length || 14 },
  { label: '收录景点', value: overview.value.spotCount ?? '—' },
  { label: '官方线路', value: overview.value.routeCount ?? '—' },
  { label: '累计浏览', value: overview.value.totalViews ? `${(overview.value.totalViews / 1000).toFixed(1)}k` : '—' },
])

const ticketText = (spot) => {
  if (spot.ticket === null || spot.ticket === undefined) return '票价待定'
  return Number(spot.ticket) === 0 ? '免费开放' : `¥${Number(spot.ticket)}起`
}

const goSearch = () => router.push({ path: '/explore', query: keyword.value ? { kw: keyword.value } : {} })

const quickSearch = (word) => router.push({ path: '/explore', query: { kw: word } })

const goSpot = (spot) => router.push(`/spot/${spot.id}`)

const goExploreCity = () => router.push({ path: '/explore', query: { cityKey: activeCityKey.value } })

const onSelectCity = async (cityKey) => {
  if (activeCityKey.value === cityKey) {
    activeCityKey.value = ''
    return
  }
  activeCityKey.value = cityKey
  spotLoading.value = true
  try {
    const data = await getSpots({ cityKey, page: 1, size: 12, sort: 'hot' })
    citySpots.value = data.records || []
  } finally {
    spotLoading.value = false
  }
}

const loadHot = async () => {
  hotLoading.value = true
  try {
    hotSpots.value = await getHotSpots({ type: hotType.value, limit: 8 })
  } finally {
    hotLoading.value = false
  }
}

const onFavorite = async (spot) => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录后再收藏')
    router.push('/login')
    return
  }
  const { favorited } = await toggleFavorite(spot.id)
  spot.favorited = favorited
  ElMessage.success(favorited ? '已加入收藏' : '已取消收藏')
}

const onAddPlan = (spot) => {
  const ok = planStore.add(spot)
  ElMessage[ok ? 'success' : 'info'](ok ? '已加入行程单' : '该景点已在行程单中')
}

onMounted(async () => {
  const [cityList, overviewData, routeList, hotList, spotPage] = await Promise.all([
    getCities(),
    getOverview(),
    getOfficialRoutes(),
    getHotSpots({ type: 'views', limit: 8 }),
    getSpots({ page: 1, size: 12, sort: 'hot' }),
  ])
  cities.value = cityList
  overview.value = overviewData
  routes.value = routeList
  hotSpots.value = hotList
  defaultSpots.value = spotPage.records || []
})
</script>

<style scoped>
/* ---------------- 首屏 ---------------- */
.hero {
  position: relative;
  overflow: hidden;
  margin-bottom: 8px;
  padding: 78px 0 62px;
}

.hero__bg {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
  transform: scale(1.02);
}

.hero__mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(100deg, rgba(6, 48, 43, 0.92) 0%, rgba(10, 74, 66, 0.78) 46%, rgba(10, 74, 66, 0.32) 100%);
}

.hero__inner {
  position: relative;
  color: #fff;
}

.hero__eyebrow {
  margin: 0 0 14px;
  font-size: 12px;
  letter-spacing: 3px;
  color: var(--gx-accent);
  font-weight: 600;
}

.hero__title {
  margin: 0 0 16px;
  font-size: 44px;
  line-height: 1.25;
  letter-spacing: 1px;
  text-shadow: 0 4px 22px rgba(0, 0, 0, 0.28);
}

.hero__desc {
  max-width: 620px;
  margin: 0 0 28px;
  font-size: 15px;
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.82);
}

.hero__search {
  display: flex;
  align-items: center;
  gap: 12px;
  max-width: 620px;
  padding: 7px 8px 7px 18px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 16px 40px rgba(0, 0, 0, 0.22);
  color: var(--gx-text-muted);
}

.hero__search input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: 15px;
  color: var(--gx-text);
}

.hero__quick {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 16px;
  font-size: 13px;
}

.hero__quick-label {
  color: rgba(255, 255, 255, 0.6);
}

.hero__quick button {
  padding: 3px 12px;
  border: 1px solid rgba(255, 255, 255, 0.34);
  border-radius: 999px;
  background: transparent;
  color: rgba(255, 255, 255, 0.86);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.hero__quick button:hover {
  border-color: var(--gx-accent);
  background: var(--gx-accent);
  color: #fff;
}

.hero__stats {
  display: flex;
  flex-wrap: wrap;
  gap: 42px;
  margin: 38px 0 0;
  padding: 0;
  list-style: none;
}

.hero__stats li {
  display: flex;
  flex-direction: column;
}

.hero__stats strong {
  font-size: 30px;
  font-weight: 700;
  letter-spacing: 1px;
}

.hero__stats span {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.62);
}

/* ---------------- 地图导览 ---------------- */
.map-layout {
  display: grid;
  gap: 20px;
  grid-template-columns: minmax(0, 1.55fr) minmax(320px, 1fr);
  align-items: start;
}

.map-panel {
  padding: 8px;
  background: linear-gradient(180deg, #ffffff, #f3faf8);
}

.map-side {
  display: flex;
  flex-direction: column;
  padding: 20px;
  min-height: 380px;
}

.map-side__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 14px;
  border-bottom: 1px dashed var(--gx-border);
}

.map-side__head h3 {
  margin: 0 0 4px;
  font-size: 19px;
}

.map-side__head p {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.7;
}

.map-side__list {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 8px;
  padding: 12px 0;
  min-height: 160px;
}

.map-side__item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px;
  border-radius: var(--gx-radius-sm);
  cursor: pointer;
  transition: background 0.2s ease, transform 0.2s ease;
}

.map-side__item:hover {
  background: var(--gx-primary-light);
  transform: translateX(3px);
}

.map-side__item img {
  width: 62px;
  height: 46px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
}

.map-side__info {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}

.map-side__info strong {
  font-size: 14.5px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.map-side__info span {
  font-size: 12px;
}

.map-side__price {
  color: var(--gx-accent-dark);
  font-weight: 600;
}

.map-side__arrow {
  margin-left: auto;
  color: var(--gx-text-muted);
}

.map-side__more {
  align-self: flex-start;
}

/* ---------------- 线路卡片 ---------------- */
.route-grid {
  display: grid;
  gap: 20px;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
}

.route-card {
  overflow: hidden;
  cursor: pointer;
}

.route-card__cover {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
}

.route-card__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.route-card:hover .route-card__cover img {
  transform: scale(1.05);
}

.route-card__days {
  position: absolute;
  left: 12px;
  bottom: 12px;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(15, 123, 108, 0.92);
  color: #fff;
  font-size: 12px;
}

.route-card__body {
  padding: 16px 18px 18px;
}

.route-card__body h3 {
  margin: 0 0 8px;
  font-size: 17px;
}

.route-card__body p {
  margin: 0 0 14px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--gx-text-muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.route-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  font-size: 13px;
}

/* ---------------- 响应式 ---------------- */
@media (max-width: 980px) {
  .hero__title {
    font-size: 33px;
  }

  .map-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .hero {
    padding: 46px 0 40px;
  }

  .hero__title {
    font-size: 26px;
  }

  .hero__stats {
    gap: 24px;
  }

  .hero__stats strong {
    font-size: 22px;
  }

  .hero__search {
    flex-wrap: wrap;
    border-radius: 18px;
    padding: 12px 14px;
  }
}
</style>
