const api = require('../../utils/request');
const auth = require('../../utils/auth');

const WEEKDAYS = ['日', '一', '二', '三', '四', '五', '六'];

function pad(n) {
  return n < 10 ? '0' + n : '' + n;
}

Page({
  data: {
    loading: true,
    signing: false,
    signedToday: false,
    continuousDays: 0,
    totalPoints: 0,
    monthDays: 0,
    monthLabel: '',
    weekdays: WEEKDAYS,
    calendar: []
  },

  onLoad() {
    auth.requireLogin();
  },

  onShow() {
    if (auth.isLogin()) {
      this.loadStatus();
    } else {
      this.setData({ loading: false });
    }
  },

  loadStatus() {
    this.setData({ loading: true });
    return api
      .get('/signins/status', {}, { needAuth: true, silent: true })
      .then((status) => {
        this.setData({
          signedToday: !!status.signedToday,
          continuousDays: status.continuousDays || 0,
          totalPoints: status.totalPoints || 0,
          monthDays: status.monthDays || 0,
          loading: false
        });
        this.buildCalendar(status.days || []);
      })
      .catch(() => this.setData({ loading: false }));
  },

  /** 生成当月签到点阵 */
  buildCalendar(days) {
    const now = new Date();
    const year = now.getFullYear();
    const month = now.getMonth();
    const signed = {};
    (days || []).forEach((d) => {
      signed[d] = true;
    });
    const firstWeekday = new Date(year, month, 1).getDay();
    const total = new Date(year, month + 1, 0).getDate();
    const cells = [];
    for (let i = 0; i < firstWeekday; i++) {
      cells.push({ key: 'e' + i, empty: true });
    }
    for (let d = 1; d <= total; d++) {
      const key = `${year}-${pad(month + 1)}-${pad(d)}`;
      cells.push({
        key,
        day: d,
        signed: !!signed[key],
        today: d === now.getDate()
      });
    }
    this.setData({
      calendar: cells,
      monthLabel: `${year} 年 ${month + 1} 月`
    });
  },

  sign() {
    if (!auth.requireLogin()) return;
    if (this.data.signing || this.data.signedToday) return;
    this.setData({ signing: true });
    api
      .post('/signins', {}, { needAuth: true })
      .then((res) => {
        wx.showToast({ title: '签到 +' + res.points + ' 积分', icon: 'none' });
        this.setData({ signing: false });
        this.loadStatus();
        const user = auth.getUser();
        if (user) {
          user.points = res.totalPoints;
          auth.updateUser(user);
        }
      })
      .catch(() => this.setData({ signing: false }));
  }
});
