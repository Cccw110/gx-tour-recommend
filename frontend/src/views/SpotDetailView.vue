<template>
  <div v-loading="loading" class="detail">
    <!-- 加载失败 / 景点不存在 -->
    <div v-if="!loading && !detail" class="gx-container not-found">
      <el-empty description="抱歉，该景点不存在或已下架">
        <el-button type="primary" round @click="router.push('/explore')">返回探索</el-button>
      </el-empty>
    </div>

    <template v-if="detail">
      <!-- 顶部大图 -->
      <section class="hero">
        <div class="hero-main">
          <img :src="activeImage" :alt="detail.name" />
          <div class="hero-overlay">
            <span v-if="detail.level" class="gx-tag gx-tag--accent">{{ detail.level }}</span>
            <h1 class="hero-name">{{ detail.name }}</h1>
            <p class="hero-city">
              <el-icon><LocationInformation /></el-icon>{{ detail.cityName }}
            </p>
          </div>
        </div>
        <div v-if="images.length > 1" class="thumbs gx-container">
          <button
            v-for="(img, i) in images"
            :key="i"
            class="thumb"
            :class="{ 'is-on': i === activeIndex }"
            @click="activeIndex = i"
          >
            <img :src="img" :alt="`${detail.name} 图 ${i + 1}`" />
          </button>
        </div>
      </section>

      <div class="gx-container detail-body">
        <!-- 信息栏 -->
        <section class="info gx-card">
          <div class="info-head">
            <div class="info-title">
              <h2>{{ detail.name }}</h2>
              <span v-if="detail.level" class="gx-tag gx-tag--accent">{{ detail.level }}</span>
              <span class="gx-tag">{{ detail.cityName }}</span>
            </div>
            <div class="info-stats">
              <span class="stat">
                <el-icon><StarFilled /></el-icon>
                <strong>{{ ratingText }}</strong><small>评分</small>
              </span>
              <span class="stat">
                <el-icon><View /></el-icon>
                <strong>{{ detail.views || 0 }}</strong><small>浏览</small>
              </span>
              <span class="stat">
                <el-icon><Star /></el-icon>
                <strong>{{ detail.favoriteCount || 0 }}</strong><small>收藏</small>
              </span>
            </div>
          </div>

          <div class="info-grid">
            <div v-for="item in infoItems" :key="item.label" class="info-item">
              <span class="info-item__icon"><el-icon :size="18"><component :is="item.icon" /></el-icon></span>
              <div class="info-item__body">
                <div class="info-item__label">{{ item.label }}</div>
                <div class="info-item__value">{{ item.value || '暂无信息' }}</div>
              </div>
            </div>
          </div>

          <!-- 操作区 -->
          <div class="actions">
            <el-button type="primary" size="large" round :icon="Plus" @click="onAddPlan">
              加入我的线路
            </el-button>
            <el-button
              size="large"
              round
              :type="detail.favorited ? 'warning' : 'default'"
              :icon="detail.favorited ? StarFilled : Star"
              @click="onFavorite"
            >
              {{ detail.favorited ? '已收藏' : '收藏' }}
            </el-button>
            <el-button size="large" round :icon="Share" @click="onShare">分享</el-button>
          </div>
        </section>

        <!-- 简介 -->
        <section class="gx-section">
          <div class="gx-section-head">
            <div>
              <h2 class="gx-section-title">景点简介</h2>
            </div>
          </div>
          <div class="intro-card gx-card">
            <p class="intro-text">{{ detail.intro || '暂无简介' }}</p>
            <div v-if="(detail.tags || []).length" class="intro-tags">
              <span v-for="t in detail.tags" :key="t" class="gx-tag">{{ t }}</span>
            </div>
          </div>
        </section>

        <!-- 同城推荐 -->
        <section v-if="(detail.nearby || []).length" class="gx-section">
          <div class="gx-section-head">
            <div>
              <h2 class="gx-section-title">同城其他推荐</h2>
              <p class="gx-section-sub">看了这里，也别错过 {{ detail.cityName }} 的其它好去处</p>
            </div>
          </div>
          <div class="gx-grid">
            <SpotCard
              v-for="s in detail.nearby"
              :key="s.id"
              :spot="s"
              @favorite="onFavorite"
              @add-plan="onAddPlan"
            />
          </div>
        </section>

        <!-- 评论区 -->
        <section class="gx-section">
          <div class="gx-section-head">
            <div>
              <h2 class="gx-section-title">游客评论</h2>
              <p class="gx-section-sub">共 {{ comments.length }} 条评论</p>
            </div>
          </div>

          <div v-if="userStore.isLoggedIn" class="comment-editor gx-card">
            <div class="editor-rate">
              <span>我的评分</span>
              <el-rate v-model="rating" />
            </div>
            <el-input
              v-model="content"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              placeholder="分享你的游览体验……"
            />
            <div class="editor-foot">
              <el-button type="primary" round :loading="submitting" @click="submitComment">
                发表评论
              </el-button>
            </div>
          </div>
          <div v-else class="comment-login gx-card">
            <span class="gx-muted">登录后即可发表评论，分享你的旅行感受</span>
            <el-button type="primary" round @click="router.push('/login')">去登录</el-button>
          </div>

          <div class="comment-list">
            <article v-for="c in comments" :key="c.id" class="comment-item gx-card">
              <div class="comment-head">
                <el-avatar :size="38" :src="c.avatar">
                  {{ (c.nickname || c.username || '游').slice(0, 1) }}
                </el-avatar>
                <div class="comment-meta">
                  <strong>{{ c.nickname || c.username || '游客' }}</strong>
                  <el-rate :model-value="c.rating || 0" disabled size="small" />
                </div>
                <time class="gx-muted">{{ formatTime(c.createdAt) }}</time>
              </div>
              <p class="comment-content">{{ c.content }}</p>
            </article>
            <el-empty v-if="!comments.length" description="还没有评论，快来抢沙发～" />
          </div>
        </section>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Clock,
  LocationInformation,
  Plus,
  Share,
  Star,
  StarFilled,
  Sunny,
  Ticket,
  Van,
  View,
} from '@element-plus/icons-vue'
import { addComment, getSpotDetail, toggleFavorite } from '@/api'
import SpotCard from '@/components/SpotCard.vue'
import { useUserStore } from '@/stores/user'
import { usePlanStore } from '@/stores/plan'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const planStore = usePlanStore()

const detail = ref(null)
const loading = ref(false)
const activeIndex = ref(0)

const content = ref('')
const rating = ref(5)
const submitting = ref(false)

const images = computed(() => {
  const list = detail.value?.images || []
  if (list.length) return list
  return detail.value?.coverUrl ? [detail.value.coverUrl] : []
})

const activeImage = computed(() => images.value[activeIndex.value] || detail.value?.coverUrl || '')

const comments = computed(() => detail.value?.comments || [])

const avgRating = computed(() => {
  const rated = comments.value.filter((c) => c.rating)
  if (!rated.length) return 0
  return rated.reduce((sum, c) => sum + (c.rating || 0), 0) / rated.length
})

const ratingText = computed(() => (avgRating.value ? avgRating.value.toFixed(1) : '暂无'))

const ticketText = computed(() => {
  const ticket = detail.value?.ticket
  if (ticket === null || ticket === undefined) return '票价待定'
  return Number(ticket) === 0 ? '免费开放' : `¥${Number(ticket)}`
})

const infoItems = computed(() => [
  { label: '最佳季节', value: detail.value?.bestSeason, icon: Sunny },
  { label: '门票', value: ticketText.value, icon: Ticket },
  { label: '开放时间', value: detail.value?.openTime, icon: Clock },
  { label: '详细地址', value: detail.value?.address, icon: LocationInformation },
  { label: '交通指引', value: detail.value?.traffic, icon: Van },
])

const formatTime = (val) => {
  if (!val) return ''
  return String(val).replace('T', ' ').slice(0, 16)
}

const load = async () => {
  loading.value = true
  activeIndex.value = 0
  try {
    detail.value = await getSpotDetail(route.params.id)
  } catch (e) {
    detail.value = null
  } finally {
    loading.value = false
  }
}

const onAddPlan = () => {
  planStore.add(detail.value)
  ElMessage.success('已加入行程单')
}

const onFavorite = async (spot) => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }
  const target = spot && spot.id ? spot : detail.value
  const res = await toggleFavorite(target.id)
  if (target === detail.value) {
    detail.value.favorited = res?.favorited
  } else {
    spot.favorited = res?.favorited
  }
  ElMessage.success(res?.favorited ? '已加入收藏' : '已取消收藏')
}

const onShare = async () => {
  try {
    await navigator.clipboard.writeText(location.href)
    ElMessage.success('链接已复制到剪贴板')
  } catch (e) {
    ElMessage.info(`请手动复制链接：${location.href}`)
  }
}

const submitComment = async () => {
  if (!content.value.trim()) {
    ElMessage.warning('请填写评论内容')
    return
  }
  submitting.value = true
  try {
    await addComment({ spotId: detail.value.id, content: content.value.trim(), rating: rating.value })
    ElMessage.success('评论发布成功')
    content.value = ''
    rating.value = 5
    await load()
  } finally {
    submitting.value = false
  }
}

onMounted(load)

watch(
  () => route.params.id,
  (id) => {
    if (id) load()
  },
)
</script>

<style scoped>
.detail {
  min-height: 60vh;
}

.not-found {
  padding: 80px 0;
}

/* ---------------- 顶部大图 ---------------- */
.hero {
  background: var(--gx-bg);
  padding-bottom: 18px;
}

.hero-main {
  position: relative;
  height: 420px;
  overflow: hidden;
  background: var(--gx-primary-light);
}

.hero-main img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.hero-overlay {
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  padding: 80px 40px 28px;
  background: linear-gradient(180deg, transparent, rgba(0, 0, 0, 0.62));
  color: #fff;
}

.hero-overlay .gx-tag--accent {
  margin-bottom: 10px;
}

.hero-name {
  margin: 0;
  font-size: 34px;
  font-weight: 800;
  letter-spacing: 1px;
}

.hero-city {
  display: flex;
  align-items: center;
  gap: 5px;
  margin: 8px 0 0;
  font-size: 15px;
  opacity: 0.92;
}

.thumbs {
  display: flex;
  gap: 12px;
  margin-top: 16px;
  overflow-x: auto;
}

.thumb {
  flex-shrink: 0;
  width: 108px;
  height: 74px;
  padding: 0;
  overflow: hidden;
  border: 2px solid transparent;
  border-radius: var(--gx-radius-sm);
  cursor: pointer;
  opacity: 0.7;
  transition: opacity 0.2s ease, border-color 0.2s ease;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.thumb:hover {
  opacity: 1;
}

.thumb.is-on {
  border-color: var(--gx-accent);
  opacity: 1;
}

/* ---------------- 信息栏 ---------------- */
.detail-body {
  padding-top: 26px;
}

.info {
  padding: 26px 28px;
  cursor: default;
}

.info:hover {
  transform: none;
}

.info-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--gx-border);
}

.info-title {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.info-title h2 {
  margin: 0;
  font-size: 24px;
  font-weight: 800;
}

.info-stats {
  display: flex;
  gap: 26px;
}

.stat {
  display: inline-flex;
  align-items: baseline;
  gap: 5px;
  color: var(--gx-accent);
}

.stat strong {
  font-size: 20px;
  color: var(--gx-text);
}

.stat small {
  color: var(--gx-text-muted);
  font-size: 12px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
  gap: 18px 28px;
  margin: 22px 0;
}

.info-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.info-item__icon {
  display: grid;
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  place-items: center;
  border-radius: 10px;
  background: var(--gx-primary-light);
  color: var(--gx-primary);
}

.info-item__label {
  font-size: 12px;
  color: var(--gx-text-muted);
}

.info-item__value {
  font-size: 15px;
  color: var(--gx-text);
  line-height: 1.55;
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  padding-top: 20px;
  border-top: 1px solid var(--gx-border);
}

/* ---------------- 简介 ---------------- */
.intro-card {
  padding: 24px 26px;
  cursor: default;
}

.intro-card:hover {
  transform: none;
}

.intro-text {
  margin: 0 0 16px;
  font-size: 15px;
  line-height: 1.9;
  color: var(--gx-text-sub);
  white-space: pre-line;
}

.intro-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

/* ---------------- 评论 ---------------- */
.comment-editor {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 20px 22px;
  cursor: default;
}

.comment-editor:hover,
.comment-login:hover,
.comment-item:hover {
  transform: none;
}

.editor-rate {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  color: var(--gx-text-sub);
}

.editor-foot {
  display: flex;
  justify-content: flex-end;
}

.comment-login {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 20px 22px;
  cursor: default;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin-top: 18px;
}

.comment-item {
  padding: 18px 22px;
  cursor: default;
}

.comment-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.comment-meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.comment-meta strong {
  font-size: 14px;
}

.comment-head time {
  margin-left: auto;
  font-size: 12px;
}

.comment-content {
  margin: 12px 0 0;
  font-size: 14px;
  line-height: 1.75;
  color: var(--gx-text-sub);
  white-space: pre-line;
}

/* ---------------- 响应式 ---------------- */
@media (max-width: 900px) {
  .hero-main {
    height: 260px;
  }

  .hero-overlay {
    padding: 60px 20px 20px;
  }

  .hero-name {
    font-size: 24px;
  }

  .info {
    padding: 20px 18px;
  }

  .info-stats {
    gap: 18px;
  }

  .thumb {
    width: 84px;
    height: 60px;
  }
}
</style>
