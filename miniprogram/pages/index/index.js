const api = require('../../utils/request');

const MAP_CENTER = { lng: 108.6, lat: 23.4 };

Page({
  data: {
    loading: true,
    hotSpots: [],
    markers: [],
    markerSpots: [],
    cities: [],
    routes: [],
    notes: [],
    notices: [],
    topNotice: null,
    center: MAP_CENTER,
    scale: 6
  },

  onLoad() {
    this.loadAll();
  },

  onPullDownRefresh() {
    this.loadAll().then(() => wx.stopPullDownRefresh());
  },

  loadAll() {
    this.setData({ loading: true });
    return Promise.all([
      api.get('/spots/hot', { type: 'views', limit: 8 }, { silent: true }),
      api.get('/cities', {}, { silent: true }),
      api.get('/recommend/routes', {}, { silent: true }),
      api.get('/notes', { page: 1, size: 3 }, { silent: true }),
      api.get('/notices/latest', { limit: 1 }, { silent: true })
    ])
      .then(([hotSpots, cities, routes, notePage, latestNotices]) => {
        const list = hotSpots || [];
        const markers = list
          .filter((s) => s.lng && s.lat)
          .map((s, index) => ({
            id: index,
            latitude: Number(s.lat),
            longitude: Number(s.lng),
            iconPath: '/images/marker.png',
            width: 28,
            height: 28,
            callout: {
              content: s.name,
              color: '#1f2d2b',
              fontSize: 12,
              borderRadius: 8,
              bgColor: '#ffffff',
              padding: 6,
              display: 'BYCLICK'
            }
          }));
        this.setData({
          hotSpots: list,
          markerSpots: list.filter((s) => s.lng && s.lat),
          markers,
          cities: cities || [],
          routes: (routes || []).slice(0, 3),
          notes: (notePage && notePage.records) || [],
          notices: Array.isArray(latestNotices) ? latestNotices : [],
          topNotice: Array.isArray(latestNotices) && latestNotices.length ? latestNotices[0] : null,
          loading: false
        });
      })
      .catch(() => this.setData({ loading: false }));
  },

  onMarkerTap(e) {
    const markerId = e.detail.markerId;
    const spot = this.data.markerSpots[markerId];
    if (spot) {
      wx.navigateTo({ url: '/pages/spot/spot?id=' + spot.id });
    }
  },

  goSearch() {
    wx.switchTab({ url: '/pages/explore/explore' });
  },

  goCity(e) {
    const cityId = e.currentTarget.dataset.id;
    // explore 是 tabBar 页，switchTab 不支持带参，用 Storage 传递预选城市
    wx.setStorageSync('pendingCityId', cityId);
    wx.switchTab({ url: '/pages/explore/explore' });
  },

  goRoute(e) {
    wx.navigateTo({ url: '/pages/route-detail/route-detail?id=' + e.currentTarget.dataset.id });
  },

  goNote(e) {
    wx.navigateTo({ url: '/pages/note-detail/note-detail?id=' + e.currentTarget.dataset.id });
  },

  goNoteList() {
    wx.navigateTo({ url: '/pages/note-list/note-list' });
  },

  goTopNotice() {
    const notice = this.data.topNotice;
    if (!notice || !notice.id) return;
    wx.navigateTo({ url: '/pages/notice-detail/notice-detail?id=' + notice.id });
  },

  goQuick(e) {
    wx.navigateTo({ url: e.currentTarget.dataset.url });
  },

  goRouteList() {
    wx.navigateTo({ url: '/pages/route-list/route-list' });
  },

  goRecommend() {
    wx.navigateTo({ url: '/pages/recommend/recommend' });
  }
});
