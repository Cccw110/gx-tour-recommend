const api = require('../../utils/request');

const HISTORY_KEY = 'gx_search_history';
const HISTORY_MAX = 10;

const SORTS = [
  { value: 'hot', label: '热门' },
  { value: 'favorite', label: '收藏' },
  { value: 'new', label: '最新' },
  { value: 'ticketAsc', label: '价格升' },
  { value: 'ticketDesc', label: '价格降' }
];

Page({
  data: {
    inputKw: '',
    kw: '',
    cities: [],
    cityId: 0,
    tags: [],
    tagId: 0,
    seasons: [],
    season: '',
    sorts: SORTS,
    sort: 'hot',
    spots: [],
    page: 1,
    size: 10,
    total: 0,
    hasMore: true,
    loading: false,
    inited: false,
    history: [],
    showHistory: false
  },

  onLoad(options) {
    this._seq = 0;
    const pending = Number(wx.getStorageSync('pendingCityId') || 0);
    if (pending) wx.removeStorageSync('pendingCityId');
    const history = wx.getStorageSync(HISTORY_KEY);
    this.setData({
      cityId: Number(options.cityId || pending || 0),
      tagId: Number(options.tagId || 0),
      history: Array.isArray(history) ? history : []
    });
    this.loadFilters();
    this.loadSpots(true);
  },

  onShow() {
    // 从首页城市入口 switchTab 进入时，接收 Storage 传递的预选城市
    const pending = Number(wx.getStorageSync('pendingCityId') || 0);
    if (!pending) return;
    wx.removeStorageSync('pendingCityId');
    if (this.data.cityId === pending) return;
    this.setData({ cityId: pending });
    this.applyFilter();
  },

  loadFilters() {
    return Promise.all([
      api.get('/cities', {}, { silent: true }),
      api.get('/tags', {}, { silent: true }),
      api.get('/spots/seasons', {}, { silent: true })
    ])
      .then(([cities, tags, seasons]) => {
        this.setData({
          cities: cities || [],
          tags: tags || [],
          seasons: seasons || []
        });
      })
      .catch(() => {});
  },

  loadSpots(reset) {
    if (!reset && (this.data.loading || !this.data.hasMore)) return;

    this._seq += 1;
    const seq = this._seq;
    const page = reset ? 1 : this.data.page;

    const params = { page, size: this.data.size, sort: this.data.sort };
    if (this.data.kw) params.kw = this.data.kw;
    if (this.data.cityId) params.cityId = this.data.cityId;
    if (this.data.tagId) params.tagId = this.data.tagId;
    if (this.data.season) params.season = this.data.season;

    this.setData({ loading: true });

    return api
      .get('/spots', params, { silent: true })
      .then((res) => {
        if (seq !== this._seq) return;
        const records = (res && res.records) || [];
        const list = reset ? records : this.data.spots.concat(records);
        const total = (res && res.total) || 0;
        this.setData({
          spots: list,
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

  /** 任一筛选条件变化后：重置分页并重新拉取 */
  applyFilter() {
    this.setData({ page: 1, hasMore: true });
    this.loadSpots(true);
  },

  onInput(e) {
    this.setData({ inputKw: e.detail.value });
  },

  onClear() {
    this.setData({ inputKw: '', kw: '' });
    this.applyFilter();
  },

  onFocus() {
    if (!this.data.inputKw && this.data.history.length) {
      this.setData({ showHistory: true });
    }
  },

  /** 延迟隐藏，保证历史项的点击事件先触发 */
  onBlur() {
    setTimeout(() => this.setData({ showHistory: false }), 200);
  },

  onSearch() {
    const kw = (this.data.inputKw || '').trim();
    if (kw) {
      this.saveHistory(kw);
    }
    this.setData({ kw, showHistory: false });
    this.applyFilter();
  },

  /** 写入搜索历史：去重后置顶，最多 10 条 */
  saveHistory(kw) {
    const history = [kw]
      .concat(this.data.history.filter((item) => item !== kw))
      .slice(0, HISTORY_MAX);
    wx.setStorageSync(HISTORY_KEY, history);
    this.setData({ history });
  },

  onHistoryTap(e) {
    const kw = e.currentTarget.dataset.kw;
    this.setData({ inputKw: kw, showHistory: false });
    this.onSearch();
  },

  removeHistory(e) {
    const kw = e.currentTarget.dataset.kw;
    const history = this.data.history.filter((item) => item !== kw);
    wx.setStorageSync(HISTORY_KEY, history);
    this.setData({ history, showHistory: history.length > 0 });
  },

  clearHistory() {
    wx.removeStorageSync(HISTORY_KEY);
    this.setData({ history: [], showHistory: false });
  },

  onCityTap(e) {
    const id = Number(e.currentTarget.dataset.id || 0);
    if (this.data.cityId === id) return;
    this.setData({ cityId: id });
    this.applyFilter();
  },

  onTagTap(e) {
    const id = Number(e.currentTarget.dataset.id || 0);
    if (this.data.tagId === id) return;
    this.setData({ tagId: id });
    this.applyFilter();
  },

  onSeasonTap(e) {
    const value = e.currentTarget.dataset.value || '';
    if (this.data.season === value) return;
    this.setData({ season: value });
    this.applyFilter();
  },

  onSortTap(e) {
    const value = e.currentTarget.dataset.value;
    if (this.data.sort === value) return;
    this.setData({ sort: value });
    this.applyFilter();
  },

  onReachBottom() {
    this.loadSpots(false);
  }
});
