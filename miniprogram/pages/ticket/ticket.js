const api = require('../../utils/request');
const auth = require('../../utils/auth');

function pad(n) {
  return n < 10 ? '0' + n : '' + n;
}

function fmt(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

Page({
  data: {
    id: 0,
    spot: null,
    loading: true,
    minDate: '',
    maxDate: '',
    visitDate: '',
    quantity: 1,
    contactName: '',
    contactPhone: '',
    remark: '',
    totalPrice: 0,
    submitting: false
  },

  onLoad(options) {
    const id = Number(options.id || 0);
    const today = new Date();
    const tomorrow = new Date(today.getTime() + 24 * 60 * 60 * 1000);
    const max = new Date(today.getTime());
    max.setDate(max.getDate() + 90);
    this.setData({
      id,
      minDate: fmt(today),
      maxDate: fmt(max),
      visitDate: fmt(tomorrow)
    });
    auth.requireLogin();
    this.loadSpot();
  },

  loadSpot() {
    api
      .get('/spots/' + this.data.id, {}, { silent: true })
      .then((spot) => {
        this.setData({ spot, loading: false });
        this.calcTotal();
      })
      .catch(() => this.setData({ loading: false }));
  },

  calcTotal() {
    const spot = this.data.spot;
    const price = spot && spot.ticket ? Number(spot.ticket) : 0;
    this.setData({ totalPrice: (price * this.data.quantity).toFixed(2) });
  },

  onDateChange(e) {
    this.setData({ visitDate: e.detail.value });
  },

  minus() {
    if (this.data.quantity <= 1) return;
    this.setData({ quantity: this.data.quantity - 1 });
    this.calcTotal();
  },

  plus() {
    if (this.data.quantity >= 9) {
      wx.showToast({ title: '单笔最多 9 张', icon: 'none' });
      return;
    }
    this.setData({ quantity: this.data.quantity + 1 });
    this.calcTotal();
  },

  onNameInput(e) {
    this.setData({ contactName: e.detail.value });
  },

  onPhoneInput(e) {
    this.setData({ contactPhone: e.detail.value });
  },

  onRemarkInput(e) {
    this.setData({ remark: e.detail.value });
  },

  submit() {
    if (!auth.requireLogin()) return;
    const { id, visitDate, quantity, contactName, contactPhone, remark, submitting } = this.data;
    if (submitting) return;
    if (!contactName.trim()) {
      wx.showToast({ title: '请填写联系人', icon: 'none' });
      return;
    }
    if (!/^1\d{10}$/.test(contactPhone.trim())) {
      wx.showToast({ title: '请填写正确的 11 位手机号', icon: 'none' });
      return;
    }
    this.setData({ submitting: true });
    api
      .post(
        '/tickets',
        {
          spotId: id,
          visitDate,
          quantity,
          contactName: contactName.trim(),
          contactPhone: contactPhone.trim(),
          remark: remark.trim()
        },
        { needAuth: true }
      )
      .then(() => {
        wx.showToast({ title: '预约成功', icon: 'success' });
        setTimeout(() => {
          wx.redirectTo({ url: '/pages/order/order' });
        }, 600);
      })
      .catch(() => this.setData({ submitting: false }));
  }
});
