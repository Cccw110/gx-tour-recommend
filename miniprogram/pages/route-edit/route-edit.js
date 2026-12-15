const api = require('../../utils/request');
const auth = require('../../utils/auth');

Page({
  data: {
    id: 0,
    title: '',
    intro: '',
    selected: [],
    saving: false,
    showPicker: false,
    pickerKw: '',
    candidates: [],
    allSpots: [],
    spotsLoaded: false,
    spotsLoading: false
  },

  onLoad(options) {
    this._inited = false;
    this._waitLogin = false;
    this._id = Number(options.id || 0);
    this.setData({ id: this._id });

    if (!auth.requireLogin()) {
      this._waitLogin = true;
      return;
    }
    this.initPage();
  },

  onShow() {
    if (this._waitLogin && auth.isLogin()) {
      this._waitLogin = false;
      this.initPage();
    }
  },

  initPage() {
    if (this._inited) return;
    this._inited = true;
    if (this._id) {
      this.loadDetail();
    }
  },

  /** 编辑模式：回填标题/简介/已选景点 */
  loadDetail() {
    return api
      .get('/routes/' + this._id, {}, { needAuth: true })
      .then((res) => {
        const data = res || {};
        const route = data.route || {};
        const items = (data.items || [])
          .slice()
          .sort((a, b) => {
            if ((a.dayIndex || 1) !== (b.dayIndex || 1)) {
              return (a.dayIndex || 1) - (b.dayIndex || 1);
            }
            return (a.sort || 0) - (b.sort || 0);
          });
        const selected = items.map((it) => ({
          spotId: it.spotId,
          spotName: it.spotName,
          spotCover: it.spotCover,
          spotLevel: it.spotLevel,
          cityName: it.cityName,
          dayIndex: Math.max(1, Number(it.dayIndex) || 1),
          note: it.note || ''
        }));
        this.setData({
          title: route.title || '',
          intro: route.intro || '',
          selected
        });
      })
      .catch(() => {});
  },

  onTitleInput(e) {
    this.setData({ title: e.detail.value });
  },

  onIntroInput(e) {
    this.setData({ intro: e.detail.value });
  },

  /** 展开/收起景点选择面板（首次展开时拉取全部景点） */
  openPicker() {
    const showPicker = !this.data.showPicker;
    this.setData({ showPicker });
    if (showPicker && !this.data.spotsLoaded && !this.data.spotsLoading) {
      this.loadSpots();
    }
  },

  loadSpots() {
    this.setData({ spotsLoading: true });
    return api
      .get('/spots', { page: 1, size: 60 }, { silent: true })
      .then((res) => {
        this.setData(
          {
            allSpots: (res && res.records) || [],
            spotsLoaded: true,
            spotsLoading: false
          },
          () => this.refreshCandidates()
        );
      })
      .catch(() => {
        this.setData({ spotsLoading: false });
      });
  },

  onPickerKwInput(e) {
    this.setData({ pickerKw: e.detail.value }, () => this.refreshCandidates());
  },

  /** 候选列表：按关键词过滤，并标记是否已选 */
  refreshCandidates() {
    const kw = (this.data.pickerKw || '').trim().toLowerCase();
    const selectedMap = {};
    this.data.selected.forEach((s) => {
      selectedMap[s.spotId] = true;
    });
    const candidates = this.data.allSpots
      .filter((s) => {
        if (!kw) return true;
        const name = (s.name || '').toLowerCase();
        const city = (s.cityName || '').toLowerCase();
        return name.indexOf(kw) >= 0 || city.indexOf(kw) >= 0;
      })
      .map((s) => ({
        id: s.id,
        name: s.name,
        cityName: s.cityName,
        coverUrl: s.coverUrl,
        selected: !!selectedMap[s.id]
      }));
    this.setData({ candidates });
  },

  /** 点击候选景点：未选则加入，已选则移除 */
  toggleSpot(e) {
    const id = Number(e.currentTarget.dataset.id);
    const selected = this.data.selected.slice();
    const index = selected.findIndex((s) => s.spotId === id);

    if (index >= 0) {
      selected.splice(index, 1);
    } else {
      const spot = this.data.allSpots.find((s) => s.id === id);
      if (!spot) return;
      selected.push({
        spotId: spot.id,
        spotName: spot.name,
        spotCover: spot.coverUrl,
        spotLevel: spot.level,
        cityName: spot.cityName,
        dayIndex: 1,
        note: ''
      });
    }
    this.setData({ selected }, () => this.refreshCandidates());
  },

  /** 第 N 天步进器（最小 1） */
  changeDay(e) {
    const index = Number(e.currentTarget.dataset.index);
    const delta = Number(e.currentTarget.dataset.delta);
    const selected = this.data.selected.slice();
    const item = selected[index];
    if (!item) return;
    selected[index] = Object.assign({}, item, {
      dayIndex: Math.max(1, (Number(item.dayIndex) || 1) + delta)
    });
    this.setData({ selected });
  },

  onNoteInput(e) {
    const index = Number(e.currentTarget.dataset.index);
    const selected = this.data.selected.slice();
    const item = selected[index];
    if (!item) return;
    selected[index] = Object.assign({}, item, { note: e.detail.value });
    this.setData({ selected });
  },

  removeSpot(e) {
    const index = Number(e.currentTarget.dataset.index);
    const selected = this.data.selected.slice();
    selected.splice(index, 1);
    this.setData({ selected }, () => this.refreshCandidates());
  },

  onSave() {
    const title = (this.data.title || '').trim();
    if (!title) {
      wx.showToast({ title: '请输入行程标题', icon: 'none' });
      return;
    }
    if (!this.data.selected.length) {
      wx.showToast({ title: '请至少添加一个景点', icon: 'none' });
      return;
    }
    if (this.data.saving) return;

    const items = this.data.selected.map((it, index) => ({
      spotId: it.spotId,
      dayIndex: Math.max(1, Number(it.dayIndex) || 1),
      sort: index,
      note: it.note || ''
    }));
    const days = items.reduce((max, it) => Math.max(max, it.dayIndex), 1);
    const payload = {
      title,
      days,
      intro: (this.data.intro || '').trim(),
      items
    };

    this.setData({ saving: true });
    const req = this.data.id
      ? api.put('/routes/' + this.data.id, payload, { needAuth: true })
      : api.post('/routes', payload, { needAuth: true });

    req
      .then(() => {
        wx.showToast({ title: this.data.id ? '保存成功' : '创建成功', icon: 'success' });
        setTimeout(() => wx.navigateBack(), 800);
      })
      .catch(() => {
        this.setData({ saving: false });
      });
  }
});
