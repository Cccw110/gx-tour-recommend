const api = require('../../utils/request');
const auth = require('../../utils/auth');
const util = require('../../utils/util');

Page({
  data: {
    loading: true,
    list: []
  },

  onLoad() {
    auth.requireLogin();
  },

  onShow() {
    if (auth.isLogin()) {
      this.loadList();
    }
  },

  loadList() {
    this.setData({ loading: true });
    return api
      .get('/checkins', {}, { needAuth: true, silent: true })
      .then((list) => {
        const records = (list || []).map((item) => ({
          ...item,
          timeText: util.relativeTime(item.createdAt)
        }));
        this.setData({ list: records, loading: false });
      })
      .catch(() => this.setData({ loading: false }));
  },

  goSpot(e) {
    wx.navigateTo({ url: '/pages/spot/spot?id=' + e.currentTarget.dataset.id });
  },

  goExplore() {
    wx.switchTab({ url: '/pages/explore/explore' });
  }
});
