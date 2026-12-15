const api = require('../../utils/request');

Page({
  data: {
    id: 0,
    mine: false,
    route: null,
    dayPlans: [],
    loading: true
  },

  onLoad(options) {
    const id = Number(options.id || 0);
    const mine = options.mine === '1' || options.mine === 1;
    this.setData({ id, mine });
    if (!id) {
      this.setData({ loading: false });
      wx.showToast({ title: '线路不存在', icon: 'none' });
      return;
    }
    this.loadDetail();
  },

  loadDetail() {
    this.setData({ loading: true });
    return api
      .get('/routes/' + this.data.id)
      .then((res) => {
        const data = res || {};
        const dayPlans = (data.dayPlans || []).map((day) => ({
          dayIndex: day.dayIndex,
          items: (day.items || [])
            .slice()
            .sort((a, b) => (a.sort || 0) - (b.sort || 0))
        }));
        this.setData({
          route: data.route || null,
          dayPlans,
          loading: false
        });
      })
      .catch(() => {
        this.setData({ route: null, dayPlans: [], loading: false });
      });
  },

  goSpot(e) {
    wx.navigateTo({ url: '/pages/spot/spot?id=' + e.currentTarget.dataset.id });
  },

  goAiGuide() {
    const route = this.data.route;
    let url = '/pages/ai-guide/ai-guide?routeId=' + this.data.id;
    if (route && route.title) {
      url += '&name=' + encodeURIComponent(route.title);
    }
    wx.navigateTo({ url });
  },

  goEdit() {
    wx.navigateTo({ url: '/pages/route-edit/route-edit?id=' + this.data.id });
  },

  onDelete() {
    wx.showModal({
      title: '删除线路',
      content: '删除后不可恢复，确定要删除这条线路吗？',
      success: (res) => {
        if (!res.confirm) return;
        api
          .del('/routes/' + this.data.id, {}, { needAuth: true })
          .then(() => {
            wx.showToast({ title: '已删除', icon: 'success' });
            setTimeout(() => wx.navigateBack(), 800);
          })
          .catch(() => {});
      }
    });
  }
});
