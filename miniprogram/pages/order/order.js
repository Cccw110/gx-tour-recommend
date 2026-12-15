const api = require('../../utils/request');
const auth = require('../../utils/auth');
const util = require('../../utils/util');

const STATUS_TABS = [
  { value: '', label: '全部' },
  { value: '0', label: '待使用' },
  { value: '1', label: '已使用' },
  { value: '2', label: '已取消' }
];

Page({
  data: {
    statusTabs: STATUS_TABS,
    status: '',
    list: [],
    loading: true
  },

  onLoad() {
    auth.requireLogin();
  },

  onShow() {
    if (auth.isLogin()) {
      this.loadOrders();
    } else {
      this.setData({ loading: false });
    }
  },

  loadOrders() {
    this.setData({ loading: true });
    const params = this.data.status === '' ? {} : { status: Number(this.data.status) };
    return api
      .get('/tickets', params, { needAuth: true, silent: true })
      .then((list) => {
        const records = (list || []).map((item) => ({
          ...item,
          visitText: util.formatDate(item.visitDate),
          createdText: util.relativeTime(item.createdAt),
          statusClass: 's' + item.status
        }));
        this.setData({ list: records, loading: false });
      })
      .catch(() => this.setData({ loading: false }));
  },

  onTabTap(e) {
    const value = e.currentTarget.dataset.value;
    if (this.data.status === value) return;
    this.setData({ status: value });
    this.loadOrders();
  },

  cancelOrder(e) {
    const id = e.currentTarget.dataset.id;
    wx.showModal({
      title: '取消预约',
      content: '确定要取消该门票订单吗？取消后不可恢复。',
      success: (res) => {
        if (!res.confirm) return;
        api
          .post('/tickets/' + id + '/cancel', {}, { needAuth: true })
          .then(() => {
            wx.showToast({ title: '已取消', icon: 'success' });
            this.loadOrders();
          })
          .catch(() => {});
      }
    });
  },

  useOrder(e) {
    const id = e.currentTarget.dataset.id;
    wx.showModal({
      title: '模拟核销',
      content: '演示环境下将订单标记为已使用，是否继续？',
      success: (res) => {
        if (!res.confirm) return;
        api
          .post('/tickets/' + id + '/use', {}, { needAuth: true })
          .then(() => {
            wx.showToast({ title: '核销成功', icon: 'success' });
            this.loadOrders();
          })
          .catch(() => {});
      }
    });
  },

  goSpot(e) {
    wx.navigateTo({ url: '/pages/spot/spot?id=' + e.currentTarget.dataset.id });
  },

  goExplore() {
    wx.switchTab({ url: '/pages/explore/explore' });
  }
});
