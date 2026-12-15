const api = require('../../utils/request');

const TABS = [
  { type: 'hot', label: '热门榜' },
  { type: 'favorite', label: '收藏榜' },
  { type: 'checkin', label: '打卡榜' },
  { type: 'rating', label: '口碑榜' }
];

Page({
  data: {
    tabs: TABS,
    type: 'hot',
    label: '热门榜',
    unit: '次浏览',
    list: [],
    loading: true
  },

  onLoad() {
    this.loadRank();
  },

  loadRank() {
    this.setData({ loading: true });
    return api
      .get('/ranks', { type: this.data.type, limit: 20 }, { silent: true })
      .then((res) => {
        const list = (res && res.list) || [];
        this.setData({
          list,
          label: (res && res.label) || '热门榜',
          unit: (res && res.unit) || '',
          loading: false
        });
      })
      .catch(() => this.setData({ loading: false }));
  },

  onTabTap(e) {
    const type = e.currentTarget.dataset.type;
    if (this.data.type === type) return;
    this.setData({ type, list: [] });
    this.loadRank();
  },

  goSpot(e) {
    wx.navigateTo({ url: '/pages/spot/spot?id=' + e.currentTarget.dataset.id });
  }
});
