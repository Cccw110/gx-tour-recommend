const api = require('../../utils/request');
const auth = require('../../utils/auth');
const util = require('../../utils/util');

Page({
  data: {
    id: 0,
    loading: true,
    note: null,
    imageList: [],
    liked: false,
    likeCount: 0,
    canDelete: false
  },

  onLoad(options) {
    const id = Number(options.id || 0);
    this.setData({ id });
    this.load();
  },

  /** 获取当前用户（缓存优先，兜底请求 /auth/me） */
  resolveUser() {
    if (!auth.isLogin()) return Promise.resolve(null);
    const cached = auth.getUser();
    if (cached && cached.id) return Promise.resolve(cached);
    return api.get('/auth/me', {}, { needAuth: true, silent: true }).catch(() => null);
  },

  load() {
    if (!this.data.id) {
      this.setData({ loading: false });
      return Promise.resolve();
    }
    this.setData({ loading: true });
    return Promise.all([api.get('/notes/' + this.data.id), this.resolveUser()])
      .then(([note, user]) => {
        const imageList = Array.isArray(note.imageList) && note.imageList.length
          ? note.imageList
          : String(note.images || '')
              .split(',')
              .map((s) => s.trim())
              .filter(Boolean);
        const cover = note.coverUrl || imageList[0] || '';
        this.setData({
          note: Object.assign({}, note, {
            cover,
            timeText: util.relativeTime(note.createdAt),
            viewsText: util.formatCount(note.views)
          }),
          imageList,
          liked: !!note.liked,
          likeCount: note.likeCount || 0,
          canDelete: !!(user && user.id && note.userId && user.id === note.userId),
          loading: false
        });
      })
      .catch(() => this.setData({ loading: false }));
  },

  previewImage(e) {
    const current = e.currentTarget.dataset.src;
    if (!current) return;
    wx.previewImage({ urls: this.data.imageList, current });
  },

  toggleLike() {
    if (!auth.requireLogin()) return;
    api
      .post('/notes/' + this.data.id + '/like', {}, { needAuth: true })
      .then((res) => {
        const liked = !!res.liked;
        this.setData({
          liked,
          likeCount: Math.max(0, this.data.likeCount + (liked ? 1 : -1))
        });
      })
      .catch(() => {});
  },

  removeNote() {
    wx.showModal({
      title: '删除游记',
      content: '删除后不可恢复，确定删除吗？',
      confirmColor: '#ff7a45',
      success: (res) => {
        if (!res.confirm) return;
        api
          .del('/notes/' + this.data.id, {}, { needAuth: true })
          .then(() => {
            wx.showToast({ title: '已删除', icon: 'success' });
            setTimeout(() => wx.navigateBack(), 600);
          })
          .catch(() => {});
      }
    });
  },

  onShareAppMessage() {
    const note = this.data.note || {};
    return {
      title: note.title || '云游广西 · 旅行笔记',
      path: '/pages/note-detail/note-detail?id=' + this.data.id,
      imageUrl: note.cover || ''
    };
  }
});
