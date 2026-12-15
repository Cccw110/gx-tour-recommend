const auth = require('./utils/auth');

App({
  globalData: {
    user: null
  },

  onLaunch() {
    this.globalData.user = auth.getUser();
  },

  /** 供页面在登录后同步全局用户 */
  setUser(user) {
    this.globalData.user = user;
  }
});
