const api = require('../../utils/request');
const auth = require('../../utils/auth');
const util = require('../../utils/util');

const PAGE_SIZE = 10;

/** 统一补全列表展示字段 */
function normalizeNote(note) {
  const raw = Array.isArray(note.imageList) && note.imageList.length
    ? note.imageList
    : String(note.images || '')
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
  return Object.assign({}, note, {
    imageList: raw,
    cover: note.coverUrl || raw[0] || '',
    timeText: util.relativeTime(note.createdAt),
    viewsText: util.formatCount(note.views)
  });
}

Page({
  data: {
    list: [],
    page: 1,
    size: PAGE_SIZE,
    total: 0,
    loading: false,
    finished: false,
    mine: false,
    spotId: 0
  },

  onLoad(options) {
    const spotId = Number(options.spotId || 0);
    let mine = options.mine === '1' || options.mine === 1 || options.mine === true;
    if (mine && !auth.requireLogin()) {
      // 未登录时回落为「全部」
      mine = false;
    }
    this.setData({ spotId, mine });
    if (spotId) {
      wx.setNavigationBarTitle({ title: '景点游记' });
    }
    this.reload().then(() => {
      this.inited = true;
    });
  },

  onShow() {
    if (this.inited) {
      this.reload();
    }
  },

  onPullDownRefresh() {
    this.reload().then(() => wx.stopPullDownRefresh());
  },

  onReachBottom() {
    if (this.data.finished || this.data.loading) return;
    this.load(false);
  },

  /** 重新加载第一页 */
  reload() {
    return this.load(true);
  },

  load(reset) {
    if (this.data.loading) return Promise.resolve();
    const page = reset ? 1 : this.data.page + 1;
    const params = { page, size: this.data.size };
    if (this.data.spotId) params.spotId = this.data.spotId;
    if (this.data.mine) params.mine = true;

    this.setData({ loading: true });
    return api
      .get('/notes', params)
      .then((res) => {
        const records = ((res && res.records) || []).map(normalizeNote);
        const list = reset ? records : this.data.list.concat(records);
        const pages = (res && res.pages) || 0;
        this.setData({
          list,
          page,
          total: (res && res.total) || list.length,
          finished: records.length < this.data.size || page >= pages,
          loading: false
        });
      })
      .catch(() => this.setData({ loading: false, finished: true }));
  },

  switchTab(e) {
    const raw = e.currentTarget.dataset.mine;
    const mine = raw === true || raw === 'true';
    if (mine === this.data.mine) return;
    if (mine && !auth.requireLogin()) return;
    this.setData({ mine });
    this.reload();
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/note-detail/note-detail?id=' + e.currentTarget.dataset.id });
  },

  goEdit() {
    wx.navigateTo({ url: '/pages/note-edit/note-edit' });
  }
});
