<template>
  <div ref="wrapRef" class="gx-map" :style="{ aspectRatio: `${MAP_WIDTH} / ${MAP_HEIGHT}` }">
    <svg :viewBox="VIEW_BOX" class="gx-map__svg" role="img" aria-label="广西壮族自治区地图">
      <defs>
        <linearGradient id="gxMapSea" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#eaf6f4" />
          <stop offset="100%" stop-color="#dcefeb" />
        </linearGradient>
        <filter id="gxMapShadow" x="-20%" y="-20%" width="140%" height="140%">
          <feDropShadow dx="0" dy="6" stdDeviation="8" flood-color="#0f7b6c" flood-opacity="0.12" />
        </filter>
      </defs>

      <!-- 底图轮廓 -->
      <g filter="url(#gxMapShadow)">
        <path
          v-for="city in CITIES"
          :key="`base-${city.key}`"
          :d="city.path"
          fill="url(#gxMapSea)"
        />
      </g>

      <!-- 数据填充层 -->
      <g>
        <path
          v-for="city in cityShapes"
          :key="city.key"
          :id="`gx-map-${city.key}`"
          :d="city.path"
          class="gx-map__region"
          :class="{
            'is-active': city.key === activeKey,
            'is-dim': activeKey && city.key !== activeKey,
          }"
          :fill="city.fill"
          stroke="#ffffff"
          stroke-width="1.4"
          @click="onSelect(city.key)"
          @mouseenter="onHover(city, $event)"
          @mousemove="onMove($event)"
          @mouseleave="onLeave"
        />
      </g>

      <!-- 城市名称 -->
      <g class="gx-map__labels">
        <text
          v-for="city in cityShapes"
          :key="`label-${city.key}`"
          :x="city.label.x"
          :y="city.label.y"
          text-anchor="middle"
          class="gx-map__label"
          :class="{ 'is-active': city.key === activeKey }"
        >
          {{ shortName(city.name) }}
        </text>
      </g>

      <!-- 景点标记 -->
      <g v-if="markers.length" class="gx-map__markers">
        <g
          v-for="marker in projectedMarkers"
          :key="`marker-${marker.id}`"
          class="gx-map__marker"
          @click.stop="$emit('marker-click', marker)"
        >
          <circle :cx="marker.x" :cy="marker.y" r="9" fill="#ff7a45" opacity="0.18">
            <animate
              attributeName="r"
              values="6;13;6"
              dur="2.4s"
              repeatCount="indefinite"
            />
          </circle>
          <circle :cx="marker.x" :cy="marker.y" r="4.2" fill="#ff7a45" stroke="#fff" stroke-width="1.6" />
        </g>
      </g>
    </svg>

    <!-- 悬浮提示 -->
    <div v-if="hovered" class="gx-map__tip" :style="{ left: `${tip.x}px`, top: `${tip.y}px` }">
      <strong>{{ hovered.name }}</strong>
      <span>{{ hovered.spotCount }} 个景点</span>
    </div>

    <!-- 图例 -->
    <div class="gx-map__legend">
      <span class="gx-map__legend-label">景点数量</span>
      <div class="gx-map__legend-bar">
        <span v-for="n in 5" :key="n" :style="{ background: legendColor(n - 1) }" />
      </div>
      <div class="gx-map__legend-scale">
        <span>少</span>
        <span>多</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { CITIES, VIEW_BOX, MAP_WIDTH, MAP_HEIGHT, project } from '@/assets/guangxiMap'

const props = defineProps({
  /** [{ mapPathKey, name, spotCount }] */
  cityStats: { type: Array, default: () => [] },
  /** [{ id, name, lng, lat }] */
  markers: { type: Array, default: () => [] },
  activeKey: { type: String, default: '' },
})

const emit = defineEmits(['select', 'marker-click'])

const wrapRef = ref(null)
const hovered = ref(null)
const tip = ref({ x: 0, y: 0 })

const statMap = computed(() => {
  const map = {}
  props.cityStats.forEach((item) => {
    map[item.mapPathKey] = item
  })
  return map
})

const maxCount = computed(() => {
  const counts = props.cityStats.map((c) => c.spotCount || 0)
  return Math.max(1, ...counts)
})

/** 按景点数量做色彩映射（浅青 -> 深青） */
const fillOf = (count) => {
  const value = count || 0
  if (value === 0) return '#f0f5f4'
  const t = Math.min(1, value / maxCount.value)
  const lightness = 84 - t * 50
  const saturation = 34 + t * 26
  return `hsl(168, ${saturation}%, ${lightness}%)`
}

const legendColor = (step) => fillOf(Math.round(((step + 1) / 5) * maxCount.value))

const cityShapes = computed(() =>
  CITIES.map((city) => {
    const stat = statMap.value[city.key]
    return {
      ...city,
      name: stat?.name || city.name,
      spotCount: stat?.spotCount ?? 0,
      fill: fillOf(stat?.spotCount ?? 0),
    }
  }),
)

const projectedMarkers = computed(() =>
  props.markers
    .filter((m) => m.lng && m.lat)
    .map((m) => ({ ...m, ...project(Number(m.lng), Number(m.lat)) })),
)

const shortName = (name) => (name || '').replace(/[市自治区]$/, '')

const onSelect = (key) => emit('select', key)
const onHover = (city, event) => {
  hovered.value = city
  onMove(event)
}
const onLeave = () => {
  hovered.value = null
}

const onMove = (event) => {
  const rect = wrapRef.value?.getBoundingClientRect()
  if (!rect) return
  tip.value = {
    x: Math.min(Math.max(event.clientX - rect.left, 10), rect.width - 110),
    y: event.clientY - rect.top - 12,
  }
}
</script>

<style scoped>
.gx-map {
  position: relative;
  width: 100%;
}

.gx-map__svg {
  display: block;
  width: 100%;
  height: 100%;
  overflow: visible;
}

.gx-map__region {
  cursor: pointer;
  transition: filter 0.22s ease, opacity 0.22s ease;
  vector-effect: non-scaling-stroke;
}

.gx-map__region:hover {
  filter: brightness(1.06);
}

.gx-map__region.is-active {
  stroke: var(--gx-accent);
  stroke-width: 2.4;
  filter: drop-shadow(0 4px 12px rgba(255, 122, 69, 0.35));
}

.gx-map__region.is-dim {
  opacity: 0.42;
}

.gx-map__label {
  font-size: 11px;
  fill: #14453d;
  pointer-events: none;
  font-weight: 600;
  letter-spacing: 0.5px;
  paint-order: stroke;
  stroke: rgba(255, 255, 255, 0.7);
  stroke-width: 2.4px;
}

.gx-map__label.is-active {
  fill: #b8460f;
}

.gx-map__marker {
  cursor: pointer;
}

.gx-map__tip {
  position: absolute;
  z-index: 5;
  transform: translate(-50%, -100%);
  padding: 7px 12px;
  border-radius: 10px;
  background: rgba(16, 49, 44, 0.92);
  color: #fff;
  font-size: 12px;
  white-space: nowrap;
  pointer-events: none;
  display: flex;
  gap: 8px;
  align-items: baseline;
}

.gx-map__tip span {
  color: var(--gx-accent);
}

.gx-map__legend {
  position: absolute;
  right: 6px;
  bottom: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(6px);
  box-shadow: var(--gx-shadow-sm);
}

.gx-map__legend-label {
  font-size: 11px;
  color: var(--gx-text-sub);
}

.gx-map__legend-bar {
  display: flex;
  overflow: hidden;
  border-radius: 999px;
}

.gx-map__legend-bar span {
  width: 16px;
  height: 8px;
}

.gx-map__legend-scale {
  display: flex;
  gap: 4px;
  font-size: 10px;
  color: var(--gx-text-muted);
}

@media (max-width: 760px) {
  .gx-map__legend {
    display: none;
  }
}
</style>
