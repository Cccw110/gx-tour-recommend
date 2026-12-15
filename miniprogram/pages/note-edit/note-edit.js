const api = require('../../utils/request');
const auth = require('../../utils/auth');

Page({
  data: {
    title: '',
    content: '',
    spotId: 0,
    spotName: '',
    coverUrl: '',
    images: [{ key: 1, url: '' }],
    seq: 1,
    showPicker: false,
    loadingSpots: false,
    spots: [],
    filtered: [],
    keyword: '',
    submitting: false
  },

  onLoad() {
    if (!auth.requireLogin()) return;
  },

  /** 拦截面板内部点击穿透 */
  noop() {},

  onTitleInput(e) {
    this.setData({ title: e.detail.value });
  },

  onContentInput(e) {
    this.setData({ content: e.detail.value });
  },

  /** ===== 配图 URL ===== */
  onImageInput(e) {
    const index = Number(e.currentTarget.dataset.index);
    const images = this.data.images.slice();
    images[index] = Object.assign({}, images[index], { url: e.detail.value });
    this.setData({ images });
  },

  addImage() {
    if (this.data.images.length >= 3) {
      wx.showToast({ title: '最多添加 3 张图片', icon: 'none' });
      return;
    }
    const seq = this.data.seq + 1;
    this.setData({ seq, images: this.data.images.concat({ key: seq, url: '' }) });
  },

  removeImage(e) {
    const index = Number(e.currentTarget.dataset.index);
    const images = this.data.images.slice();
    images.splice(index, 1);
    this.setData({ images: images.length ? images : [{ key: this.data.seq, url: '' }] });
  },

  /** ===== 关联景点选择 ===== */
  openPicker() {
    this.setData({ showPicker: true });
    if (!this.data.spots.length) {
      this.loadSpots();
    }
  },

  closePicker() {
    this.setData({ showPicker: false });
  },

  loadSpots() {
    this.setData({ loadingSpots: true });
    return api
      .get('/spots', { page: 1, size: 60 }, { silent: true })
      .then((res) => {
        const spots = (res && res.records) || [];
        this.setData({ spots, filtered: this.filterSpots(spots, this.data.keyword), loadingSpots: false });
      })
      .catch(() => this.setData({ loadingSpots: false }));
  },

  filterSpots(spots, keyword) {
    const kw = (keyword || '').trim().toLowerCase();
    if (!kw) return spots;
    return spots.filter((s) => {
      const name = (s.name || '').toLowerCase();
      const city = (s.cityName || '').toLowerCase();
      return name.indexOf(kw) >= 0 || city.indexOf(kw) >= 0;
    });
  },

  onKeywordInput(e) {
    const keyword = e.detail.value;
    this.setData({ keyword, filtered: this.filterSpots(this.data.spots, keyword) });
  },

  chooseSpot(e) {
    const id = Number(e.currentTarget.dataset.id);
    const spot = this.data.spots.filter((s) => s.id === id)[0];
    if (!spot) return;
    const seq = this.data.seq + 1;
    this.setData({
      seq,
      spotId: spot.id,
      spotName: spot.name,
      coverUrl: spot.coverUrl || '',
      images: [{ key: seq, url: spot.coverUrl || '' }],
      showPicker: false
    });
  },

  clearSpot() {
    this.setData({ spotId: 0, spotName: '', coverUrl: '' });
  },

  /** ===== 提交 ===== */
  submit() {
    if (this.data.submitting) return;
    const title = (this.data.title || '').trim();
    if (!title) {
      wx.showToast({ title: '请填写标题', icon: 'none' });
      return;
    }
    if (!auth.requireLogin()) return;

    const images = this.data.images.map((it) => ((it && it.url) || '').trim()).filter(Boolean);
    const coverUrl = this.data.coverUrl || images[0] || '';
    const body = {
      title,
      content: (this.data.content || '').trim(),
      spotId: this.data.spotId || null,
      coverUrl,
      images
    };

    this.setData({ submitting: true });
    api
      .post('/notes', body, { needAuth: true })
      .then(() => {
        this.setData({ submitting: false });
        wx.showToast({ title: '发布成功', icon: 'success' });
        setTimeout(() => wx.navigateBack(), 700);
      })
      .catch(() => this.setData({ submitting: false }));
  }
});
