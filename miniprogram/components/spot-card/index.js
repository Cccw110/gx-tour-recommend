Component({
  options: {
    addGlobalClass: true
  },
  properties: {
    spot: {
      type: Object,
      value: {}
    },
    /** list 横向卡片 / grid 竖版卡片 */
    mode: {
      type: String,
      value: 'list'
    }
  },
  data: {
    ticketText: ''
  },
  observers: {
    spot(val) {
      const ticket = val && val.ticket;
      this.setData({
        ticketText: ticket && Number(ticket) > 0 ? '¥' + Number(ticket) : '免费'
      });
    }
  },
  methods: {
    goDetail() {
      const id = this.data.spot && this.data.spot.id;
      if (!id) return;
      wx.navigateTo({ url: '/pages/spot/spot?id=' + id });
    }
  }
});
