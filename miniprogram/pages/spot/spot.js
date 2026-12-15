const api = require('../../utils/request');
const auth = require('../../utils/auth');
const util = require('../../utils/util');

Page({
  data: {
    id: 0,
    loading: true,
    spot: null,
    images: [],
    tags: [],
    marker: [],
    comments: [],
    notes: [],
    favorited: false,
    checkedIn: false,
    showCommentBox: false,
    commentContent: '',
    commentRating: 5,
    submitting: false
  },

  onLoad(options) {
    const id = Number(options.id || 0);
    this.setData({ id });
    this.loadDetail();
    this.recordHistory();
  },

  loadDetail() {
    this.setData({ loading: true });
    return api
      .get('/spots/' + this.data.id)
      .then((spot) => {
        const comments = (spot.comments || []).map((c) => ({
          ...c,
          timeText: util.relativeTime(c.createdAt)
        }));
        this.setData({
          spot,
          images: spot.images && spot.images.length ? spot.images : [spot.coverUrl],
          tags: spot.tags || [],
          marker: spot.lng && spot.lat
            ? [
                {
                  id: 1,
                  latitude: Number(spot.lat),
                  longitude: Number(spot.lng),
                  iconPath: '/images/marker-accent.png',
                  width: 28,
                  height: 28
                }
              ]
            : [],
          favorited: !!spot.favorited,
          checkedIn: !!spot.checkedIn,
          comments,
          loading: false
        });
      })
      .catch(() => this.setData({ loading: false }));
  },

  loadNotes() {
    api
      .get('/notes', { spotId: this.data.id, page: 1, size: 5 }, { silent: true })
      .then((page) => this.setData({ notes: (page && page.records) || [] }))
      .catch(() => {});
  },

  /** 记录浏览足迹（未登录静默跳过） */
  recordHistory() {
    if (!auth.isLogin()) return;
    api.post('/histories/' + this.data.id, {}, { silent: true }).catch(() => {});
  },

  toggleFavorite() {
    if (!auth.requireLogin()) return;
    api
      .post('/favorites/' + this.data.id, {}, { needAuth: true })
      .then((res) => {
        this.setData({ favorited: res.favorited });
        const spot = this.data.spot;
        if (spot) {
          spot.favoriteCount = Math.max(0, (spot.favoriteCount || 0) + (res.favorited ? 1 : -1));
          this.setData({ spot });
        }
      })
      .catch(() => {});
  },

  toggleCheckin() {
    if (!auth.requireLogin()) return;
    if (this.data.checkedIn) {
      api
        .del('/checkins/' + this.data.id, {}, { needAuth: true })
        .then(() => this.setData({ checkedIn: false }))
        .catch(() => {});
      return;
    }
    api
      .post('/checkins/' + this.data.id, { note: '' }, { needAuth: true })
      .then(() => {
        this.setData({ checkedIn: true });
        wx.showToast({ title: '打卡成功', icon: 'success' });
      })
      .catch(() => {});
  },

  goTicket() {
    if (!auth.requireLogin()) return;
    wx.navigateTo({ url: '/pages/ticket/ticket?id=' + this.data.id });
  },

  goAiGuide() {
    const spot = this.data.spot;
    let url = '/pages/ai-guide/ai-guide?id=' + this.data.id;
    if (spot && spot.name) {
      url += '&name=' + encodeURIComponent(spot.name);
    }
    wx.navigateTo({ url });
  },

  openLocation() {
    const spot = this.data.spot;
    if (!spot || !spot.lng || !spot.lat) {
      wx.showToast({ title: '暂无坐标信息', icon: 'none' });
      return;
    }
    wx.openLocation({
      latitude: Number(spot.lat),
      longitude: Number(spot.lng),
      name: spot.name,
      address: spot.address || spot.cityName || '',
      scale: 15
    });
  },

  openCommentBox() {
    if (!auth.requireLogin()) return;
    this.setData({ showCommentBox: true });
  },

  closeCommentBox() {
    this.setData({ showCommentBox: false });
  },

  setRating(e) {
    this.setData({ commentRating: Number(e.currentTarget.dataset.value) });
  },

  onCommentInput(e) {
    this.setData({ commentContent: e.detail.value });
  },

  submitComment() {
    const content = (this.data.commentContent || '').trim();
    if (!content) {
      wx.showToast({ title: '请输入评论内容', icon: 'none' });
      return;
    }
    this.setData({ submitting: true });
    api
      .post(
        '/comments',
        { spotId: this.data.id, content, rating: this.data.commentRating },
        { needAuth: true }
      )
      .then(() => {
        wx.showToast({ title: '评论发布成功', icon: 'success' });
        this.setData({ showCommentBox: false, commentContent: '', commentRating: 5, submitting: false });
        this.loadDetail();
      })
      .catch(() => this.setData({ submitting: false }));
  },

  likeComment(e) {
    if (!auth.requireLogin()) return;
    const id = e.currentTarget.dataset.id;
    api
      .post('/comments/' + id + '/like', {}, { needAuth: true })
      .then((res) => {
        const comments = this.data.comments.map((c) => {
          if (c.id === id) {
            return {
              ...c,
              liked: res.liked,
              likeCount: Math.max(0, (c.likeCount || 0) + (res.liked ? 1 : -1))
            };
          }
          return c;
        });
        this.setData({ comments });
      })
      .catch(() => {});
  },

  goNote(e) {
    wx.navigateTo({ url: '/pages/note-detail/note-detail?id=' + e.currentTarget.dataset.id });
  },

  onShow() {
    if (this.data.spot) {
      this.loadNotes();
    }
  },

  onShareAppMessage() {
    const spot = this.data.spot;
    return {
      title: spot ? spot.name + ' · 云游广西' : '云游广西',
      path: '/pages/spot/spot?id=' + this.data.id,
      imageUrl: spot ? spot.coverUrl : ''
    };
  }
});
