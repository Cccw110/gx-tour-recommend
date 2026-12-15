const api = require('../../utils/request');
const util = require('../../utils/util');

const TABS = [
  { value: '', label: '全部' },
  { value: 'notice', label: '公告' },
  { value: 'activity', label: '活动' },
  { value: 'traffic', label: '交通' }
];

Page({
  data: {
    tabs: TABS,
    type: '',
    list: [],
    page: 1,
    size: 10,
    total: 0,
    hasMore: true,
    loading: false,
    inited: false
  },

  onLoad() {
    this._seq = 0;
    this.loadNotices(true);
  },

  loadNotices(reset) {
    if (!reset && (this.data.loading || !this.data.hasMore)) return;
    this._seq += 1;
    const seq = this._seq;
    const page = reset ? 1 : this.data.page;
    const params = { page, size: this.data.size };
    if (this.data.type) params.type = this.data.type;

    this.setData({ loading: true });
    return api
      .get('/notices', params, { silent: true })
      .then((res) => {
        if (seq !== this._seq) return;
        const records = ((res && res.records) || []).map((item) => ({
          ...item,
          timeText: util.relativeTime(item.publishAt),
          typeClass: 't-' + (item.type || 'notice')
        }));
        const list = reset ? records : this.data.list.concat(records);
        const total = (res && res.total) || 0;
        this.setData({
          list,
          total,
          page: page + 1,
          hasMore: list.length < total,
          loading: false,
          inited: true
        });
      })
      .catch(() => {
        if (seq !== this._seq) return;
        this.setData({ loading: false, inited: true });
      });
  },

  onTabTap(e) {
    const value = e.currentTarget.dataset.value;
    if (this.data.type === value) return;
    this.setData({ type: value, list: [], page: 1, hasMore: true });
    this.loadNotices(true);
  },

  onReachBottom() {
    this.loadNotices(false);
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/notice-detail/notice-detail?id=' + e.currentTarget.dataset.id });
  }
});
