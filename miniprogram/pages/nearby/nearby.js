const api = require('../../utils/request');

const FALLBACK = { lng: 108.320004, lat: 22.82402, name: '南宁市中心' };
const RADIUS_OPTIONS = [50, 100, 200, 500];

Page({
  data: {
    loading: true,
    located: false,
    denied: false,
    locationName: '',
    lng: 0,
    lat: 0,
    radius: 100,
    radiusOptions: RADIUS_OPTIONS,
    spots: []
  },

  onLoad() {
    this.locate();
  },

  /** 获取当前定位 */
  locate() {
    wx.getLocation({
      type: 'gcj02',
      success: (res) => {
        this.setData({
          lng: res.longitude,
          lat: res.latitude,
          locationName: '当前位置',
          located: true,
          denied: false
        });
        this.loadNearby();
      },
      fail: () => {
        this.setData({ denied: true, located: false, loading: false });
      }
    });
  },

  /** 使用南宁市中心作为兜底位置 */
  useFallback() {
    this.setData({
      lng: FALLBACK.lng,
      lat: FALLBACK.lat,
      locationName: FALLBACK.name,
      located: true,
      denied: false
    });
    this.loadNearby();
  },

  loadNearby() {
    if (!this.data.lng || !this.data.lat) return;
    this.setData({ loading: true });
    return api
      .get(
        '/spots/nearby',
        {
          lng: this.data.lng,
          lat: this.data.lat,
          radius: this.data.radius,
          limit: 20
        },
        { silent: true }
      )
      .then((list) => {
        this.setData({
          spots: (list || []).map((spot) => ({
            ...spot,
            distanceText: spot.distance == null ? '' : spot.distance + ' km'
          })),
          loading: false
        });
      })
      .catch(() => this.setData({ loading: false }));
  },

  onRadiusTap(e) {
    const radius = Number(e.currentTarget.dataset.value);
    if (this.data.radius === radius) return;
    this.setData({ radius });
    this.loadNearby();
  },

  /** 空状态：自动切换到下一档范围 */
  expandRadius() {
    const options = RADIUS_OPTIONS;
    const index = options.indexOf(this.data.radius);
    this.setData({ radius: options[(index + 1) % options.length] });
    this.loadNearby();
  },

  goSpot(e) {
    wx.navigateTo({ url: '/pages/spot/spot?id=' + e.currentTarget.dataset.id });
  }
});
