const TOKEN_KEY = 'gx_token';
const USER_KEY = 'gx_user';

function getToken() {
  return wx.getStorageSync(TOKEN_KEY) || '';
}

function getUser() {
  return wx.getStorageSync(USER_KEY) || null;
}

function saveLogin(data) {
  wx.setStorageSync(TOKEN_KEY, data.token);
  wx.setStorageSync(USER_KEY, data.user);
  const app = getApp();
  if (app && app.globalData) {
    app.globalData.user = data.user;
  }
}

function updateUser(user) {
  wx.setStorageSync(USER_KEY, user);
  const app = getApp();
  if (app && app.globalData) {
    app.globalData.user = user;
  }
}

function clearLogin() {
  wx.removeStorageSync(TOKEN_KEY);
  wx.removeStorageSync(USER_KEY);
  const app = getApp();
  if (app && app.globalData) {
    app.globalData.user = null;
  }
}

function isLogin() {
  return !!getToken();
}

/** 跳转登录页，返回 false 便于 requireLogin 直接 return */
function toLogin() {
  wx.navigateTo({ url: '/pages/login/login' });
  return false;
}

/** 需登录操作前的守卫 */
function requireLogin() {
  if (!isLogin()) {
    return toLogin();
  }
  return true;
}

module.exports = {
  TOKEN_KEY,
  USER_KEY,
  getToken,
  getUser,
  saveLogin,
  updateUser,
  clearLogin,
  isLogin,
  toLogin,
  requireLogin
};
