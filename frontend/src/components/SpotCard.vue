<template>
  <article class="spot-card gx-card" @click="goDetail">
    <div class="spot-card__cover">
      <img :src="spot.coverUrl" :alt="spot.name" loading="lazy" />
      <span v-if="spot.level" class="spot-card__level">{{ spot.level }}</span>
      <button
        class="spot-card__fav"
        :class="{ 'is-on': spot.favorited }"
        :title="spot.favorited ? '取消收藏' : '收藏景点'"
        @click.stop="$emit('favorite', spot)"
      >
        <el-icon :size="16"><StarFilled v-if="spot.favorited" /><Star v-else /></el-icon>
      </button>
      <div class="spot-card__season">{{ spot.bestSeason }}</div>
    </div>

    <div class="spot-card__body">
      <h3 class="spot-card__name">{{ spot.name }}</h3>
      <div class="spot-card__meta">
        <span class="spot-card__city">
          <el-icon :size="13"><LocationInformation /></el-icon>{{ spot.cityName }}
        </span>
        <span class="spot-card__ticket">{{ ticketText }}</span>
      </div>
      <p class="spot-card__intro">{{ spot.intro }}</p>
      <div class="spot-card__tags">
        <span v-for="tag in (spot.tags || []).slice(0, 3)" :key="tag" class="gx-tag">{{ tag }}</span>
      </div>
      <div class="spot-card__foot">
        <span class="gx-muted">
          <el-icon :size="13"><View /></el-icon>{{ spot.views }}
        </span>
        <el-button
          size="small"
          type="primary"
          round
          :icon="Plus"
          @click.stop="$emit('add-plan', spot)"
        >
          加入线路
        </el-button>
      </div>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { LocationInformation, Plus, Star, StarFilled, View } from '@element-plus/icons-vue'

const props = defineProps({
  spot: { type: Object, required: true },
})

defineEmits(['favorite', 'add-plan'])

const router = useRouter()

const ticketText = computed(() => {
  const ticket = props.spot.ticket
  if (ticket === null || ticket === undefined) return '票价待定'
  return Number(ticket) === 0 ? '免费开放' : `¥${Number(ticket)}起`
})

const goDetail = () => router.push(`/spot/${props.spot.id}`)
</script>

<style scoped>
.spot-card {
  overflow: hidden;
  cursor: pointer;
  display: flex;
  flex-direction: column;
}

.spot-card__cover {
  position: relative;
  aspect-ratio: 4 / 3;
  overflow: hidden;
  background: var(--gx-primary-light);
}

.spot-card__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.spot-card:hover .spot-card__cover img {
  transform: scale(1.06);
}

.spot-card__level {
  position: absolute;
  top: 10px;
  left: 10px;
  padding: 2px 9px;
  border-radius: 999px;
  background: rgba(15, 123, 108, 0.9);
  color: #fff;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.spot-card__season {
  position: absolute;
  bottom: 10px;
  left: 10px;
  padding: 3px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.9);
  color: var(--gx-primary-dark);
  font-size: 11px;
}

.spot-card__fav {
  position: absolute;
  top: 8px;
  right: 8px;
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  color: var(--gx-text-sub);
  cursor: pointer;
  transition: color 0.2s ease, transform 0.2s ease;
}

.spot-card__fav:hover {
  transform: scale(1.08);
}

.spot-card__fav.is-on {
  color: var(--gx-accent);
}

.spot-card__body {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 8px;
  padding: 14px 16px 16px;
}

.spot-card__name {
  margin: 0;
  font-size: 17px;
  font-weight: 700;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.spot-card__meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  color: var(--gx-text-sub);
}

.spot-card__city {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.spot-card__ticket {
  color: var(--gx-accent-dark);
  font-weight: 600;
}

.spot-card__intro {
  margin: 0;
  font-size: 13px;
  line-height: 1.65;
  color: var(--gx-text-muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.spot-card__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.spot-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: auto;
  padding-top: 6px;
}

.spot-card__foot .gx-muted {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
}
</style>
