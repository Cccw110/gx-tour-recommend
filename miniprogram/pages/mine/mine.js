const api = require('../../utils/request');
const auth = require('../../utils/auth');

Page({
  data: {
    isLogin: false,
    user: null,
    stats: {
      favorite: 0,
      checkin: 0,
      history: 0,
      note: 0
    }
  },

  onShow() {
    this.refresh();
  },

  /** 登录状态变化后都需要重新刷新 */
  refresh() {
    const isLogin = auth.isLogin();
    this.setData({
      isLogin,
      user: isLogin ? auth.getUser() : null
    });
    if (isLogin) {
      this.loadMe();
      this.loadStats();
    }
  },

  /** 拉取最新的当前用户信息（积分等） */
  loadMe() {
    return api
      .get('/auth/me', {}, { needAuth: true, silent: true })
      .then((user) => {
        if (!user) return;
        auth.updateUser(user);
        this.setData({ user });
      })
      .catch(() => {});
  },

  /** 汇总四格统计 */
  loadStats() {
    return Promise.all([
      api.get('/favorites', {}, { needAuth: true, silent: true }),
      api.get('/checkins', {}, { needAuth: true, silent: true }),
      api.get('/histories', {}, { needAuth: true, silent: true }),
      api.get('/notes', { mine: true, page: 1, size: 1 }, { needAuth: true, silent: true })
    ])
      .then((res) => {
        const favorites = res[0] || [];
        const checkins = res[1] || [];
        const histories = res[2] || [];
        const notePage = res[3] || {};
        this.setData({
          stats: {
            favorite: favorites.length,
            checkin: checkins.length,
            history: histories.length,
            note: notePage.total || 0
          }
        });
      })
      .catch(() => {});
  },

  goLogin() {
    wx.navigateTo({ url: '/pages/login/login' });
  },

  goPage(e) {
    if (!auth.requireLogin()) return;
    wx.navigateTo({ url: e.currentTarget.dataset.url });
  },

  /** 智能推荐按问卷作答，游客也可使用 */
  goRecommend() {
    wx.navigateTo({ url: '/pages/recommend/recommend' });
  },

  /** AI 导游游客也可使用，不做登录拦截 */
  goAiGuide() {
    wx.navigateTo({ url: '/pages/ai-guide/ai-guide' });
  },

  logout() {
    wx.showModal({
      title: '退出登录',
      content: '确定要退出当前账号吗？',
      success: (res) => {
        if (!res.confirm) return;
        auth.clearLogin();
        this.refresh();
        wx.showToast({ title: '已退出登录', icon: 'none' });
      }
    });
  }
});
