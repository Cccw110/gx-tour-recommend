const api = require('../../utils/request');
const util = require('../../utils/util');

Page({
  data: {
    id: 0,
    notice: null,
    loading: true
  },

  onLoad(options) {
    const id = Number(options.id || 0);
    this.setData({ id });
    if (!id) {
      this.setData({ loading: false });
      return;
    }
    api
      .get('/notices/' + id, {}, { silent: true })
      .then((notice) => {
        this.setData({
          notice: {
            ...notice,
            publishText: util.formatDate(notice.publishAt, true),
            typeClass: 't-' + (notice.type || 'notice')
          },
          loading: false
        });
      })
      .catch(() => this.setData({ loading: false }));
  },

  goSpot() {
    const notice = this.data.notice;
    if (!notice || !notice.spotId) return;
    wx.navigateTo({ url: '/pages/spot/spot?id=' + notice.spotId });
  },

  goNoticeList() {
    wx.redirectTo({ url: '/pages/notice/notice' });
  }
});
