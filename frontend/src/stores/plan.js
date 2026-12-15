/**
 * 行程编排草稿（Pinia），支持在景点详情页加入线路后跨页面保留
 */
import { defineStore } from 'pinia'

const STORAGE_KEY = 'gx_plan_draft'

export const usePlanStore = defineStore('plan', {
  state: () => ({
    /** [{ spotId, name, cityName, coverUrl, dayIndex, note }] */
    items: JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]'),
  }),
  getters: {
    count: (state) => state.items.length,
    days: (state) => (state.items.length ? Math.max(...state.items.map((i) => i.dayIndex || 1)) : 1),
  },
  actions: {
    persist() {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(this.items))
    },
    add(spot, dayIndex = 1) {
      if (this.items.some((i) => i.spotId === spot.id)) {
        return false
      }
      this.items.push({
        spotId: spot.id,
        name: spot.name,
        cityName: spot.cityName,
        coverUrl: spot.coverUrl,
        level: spot.level,
        dayIndex,
        note: '',
      })
      this.persist()
      return true
    },
    remove(spotId) {
      this.items = this.items.filter((i) => i.spotId !== spotId)
      this.persist()
    },
    updateNote(spotId, note) {
      const item = this.items.find((i) => i.spotId === spotId)
      if (item) {
        item.note = note
        this.persist()
      }
    },
    updateDay(spotId, dayIndex) {
      const item = this.items.find((i) => i.spotId === spotId)
      if (item) {
        item.dayIndex = dayIndex
        this.persist()
      }
    },
    move(index, offset) {
      const target = index + offset
      if (target < 0 || target >= this.items.length) return
      const list = [...this.items]
      ;[list[index], list[target]] = [list[target], list[index]]
      this.items = list
      this.persist()
    },
    clear() {
      this.items = []
      this.persist()
    },
  },
})
