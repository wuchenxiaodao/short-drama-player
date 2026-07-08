// ==================== State ====================
const Store = {
  user: null,
  watchHistory: [],
  favorites: [],
  currentDrama: null,
  clips: [],
  danmakuEnabled: true,
  set(k, v) {
    this[k] = v;
    document.dispatchEvent(new CustomEvent('store:' + k, { detail: this[k] }));
  }
};

const RESOURCE_BASE = window.__RESOURCE_BASE__ || '';

// ==================== API ====================
const API = {
  base: window.__API_BASE__ || '',
  _url(u) { return u.startsWith('/') && this.base ? this.base + u : u; },
  _unwrap(json) {
    if (json && json.code !== undefined && json.data !== undefined) return json.data;
    return json;
  },
  async get(u, timeout = 8000) {
    const ctrl = new AbortController();
    const tid = setTimeout(() => ctrl.abort(), timeout);
    try {
      const r = await fetch(this._url(u), { signal: ctrl.signal });
      if (!r.ok) throw new Error(r.status);
      const json = await r.json();
      return this._unwrap(json);
    } finally { clearTimeout(tid); }
  },
  async post(u, d, timeout = 8000) {
    const ctrl = new AbortController();
    const tid = setTimeout(() => ctrl.abort(), timeout);
    try {
      const r = await fetch(this._url(u), {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(d),
        signal: ctrl.signal
      });
      if (!r.ok) throw new Error(r.status);
      const json = await r.json();
      return this._unwrap(json);
    } finally { clearTimeout(tid); }
  },
  getDramas: () => API.get('/api/drama/recommend'),
  getDrama: (id) => API.get('/api/drama/' + id + '/detail'),
  getEpisodes: (id) => API.get('/api/drama/' + id + '/episodes'),
  getPlayInfo: (epId, dramaId, epNum) => API.get('/api/episode/' + epId + '/playinfo' + (dramaId ? '?dramaId=' + dramaId + '&ep=' + epNum : '')),
  getClips: () => API.get('/api/clips/flow'),
  getRanking: (type) => API.get('/api/drama/ranking' + (type ? '?type=' + type : '')),
  search: (q) => API.get('/api/drama/search?keyword=' + encodeURIComponent(q)),
  getComments: (id) => API.get('/api/comment/drama/' + id),
  postComment: (id, d) => API.post('/api/comment', { dramaId: id, ...d }),
  getInteractions: (id, ep) => API.get('/api/interaction/episode/' + ep),
  voteInteraction: (id, c) => API.post('/api/interaction/answer', { interactionId: id, answer: c }),
  getEggs: () => API.get('/api/eggs/catalog'),
  triggerEgg: (id) => API.post('/api/interaction/answer', { interactionId: id, answer: 'EGG' }),
  getAIStory: (id) => API.get('/api/drama/' + id + '/ai-story'),
  generateAIStory: (id, p) => API.post('/api/drama/' + id + '/ai-story', { prompt: p }),
  getCategories: () => API.get('/api/drama/categories'),
  getUserInfo: () => API.get('/api/auth/me'),
  login: (d) => API.post('/api/auth/login', d),
  register: (d) => API.post('/api/auth/register', d),
  getWatchHistory: () => API.get('/api/progress/history'),
  addWatchHistory: (d) => API.post('/api/progress/report', d),
  getFavorites: () => API.get('/api/favorite/list'),
  toggleFavorite: (id) => API.post('/api/favorite/toggle', { dramaId: id }),
  checkAccess: (dramaId, episodeId) => API.get('/api/unlock/check?dramaId=' + dramaId + '&episodeId=' + episodeId),
  unlockEpisode: (episodeId) => API.post('/api/unlock/episode', { episodeId }),
  unlockDrama: (dramaId) => API.post('/api/unlock/drama', { dramaId }),
  unlockByAd: (episodeId) => API.post('/api/unlock/ad', { episodeId }),
  getCoinBalance: () => API.get('/api/coins/balance'),
  dailyReward: () => API.post('/api/coins/daily-reward', {}),
  getVipStatus: () => API.get('/api/vip/status')
};

// ==================== Router ====================
const Router = {
  routes: {},
  current: null,
  register(p, h) { this.routes[p] = h; },
  async navigate(p, params = {}) {
    const c = document.getElementById('page-container');
    c.classList.add('page-exit');
    await new Promise(r => setTimeout(r, 150));
    if (window._heroInterval) { clearInterval(window._heroInterval); window._heroInterval = null; }
    if (window._dmInterval) { clearInterval(window._dmInterval); window._dmInterval = null; }
    if (window._dmAnimFrame) { cancelAnimationFrame(window._dmAnimFrame); window._dmAnimFrame = null; }
    document.querySelectorAll('.clip-slide video').forEach(v => { v.pause(); v.removeAttribute('src'); v.load(); });
    document.getElementById('bottom-nav').style.display = '';
    document.querySelectorAll('.nav-item').forEach(i => i.classList.toggle('active', i.dataset.route === p));
    c.innerHTML = '';
    c.classList.remove('page-exit');
    c.classList.add('page-enter');
    const h = this.routes[p];
    if (h) await h(c, params);
    c.classList.remove('page-enter');
    requestAnimationFrame(() => {
      c.querySelectorAll('.drama-card, .fav-card, .history-item, .search-result-item, .rank-item').forEach((el, i) => {
        el.style.opacity = '0';
        el.style.animation = 'cardIn 0.4s cubic-bezier(0,0,0.2,1) ' + (i * 0.03) + 's forwards';
      });
    });
    this.current = p;
    window.scrollTo(0, 0);
  },
  init() {
    document.querySelectorAll('.nav-item').forEach(i => i.addEventListener('click', () => this.navigate(i.dataset.route)));
    this.navigate('/');
  }
};

// ==================== Utils ====================
const Utils = {
  formatDuration(s) {
    if (!s || isNaN(s)) return '0:00';
    const m = Math.floor(s / 60), sec = Math.floor(s % 60);
    return m + ':' + (sec < 10 ? '0' : '') + sec;
  },
  truncate(s, n) { return s?.length > n ? s.slice(0, n) + '...' : s; },
  skeleton(t, c = 3) {
    if (t === 'card') return Array(c).fill('<div class="skeleton-card"><div class="shimmer"></div></div>').join('');
    if (t === 'banner') return '<div class="skeleton-banner"><div class="shimmer"></div></div>';
    return '';
  },
  toast(m, t = 'info') {
    const c = document.getElementById('toast-container'), e = document.createElement('div');
    e.className = 'toast toast-' + t; e.textContent = m; c.appendChild(e);
    setTimeout(() => { e.classList.add('toast-exit'); setTimeout(() => e.remove(), 300); }, 3000);
  },
  resolveUrl(path) {
    if (!path) return 'covers/clean_default.webp';
    if (path.startsWith('http://') || path.startsWith('https://')) return path;
    // 资源路径优先使用 RESOURCE_BASE
    if (path.startsWith('/covers/') || path.startsWith('/videos/')) {
      return RESOURCE_BASE ? RESOURCE_BASE + path : (API.base ? API.base + path : path.substring(1));
    }
    if (API.base) return API.base + path;
    return path.startsWith('/') ? path.substring(1) : path;
  },
};

// ==================== HLS Player ====================
const HlsPlayer = {
  create(videoEl, url) {
    if (!url) return null;
    if (url.endsWith('.m3u8') && typeof Hls !== 'undefined' && Hls.isSupported()) {
      const hls = new Hls({ maxBufferLength: 30, maxMaxBufferLength: 60, startLevel: -1 });
      hls.loadSource(url);
      hls.attachMedia(videoEl);
      videoEl._hls = hls;
      return hls;
    }
    videoEl.src = url;
    return null;
  },
  destroy(videoEl) {
    if (videoEl._hls) {
      videoEl._hls.destroy();
      videoEl._hls = null;
    }
  }
};

// ==================== Preload Manager ====================
const PreloadManager = {
  _cache: new Map(),
  _preloadQueue: [],

  async preload(url) {
    if (!url || this._cache.has(url)) return;
    this._cache.set(url, true);

    if (url.endsWith('.m3u8')) {
      // 预加载 HLS manifest 和前 3 个分片
      try {
        const resp = await fetch(url, { priority: 'low', mode: 'cors' });
        const text = await resp.text();
        const lines = text.split('\n');
        const segments = [];
        for (const line of lines) {
          if (line && !line.startsWith('#')) {
            const segUrl = new URL(line, url).href;
            segments.push(segUrl);
            if (segments.length >= 3) break;
          }
        }
        // 并行预加载前 3 个分片
        segments.forEach(seg => {
          fetch(seg, { priority: 'low', mode: 'cors' }).catch(() => {});
        });
      } catch (e) {}
    } else {
      // 预加载视频元数据
      const v = document.createElement('video');
      v.preload = 'metadata';
      v.src = url;
      setTimeout(() => { v.removeAttribute('src'); v.load(); }, 5000);
    }
  },

  onPlayStart(episodeId, currentIndex, totalEps) {
    // 预加载下一集
    if (currentIndex < totalEps) {
      API.getPlayInfo(episodeId, null, currentIndex + 1).then(pi => {
        const d = pi?.data || pi || {};
        const url = d.hlsUrl ? Utils.resolveUrl(d.hlsUrl) : Utils.resolveUrl(d.videoUrl || '');
        this.preload(url);
      }).catch(() => {});
    }
    // 预加载下下集（低优先级）
    if (currentIndex + 1 < totalEps) {
      setTimeout(() => {
        API.getPlayInfo(episodeId, null, currentIndex + 2).then(pi => {
          const d = pi?.data || pi || {};
          const url = d.hlsUrl ? Utils.resolveUrl(d.hlsUrl) : Utils.resolveUrl(d.videoUrl || '');
          this.preload(url);
        }).catch(() => {});
      }, 2000);
    }
  }
};

// ==================== Unlock Panel ====================
function renderUnlockPanel(dramaId, episodeId, coinPrice, onUnlocked) {
  const panel = document.createElement('div');
  panel.className = 'unlock-panel';
  panel.innerHTML =
    '<div class="unlock-overlay"></div>' +
    '<div class="unlock-sheet">' +
      '<div class="unlock-title">解锁本集</div>' +
      '<div class="unlock-options">' +
        '<button class="unlock-btn coin-btn" data-action="coin">' +
          '<span class="unlock-icon">🪙</span> ' + coinPrice + '金币解锁' +
        '</button>' +
        '<button class="unlock-btn ad-btn" data-action="ad">' +
          '<span class="unlock-icon">📺</span> 看广告免费解锁' +
        '</button>' +
        '<button class="unlock-btn vip-btn" data-action="vip">' +
          '<span class="unlock-icon">👑</span> VIP免费看' +
        '</button>' +
      '</div>' +
      '<button class="unlock-close">取消</button>' +
    '</div>';

  panel.querySelector('.unlock-overlay').onclick = () => panel.remove();
  panel.querySelector('.unlock-close').onclick = () => panel.remove();

  panel.querySelector('.coin-btn').onclick = async () => {
    try {
      await API.unlockEpisode(episodeId);
      panel.remove();
      Utils.toast('解锁成功', 'success');
      onUnlocked();
    } catch (e) { Utils.toast(e.message || '金币不足', 'error'); }
  };

  panel.querySelector('.ad-btn').onclick = async () => {
    const btn = panel.querySelector('.ad-btn');
    btn.textContent = '广告加载中...';
    btn.disabled = true;
    setTimeout(async () => {
      try {
        await API.unlockByAd(episodeId);
        panel.remove();
        Utils.toast('解锁成功', 'success');
        onUnlocked();
      } catch (e) { Utils.toast(e.message || '解锁失败', 'error'); btn.textContent = '📺 看广告免费解锁'; btn.disabled = false; }
    }, 3000);
  };

  panel.querySelector('.vip-btn').onclick = () => {
    panel.remove();
    Router.navigate('/vip');
  };

  document.body.appendChild(panel);
}

// ==================== Pages ====================
function preloadHeroImage(idx, featured) {
  if (featured[idx] && featured[idx].coverUrl) {
    const img = new Image();
    img.src = Utils.resolveUrl(featured[idx].coverUrl || featured[idx].cover);
  }
}
function slideHero(i) {
  document.querySelectorAll('.hero-slide').forEach((s, j) => s.classList.toggle('active', j === i));
  document.querySelectorAll('.hero-dots .dot').forEach((d, j) => d.classList.toggle('active', j === i));
}

async function renderHome(container) {
  container.innerHTML = '<div class="home-page" id="home-page">' +
    '<div class="pull-refresh" id="pull-refresh"><div class="pull-refresh-icon">↓</div><div class="pull-refresh-text">下拉刷新</div></div>' +
    '<div class="home-header"><h1 class="home-logo">短剧</h1><div class="home-header-actions"><button class="icon-btn" id="btn-search"><svg viewBox="0 0 24 24" width="22" height="22"><path d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" stroke="currentColor" fill="none" stroke-width="2"/></svg></button></div></div>' +
    '<div class="hero-banner" style="background:var(--bg-tertiary)"><div class="shimmer" style="position:absolute;inset:0"></div></div>' +
    '<section class="content-section"><div class="section-header"><h3>🔥 热门推荐</h3></div><div class="card-scroll">' +
      Array(6).fill('<div class="drama-card" style="opacity:0.5"><div class="card-cover" style="background:var(--bg-tertiary)"><div class="shimmer" style="position:absolute;inset:0"></div></div><div style="padding:6px 0"><div style="width:70%;height:12px;background:var(--bg-tertiary);border-radius:4px;margin-bottom:4px"></div><div style="width:50%;height:10px;background:var(--bg-tertiary);border-radius:4px"></div></div></div>').join('') +
    '</div></section>' +
  '</div>';

  // 下拉刷新逻辑
  let startY = 0, pulling = false, refreshTriggered = false;
  const homePage = document.getElementById('home-page');
  const pullRefresh = document.getElementById('pull-refresh');

  homePage.addEventListener('touchstart', e => {
    if (window.scrollY === 0) {
      startY = e.touches[0].clientY;
      pulling = true;
    }
  }, { passive: true });

  homePage.addEventListener('touchmove', e => {
    if (!pulling) return;
    const dy = e.touches[0].clientY - startY;
    if (dy > 0 && dy < 150) {
      pullRefresh.style.transform = 'translateY(' + (dy - 40) + 'px)';
      pullRefresh.style.opacity = Math.min(1, dy / 80);
      if (dy > 80) {
        pullRefresh.querySelector('.pull-refresh-text').textContent = '松开刷新';
        pullRefresh.querySelector('.pull-refresh-icon').textContent = '↑';
      } else {
        pullRefresh.querySelector('.pull-refresh-text').textContent = '下拉刷新';
        pullRefresh.querySelector('.pull-refresh-icon').textContent = '↓';
      }
    }
  }, { passive: true });

  homePage.addEventListener('touchend', e => {
    if (!pulling) return;
    pulling = false;
    const dy = e.changedTouches[0].clientY - startY;
    if (dy > 80 && !refreshTriggered) {
      refreshTriggered = true;
      pullRefresh.querySelector('.pull-refresh-text').textContent = '刷新中...';
      pullRefresh.querySelector('.pull-refresh-icon').textContent = '⟳';
      pullRefresh.style.transform = 'translateY(0)';
      setTimeout(() => {
        Router.navigate('/');
        Utils.toast('刷新成功', 'success');
      }, 500);
    } else {
      pullRefresh.style.transform = 'translateY(-40px)';
      pullRefresh.style.opacity = '0';
    }
  });

  try {
    const timeout = (p, ms) => Promise.race([p, new Promise((_, r) => setTimeout(() => r(new Error('timeout')), ms))]);
    let dramas = [], categories = [];
    try {
      const [d, c] = await Promise.all([
        timeout(API.getDramas(), 3000),
        timeout(API.getCategories(), 3000)
      ]);
      dramas = d || [];
      categories = c || [];
    } catch (e) {
      try { dramas = await API.getDramas() || []; } catch(e2) { dramas = []; }
      try { categories = await API.getCategories() || []; } catch(e2) { categories = ['悬疑','古装','都市','甜宠']; }
    }
    let featured = dramas.slice(0, 5);
    const trending = dramas.filter(d => (d.views || 0) > 10000);
    const recent = [...dramas].sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0)).slice(0, 8);
    const byCategory = {};
    (categories || []).forEach(cat => {
      byCategory[cat.name] = dramas.filter(d => d.category === cat.name || d.categories?.includes(cat.name)).slice(0, 8);
    });

    if (!dramas.length) {
      container.innerHTML = '<div class="home-page"><div class="home-header"><h1 class="home-logo">短剧</h1><div class="home-header-actions"><button class="icon-btn" id="btn-search"><svg viewBox="0 0 24 24" width="22" height="22"><path d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" stroke="currentColor" fill="none" stroke-width="2"/></svg></button></div></div>' +
        '<div class="empty-state"><div style="font-size:48px;opacity:0.3">🎬</div><p style="margin-top:12px;color:var(--text-muted)">暂无内容，下拉刷新试试</p><button class="btn-primary" style="margin-top:16px" id="btn-reload">刷新</button></div></div>';
      const sb = document.getElementById('btn-search');
      if (sb) sb.addEventListener('click', () => Router.navigate('/search'));
      const rb = document.getElementById('btn-reload');
      if (rb) rb.addEventListener('click', () => Router.navigate('/'));
      return;
    }
    if (!featured.length) featured = dramas.slice(0, 1);

    function dramaCard(d) {
      const coverUrl = Utils.resolveUrl(d.coverUrl || d.cover) || 'covers/clean_default.webp';
      const epCount = d.episodeCount || d.episodes || d.total_episodes || '?';
      const views = d.views || d.viewCount || 0;
      const viewText = views > 10000 ? (views / 10000).toFixed(1) + '万' : (views > 0 ? views + '次播放' : '');
      return '<div class="drama-card" onclick="Router.navigate(\'/play\',{id:' + d.id + '})">' +
        '<div class="card-cover"><img src="' + coverUrl + '" alt="' + d.title + '" loading="lazy" onerror="this.src=\'covers/clean_default.webp\'">' +
        (d.isNew || d.is_hot ? '<span class="badge-new">NEW</span>' : '') +
        '<div class="card-overlay"><span class="card-ep">' + epCount + '集</span>' +
        (d.rating ? '<span class="card-rating">⭐ ' + d.rating + '</span>' : '') +
        '</div></div>' +
        '<h4 class="card-title">' + Utils.truncate(d.title, 20) + '</h4>' +
        '<p class="card-meta">' + (d.category || '') + (viewText ? ' · ' + viewText : '') + '</p></div>';
    }

    container.innerHTML = '<div class="home-page" id="home-page">' +
      '<div class="pull-refresh" id="pull-refresh"><div class="pull-refresh-icon">↓</div><div class="pull-refresh-text">下拉刷新</div></div>' +
      '<div class="home-header"><h1 class="home-logo">短剧</h1><div class="home-header-actions"><button class="icon-btn" id="btn-search"><svg viewBox="0 0 24 24" width="22" height="22"><path d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" stroke="currentColor" fill="none" stroke-width="2"/></svg></button></div></div>' +
      '<div class="hero-banner" id="hero-banner">' + featured.map((d, i) => '<div class="hero-slide ' + (i === 0 ? 'active' : '') + '" data-index="' + i + '"><img src="' + Utils.resolveUrl(d.coverUrl || d.cover) + '" alt="' + d.title + '" loading="lazy"><div class="hero-overlay"><div class="hero-tags">' + (d.tags || []).map(t => '<span class="tag">' + t + '</span>').join('') + '</div><h2 class="hero-title">' + d.title + '</h2><p class="hero-desc">' + Utils.truncate(d.description || d.synopsis || '', 60) + '</p><div class="hero-actions"><button class="btn-primary" onclick="Router.navigate(\'/play\',{id:' + d.id + '})"><svg viewBox="0 0 24 24" width="18" height="18"><path d="M5 3l14 9-14 9V3z" fill="currentColor"/></svg> 立即观看</button><button class="btn-ghost" onclick="API.toggleFavorite(' + d.id + ')"><svg viewBox="0 0 24 24" width="18" height="18"><path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z" stroke="currentColor" fill="none" stroke-width="2"/></svg> 追剧</button></div></div></div>').join('') + '<div class="hero-dots">' + featured.map((_, i) => '<span class="dot ' + (i === 0 ? 'active' : '') + '" onclick="slideHero(' + i + ')"></span>').join('') + '</div></div>' +
      '<section class="content-section"><div class="section-header"><h3>🔥 热门推荐</h3><button class="more-btn" onclick="Router.navigate(\'/explore\')">更多 ›</button></div><div class="card-scroll">' + trending.map(d => dramaCard(d)).join('') + '</div></section>' +
      '<section class="content-section"><div class="section-header"><h3>✨ 最新上线</h3><button class="more-btn" onclick="Router.navigate(\'/explore\')">更多 ›</button></div><div class="card-scroll">' + recent.map(d => dramaCard(d)).join('') + '</div></section>' +
      Object.entries(byCategory).filter(([_, l]) => l.length > 0).map(([cat, list]) => '<section class="content-section"><div class="section-header"><h3>' + cat + '</h3><button class="more-btn" onclick="Router.navigate(\'/explore\',{category:\'' + cat + '\'})">更多 ›</button></div><div class="card-scroll">' + list.map(d => dramaCard(d)).join('') + '</div></section>').join('') +
      '</div>';

    let heroIdx = 0;
    if (window._heroInterval) clearInterval(window._heroInterval);
    window._heroInterval = setInterval(() => { preloadHeroImage((heroIdx + 2) % featured.length, featured); heroIdx = (heroIdx + 1) % featured.length; slideHero(heroIdx); }, 4000);
    setTimeout(() => {
      document.querySelectorAll('.drama-card').forEach((c, i) => {
        c.style.animationDelay = (i * 0.04) + 's';
      });
    }, 100);
    const searchBtn = document.getElementById('btn-search');
    if (searchBtn) searchBtn.addEventListener('click', () => Router.navigate('/search'));
  } catch (e) {
    container.innerHTML = '<div class="home-page"><div class="home-header"><h1 class="home-logo">短剧</h1></div>' +
      '<div class="empty-state" style="padding-top:80px">' +
        '<div style="font-size:56px;opacity:0.2">😵</div>' +
        '<p style="margin-top:16px;font-size:15px;color:var(--text-secondary)">网络不给力，内容加载失败</p>' +
        '<button class="btn-primary" style="margin-top:20px;padding:12px 32px" onclick="Router.navigate(\'/\')">重新加载</button>' +
      '</div></div>';
  }
}

async function renderExplore(container) {
  container.innerHTML = '<div class="explore-page">' +
    '<div class="explore-search" onclick="Router.navigate(\'/search\')">' +
      '<svg viewBox="0 0 24 24" width="18" height="18"><path d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" stroke="currentColor" fill="none" stroke-width="2"/></svg>' +
      '<span>搜索短剧、演员、标签</span>' +
    '</div>' +
    '<div class="category-tabs" id="category-tabs"></div>' +
    '<div class="rank-entry" onclick="Router.navigate(\'/explore\',{rank:1})">' +
      '<div class="rank-entry-icon">🏆</div>' +
      '<div class="rank-entry-text"><h3>排行榜</h3><p>查看热门短剧排名</p></div>' +
      '<svg viewBox="0 0 24 24" width="20" height="20"><path d="M9 6l6 6-6 6" stroke="currentColor" fill="none" stroke-width="2"/></svg>' +
    '</div>' +
    '<div class="waterfall-grid" id="explore-grid">' + Utils.skeleton('card', 6) + '</div>' +
  '</div>';

  try {
    const [dramas, categories] = await Promise.all([
      API.getDramas(),
      API.getCategories()
    ]);
    const dramaList = dramas?.content || dramas?.data || dramas || [];

    // 分类标签
    const catList = categories?.data || categories || ['全部', '悬疑', '古装', '都市', '甜宠'];
    const tabsEl = document.getElementById('category-tabs');
    tabsEl.innerHTML = catList.map((c, i) =>
      '<button class="category-tab ' + (i === 0 ? 'active' : '') + '" data-cat="' + c + '">' + c + '</button>'
    ).join('');

    // 瀑布流渲染
    function renderGrid(list) {
      const gridEl = document.getElementById('explore-grid');
      if (!list.length) { gridEl.innerHTML = '<div class="empty-state"><p>暂无短剧</p></div>'; return; }
      gridEl.innerHTML = list.map((d, i) =>
        '<div class="waterfall-item" onclick="Router.navigate(\'/play\',{id:' + d.id + '})">' +
          '<div class="card-cover"><img src="' + Utils.resolveUrl(d.cover_url || d.coverUrl) + '" loading="lazy">' +
          '<div class="card-overlay"><span class="card-ep">' + (d.total_episodes || d.episodeCount || '?') + '集</span></div></div>' +
          '<h4 class="card-title">' + Utils.truncate(d.title, 20) + '</h4>' +
          '<p class="card-meta">' + (d.category || '') + ' · ⭐' + (d.rating || '9.0') + '</p>' +
        '</div>'
      ).join('');
    }

    renderGrid(dramaList);

    // 分类切换
    tabsEl.addEventListener('click', async e => {
      const btn = e.target.closest('.category-tab');
      if (!btn) return;
      document.querySelectorAll('.category-tab').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      const gridEl = document.getElementById('explore-grid');
      gridEl.innerHTML = Utils.skeleton('card', 6);
      try {
        const cat = btn.dataset.cat;
        if (cat === '全部') { renderGrid(dramaList); return; }
        const resp = await fetch(API._url('/api/drama/category/' + encodeURIComponent(cat) + '?size=20'));
        const json = await resp.json();
        renderGrid(json.data?.content || json.data || []);
      } catch (e) { gridEl.innerHTML = '<div class="empty-state"><p>加载失败</p></div>'; }
    });
  } catch (e) {
    container.innerHTML = '<div class="empty-state"><p>加载失败</p><button class="btn-primary" onclick="Router.navigate(\'/explore\')">重试</button></div>';
  }
}

function fmtCount(n) { if (n >= 10000) return (n / 10000).toFixed(1) + '万'; if (n >= 1000) return (n / 1000).toFixed(1) + 'k'; return n; }

async function renderClips(container) {
  document.getElementById('bottom-nav').style.display = 'none';
  container.innerHTML = '<div class="clips-page"><div class="clips-loader">' + Utils.skeleton('card', 2) + '</div></div>';
  try {
    const clips = await API.getClips();
    if (!clips || !clips.length) { container.innerHTML = '<div class="clips-page"><div class="empty-state"><p>暂无片段</p></div></div>'; return; }
    let curIdx = 0;
    container.innerHTML = '<div class="clips-page" id="clips-container">' + clips.map((c, i) => '<div class="clip-slide ' + (i === 0 ? 'active' : '') + '" data-index="' + i + '"><video class="clip-video" src="' + Utils.resolveUrl(c.videoUrl || c.video_url) + '" preload="' + (i < 3 ? 'auto' : 'none') + '" playsinline webkit-playsinline loop muted poster="' + Utils.resolveUrl(c.coverUrl || c.cover) + '"></video><div class="clip-actions"><div class="clip-action-btn" data-action="like" data-id="' + c.id + '"><svg viewBox="0 0 24 24" width="28" height="28"><path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z" stroke="currentColor" fill="none" stroke-width="2"/></svg><span class="action-count">' + fmtCount(c.likes || 0) + '</span></div><div class="clip-action-btn" data-action="comment"><svg viewBox="0 0 24 24" width="28" height="28"><path d="M21 15a2 2 0 01-2 2H7l-4 4V5a2 2 0 012-2h14a2 2 0 012 2z" stroke="currentColor" fill="none" stroke-width="2"/></svg><span>' + fmtCount(c.comments || 0) + '</span></div><div class="clip-action-btn" data-action="share"><svg viewBox="0 0 24 24" width="28" height="28"><path d="M4 12v8a2 2 0 002 2h12a2 2 0 002-2v-8M16 6l-4-4-4 4M12 2v13" stroke="currentColor" fill="none" stroke-width="2"/></svg><span>分享</span></div><div class="clip-action-btn" data-action="go-drama" data-drama-id="' + (c.dramaId || c.drama_id || '') + '"><svg viewBox="0 0 24 24" width="28" height="28"><path d="M5 3l14 9-14 9V3z" fill="currentColor"/></svg><span>看全剧</span></div></div><div class="clip-info"><h3 class="clip-title">@' + (c.dramaTitle || c.drama_title || '短剧') + '</h3><p class="clip-desc">' + (c.description || c.title || '') + '</p><div class="clip-tags">' + (c.tags || []).map(t => '<span class="tag">#' + t + '</span>').join('') + '</div></div><div class="clip-progress"><div class="clip-progress-bar"></div></div></div>').join('') + '</div>';

    const clipsEl = document.getElementById('clips-container');
    let startY = 0, moving = false, startTime = 0;

    // 滑动惯性检测
    clipsEl.addEventListener('touchstart', e => {
      startY = e.touches[0].clientY;
      startTime = Date.now();
      moving = true;
    }, { passive: true });

    clipsEl.addEventListener('touchend', e => {
      if (!moving) return;
      const dy = startY - e.changedTouches[0].clientY;
      const dt = Date.now() - startTime;
      const velocity = Math.abs(dy) / dt; // 像素/毫秒

      // 快速滑动（速度 > 0.5）或滑动距离 > 80px
      if (velocity > 0.5 || Math.abs(dy) > 80) {
        if (dy > 0 && curIdx < clips.length - 1) switchClip(curIdx + 1);
        else if (dy < 0 && curIdx > 0) switchClip(curIdx - 1);
      }
      moving = false;
    });

    function switchClip(ni) {
      const os = clipsEl.querySelector('.clip-slide[data-index="' + curIdx + '"]');
      const ns = clipsEl.querySelector('.clip-slide[data-index="' + ni + '"]');
      if (!os || !ns) return;

      // 添加过渡动画
      ns.style.transition = 'transform 0.3s cubic-bezier(0.4, 0, 0.2, 1)';
      ns.style.transform = ni > curIdx ? 'translateY(100%)' : 'translateY(-100%)';
      ns.style.display = 'block';

      // 强制重绘
      ns.offsetHeight;

      // 执行动画
      ns.style.transform = 'translateY(0)';
      os.style.transition = 'transform 0.3s cubic-bezier(0.4, 0, 0.2, 1)';
      os.style.transform = ni > curIdx ? 'translateY(-100%)' : 'translateY(100%)';

      // 动画结束后清理
      setTimeout(() => {
        os.classList.remove('active');
        os.style.display = 'none';
        os.style.transition = '';
        os.style.transform = '';
        ns.classList.add('active');
        ns.style.transition = '';
        ns.style.transform = '';
      }, 300);

      curIdx = ni;
      const nv = ns.querySelector('video');
      if (nv) { nv.muted = false; nv.play().catch(() => { nv.muted = true; nv.play(); }); }

      // 预加载相邻视频
      for (let i = 1; i <= 2; i++) {
        const nc = clips[ni + i];
        if (nc) {
          const url = Utils.resolveUrl(nc.videoUrl || nc.video_url || '');
          fetch(url, { method: 'HEAD', priority: 'low' }).catch(() => {});
        }
      }
    }

    clipsEl.addEventListener('click', e => {
      const s = e.target.closest('.clip-slide');
      if (!s || e.target.closest('.clip-actions')) return;
      const v = s.querySelector('video');
      if (v) v.paused ? v.play() : v.pause();
    });

    clipsEl.querySelectorAll('.clip-action-btn').forEach(b => b.addEventListener('click', e => {
      e.stopPropagation();
      const a = b.dataset.action;
      if (a === 'like') {
        b.classList.toggle('liked');
        const p = b.querySelector('svg path');
        if (b.classList.contains('liked')) { p.setAttribute('fill', '#FB7299'); p.setAttribute('stroke', '#FB7299'); }
        else { p.setAttribute('fill', 'none'); p.setAttribute('stroke', 'currentColor'); }
      } else if (a === 'go-drama') {
        const did = b.dataset.dramaId;
        if (did) { document.getElementById('bottom-nav').style.display = ''; Router.navigate('/play', { id: did }); }
      }
    }));

    const fv = clipsEl.querySelector('.clip-slide.active video');
    if (fv) { fv.muted = false; fv.play().catch(() => { fv.muted = true; fv.play(); }); }
  } catch (e) { container.innerHTML = '<div class="clips-page"><div class="empty-state"><p>加载失败</p></div></div>'; }
}

async function renderBookshelf(container) {
  container.innerHTML = '<div class="bookshelf-page">' +
    '<div class="page-tabs" id="shelf-tabs">' +
      '<button class="page-tab active" data-tab="fav">追剧</button>' +
      '<button class="page-tab" data-tab="history">历史</button>' +
    '</div>' +
    '<div id="shelf-content">' + Utils.skeleton('card', 4) + '</div>' +
  '</div>';

  const contentEl = document.getElementById('shelf-content');

  function renderFav(list) {
    if (!list.length) {
      contentEl.innerHTML = '<div class="empty-state"><div class="empty-icon">📺</div><p class="empty-text">还没有追剧</p><button class="btn-primary" onclick="Router.navigate(\'/\')">去首页逛逛</button></div>';
      return;
    }
    contentEl.innerHTML = list.map(d =>
      '<div class="fav-card" onclick="Router.navigate(\'/play\',{id:' + d.id + '})">' +
        '<img class="fav-cover" src="' + Utils.resolveUrl(d.cover_url || d.coverUrl) + '" loading="lazy">' +
        '<div class="fav-info">' +
          '<h4>' + Utils.truncate(d.title, 20) + '</h4>' +
          '<p>' + (d.category || '') + ' · ' + (d.total_episodes || d.episodeCount || '?') + '集</p>' +
        '</div>' +
        '<div class="fav-badge">更新</div>' +
      '</div>'
    ).join('');
  }

  function renderHistory(list) {
    if (!list.length) {
      contentEl.innerHTML = '<div class="empty-state"><div class="empty-icon">📖</div><p class="empty-text">还没有观看记录</p><button class="btn-primary" onclick="Router.navigate(\'/\')">去首页逛逛</button></div>';
      return;
    }
    contentEl.innerHTML = list.map(d => {
      const total = d.total_episodes || d.episodeCount || 1;
      const watched = d.episode_number || 1;
      const pct = Math.min(100, Math.round((watched / total) * 100));
      return '<div class="history-item" onclick="Router.navigate(\'/play\',{id:' + d.drama_id + '})">' +
        '<img class="history-cover" src="' + Utils.resolveUrl(d.cover_url || d.coverUrl) + '" loading="lazy">' +
        '<div class="history-info">' +
          '<h4>' + Utils.truncate(d.drama_title || d.title, 20) + '</h4>' +
          '<p class="history-progress">看到第' + watched + '集 · ' + pct + '%</p>' +
          '<div class="progress-track"><div class="progress-fill" style="width:' + pct + '%"></div></div>' +
        '</div>' +
      '</div>';
    }).join('');
  }

  // 加载数据
  let favData = [], histData = [];
  try {
    const [favResp, histResp] = await Promise.all([API.getFavorites(), API.getWatchHistory()]);
    favData = favResp?.data?.content || favResp?.data || favResp || [];
    histData = histResp?.data || histResp || [];
  } catch (e) {}
  renderFav(favData);

  // Tab 切换
  document.getElementById('shelf-tabs').addEventListener('click', e => {
    const btn = e.target.closest('.page-tab');
    if (!btn) return;
    document.querySelectorAll('#shelf-tabs .page-tab').forEach(b => b.classList.remove('active'));
    btn.classList.add('active');
    if (btn.dataset.tab === 'fav') renderFav(favData);
    else renderHistory(histData);
  });
}

async function renderMe(container) {
  const isLoggedIn = !!localStorage.getItem('auth_token');

  if (!isLoggedIn) {
    container.innerHTML = '<div class="me-page">' +
      '<div class="auth-prompt">' +
        '<div class="auth-prompt-icon">👤</div>' +
        '<h3 class="auth-prompt-title">登录后享受更多精彩</h3>' +
        '<p class="auth-prompt-desc">登录后可同步观看记录、收藏、金币等</p>' +
        '<div class="auth-prompt-actions">' +
          '<button class="btn-primary" onclick="Router.navigate(\'/login\')">登录</button>' +
          '<button class="btn-ghost" onclick="Router.navigate(\'/register\')">注册</button>' +
        '</div>' +
      '</div>' +
    '</div>';
    return;
  }

  container.innerHTML = '<div class="me-page">' +
    '<div class="profile-card">' +
      '<img class="profile-avatar" src="' + Utils.resolveUrl('/covers/clean_default.webp') + '" alt="头像">' +
      '<div class="profile-info">' +
        '<h3 class="profile-name">短剧用户</h3>' +
        '<span class="profile-badge" id="vip-badge">普通用户</span>' +
      '</div>' +
    '</div>' +
    '<div class="coin-card" id="coin-card">' +
      '<div class="coin-left">' +
        '<div class="coin-label">🪙 我的金币</div>' +
        '<div class="coin-value" id="coin-value">--</div>' +
      '</div>' +
      '<button class="btn-checkin" id="btn-checkin">每日签到</button>' +
    '</div>' +
    '<div class="vip-card" id="vip-card" onclick="Router.navigate(\'/vip\')">' +
      '<div class="vip-card-left">' +
        '<div class="vip-card-icon">👑</div>' +
        '<div class="vip-card-info">' +
          '<div class="vip-card-title" id="vip-card-title">开通VIP</div>' +
          '<div class="vip-card-desc" id="vip-card-desc">VIP免费看全部剧集</div>' +
        '</div>' +
      '</div>' +
      '<svg viewBox="0 0 24 24" width="20" height="20"><path d="M9 6l6 6-6 6" stroke="#999" fill="none" stroke-width="2"/></svg>' +
    '</div>' +
    '<div class="stats-row" id="stats-row">' +
      '<div class="stat-item"><span class="stat-num" id="stat-watch">0</span><span class="stat-label">观看</span></div>' +
      '<div class="stat-item"><span class="stat-num" id="stat-fav">0</span><span class="stat-label">追剧</span></div>' +
      '<div class="stat-item"><span class="stat-num" id="stat-collect">0</span><span class="stat-label">收藏</span></div>' +
    '</div>' +
    '<div class="menu-list">' +
      '<div class="menu-item" onclick="Router.navigate(\'/bookshelf\')">' +
        '<svg viewBox="0 0 24 24" width="20" height="20"><path d="M12 8v4l3 3" stroke="currentColor" fill="none" stroke-width="2"/><circle cx="12" cy="12" r="10" stroke="currentColor" fill="none" stroke-width="2"/></svg>' +
        '<span>观看历史</span><svg viewBox="0 0 24 24" width="16" height="16"><path d="M9 6l6 6-6 6" stroke="#666" fill="none" stroke-width="2"/></svg>' +
      '</div>' +
      '<div class="menu-item" onclick="Router.navigate(\'/bookshelf\')">' +
        '<svg viewBox="0 0 24 24" width="20" height="20"><path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z" stroke="currentColor" fill="none" stroke-width="2"/></svg>' +
        '<span>我的收藏</span><svg viewBox="0 0 24 24" width="16" height="16"><path d="M9 6l6 6-6 6" stroke="#666" fill="none" stroke-width="2"/></svg>' +
      '</div>' +
      '<div class="menu-item" onclick="Utils.toast(\'开发中\')">' +
        '<svg viewBox="0 0 24 24" width="20" height="20"><path d="M12.22 2h-.44a2 2 0 00-2 2v.18a2 2 0 01-1 1.73l-.43.25a2 2 0 01-2 0l-.15-.08a2 2 0 00-2.73.73l-.22.38a2 2 0 00.73 2.73l.15.1a2 2 0 011 1.72v.51a2 2 0 01-1 1.74l-.15.09a2 2 0 00-.73 2.73l.22.38a2 2 0 002.73.73l.15-.08a2 2 0 012 0l.43.25a2 2 0 011 1.73V20a2 2 0 002 2h.44a2 2 0 002-2v-.18a2 2 0 011-1.73l.43-.25a2 2 0 012 0l.15.08a2 2 0 002.73-.73l.22-.39a2 2 0 00-.73-2.73l-.15-.08a2 2 0 01-1-1.74v-.5a2 2 0 011-1.74l.15-.09a2 2 0 00.73-2.73l-.22-.38a2 2 0 00-2.73-.73l-.15.08a2 2 0 01-2 0l-.43-.25a2 2 0 01-1-1.73V4a2 2 0 00-2-2z" stroke="currentColor" fill="none" stroke-width="2"/><circle cx="12" cy="12" r="3" stroke="currentColor" fill="none" stroke-width="2"/></svg>' +
        '<span>设置</span><svg viewBox="0 0 24 24" width="16" height="16"><path d="M9 6l6 6-6 6" stroke="#666" fill="none" stroke-width="2"/></svg>' +
      '</div>' +
      '<div class="menu-item" onclick="Utils.toast(\'短剧 v1.0.0\')">' +
        '<svg viewBox="0 0 24 24" width="20" height="20"><circle cx="12" cy="12" r="10" stroke="currentColor" fill="none" stroke-width="2"/><path d="M12 16v-4M12 8h.01" stroke="currentColor" fill="none" stroke-width="2"/></svg>' +
        '<span>关于</span><svg viewBox="0 0 24 24" width="16" height="16"><path d="M9 6l6 6-6 6" stroke="#666" fill="none" stroke-width="2"/></svg>' +
      '</div>' +
      '<div class="menu-item" id="btn-logout" style="color:var(--error)">' +
        '<svg viewBox="0 0 24 24" width="20" height="20"><path d="M9 21H5a2 2 0 01-2-2V5a2 2 0 012-2h4M16 17l5-5-5-5M21 12H9" stroke="currentColor" fill="none" stroke-width="2"/></svg>' +
        '<span style="color:var(--error)">退出登录</span>' +
        '<svg viewBox="0 0 24 24" width="16" height="16"><path d="M9 6l6 6-6 6" stroke="#666" fill="none" stroke-width="2"/></svg>' +
      '</div>' +
    '</div>' +
  '</div>';

  document.getElementById('btn-checkin').addEventListener('click', async function() {
    try {
      const resp = await API.dailyReward();
      Utils.toast('签到成功 +' + (resp.data?.amount || resp.amount || 10) + '金币', 'success');
      const bal = await API.getCoinBalance();
      document.getElementById('coin-value').textContent = (bal.data ?? bal ?? 0);
      this.textContent = '已签到';
      this.disabled = true;
      this.style.opacity = '0.5';
    } catch (e) { Utils.toast(e.message || '今日已签到', 'error'); }
  });

  try {
    const [user, hist, fav, coinBal, vipStatus] = await Promise.all([
      API.getUserInfo().catch(() => null),
      API.getWatchHistory().catch(() => null),
      API.getFavorites().catch(() => null),
      API.getCoinBalance().catch(() => null),
      API.getVipStatus().catch(() => null)
    ]);
    if (user) {
      const u = user.data || user;
      const nameEl = container.querySelector('.profile-name');
      const avatarEl = container.querySelector('.profile-avatar');
      if (nameEl && u.nickname) nameEl.textContent = u.nickname;
      if (avatarEl && u.avatar) avatarEl.src = u.avatar;
    }
    const coins = coinBal?.data ?? coinBal ?? 0;
    document.getElementById('coin-value').textContent = coins;
    const vip = vipStatus?.data || vipStatus || {};
    const vipBadge = document.getElementById('vip-badge');
    const vipTitle = document.getElementById('vip-card-title');
    const vipDesc = document.getElementById('vip-card-desc');
    if (vip.isVip || vip.vip) {
      vipBadge.textContent = 'VIP';
      vipBadge.className = 'profile-badge vip-active';
      vipTitle.textContent = 'VIP会员';
      vipDesc.textContent = vip.expireAt ? '到期：' + vip.expireAt.slice(0, 10) : '有效期内';
    }
    const histList = hist?.data || hist || [];
    const favList = fav?.data?.content || fav?.data || fav || [];
    document.getElementById('stat-watch').textContent = histList.length;
    document.getElementById('stat-fav').textContent = favList.length;
    document.getElementById('stat-collect').textContent = favList.length;
  } catch (e) {}
  const logoutBtn = document.getElementById('btn-logout');
  if (logoutBtn) logoutBtn.addEventListener('click', function() {
    localStorage.removeItem('auth_token');
    Utils.toast('已退出登录', 'success');
    Router.navigate('/me');
  });
}

async function renderPlay(container, params) {
  if (window._dmAnimFrame) { cancelAnimationFrame(window._dmAnimFrame); window._dmAnimFrame = null; }
  const dramaId = params.id;
  if(!dramaId){Router.navigate('/');return;}
  document.getElementById('bottom-nav').style.display='none';
  container.innerHTML='<div class="play-page">'+Utils.skeleton('banner')+'</div>';
  try {
    const [drama, episodes] = await Promise.all([API.getDrama(dramaId), API.getEpisodes(dramaId)]);
    const epList = episodes.episodes || episodes || [];
    const curEp = epList[0] || {};

    container.innerHTML = '<div class="play-page"><div class="player-wrapper" id="player-wrapper"><video id="main-player" playsinline webkit-playsinline preload="auto"></video><button class="player-back" onclick="goBackPlay()"><svg viewBox="0 0 24 24" width="24" height="24"><path d="M15 19l-7-7 7-7" stroke="currentColor" fill="none" stroke-width="2"/></svg></button><div class="player-controls" id="player-controls"><div class="progress-bar" id="progress-bar"><div class="progress-buffered"></div><div class="progress-played"></div><div class="progress-thumb"></div></div><div class="controls-row"><button class="ctrl-btn" id="btn-pp"><svg class="ic-play" viewBox="0 0 24 24"><path d="M5 3l14 9-14 9V3z" fill="currentColor"/></svg><svg class="ic-pause" viewBox="0 0 24 24" style="display:none"><path d="M6 4h4v16H6zM14 4h4v16h-4z" fill="currentColor"/></svg></button><span class="time-display"><span id="t-cur">0:00</span> / <span id="t-dur">0:00</span></span><div class="controls-spacer"></div><button class="ctrl-btn" id="btn-dm" title="弹幕"><svg viewBox="0 0 24 24" width="20" height="20"><path d="M2 4h20v2H2zm0 7h14v2H2zm0 7h18v2H2z" fill="currentColor"/></svg></button><button class="ctrl-btn" id="btn-speed" title="倍速">1x</button><button class="ctrl-btn" id="btn-fullscreen" title="全屏"><svg viewBox="0 0 24 24" width="20" height="20"><path d="M3 3h6v2H5v4H3V3zm12 0h6v6h-2V5h-4V3zM3 15h2v4h4v2H3v-6zm16 4h-4v2h6v-6h-2v4z" fill="currentColor"/></svg></button><button class="ctrl-btn" id="btn-eps" title="选集"><svg viewBox="0 0 24 24" width="20" height="20"><path d="M4 6h16v2H4zm0 5h16v2H4zm0 5h16v2H4z" fill="currentColor"/></svg></button></div></div><div class="danmaku-layer" id="danmaku-layer"></div></div><div class="drama-info-section"><h1 class="drama-title">'+drama.title+'</h1><div class="drama-meta"><span class="drama-category">'+(drama.category||'')+'</span><span class="drama-rating">⭐ '+(drama.rating||'9.0')+'</span><span class="drama-views">'+fmtCount(drama.views||0)+'播放</span><span class="drama-eps">'+epList.length+'集</span></div><p class="drama-desc">'+(drama.description||drama.synopsis||'')+'</p></div><div class="recommend-section"><h3>猜你喜欢</h3><div class="card-scroll" id="rec-list"></div></div><div class="episode-panel" id="episode-panel"><div class="panel-header"><h3>选集</h3><button class="panel-close" onclick="toggleEpPanel()">✕</button></div><div class="episode-grid">'+epList.map((ep,i)=>{const locked=ep.isFree===false&&ep.unlocked!==true;return '<button class="ep-btn '+(i===0?'ep-current':'')+(locked?' ep-locked':'')+'" data-ep="'+(i+1)+'" data-src="'+Utils.resolveUrl(ep.videoUrl||ep.video_url||'')+'" data-ep-id="'+(ep.id||i+1)+'" data-free="'+(ep.isFree!==false)+'" data-unlocked="'+(ep.unlocked===true)+'" data-coin-price="'+(ep.coinPrice||0)+'">'+(i+1)+(locked?' 🔒':'')+'</button>'}).join('')+'</div></div></div>';

    const video=document.getElementById('main-player'),ctrl=document.getElementById('player-controls');
    // HLS 初始化：获取第一集的播放信息
    try {
      const playInfo = await API.getPlayInfo(curEp.id || 1, dramaId, 1);
      const pi = playInfo?.data || playInfo || {};
      const playUrl = pi.hlsUrl ? Utils.resolveUrl(pi.hlsUrl) : Utils.resolveUrl(pi.videoUrl || curEp.videoUrl || curEp.video_url || '');
      HlsPlayer.create(video, playUrl);
    } catch(e) {
      HlsPlayer.create(video, Utils.resolveUrl(curEp.videoUrl || curEp.video_url || ''));
    }
    let ctrlTimer;
    function showCtrl(){ctrl.classList.add('visible');clearTimeout(ctrlTimer);ctrlTimer=setTimeout(()=>ctrl.classList.remove('visible'),5000)}
    video.addEventListener('play',()=>{document.querySelector('.ic-play').style.display='none';document.querySelector('.ic-pause').style.display='';PreloadManager.onPlayStart(curEp.id||1,1,epList.length)});
    video.addEventListener('pause',()=>{document.querySelector('.ic-play').style.display='';document.querySelector('.ic-pause').style.display='none'});
    video.addEventListener('waiting',()=>{if(!pw.querySelector('.buffer-indicator')){const buf=document.createElement('div');buf.className='buffer-indicator';buf.innerHTML='<div class="spinner"></div>';pw.appendChild(buf)}});
    video.addEventListener('playing',()=>{const buf=pw.querySelector('.buffer-indicator');if(buf)buf.remove()});
    video.addEventListener('canplay',()=>{const buf=pw.querySelector('.buffer-indicator');if(buf)buf.remove()});
    video.addEventListener('timeupdate',()=>{const p=(video.currentTime/video.duration)*100||0;document.querySelector('.progress-played').style.width=p+'%';document.querySelector('.progress-thumb').style.left=p+'%';document.getElementById('t-cur').textContent=Utils.formatDuration(video.currentTime)});
    video.addEventListener('loadedmetadata',()=>{document.getElementById('t-dur').textContent=Utils.formatDuration(video.duration)});
    video.addEventListener('ended',function(){const epBtns=document.querySelectorAll('.ep-btn');const curIdx=Array.from(epBtns).findIndex(b=>b.classList.contains('ep-current'));if(curIdx>=0&&curIdx<epBtns.length-1){const nextBtn=epBtns[curIdx+1];if(nextBtn.dataset.free==='false'&&nextBtn.dataset.unlocked==='false'){Utils.toast('下一集需要解锁','info')}else{playEp(nextBtn)}}else{Utils.toast('全部播放完毕','success')}});
    let lastReportTime=0;video.addEventListener('timeupdate',function(){if(video.currentTime-lastReportTime>15){lastReportTime=video.currentTime;API.addWatchHistory({dramaId:dramaId,episodeNumber:parseInt(document.querySelector('.ep-btn.ep-current')?.dataset.ep||'1'),position:video.currentTime,duration:video.duration||0}).catch(()=>{})}});
    const progBar=document.getElementById('progress-bar');const progThumb=document.querySelector('.progress-thumb');let isDragging=false;function seekToPos(e){const r=progBar.getBoundingClientRect();const clientX=e.touches?e.touches[0].clientX:e.clientX;const pct=Math.max(0,Math.min(1,(clientX-r.left)/r.width));video.currentTime=pct*video.duration}progBar.addEventListener('mousedown',e=>{isDragging=true;seekToPos(e)});progBar.addEventListener('touchstart',e=>{isDragging=true;seekToPos(e)},{passive:true});document.addEventListener('mousemove',e=>{if(isDragging)seekToPos(e)});document.addEventListener('touchmove',e=>{if(isDragging){e.preventDefault();seekToPos(e)}},{passive:false});document.addEventListener('mouseup',()=>{isDragging=false});document.addEventListener('touchend',()=>{isDragging=false});
    const speeds=[0.5,0.75,1,1.25,1.5,2];let si=2;
    document.getElementById('btn-speed').addEventListener('click',function(){si=(si+1)%speeds.length;video.playbackRate=speeds[si];this.textContent=speeds[si]+'x'});
    document.getElementById('btn-fullscreen').addEventListener('click',function(){const pw=document.getElementById('player-wrapper');if(document.fullscreenElement||document.webkitFullscreenElement){(document.exitFullscreen||document.webkitExitFullscreen).call(document)}else{const req=pw.requestFullscreen||pw.webkitRequestFullscreen;if(req)req.call(pw)}});
    document.getElementById('btn-eps').addEventListener('click',toggleEpPanel);
    // ====== Gesture Controls ======
    const pw = document.getElementById('player-wrapper');
    let gestureStartX = 0, gestureStartY = 0, gestureStartTime = 0;
    let isSeeking = false, isVerticalGesture = false, verticalType = '';
    let lastTap = 0, tapTimeout = null;
    let brightness = 0.5, volume = 0.8;

    const gestureLayer = document.createElement('div');
    gestureLayer.className = 'gesture-overlay';
    gestureLayer.innerHTML = '<div class="gesture-center" id="gesture-feedback"></div>';
    pw.appendChild(gestureLayer);

    function showGestureFB(icon, text) {
      const fb = document.getElementById('gesture-feedback');
      fb.innerHTML = '<span class="gesture-icon">' + icon + '</span><span class="gesture-text">' + text + '</span>';
      gestureLayer.classList.add('active');
      clearTimeout(gestureLayer._hideTimer);
      gestureLayer._hideTimer = setTimeout(() => gestureLayer.classList.remove('active'), 800);
    }

    function showSeekFB(seconds, direction) {
      const existing = pw.querySelector('.seek-feedback');
      if (existing) existing.remove();
      const el = document.createElement('div');
      el.className = 'seek-feedback ' + direction;
      const arrow = direction === 'left' ? '◀◀' : '▶▶';
      el.innerHTML = '<span>' + arrow + ' ' + seconds + '秒</span>';
      pw.appendChild(el);
      setTimeout(() => el.remove(), 600);
    }

    gestureLayer.addEventListener('click', function(e) {
      const now = Date.now();
      if (now - lastTap < 300) {
        clearTimeout(tapTimeout);
        const rect = pw.getBoundingClientRect();
        const x = e.clientX - rect.left;
        const seekSec = 10;
        if (x < rect.width / 3) {
          video.currentTime = Math.max(0, video.currentTime - seekSec);
          showSeekFB(seekSec, 'left');
        } else if (x > rect.width * 2 / 3) {
          video.currentTime = Math.min(video.duration, video.currentTime + seekSec);
          showSeekFB(seekSec, 'right');
        }
        showCtrl();
      } else {
        tapTimeout = setTimeout(() => {
          video.paused ? video.play() : video.pause();
          showCtrl();
        }, 300);
      }
      lastTap = now;
    });

    let sliderEl = null;
    gestureLayer.addEventListener('touchstart', function(e) {
      if (e.touches.length !== 1) return;
      gestureStartX = e.touches[0].clientX;
      gestureStartY = e.touches[0].clientY;
      gestureStartTime = Date.now();
      isSeeking = false; isVerticalGesture = false;
    }, { passive: true });

    gestureLayer.addEventListener('touchmove', function(e) {
      if (e.touches.length !== 1) return;
      const dx = e.touches[0].clientX - gestureStartX;
      const dy = e.touches[0].clientY - gestureStartY;
      const rect = pw.getBoundingClientRect();
      const startX = gestureStartX - rect.left;

      if (!isVerticalGesture && Math.abs(dy) > 30 && Math.abs(dy) > Math.abs(dx)) {
        isVerticalGesture = true;
        verticalType = startX < rect.width / 2 ? 'brightness' : 'volume';
        if (!sliderEl) {
          sliderEl = document.createElement('div');
          sliderEl.className = 'gesture-slider ' + (verticalType === 'brightness' ? 'left' : 'right');
          sliderEl.innerHTML = '<div class="gesture-slider-fill"></div><div class="gesture-slider-icon">' + (verticalType === 'brightness' ? '☀️' : '🔊') + '</div>';
          pw.appendChild(sliderEl);
        }
      }

      if (isVerticalGesture && sliderEl) {
        const maxSlide = 120;
        const pct = Math.max(0, Math.min(1, 0.5 - dy / maxSlide / 2));
        if (verticalType === 'brightness') {
          brightness = pct;
          video.style.filter = 'brightness(' + (0.3 + pct * 0.7) + ')';
        } else {
          volume = pct;
          video.volume = pct;
        }
        sliderEl.querySelector('.gesture-slider-fill').style.height = (pct * 100) + '%';
        showGestureFB(verticalType === 'brightness' ? '☀️' : '🔊', Math.round(pct * 100) + '%');
      }

      if (!isVerticalGesture && Math.abs(dx) > 20) {
        isSeeking = true;
        const seekPct = dx / rect.width;
        const seekTime = seekPct * video.duration;
        const targetTime = Math.max(0, Math.min(video.duration, video.currentTime + seekTime));
        showGestureFB('⏩', Utils.formatDuration(targetTime));
      }
    }, { passive: true });

    gestureLayer.addEventListener('touchend', function(e) {
      if (isSeeking) {
        const dx = e.changedTouches[0].clientX - gestureStartX;
        const rect = pw.getBoundingClientRect();
        const seekTime = (dx / rect.width) * video.duration;
        video.currentTime = Math.max(0, Math.min(video.duration, video.currentTime + seekTime));
      }
      if (sliderEl) { sliderEl.remove(); sliderEl = null; }
      isSeeking = false; isVerticalGesture = false;
      setTimeout(() => gestureLayer.classList.remove('active'), 300);
    });

    const origShowCtrl = showCtrl;
    showCtrl = function() {
      origShowCtrl();
      gestureLayer.style.display = 'block';
    };

    async function playEp(btn){
      const epNum=btn.dataset.ep;
      document.querySelectorAll('.ep-btn').forEach(x=>x.classList.remove('ep-current'));
      btn.classList.add('ep-current');
      HlsPlayer.destroy(video);
      try{
        const pi=await API.getPlayInfo(1,dramaId,epNum);
        const d=pi?.data||pi||{};
        const url=d.hlsUrl?Utils.resolveUrl(d.hlsUrl):Utils.resolveUrl(d.videoUrl||btn.dataset.src||'');
        HlsPlayer.create(video,url);
      }catch(e){
        HlsPlayer.create(video,btn.dataset.src||'');
      }
      video.play();
      toggleEpPanel();
    }
    document.querySelectorAll('.ep-btn').forEach(b=>b.addEventListener('click',async function(){
      if(this.dataset.free==='false'&&this.dataset.unlocked==='false'){
        renderUnlockPanel(dramaId,this.dataset.epId,parseInt(this.dataset.coinPrice||10),()=>{this.dataset.unlocked='true';this.classList.remove('ep-locked');this.textContent=this.dataset.ep;playEp(this)});
        return;
      }
      playEp(this);
    }));
    document.getElementById('btn-dm').addEventListener('click',function(){Store.danmakuEnabled=!Store.danmakuEnabled;this.classList.toggle('active',Store.danmakuEnabled);const canvas=document.getElementById('danmaku-canvas');if(canvas)canvas.style.display=Store.danmakuEnabled?'':'none'});
    const dmTexts=['太精彩了！','啊啊啊好看','男主好帅','下一集！！','泪目了','反转太牛了','神仙剧情','追定了','哭死','好甜好甜'];
    const dmLayer=document.getElementById('danmaku-layer');
    dmLayer.innerHTML='<canvas id="danmaku-canvas" style="width:100%;height:100%"></canvas>';
    const dmCanvas=document.getElementById('danmaku-canvas');
    const dmCtx=dmCanvas.getContext('2d');
    const dmPool=[];const MAX_DM=50;
    function resizeDmCanvas(){dmCanvas.width=dmLayer.clientWidth;dmCanvas.height=dmLayer.clientHeight}
    resizeDmCanvas();window.addEventListener('resize',resizeDmCanvas);
    function addDanmaku(text){
      if(dmPool.length>=MAX_DM)return;
      dmPool.push({text,x:dmCanvas.width,y:Math.random()*dmCanvas.height*0.8,speed:1+Math.random()*2,opacity:0.8+Math.random()*0.2});
    }
    function drawDanmaku(){
      if(!Store.danmakuEnabled){dmCtx.clearRect(0,0,dmCanvas.width,dmCanvas.height);window._dmAnimFrame=requestAnimationFrame(drawDanmaku);return}
      dmCtx.clearRect(0,0,dmCanvas.width,dmCanvas.height);
      for(let i=dmPool.length-1;i>=0;i--){
        const dm=dmPool[i];
        dm.x-=dm.speed;
        dmCtx.font='14px sans-serif';
        dmCtx.fillStyle='rgba(255,255,255,'+dm.opacity+')';
        dmCtx.fillText(dm.text,dm.x,dm.y);
        if(dm.x<-100)dmPool.splice(i,1);
      }
      window._dmAnimFrame=requestAnimationFrame(drawDanmaku);
    }
    drawDanmaku();
    if(window._dmInterval)clearInterval(window._dmInterval);
    window._dmInterval=setInterval(()=>{if(Store.danmakuEnabled&&!video.paused)addDanmaku(dmTexts[Math.floor(Math.random()*dmTexts.length)])},3000);
    const recs=await API.getDramas();document.getElementById('rec-list').innerHTML=recs.filter(d=>d.id!=dramaId).slice(0,6).map(d=>'<div class="drama-card" onclick="Router.navigate(\'/play\',{id:'+d.id+'})"><div class="card-cover"><img src="'+Utils.resolveUrl(d.coverUrl||d.cover)+'" loading="lazy"><div class="card-overlay"><span class="card-ep">'+(d.episodeCount||d.episodes||'?')+'集</span></div></div><h4 class="card-title">'+Utils.truncate(d.title,20)+'</h4></div>').join('');
  } catch(e){container.innerHTML='<div class="play-page"><div class="empty"><div class="empty-icon">😵</div><p class="empty-text">加载失败</p><button class="btn btn-primary" onclick="goBackPlay()">返回</button></div></div>'}
}
function toggleEpPanel(){document.getElementById('episode-panel').classList.toggle('open')}
function goBackPlay(){document.getElementById('bottom-nav').style.display='';Router.navigate('/')}

async function renderSearch(container) {
  container.innerHTML = '<div class="search-page">' +
    '<div class="search-input-wrap">' +
      '<svg viewBox="0 0 24 24" width="18" height="18"><path d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" stroke="currentColor" fill="none" stroke-width="2"/></svg>' +
      '<input type="text" id="search-input" placeholder="搜索短剧名称" autocomplete="off">' +
      '<button class="search-cancel" onclick="Router.navigate(\'/explore\')">取消</button>' +
    '</div>' +
    '<div id="search-hot" class="search-section"><h4>热门搜索</h4><div class="hot-tags" id="hot-tags"></div></div>' +
    '<div id="search-results" class="search-results"></div>' +
  '</div>';

  const input = document.getElementById('search-input');
  const resultsEl = document.getElementById('search-results');
  const hotEl = document.getElementById('search-hot');
  input.focus();

  // 热门搜索标签（用排行榜数据模拟）
  try {
    const ranking = await API.getRanking('hot');
    const list = Array.isArray(ranking) ? ranking : (ranking?.content || ranking?.data || []);
    document.getElementById('hot-tags').innerHTML = list.slice(0, 8).map((d, i) =>
      '<span class="hot-tag" data-q="' + d.title + '">' + d.title + '</span>'
    ).join('');
  } catch (e) {}

  // 热门标签点击
  document.getElementById('hot-tags').addEventListener('click', e => {
    const tag = e.target.closest('.hot-tag');
    if (!tag) return;
    input.value = tag.dataset.q;
    doSearch(tag.dataset.q);
  });

  // debounce 搜索
  let timer;
  input.addEventListener('input', () => {
    clearTimeout(timer);
    const q = input.value.trim();
    if (!q) { resultsEl.innerHTML=''; hotEl.style.display=''; return; }
    hotEl.style.display = 'none';
    timer = setTimeout(() => doSearch(q), 300);
  });

  async function doSearch(q) {
    resultsEl.innerHTML = '<div class="loading-spinner"></div>';
    try {
      const resp = await API.search(q);
      const data = resp?.data || resp;
      const list = data?.content || data || [];
      if (!list.length) {
        resultsEl.innerHTML = '<div class="empty-state"><div class="empty-icon">🔍</div><p class="empty-text">没有找到相关短剧</p></div>';
        return;
      }
      resultsEl.innerHTML = list.map(d =>
        '<div class="search-result-item" onclick="Router.navigate(\'/play\',{id:' + d.id + '})">' +
          '<img class="result-cover" src="' + Utils.resolveUrl(d.cover_url || d.coverUrl) + '" loading="lazy">' +
          '<div class="result-info">' +
            '<h4>' + d.title + '</h4>' +
            '<p class="result-meta">' + (d.category || '') + ' · ' + (d.total_episodes || d.episodeCount || '?') + '集 · ⭐' + (d.rating || '9.0') + '</p>' +
            '<p class="result-desc">' + Utils.truncate(d.description || d.synopsis || '', 40) + '</p>' +
          '</div>' +
        '</div>'
      ).join('');
    } catch (e) { resultsEl.innerHTML = '<div class="empty-state"><p>搜索失败</p></div>'; }
  }
}

async function renderVip(container) {
  container.innerHTML = '<div class="vip-page">' +
    '<div class="vip-header">' +
      '<button class="icon-btn" onclick="Router.navigate(\'/me\')"><svg viewBox="0 0 24 24" width="22" height="22"><path d="M15 19l-7-7 7-7" stroke="currentColor" fill="none" stroke-width="2"/></svg></button>' +
      '<h2>VIP会员</h2><div></div>' +
    '</div>' +
    '<div class="vip-hero">' +
      '<div class="vip-hero-icon">👑</div>' +
      '<h2 class="vip-hero-title">开通VIP，畅享全部剧集</h2>' +
      '<p class="vip-hero-desc">VIP会员可免费观看平台所有短剧</p>' +
    '</div>' +
    '<div class="vip-plans" id="vip-plans"></div>' +
  '</div>';

  try {
    const resp = await API.getVipStatus();
    const plans = resp?.data?.plans || resp?.plans || [
      { id: 1, name: '月度VIP', price: 30, days: 30 },
      { id: 2, name: '季度VIP', price: 78, days: 90 },
      { id: 3, name: '年度VIP', price: 268, days: 365 }
    ];
    document.getElementById('vip-plans').innerHTML = plans.map((p, i) =>
      '<div class="vip-plan' + (i === 1 ? ' vip-plan-recommend' : '') + '" data-plan-id="' + p.id + '">' +
        (i === 1 ? '<div class="vip-plan-tag">推荐</div>' : '') +
        '<div class="vip-plan-name">' + p.name + '</div>' +
        '<div class="vip-plan-price"><span class="vip-price-symbol">¥</span>' + p.price + '</div>' +
        '<div class="vip-plan-days">' + p.days + '天</div>' +
      '</div>'
    ).join('');
    document.querySelectorAll('.vip-plan').forEach(el => el.addEventListener('click', async () => {
      try {
        await API.post('/api/vip/subscribe', { planId: el.dataset.planId });
        Utils.toast('开通成功！', 'success');
        Router.navigate('/me');
      } catch (e) { Utils.toast(e.message || '开通失败', 'error'); }
    }));
  } catch (e) {}
}

// ==================== Login/Register ====================
async function renderLogin(container) {
  container.innerHTML = '<div class="auth-page">' +
    '<div class="auth-header">' +
      '<button class="auth-back" onclick="Router.navigate(\'/me\')"><svg viewBox="0 0 24 24" width="24" height="24"><path d="M15 19l-7-7 7-7" stroke="currentColor" fill="none" stroke-width="2"/></svg></button>' +
      '<h1 class="auth-title">登录</h1>' +
    '</div>' +
    '<div class="auth-form">' +
      '<div class="auth-logo">🎬</div>' +
      '<h2 class="auth-welcome">欢迎回来</h2>' +
      '<p class="auth-subtitle">登录后享受更多精彩内容</p>' +
      '<div class="form-group">' +
        '<input type="tel" id="login-phone" class="form-input" placeholder="请输入手机号" maxlength="11">' +
      '</div>' +
      '<div class="form-group">' +
        '<input type="text" id="login-code" class="form-input" placeholder="请输入验证码" maxlength="6">' +
        '<button class="btn-code" id="btn-send-code">获取验证码</button>' +
      '</div>' +
      '<button class="btn-primary btn-full" id="btn-login">登录</button>' +
      '<div class="auth-links">' +
        '<span>还没有账号？</span><a onclick="Router.navigate(\'/register\')">立即注册</a>' +
      '</div>' +
    '</div>' +
  '</div>';

  // 发送验证码
  document.getElementById('btn-send-code').addEventListener('click', async function() {
    const phone = document.getElementById('login-phone').value.trim();
    if (!phone || phone.length !== 11) { Utils.toast('请输入正确的手机号', 'error'); return; }
    this.disabled = true;
    let countdown = 60;
    this.textContent = countdown + 's';
    const timer = setInterval(() => {
      countdown--;
      this.textContent = countdown + 's';
      if (countdown <= 0) { clearInterval(timer); this.textContent = '获取验证码'; this.disabled = false; }
    }, 1000);
    Utils.toast('验证码已发送', 'success');
  });

  // 登录
  document.getElementById('btn-login').addEventListener('click', async function() {
    const phone = document.getElementById('login-phone').value.trim();
    const code = document.getElementById('login-code').value.trim();
    if (!phone || phone.length !== 11) { Utils.toast('请输入正确的手机号', 'error'); return; }
    if (!code || code.length !== 6) { Utils.toast('请输入验证码', 'error'); return; }
    this.disabled = true;
    this.textContent = '登录中...';
    try {
      const resp = await API.login({ phone, code });
      const token = resp.token || resp.data?.token;
      if (token) {
        localStorage.setItem('auth_token', token);
        Utils.toast('登录成功', 'success');
        Router.navigate('/me');
      } else {
        throw new Error('登录失败');
      }
    } catch (e) {
      Utils.toast(e.message || '登录失败', 'error');
      this.disabled = false;
      this.textContent = '登录';
    }
  });
}

async function renderRegister(container) {
  container.innerHTML = '<div class="auth-page">' +
    '<div class="auth-header">' +
      '<button class="auth-back" onclick="Router.navigate(\'/login\')"><svg viewBox="0 0 24 24" width="24" height="24"><path d="M15 19l-7-7 7-7" stroke="currentColor" fill="none" stroke-width="2"/></svg></button>' +
      '<h1 class="auth-title">注册</h1>' +
    '</div>' +
    '<div class="auth-form">' +
      '<div class="auth-logo">🎬</div>' +
      '<h2 class="auth-welcome">创建账号</h2>' +
      '<p class="auth-subtitle">注册后开启短剧之旅</p>' +
      '<div class="form-group">' +
        '<input type="text" id="reg-nickname" class="form-input" placeholder="请输入昵称" maxlength="20">' +
      '</div>' +
      '<div class="form-group">' +
        '<input type="tel" id="reg-phone" class="form-input" placeholder="请输入手机号" maxlength="11">' +
      '</div>' +
      '<div class="form-group">' +
        '<input type="text" id="reg-code" class="form-input" placeholder="请输入验证码" maxlength="6">' +
        '<button class="btn-code" id="btn-reg-code">获取验证码</button>' +
      '</div>' +
      '<button class="btn-primary btn-full" id="btn-register">注册</button>' +
      '<div class="auth-links">' +
        '<span>已有账号？</span><a onclick="Router.navigate(\'/login\')">立即登录</a>' +
      '</div>' +
    '</div>' +
  '</div>';

  // 发送验证码
  document.getElementById('btn-reg-code').addEventListener('click', async function() {
    const phone = document.getElementById('reg-phone').value.trim();
    if (!phone || phone.length !== 11) { Utils.toast('请输入正确的手机号', 'error'); return; }
    this.disabled = true;
    let countdown = 60;
    this.textContent = countdown + 's';
    const timer = setInterval(() => {
      countdown--;
      this.textContent = countdown + 's';
      if (countdown <= 0) { clearInterval(timer); this.textContent = '获取验证码'; this.disabled = false; }
    }, 1000);
    Utils.toast('验证码已发送', 'success');
  });

  // 注册
  document.getElementById('btn-register').addEventListener('click', async function() {
    const nickname = document.getElementById('reg-nickname').value.trim();
    const phone = document.getElementById('reg-phone').value.trim();
    const code = document.getElementById('reg-code').value.trim();
    if (!nickname) { Utils.toast('请输入昵称', 'error'); return; }
    if (!phone || phone.length !== 11) { Utils.toast('请输入正确的手机号', 'error'); return; }
    if (!code || code.length !== 6) { Utils.toast('请输入验证码', 'error'); return; }
    this.disabled = true;
    this.textContent = '注册中...';
    try {
      const resp = await API.register({ nickname, phone, code });
      const token = resp.token || resp.data?.token;
      if (token) {
        localStorage.setItem('auth_token', token);
        Utils.toast('注册成功', 'success');
        Router.navigate('/me');
      } else {
        throw new Error('注册失败');
      }
    } catch (e) {
      Utils.toast(e.message || '注册失败', 'error');
      this.disabled = false;
      this.textContent = '注册';
    }
  });
}

// ==================== Init ====================
Router.register('/', renderHome);
Router.register('/explore', renderExplore);
Router.register('/clips', renderClips);
Router.register('/bookshelf', renderBookshelf);
Router.register('/me', renderMe);
Router.register('/play', renderPlay);
Router.register('/search', renderSearch);
Router.register('/vip', renderVip);
Router.register('/login', renderLogin);
Router.register('/register', renderRegister);

document.addEventListener('click', function(e) {
  const target = e.target.closest('.drama-card, .fav-card, .history-item, .menu-item, .ep-btn, .btn-primary, .icon-btn, .category-tab');
  if (!target) return;
  const rect = target.getBoundingClientRect();
  const ripple = document.createElement('span');
  ripple.className = 'ripple-effect';
  const size = Math.max(rect.width, rect.height);
  ripple.style.width = ripple.style.height = size + 'px';
  ripple.style.left = (e.clientX - rect.left - size / 2) + 'px';
  ripple.style.top = (e.clientY - rect.top - size / 2) + 'px';
  target.style.position = target.style.position || 'relative';
  target.style.overflow = 'hidden';
  target.appendChild(ripple);
  setTimeout(() => ripple.remove(), 600);
});

document.addEventListener('DOMContentLoaded', () => {
  document.getElementById('app-loading').style.display = 'none';
  Router.init();
});
