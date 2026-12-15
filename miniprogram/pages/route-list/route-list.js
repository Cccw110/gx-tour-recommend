const api = require('../../utils/request');

Page({
  data: {
    routes: [],
    loading: true,
    inited: false
  },

  onShow() {
    this.loadRoutes();
  },

  loadRoutes() {
    this.setData({ loading: true });
    return api
      .get('/recommend/routes', {}, { silent: true })
      .then((routes) => {
        const list = (routes || []).map((r) => ({
          ...r,
          budgetText: r.budget ? Math.round(Number(r.budget)) : ''
        }));
        this.setData({ routes: list, loading: false, inited: true });
      })
      .catch(() => {
        this.setData({ loading: false, inited: true });
      });
  },

  goDetail(e) {
    const id = e.currentTarget.dataset.id;
    wx.navigateTo({ url: '/pages/route-detail/route-detail?id=' + id });
  },

  goRecommend() {
    wx.navigateTo({ url: '/pages/recommend/recommend' });
  }
});
