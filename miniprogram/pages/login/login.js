const api = require('../../utils/request');
const auth = require('../../utils/auth');

Page({
  data: {
    mode: 'quick', // quick 微信登录 / account 账号登录 / register 注册
    username: '',
    password: '',
    nickname: '',
    submitting: false,
    logging: false
  },

  /** 切换登录方式 */
  switchMode(e) {
    this.setData({ mode: e.currentTarget.dataset.mode });
  },

  /** 微信一键登录：先 wx.login 拿 code 再换取 token */
  wxLogin() {
    if (this.data.logging) return;
    this.setData({ logging: true });
    wx.login({
      success: (res) => {
        if (!res.code) {
          this.setData({ logging: false });
          wx.showToast({ title: '获取登录凭证失败，请重试', icon: 'none' });
          return;
        }
        api
          .post('/wx/login', { code: res.code })
          .then((data) => this.handleSuccess(data, '登录成功'))
          .catch(() => this.setData({ logging: false }));
      },
      fail: () => {
        this.setData({ logging: false });
        wx.showToast({ title: '微信登录失败，请重试', icon: 'none' });
      }
    });
  },

  onUsernameInput(e) {
    this.setData({ username: e.detail.value });
  },

  onPasswordInput(e) {
    this.setData({ password: e.detail.value });
  },

  onNicknameInput(e) {
    this.setData({ nickname: e.detail.value });
  },

  /** 账号密码登录 / 注册 */
  submitAccount() {
    const { mode, username, password, nickname, submitting } = this.data;
    if (submitting) return;
    const name = (username || '').trim();
    if (!name || !password) {
      wx.showToast({ title: '请输入账号和密码', icon: 'none' });
      return;
    }
    this.setData({ submitting: true });
    const isRegister = mode === 'register';
    const url = isRegister ? '/auth/register' : '/auth/login';
    const payload = isRegister
      ? { username: name, password, nickname: (nickname || '').trim() }
      : { username: name, password };
    api
      .post(url, payload)
      .then((data) => this.handleSuccess(data, isRegister ? '注册成功' : '登录成功'))
      .catch(() => this.setData({ submitting: false }));
  },

  /** 一键填入演示账号 */
  fillDemo(e) {
    const role = e.currentTarget.dataset.role;
    this.setData({
      mode: 'account',
      username: role === 'admin' ? 'admin' : 'demo',
      password: '123456'
    });
  },

  /** 登录成功后保存并返回 */
  handleSuccess(data, tip) {
    auth.saveLogin(data);
    wx.showToast({ title: tip, icon: 'success' });
    setTimeout(() => {
      wx.navigateBack({
        delta: 1,
        fail: () => wx.reLaunch({ url: '/pages/index/index' })
      });
    }, 800);
  }
});
