const { BASE_URL } = require('./config');
const auth = require('./auth');

/**
 * 统一请求封装
 * 后端约定：{ code, msg, data }，code === 200 视为成功
 * @param {Object} options { url, method, data, needAuth, silent }
 */
function request(options = {}) {
  const { url, method = 'GET', data = {}, needAuth = false, silent = false } = options;

  return new Promise((resolve, reject) => {
    if (needAuth && !auth.isLogin()) {
      auth.toLogin();
      reject({ code: 401, msg: '未登录' });
      return;
    }

    const header = { 'Content-Type': 'application/json' };
    const token = auth.getToken();
    if (token) {
      header.Authorization = 'Bearer ' + token;
    }

    wx.request({
      url: BASE_URL + url,
      method,
      data,
      header,
      success(res) {
        const body = res.data || {};
        if (body.code === 200) {
          resolve(body.data);
          return;
        }
        if (body.code === 401) {
          auth.clearLogin();
          if (!silent) {
            wx.showToast({ title: body.msg || '请先登录', icon: 'none' });
          }
          reject(body);
          return;
        }
        if (!silent) {
          wx.showToast({ title: body.msg || '请求失败', icon: 'none' });
        }
        reject(body);
      },
      fail(err) {
        if (!silent) {
          wx.showToast({ title: '网络异常，请确认后端已启动', icon: 'none' });
        }
        reject(err);
      }
    });
  });
}

const get = (url, data, opt) => request(Object.assign({ url, data, method: 'GET' }, opt));
const post = (url, data, opt) => request(Object.assign({ url, data, method: 'POST' }, opt));
const put = (url, data, opt) => request(Object.assign({ url, data, method: 'PUT' }, opt));
const del = (url, data, opt) => request(Object.assign({ url, data, method: 'DELETE' }, opt));

module.exports = { request, get, post, put, del };
