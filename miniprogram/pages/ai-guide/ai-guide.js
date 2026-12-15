const api = require('../../utils/request');

let msgSeq = 0;

Page({
  data: {
    spotId: 0,
    routeId: 0,
    spotName: '',
    welcomeTip: '',
    messages: [],
    suggestions: [],
    inputValue: '',
    sending: false,
    scrollInto: ''
  },

  onLoad(options) {
    const spotId = Number(options.id || 0);
    const routeId = Number(options.routeId || 0);
    const spotName = options.name ? decodeURIComponent(options.name) : '';
    this.setData({
      spotId,
      routeId,
      spotName,
      welcomeTip: spotName
        ? (routeId ? '正在为你介绍线路「' + spotName + '」' : '正在为你介绍「' + spotName + '」')
        : '正在为你介绍广西的景点与玩法'
    });
    if (spotName) {
      wx.setNavigationBarTitle({ title: spotName + ' · AI 导游' });
    }
    this.ask('你好', false);
  },

  onInput(e) {
    this.setData({ inputValue: e.detail.value });
  },

  send() {
    const question = (this.data.inputValue || '').trim();
    if (!question || this.data.sending) return;
    this.setData({ inputValue: '' });
    this.ask(question, true);
  },

  onSuggestion(e) {
    if (this.data.sending) return;
    this.ask(e.currentTarget.dataset.text, true);
  },

  /** 提问：isUser 控制是否展示用户气泡 */
  ask(question, isUser) {
    if (isUser) {
      this.push('user', question);
    }
    this.setData({ sending: true });
    const started = Date.now();
    api
      .post(
        '/ai/guide',
        { spotId: this.data.spotId, routeId: this.data.routeId, question },
        { silent: true }
      )
      .then((res) => {
        // 稍作停顿，模拟导游思考过程
        const wait = Math.max(0, 500 - (Date.now() - started));
        setTimeout(() => {
          this.setData({ sending: false, suggestions: (res && res.suggestions) || [] });
          this.push('guide', (res && res.answer) || '这个我暂时答不上来，换个说法再问问我？');
        }, wait);
      })
      .catch((err) => {
        this.setData({ sending: false });
        this.push('guide', (err && err.msg) || '网络连接不太顺畅，请确认后端服务已启动后再试。');
      });
  },

  push(role, text) {
    const messages = this.data.messages.concat({ id: ++msgSeq, role, text });
    this.setData({ messages, scrollInto: 'msg-' + msgSeq });
  },

  onShareAppMessage() {
    const query = this.data.routeId
      ? '?routeId=' + this.data.routeId
      : '?id=' + this.data.spotId;
    return {
      title: this.data.spotName ? this.data.spotName + ' · AI 导游' : '云游广西 · AI 导游',
      path: '/pages/ai-guide/ai-guide' + query
    };
  }
});
