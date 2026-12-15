const api = require('../../utils/request');
const auth = require('../../utils/auth');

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
      .get('/favorites', {}, { needAuth: true, silent: true })
      .then((list) => this.setData({ list: list || [], loading: false }))
      .catch(() => this.setData({ loading: false }));
  },

  /** 取消收藏（确认后从列表移除） */
  removeFavorite(e) {
    const id = e.currentTarget.dataset.id;
    wx.showModal({
      title: '取消收藏',
      content: '确定要从收藏中移除该景点吗？',
      success: (res) => {
        if (!res.confirm) return;
        api
          .del('/favorites/' + id, {}, { needAuth: true })
          .then(() => {
            this.setData({ list: this.data.list.filter((item) => item.id !== id) });
            wx.showToast({ title: '已取消收藏', icon: 'none' });
          })
          .catch(() => {});
      }
    });
  },

  goExplore() {
    wx.switchTab({ url: '/pages/explore/explore' });
  }
});
