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
      .get('/histories', {}, { needAuth: true, silent: true })
      .then((list) => {
        const records = (list || []).map((item) => ({
          ...item,
          timeText: util.relativeTime(item.viewedAt)
        }));
        this.setData({ list: records, loading: false });
      })
      .catch(() => this.setData({ loading: false }));
  },

  goSpot(e) {
    wx.navigateTo({ url: '/pages/spot/spot?id=' + e.currentTarget.dataset.id });
  },

  /** 清空全部浏览足迹 */
  clearAll() {
    wx.showModal({
      title: '清空足迹',
      content: '确定要清空全部浏览足迹吗？',
      success: (res) => {
        if (!res.confirm) return;
        api
          .del('/histories', {}, { needAuth: true })
          .then(() => {
            this.setData({ list: [] });
            wx.showToast({ title: '已清空足迹', icon: 'none' });
          })
          .catch(() => {});
      }
    });
  },

  goExplore() {
    wx.switchTab({ url: '/pages/explore/explore' });
  }
});
