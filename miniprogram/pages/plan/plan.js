const api = require('../../utils/request');
const auth = require('../../utils/auth');

Page({
  data: {
    isLogin: false,
    routes: [],
    loading: true
  },

  onShow() {
    this.refresh();
  },

  refresh() {
    const isLogin = auth.isLogin();
    this.setData({ isLogin });
    if (!isLogin) {
      this.setData({ routes: [], loading: false });
      return Promise.resolve();
    }
    this.setData({ loading: true });
    return api
      .get('/routes/mine', {}, { needAuth: true, silent: true })
      .then((routes) => {
        this.setData({ routes: routes || [], loading: false });
      })
      .catch(() => {
        this.setData({ routes: [], loading: false });
      });
  },

  goLogin() {
    auth.toLogin();
  },

  goCreate() {
    if (!auth.requireLogin()) return;
    wx.navigateTo({ url: '/pages/route-edit/route-edit' });
  },

  goDetail(e) {
    wx.navigateTo({
      url: '/pages/route-detail/route-detail?id=' + e.currentTarget.dataset.id + '&mine=1'
    });
  },

  goRouteList() {
    wx.navigateTo({ url: '/pages/route-list/route-list' });
  }
});
