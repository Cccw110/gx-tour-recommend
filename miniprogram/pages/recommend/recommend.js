const api = require('../../utils/request');
const auth = require('../../utils/auth');

const DAY_OPTIONS = [2, 3, 4, 5];
const BUDGET_OPTIONS = [500, 1000, 1500, 2000];
const CROWD_OPTIONS = ['亲子', '情侣', '朋友', '独行', '中老年', '学生'];

Page({
  data: {
    step: 1,
    tags: [],
    cities: [],
    selectedTags: [],
    days: 0,
    budget: 0,
    crowd: '',
    cityId: 0,
    dayOptions: DAY_OPTIONS,
    budgetOptions: BUDGET_OPTIONS,
    crowdOptions: CROWD_OPTIONS,
    routes: [],
    loading: false,
    isLogin: false,
    prefLoaded: false
  },

  onLoad() {
    this.setData({ isLogin: auth.isLogin() });
    this.loadMeta();
    if (auth.isLogin()) {
      this.loadPreference();
    }
  },

  loadMeta() {
    Promise.all([
      api.get('/tags', {}, { silent: true }),
      api.get('/cities', {}, { silent: true })
    ])
      .then(([tags, cities]) => {
        const list = (tags || []).map((t) => ({ id: t.id, name: t.name, selected: false }));
        this.setData({ tags: list, cities: cities || [] });
        this.syncSelectedTags();
      })
      .catch(() => {});
  },

  /** 登录用户回填已保存的偏好 */
  loadPreference() {
    api
      .get('/recommend/preference', {}, { needAuth: true, silent: true })
      .then((pref) => {
        if (!pref) return;
        this.setData({
          days: pref.days || 0,
          budget: pref.budget ? Math.round(Number(pref.budget)) : 0,
          crowd: pref.crowd || '',
          cityId: pref.cityId || 0,
          selectedTags: pref.tags || [],
          prefLoaded: true
        });
        this.syncSelectedTags();
      })
      .catch(() => {});
  },

  syncSelectedTags() {
    const selected = this.data.selectedTags || [];
    const tags = this.data.tags.map((t) => ({
      ...t,
      selected: selected.indexOf(t.name) >= 0
    }));
    this.setData({ tags });
  },

  toggleTag(e) {
    const name = e.currentTarget.dataset.name;
    const selected = this.data.selectedTags.slice();
    const index = selected.indexOf(name);
    if (index >= 0) {
      selected.splice(index, 1);
    } else {
      if (selected.length >= 3) {
        wx.showToast({ title: '最多选择 3 个偏好', icon: 'none' });
        return;
      }
      selected.push(name);
    }
    this.setData({ selectedTags: selected });
    this.syncSelectedTags();
  },

  selectDays(e) {
    const days = Number(e.currentTarget.dataset.value);
    this.setData({ days: this.data.days === days ? 0 : days });
  },

  selectBudget(e) {
    const budget = Number(e.currentTarget.dataset.value);
    this.setData({ budget: this.data.budget === budget ? 0 : budget });
  },

  selectCrowd(e) {
    const crowd = e.currentTarget.dataset.value;
    this.setData({ crowd: this.data.crowd === crowd ? '' : crowd });
  },

  selectCity(e) {
    const cityId = Number(e.currentTarget.dataset.id);
    this.setData({ cityId: this.data.cityId === cityId ? 0 : cityId });
  },

  nextStep() {
    if (this.data.step === 1 && this.data.selectedTags.length === 0) {
      wx.showToast({ title: '请至少选择一个偏好', icon: 'none' });
      return;
    }
    this.setData({ step: this.data.step + 1 });
  },

  prevStep() {
    if (this.data.step > 1) {
      this.setData({ step: this.data.step - 1 });
    }
  },

  recommend() {
    if (this.data.loading) return;
    const params = {};
    if (this.data.selectedTags.length) {
      params.tags = this.data.selectedTags.join(',');
    }
    if (this.data.days) params.days = this.data.days;
    if (this.data.budget) params.budget = this.data.budget;
    if (this.data.crowd) params.crowd = this.data.crowd;
    if (this.data.cityId) params.cityId = this.data.cityId;

    this.setData({ loading: true });
    api
      .get('/recommend/routes', params, { silent: true })
      .then((routes) => {
        const list = (routes || []).map((r) => ({
          ...r,
          budgetText: r.budget ? Math.round(Number(r.budget)) : ''
        }));
        this.setData({ routes: list, loading: false, step: 4 });
        this.savePreference();
      })
      .catch(() => {
        this.setData({ loading: false });
        wx.showToast({ title: '推荐失败，请确认后端已启动', icon: 'none' });
      });
  },

  /** 登录用户自动保存本次偏好，下次进入直接复用 */
  savePreference() {
    if (!auth.isLogin()) return;
    api
      .post(
        '/recommend/preference',
        {
          tags: this.data.selectedTags,
          days: this.data.days || null,
          budget: this.data.budget || null,
          crowd: this.data.crowd || null,
          cityId: this.data.cityId || null
        },
        { needAuth: true, silent: true }
      )
      .catch(() => {});
  },

  restart() {
    this.setData({ step: 1, routes: [] });
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/route-detail/route-detail?id=' + e.currentTarget.dataset.id });
  },

  goRouteList() {
    wx.navigateTo({ url: '/pages/route-list/route-list' });
  }
});
