(() => {
  'use strict';

  const STORAGE_KEY = 'viralgrow_pwa_state_v1';
  const MAX_CUSTOM_KEY_NOTE = 'Stored only in this browser (localStorage). Never shared or committed.';

  const DEMO_ACCOUNTS = [
    {
      id: 'demo_1',
      handle: '@talha.creates',
      displayName: 'Talha Tech & AI (Sample)',
      niche: 'Tech & AI Tools',
      bio: 'Daily AI productivity workflows & creator systems.',
      oauthStatus: 'DEMO',
      metrics: {
        followers: 48200,
        followersDelta: '+14.2%',
        views7d: 312400,
        viewsDelta: '+28.6%',
        engagement: 8.4,
        engagementDelta: '+1.3%',
        likes: 26190,
        comments: 1840,
        weeklyFollowers: [41200, 42150, 43400, 44900, 46050, 47100, 48200],
        weeklyViews: [28000, 34500, 41200, 52000, 47800, 58100, 50800],
        retention: [100, 74, 58, 49, 41, 34]
      }
    },
    {
      id: 'demo_2',
      handle: '@urdu.growthlab',
      displayName: 'Urdu Growth Lab (Sample)',
      niche: 'Education & Tips',
      bio: 'Organic content hooks in Urdu & Roman Urdu.',
      oauthStatus: 'DEMO',
      metrics: {
        followers: 19650,
        followersDelta: '+9.8%',
        views7d: 148900,
        viewsDelta: '+19.4%',
        engagement: 9.1,
        engagementDelta: '+0.9%',
        likes: 13520,
        comments: 980,
        weeklyFollowers: [17900, 18150, 18400, 18720, 19010, 19380, 19650],
        weeklyViews: [14200, 18900, 22400, 21100, 25600, 24100, 22600],
        retention: [100, 79, 63, 52, 44, 38]
      }
    }
  ];

  const DEFAULT_NOTIFICATIONS = [
    {
      id: 'n1',
      title: 'Welcome to ViralGrow AI Web App',
      body: 'Install this PWA to your home screen for full-screen offline access. All your drafts and accounts stay stored locally.',
      kind: 'INFO',
      read: false,
      createdAt: Date.now() - 3600 * 1000
    },
    {
      id: 'n2',
      title: 'Organic-Only Policy Active',
      body: 'ViralGrow AI focuses 100% on authentic hooks, retention, captions, and scheduling—never bots or fake engagement.',
      kind: 'OK',
      read: false,
      createdAt: Date.now() - 1800 * 1000
    }
  ];

  const NAV_ITEMS = [
    { id: 'dashboard', label: 'Dashboard', icon: '⚡' },
    { id: 'accounts', label: 'Accounts', icon: '👥' },
    { id: 'growth', label: 'Growth', icon: '🚀' },
    { id: 'studio', label: 'Studio', icon: '✨' },
    { id: 'hashtags', label: 'Hashtags', icon: '#️⃣' },
    { id: 'analytics', label: 'Analytics', icon: '📊' },
    { id: 'calendar', label: 'Calendar', icon: '📅' },
    { id: 'settings', label: 'Settings', icon: '⚙️' }
  ];

  const BOTTOM_NAV_IDS = ['dashboard', 'studio', 'hashtags', 'calendar', 'settings'];

  const DEFAULT_STATE = {
    screen: 'landing',
    demoMode: false,
    defaultLanguage: 'English',
    remindersEnabled: true,
    userGeminiKey: '',
    activeAccountId: null,
    accounts: [],
    calendar: [
      {
        id: 'cal_starter_1',
        title: '3-Second Hook Test: Common Mistake Breakdown',
        accountHandle: '@mycreator',
        language: 'English',
        status: 'DRAFT',
        scheduledDate: new Date(Date.now() + 86400000).toISOString().slice(0, 10),
        reminder: true,
        caption: 'Stop doing this in the first 3 seconds of your video — here is what holds retention instead.'
      }
    ],
    aiHistory: [],
    notifications: DEFAULT_NOTIFICATIONS,
    installDismissed: false,
    calendarFilter: 'ALL',
    growthTab: 'Strategy',
    studioTab: 'Hooks',
    analyticsRange: '7D',
    lastHashtagPack: null
  };

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return structuredClone(DEFAULT_STATE);
      const parsed = JSON.parse(raw);
      return { ...structuredClone(DEFAULT_STATE), ...parsed };
    } catch {
      return structuredClone(DEFAULT_STATE);
    }
  }

  let state = loadState();
  let deferredInstallPrompt = null;
  let toastTimer = null;
  let aiBusy = false;

  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      showToast('Storage full — could not save locally.');
    }
  }

  function esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function formatNum(n) {
    if (n >= 1000000) return `${(n / 1000000).toFixed(1)}M`;
    if (n >= 1000) return `${(n / 1000).toFixed(1)}K`;
    return String(n);
  }

  function showToast(msg) {
    const el = document.getElementById('toast');
    if (!el) return;
    el.textContent = msg;
    el.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.remove('show'), 2600);
  }

  function copyText(text, label = 'Copied to clipboard') {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(() => showToast(label)).catch(() => fallbackCopy(text, label));
    } else {
      fallbackCopy(text, label);
    }
  }

  function fallbackCopy(text, label) {
    const ta = document.createElement('textarea');
    ta.value = text;
    ta.style.position = 'fixed';
    ta.style.opacity = '0';
    document.body.appendChild(ta);
    ta.select();
    try {
      document.execCommand('copy');
      showToast(label);
    } catch {
      showToast('Copy failed — select text manually.');
    }
    document.body.removeChild(ta);
  }

  function getVisibleAccounts() {
    return state.demoMode ? DEMO_ACCOUNTS : state.accounts;
  }

  function getActiveAccount() {
    const list = getVisibleAccounts();
    if (!list.length) return null;
    const found = list.find((a) => a.id === state.activeAccountId);
    return found || list[0];
  }

  function statusBadge(status) {
    if (status === 'DEMO') return '<span class="pill pill-amber">Demo · Sample Data</span>';
    if (status === 'PENDING_OAUTH') return '<span class="pill pill-blue">Pending OAuth</span>';
    return '<span class="pill pill-rose">Unverified</span>';
  }

  function go(screen) {
    state.screen = screen;
    saveState();
    render();
    window.scrollTo({ top: 0, behavior: 'instant' });
  }

  function isStandalone() {
    return window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true;
  }

  function isIosSafari() {
    const ua = window.navigator.userAgent;
    return /iPhone|iPad|iPod/i.test(ua) && /Safari/i.test(ua) && !/CriOS|FxiOS/i.test(ua);
  }

  function updateInstallUi() {
    const topBtn = document.getElementById('installTopBtn');
    const banner = document.getElementById('installBanner');
    const bannerText = document.getElementById('installBannerText');
    const bannerBtn = document.getElementById('installBannerBtn');

    if (isStandalone()) {
      topBtn.classList.add('hidden');
      banner.classList.add('hidden');
      return;
    }

    if (deferredInstallPrompt) {
      topBtn.classList.remove('hidden');
      if (!state.installDismissed) {
        bannerText.innerHTML = 'Install <strong>ViralGrow AI</strong> on your home screen for full-screen offline access.';
        bannerBtn.textContent = 'Install Now';
        bannerBtn.classList.remove('hidden');
        banner.classList.remove('hidden');
      }
    } else if (isIosSafari() && !state.installDismissed) {
      topBtn.classList.add('hidden');
      bannerText.innerHTML = 'On iPhone/iPad: tap <strong>Share → Add to Home Screen</strong> to install <strong>ViralGrow AI</strong>.';
      bannerBtn.classList.add('hidden');
      banner.classList.remove('hidden');
    } else {
      topBtn.classList.add('hidden');
      banner.classList.add('hidden');
    }
  }

  async function triggerInstall() {
    if (!deferredInstallPrompt) {
      if (isIosSafari()) {
        showToast('Tap Share → Add to Home Screen in Safari.');
      } else {
        showToast('Open browser menu → Install app / Add to Home Screen.');
      }
      return;
    }
    deferredInstallPrompt.prompt();
    const res = await deferredInstallPrompt.userChoice;
    deferredInstallPrompt = null;
    if (res && res.outcome === 'accepted') {
      showToast('ViralGrow AI installed!');
    }
    updateInstallUi();
  }

  // Optional Gemini REST call using ONLY an end-user supplied API key
  async function callOptionalGemini(prompt, systemInstruction, jsonMode = false) {
    const apiKey = (state.userGeminiKey || '').trim();
    if (!apiKey) return null;

    const url = 'https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent';
    const body = {
      systemInstruction: { parts: [{ text: systemInstruction }] },
      contents: [{ role: 'user', parts: [{ text: prompt }] }],
      generationConfig: jsonMode
        ? { responseMimeType: 'application/json', temperature: 0.7 }
        : { temperature: 0.75 }
    };

    const res = await fetch(`${url}?key=${encodeURIComponent(apiKey)}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    });

    if (!res.ok) {
      const errText = await res.text().catch(() => '');
      throw new Error(`Gemini API ${res.status}: ${errText.slice(0, 120)}`);
    }

    const data = await res.json();
    const text = data?.candidates?.[0]?.content?.parts?.[0]?.text;
    if (!text) throw new Error('Empty response from Gemini API.');
    return text;
  }

  function buildOfflineTemplate(kind, topic, niche, lang) {
    const cleanTopic = topic || niche || 'creator growth';
    if (lang === 'Urdu') {
      if (kind === 'Hooks') {
        return `⚠️ آف لائن سٹارٹر ٹیمپلیٹ (لائیو AI کے لیے Settings میں اپنی Gemini API Key شامل کریں)\n\nموضوع: ${cleanTopic}\n\n1. "اگر آپ ${cleanTopic} میں یہ ایک غلطی کر رہے ہیں تو ویوز یہیں رک جائیں گے۔"\n2. "90% نئے کری ایٹرز پہلے 3 سیکنڈ میں اپنی آڈینس کھو دیتے ہیں — یہ طریقہ آزمائیں۔"\n3. "میں نے 7 دن صرف اس ایک سٹریٹجی پر کام کیا اور رزلٹ دیکھیں۔"\n\nکال ٹو ایکشن: مکمل پلان کے لیے ویڈیو سیو کریں اور کمنٹ میں 'GUIDE' لکھیں۔`;
      }
      if (kind === 'Captions') {
        return `⚠️ آف لائن سٹارٹر ٹیمپلیٹ\n\n${cleanTopic} کے بارے میں یہ سادہ مگر مؤثر اصول یاد رکھیں: پہلا 2 سیکنڈ واضح وعدہ دیں، درمیان میں ایک عملی مثال دکھائیں، اور آخر میں ایک سیدھا سوال پوچھیں۔\n\nآپ کس مرحلے پر اٹکے ہوئے ہیں؟ کمنٹ میں بتائیں۔`;
      }
      return `⚠️ آف لائن سٹارٹر ٹیمپلیٹ — ${kind}\n\n• ہفتہ وار ہدف: 4 سے 5 مختصر (25–40 سیکنڈ) آرگینک ویڈیوز\n• فوکس موضوع: ${cleanTopic}\n• ریٹینشن ٹپ: ہر 3–4 سیکنڈ بعد اینگل یا ٹیکسٹ تبدیل کریں\n• کمنٹ انگیجمنٹ: ہر کمنٹ کا پہلا گھنٹہ میں جواب دیں`;
    }
    if (lang === 'Roman Urdu') {
      if (kind === 'Hooks') {
        return `[Offline Starter Template — Live AI ke liye Settings mein apni Gemini API Key add karein]\n\nTopic: ${cleanTopic}\n\n1. "Agar aap ${cleanTopic} mein ye 1 ghalti kar rahe hain to reach yahin ruk jayegi."\n2. "Pehle 3 seconds mein viewer ko rokne ka simple organic formula dekhein."\n3. "Maine ${cleanTopic} par ye 3 steps test kiye — result khud dekhein."\n\nCTA: Video save kar lein aur comment mein batayein aapka niche kya hai.`;
      }
      if (kind === 'Captions') {
        return `[Offline Starter Template]\n\n${cleanTopic} grow karne ke liye shortcuts nahi, consistent hooks aur clean retention chahiye. Aaj ka tip save karein aur apni next video mein apply karein.\n\nAapka next topic kya hona chahiye? Comment karein!`;
      }
      return `[Offline Starter Template — ${kind}]\n\n• Posting Cadence: Weekly 4–5 tight videos (25–40 sec)\n• Core Topic: ${cleanTopic}\n• Retention Fix: First frame mein result dikhayein, slow intro hata dein\n• Engagement Loop: Caption mein ek clear sawaal rakhein`;
    }
    if (kind === 'Hooks') {
      return `[Offline Starter Template — Add your Gemini API key in Settings for live AI generation]\n\nTopic: ${cleanTopic}\n\n1. "Most creators lose 70% of viewers on ${cleanTopic} before second 3 — fix this first."\n2. "Here is the exact 3-step organic blueprint I use for ${cleanTopic}."\n3. "Stop guessing on ${cleanTopic}. Test this single hook format today."\n\nCTA: Save this for your next shoot and drop your niche below.`;
    }
    if (kind === 'Captions') {
      return `[Offline Starter Template]\n\nGrowth in ${cleanTopic} compounds when your hook makes one clear promise and every cut earns the next second. Save this checklist before you post your next clip.\n\nWhich part of ${cleanTopic} do you want broken down next?`;
    }
    if (kind === 'Posting Schedule') {
      return `[Offline Starter Template — Organic Schedule]\n\n• Mon: Educational myth-buster (${cleanTopic})\n• Tue: Behind-the-scenes / workflow clip\n• Thu: Step-by-step tutorial with on-screen captions\n• Fri: Reply to a top comment with a short video\n• Sun: Weekly recap + poll question`;
    }
    if (kind === 'Low-Performing Video Fix') {
      return `[Offline Starter Template — Retention Audit]\n\n1. Cut the first 1.5 seconds of dead air or greeting.\n2. Replace generic title text with a specific curiosity gap.\n3. Add visual pattern interrupts every 3–4 seconds.\n4. Trim ending fluff so the video loops cleanly.\n5. Repost a re-edited hook variation after 48–72 hours.`;
    }
    return `[Offline Starter Template — ${kind}]\n\nNiche / Topic: ${cleanTopic}\n\n1. Pillar Content: Teach 1 concrete win in under 35 seconds.\n2. Proof / Breakdown: Show a real screen recording or example.\n3. Community Loop: Turn frequent comments into reply videos.\n4. Weekly Review: Track 3-second hold rate, saves, and shares — ignore vanity metrics.`;
  }

  function buildOfflineHashtags(topic) {
    const slug = (topic || 'creatorgrowth').toLowerCase().replace(/[^a-z0-9]+/g, '');
    return [
      { tag: `#${slug || 'creatorgrowth'}`, tier: 'Niche', competition: 'Low' },
      { tag: `#${slug || 'tiktok'}tips`, tier: 'Niche', competition: 'Low' },
      { tag: '#organicgrowth', tier: 'Core', competition: 'Medium' },
      { tag: '#contentcreator', tier: 'Core', competition: 'Medium' },
      { tag: '#shortformvideo', tier: 'Core', competition: 'Medium' },
      { tag: '#creatorstrategy', tier: 'Niche', competition: 'Low' },
      { tag: '#videomarketing', tier: 'Broad', competition: 'High' },
      { tag: '#tiktokgrowth', tier: 'Broad', competition: 'High' }
    ];
  }

  function renderNav() {
    const rail = document.getElementById('railNavItems');
    const bottom = document.getElementById('bottomNav');

    rail.innerHTML = NAV_ITEMS.map((item) => `
      <button type="button" class="rail-btn ${state.screen === item.id ? 'active' : ''}" data-go="${item.id}">
        <span aria-hidden="true">${item.icon}</span>
        <span>${esc(item.label)}</span>
      </button>
    `).join('') + `
      <div style="margin-top:auto;padding-top:12px;border-top:1px solid rgba(167,139,250,0.16)">
        <button type="button" class="rail-btn ${state.screen === 'landing' ? 'active' : ''}" data-go="landing">
          <span aria-hidden="true">🏠</span>
          <span>Welcome Page</span>
        </button>
      </div>
    `;

    bottom.innerHTML = BOTTOM_NAV_IDS.map((id) => {
      const item = NAV_ITEMS.find((n) => n.id === id);
      return `
        <button type="button" class="nav-item ${state.screen === id ? 'active' : ''}" data-go="${id}">
          <span class="nav-ico" aria-hidden="true">${item.icon}</span>
          <span>${esc(item.label)}</span>
        </button>
      `;
    }).join('');

    const unread = state.notifications.filter((n) => !n.read).length;
    const badge = document.getElementById('notifBadge');
    badge.textContent = unread > 9 ? '9+' : String(unread);
    badge.classList.toggle('hidden', unread === 0);

    document.getElementById('demoBanner').classList.toggle('hidden', !state.demoMode);
    const active = getActiveAccount();
    document.getElementById('topbarSubtitle').textContent = active
      ? `${active.handle} · ${state.demoMode ? 'Demo' : 'Local PWA'}`
      : 'Installable Web App';
  }

  function renderAccountStrip() {
    const accounts = getVisibleAccounts();
    if (!accounts.length) {
      return `
        <div class="card section-gap">
          <div class="row-between">
            <div>
              <div class="card-title">No TikTok accounts added yet</div>
              <div class="card-sub">Add a handle to organize drafts & ideas, or toggle Demo Mode to preview sample analytics.</div>
            </div>
            <div class="row-wrap">
              <button type="button" class="btn btn-primary btn-sm" data-go="add-account">+ Add Account</button>
              <button type="button" class="btn btn-secondary btn-sm" id="stripEnableDemo">Preview Demo</button>
            </div>
          </div>
        </div>
      `;
    }
    const active = getActiveAccount();
    return `
      <div class="chip-row" aria-label="Account Switcher">
        ${accounts.map((a) => `
          <button type="button" class="chip ${active && active.id === a.id ? 'active' : ''}" data-select-acct="${esc(a.id)}">
            <span>${esc(a.handle)}</span>
          </button>
        `).join('')}
        <button type="button" class="chip" data-go="add-account">+ Add Account</button>
      </div>
    `;
  }

  function renderLanding() {
    return `
      <section class="hero-card">
        <img src="./assets/hero-banner.jpg" alt="ViralGrow AI dark futuristic growth illustration" class="hero-bg" />
        <div class="hero-scrim">
          <span class="pill pill-purple">Installable Progressive Web App · v1.0</span>
          <h1 class="hero-title">Grow Faster With <span>ViralGrow AI</span></h1>
          <p class="hero-sub">
            Multi-account TikTok organic growth workspace with Content Studio (English, Urdu, Roman Urdu),
            Hashtag Explorer, Analytics, Content Calendar, and clearly labeled Demo Mode.
          </p>
          <div class="row-wrap" style="margin-top:20px">
            <button type="button" class="btn btn-primary" id="landingDemoBtn">🚀 Launch Demo Mode</button>
            <button type="button" class="btn btn-secondary" data-go="dashboard">Open Workspace</button>
            <button type="button" class="btn btn-secondary" id="landingInstallBtn">⬇ Install on Phone</button>
          </div>
        </div>
      </section>

      <section class="grid-2 section-gap">
        <div class="card">
          <div class="card-title">🌐 Works Like a Native App</div>
          <p class="card-sub">Install directly from Chrome (Android/Desktop) or Safari (iPhone → Add to Home Screen). Works offline with local browser storage.</p>
        </div>
        <div class="card">
          <div class="card-title">🔒 Honest Status & Privacy</div>
          <p class="card-sub">Username-only TikTok profiles stay labeled <strong>Unverified</strong> or <strong>Pending OAuth</strong>. Live Gemini calls are optional using your own browser-stored key.</p>
        </div>
        <div class="card">
          <div class="card-title">🗣️ Multilingual Content Studio</div>
          <p class="card-sub">Create hooks, captions, SEO descriptions, and growth checklists in English, اردو (Urdu RTL), and Roman Urdu.</p>
        </div>
        <div class="card">
          <div class="card-title">🌿 100% Organic Growth Only</div>
          <p class="card-sub">Zero bots, fake views, or automated engagement — built strictly for authentic hooks, retention, and scheduling.</p>
        </div>
      </section>
    `;
  }

  function renderDashboard() {
    const active = getActiveAccount();
    const isDemo = state.demoMode && active && active.metrics;
    const m = isDemo ? active.metrics : null;

    return `
      <div class="page-header">
        <div>
          <h1 class="page-title">Growth Dashboard</h1>
          <p class="page-sub">Organic workspace overview ${active ? `for ${esc(active.handle)}` : ''}</p>
        </div>
        <button type="button" class="btn btn-primary btn-sm" data-go="studio">✨ New Content</button>
      </div>

      ${renderAccountStrip()}

      <section class="grid-4 section-gap">
        <div class="metric-card">
          <div class="metric-label">Followers ${isDemo ? '(Sample)' : ''}</div>
          <div class="metric-value">${m ? formatNum(m.followers) : '—'}</div>
          <div class="metric-delta">${m ? esc(m.followersDelta) : 'Requires OAuth'}</div>
        </div>
        <div class="metric-card">
          <div class="metric-label">7D Views ${isDemo ? '(Sample)' : ''}</div>
          <div class="metric-value">${m ? formatNum(m.views7d) : '—'}</div>
          <div class="metric-delta">${m ? esc(m.viewsDelta) : 'Unverified'}</div>
        </div>
        <div class="metric-card">
          <div class="metric-label">Engagement ${isDemo ? '(Sample)' : ''}</div>
          <div class="metric-value">${m ? `${m.engagement}%` : '—'}</div>
          <div class="metric-delta">${m ? esc(m.engagementDelta) : 'Demo to preview'}</div>
        </div>
        <div class="metric-card">
          <div class="metric-label">Calendar Drafts</div>
          <div class="metric-value">${state.calendar.length}</div>
          <div class="metric-delta" style="color:var(--electric-blue)">Stored locally</div>
        </div>
      </section>

      <section class="card section-gap">
        <div class="row-between">
          <div>
            <div class="card-title">Follower Growth Trend</div>
            <div class="card-sub">${m ? '7-day illustrative sample curve (Demo Mode)' : 'Live TikTok metrics require approved TikTok OAuth backend integration.'}</div>
          </div>
          ${active ? statusBadge(active.oauthStatus) : ''}
        </div>
        ${m
          ? '<div class="chart-wrap"><canvas id="dashLineChart" class="chart-canvas" aria-label="Follower growth trend chart"></canvas></div>'
          : `<div class="banner banner-info" style="margin-top:14px;margin-bottom:0">
              <span>No live TikTok API metrics connected yet. Enable <strong>Demo Mode</strong> to explore sample charts.</span>
              <button type="button" class="btn btn-primary btn-sm" id="dashEnableDemoBtn">Enable Demo Mode</button>
            </div>`
        }
      </section>

      <section class="grid-2 section-gap">
        <button type="button" class="card" style="text-align:left" data-go="growth">
          <div class="card-title">🚀 Growth Engine</div>
          <p class="card-sub">Strategies, posting schedules, low-performing video fixes, and weekly plans.</p>
        </button>
        <button type="button" class="card" style="text-align:left" data-go="hashtags">
          <div class="card-title">#️⃣ Hashtag Explorer</div>
          <p class="card-sub">Niche, Core & Broad hashtag packs with one-tap copy.</p>
        </button>
        <button type="button" class="card" style="text-align:left" data-go="analytics">
          <div class="card-title">📊 Analytics Breakdown</div>
          <p class="card-sub">Daily views, engagement metrics, and retention drop-off curve.</p>
        </button>
        <button type="button" class="card" style="text-align:left" data-go="calendar">
          <div class="card-title">📅 Content Calendar</div>
          <p class="card-sub">Plan drafts, toggle reminders, and track posted content.</p>
        </button>
      </section>
    `;
  }

  function renderAccounts() {
    const accounts = getVisibleAccounts();
    return `
      <div class="page-header">
        <div>
          <h1 class="page-title">Multi-Account Manager</h1>
          <p class="page-sub">Manage separate TikTok creator profiles with transparent verification status.</p>
        </div>
        <button type="button" class="btn btn-primary btn-sm" data-go="add-account">+ Add Account</button>
      </div>

      ${!accounts.length ? `
        <div class="card">
          <div class="card-title">No profiles added yet</div>
          <p class="card-sub" style="margin-bottom:14px">Add a TikTok username to organize your ideas and calendar drafts per account.</p>
          <button type="button" class="btn btn-primary" data-go="add-account">+ Add Your First TikTok Account</button>
        </div>
      ` : `
        <div class="stack">
          ${accounts.map((a) => `
            <div class="card">
              <div class="row-between">
                <div>
                  <div class="card-title">${esc(a.displayName)}</div>
                  <div class="card-sub">${esc(a.handle)} · ${esc(a.niche)}</div>
                </div>
                ${statusBadge(a.oauthStatus)}
              </div>
              ${a.bio ? `<p class="card-sub" style="margin-top:8px">${esc(a.bio)}</p>` : ''}
              <div class="row-wrap" style="margin-top:14px">
                <button type="button" class="btn ${state.activeAccountId === a.id ? 'btn-primary' : 'btn-secondary'} btn-sm" data-select-acct="${esc(a.id)}">
                  ${state.activeAccountId === a.id ? '✓ Active' : 'Set Active'}
                </button>
                ${state.demoMode ? '' : `
                  <button type="button" class="btn btn-secondary btn-sm" data-queue-oauth="${esc(a.id)}">Queue OAuth</button>
                  <button type="button" class="btn btn-danger btn-sm" data-remove-acct="${esc(a.id)}">Remove</button>
                `}
              </div>
            </div>
          `).join('')}
        </div>
      `}
    `;
  }

  function renderAddAccount() {
    return `
      <div class="page-header">
        <div>
          <h1 class="page-title">Add TikTok Account</h1>
          <p class="page-sub">Profiles added by handle remain marked <strong>Unverified</strong> until real TikTok OAuth is connected.</p>
        </div>
        <button type="button" class="btn btn-secondary btn-sm" data-go="accounts">← Back</button>
      </div>

      <form class="card stack" id="addAccountForm">
        <div class="field">
          <label for="acctHandle">TikTok Handle *</label>
          <input class="input" id="acctHandle" placeholder="@yourhandle" required maxlength="40" />
        </div>
        <div class="field">
          <label for="acctName">Display Name *</label>
          <input class="input" id="acctName" placeholder="Creator Studio" required maxlength="60" />
        </div>
        <div class="field">
          <label for="acctNiche">Primary Niche</label>
          <select class="select" id="acctNiche">
            <option>Tech &amp; AI Tools</option>
            <option>Education &amp; Tips</option>
            <option>Business &amp; Freelancing</option>
            <option>Comedy &amp; Lifestyle</option>
            <option>Fitness &amp; Health</option>
            <option>Gaming &amp; Entertainment</option>
            <option>Food &amp; Travel</option>
          </select>
        </div>
        <div class="field">
          <label for="acctBio">Notes / Bio (Optional)</label>
          <textarea class="textarea" id="acctBio" placeholder="Audience goal, content pillars, or posting frequency..." maxlength="200"></textarea>
        </div>
        <div class="banner banner-info" style="margin:0">
          <span>Honesty Policy: Adding a username stores it locally in this browser with status <strong>Unverified</strong>. Live stats require TikTok Developer OAuth credentials on a server backend.</span>
        </div>
        <div class="row-wrap">
          <button type="submit" class="btn btn-primary">Save Account</button>
          <button type="button" class="btn btn-secondary" data-go="accounts">Cancel</button>
        </div>
      </form>
    `;
  }

  function renderGrowthEngine() {
    const tabs = ['Strategy', 'Video Ideas', 'Posting Schedule', 'Low-Performing Video Fix', 'Weekly Growth Report'];
    const active = getActiveAccount();
    const hasKey = Boolean((state.userGeminiKey || '').trim());
    const recent = state.aiHistory.filter((h) => h.section === 'growth').slice(0, 5);

    return `
      <div class="page-header">
        <div>
          <h1 class="page-title">AI Growth Engine</h1>
          <p class="page-sub">${hasKey ? 'Live Gemini enabled using your browser-stored API key.' : 'Offline starter template mode — add your Gemini API key in Settings for live AI.'}</p>
        </div>
      </div>

      <div class="chip-row" role="tablist">
        ${tabs.map((t) => `<button type="button" class="chip ${state.growthTab === t ? 'active' : ''}" data-growth-tab="${esc(t)}">${esc(t)}</button>`).join('')}
      </div>

      <form class="card stack section-gap" id="growthForm">
        <div class="field">
          <label for="growthTopic">Topic, Niche or Video Issue</label>
          <input class="input" id="growthTopic" value="${esc(active ? active.niche : '')}" placeholder="e.g., Tech tutorials dropping after 2 seconds" />
        </div>
        <div class="field">
          <label for="growthLang">Output Language</label>
          <select class="select" id="growthLang">
            ${['English', 'Urdu', 'Roman Urdu'].map((l) => `<option ${state.defaultLanguage === l ? 'selected' : ''}>${l}</option>`).join('')}
          </select>
        </div>
        <button type="submit" class="btn btn-primary" ${aiBusy ? 'disabled' : ''}>
          ${aiBusy ? 'Generating…' : hasKey ? `✨ Generate ${esc(state.growthTab)}` : `📋 Load ${esc(state.growthTab)} Template`}
        </button>
      </form>

      ${recent.length ? `
        <section class="stack section-gap">
          <h2 class="card-title">Saved Growth Outputs</h2>
          ${recent.map((item) => `
            <div class="card">
              <div class="row-between" style="margin-bottom:8px">
                <span class="pill pill-purple">${esc(item.kind)} · ${esc(item.language)}</span>
                <div class="row-wrap">
                  <span class="pill ${item.live ? 'pill-emerald' : 'pill-amber'}">${item.live ? 'Live Gemini' : 'Starter Template'}</span>
                  <button type="button" class="btn btn-secondary btn-sm" data-copy-id="${esc(item.id)}">Copy</button>
                </div>
              </div>
              <div class="output-box ${item.language === 'Urdu' ? 'rtl' : ''}">${esc(item.output)}</div>
            </div>
          `).join('')}
        </section>
      ` : ''}
    `;
  }

  function renderStudio() {
    const tabs = ['Hooks', 'Captions', 'Video Ideas', 'SEO Description'];
    const hasKey = Boolean((state.userGeminiKey || '').trim());
    const recent = state.aiHistory.filter((h) => h.section === 'studio').slice(0, 5);

    return `
      <div class="page-header">
        <div>
          <h1 class="page-title">Content Studio</h1>
          <p class="page-sub">Write scroll-stopping hooks, captions & SEO descriptions in English, Urdu (اردو), and Roman Urdu.</p>
        </div>
      </div>

      <div class="chip-row">
        ${tabs.map((t) => `<button type="button" class="chip ${state.studioTab === t ? 'active' : ''}" data-studio-tab="${esc(t)}">${esc(t)}</button>`).join('')}
      </div>

      <form class="card stack section-gap" id="studioForm">
        <div class="field">
          <label for="studioTopic">Video Topic *</label>
          <input class="input" id="studioTopic" placeholder="e.g., 3 free AI apps for students" required />
        </div>
        <div class="field">
          <label for="studioLang">Language</label>
          <select class="select" id="studioLang">
            ${['English', 'Urdu', 'Roman Urdu'].map((l) => `<option ${state.defaultLanguage === l ? 'selected' : ''}>${l}</option>`).join('')}
          </select>
        </div>
        <button type="submit" class="btn btn-primary" ${aiBusy ? 'disabled' : ''}>
          ${aiBusy ? 'Generating…' : hasKey ? `✨ Generate ${esc(state.studioTab)}` : `📋 Create ${esc(state.studioTab)} Template`}
        </button>
      </form>

      ${recent.length ? `
        <section class="stack section-gap">
          <h2 class="card-title">Recent Studio Drafts</h2>
          ${recent.map((item) => `
            <div class="card">
              <div class="row-between" style="margin-bottom:8px">
                <span class="pill pill-blue">${esc(item.kind)} · ${esc(item.language)}</span>
                <div class="row-wrap">
                  <button type="button" class="btn btn-secondary btn-sm" data-save-draft="${esc(item.id)}">+ Calendar</button>
                  <button type="button" class="btn btn-secondary btn-sm" data-copy-id="${esc(item.id)}">Copy</button>
                </div>
              </div>
              <div class="output-box ${item.language === 'Urdu' ? 'rtl' : ''}">${esc(item.output)}</div>
            </div>
          `).join('')}
        </section>
      ` : ''}
    `;
  }

  function renderHashtags() {
    const pack = state.lastHashtagPack;
    const hasKey = Boolean((state.userGeminiKey || '').trim());

    return `
      <div class="page-header">
        <div>
          <h1 class="page-title">Hashtag Explorer</h1>
          <p class="page-sub">Balanced Niche, Core & Broad organic hashtag sets with one-tap copy.</p>
        </div>
      </div>

      <form class="card stack" id="hashtagForm">
        <div class="field">
          <label for="hashtagTopic">Video Topic or Keyword *</label>
          <input class="input" id="hashtagTopic" placeholder="e.g., Android productivity tips" required />
        </div>
        <button type="submit" class="btn btn-primary" ${aiBusy ? 'disabled' : ''}>
          ${aiBusy ? 'Building Pack…' : hasKey ? '#️⃣ Generate AI Hashtag Pack' : '#️⃣ Build Starter Hashtag Pack'}
        </button>
      </form>

      ${pack ? `
        <section class="card section-gap">
          <div class="row-between">
            <div>
              <div class="card-title">Pack for "${esc(pack.topic)}"</div>
              <div class="card-sub">${pack.live ? 'Generated live with Gemini' : 'Offline starter pack — add Gemini API key in Settings for live research'}</div>
            </div>
            <button type="button" class="btn btn-primary btn-sm" id="copyAllTagsBtn">Copy All</button>
          </div>
          <div class="tag-grid">
            ${pack.tags.map((t) => `
              <button type="button" class="tag-btn" data-copy-tag="${esc(t.tag)}" title="Tap to copy">
                <span>${esc(t.tag)}</span>
                <span class="pill ${t.competition === 'Low' ? 'pill-emerald' : t.competition === 'High' ? 'pill-rose' : 'pill-amber'}">${esc(t.tier)}</span>
              </button>
            `).join('')}
          </div>
        </section>
      ` : ''}
    `;
  }

  function renderAnalytics() {
    const active = getActiveAccount();
    const m = state.demoMode && active && active.metrics ? active.metrics : null;

    if (!m) {
      return `
        <div class="page-header">
          <div>
            <h1 class="page-title">Analytics</h1>
            <p class="page-sub">Real follower, view, and retention breakdowns require TikTok OAuth.</p>
          </div>
        </div>
        <div class="card">
          <div class="card-title">No Verified Analytics Connected</div>
          <p class="card-sub" style="margin:8px 0 16px">
            ViralGrow AI never displays fake numbers as real stats. Enable <strong>Demo Mode</strong> to preview the full Analytics experience with clearly labeled sample data.
          </p>
          <button type="button" class="btn btn-primary" id="analyticsDemoBtn">Enable Demo Mode</button>
        </div>
      `;
    }

    return `
      <div class="page-header">
        <div>
          <h1 class="page-title">Analytics (Sample Data)</h1>
          <p class="page-sub">${esc(active.handle)} · Illustrative Demo Mode figures</p>
        </div>
        <span class="pill pill-amber">Demo Mode · Sample Data</span>
      </div>

      ${renderAccountStrip()}

      <section class="grid-4 section-gap">
        <div class="metric-card">
          <div class="metric-label">Followers</div>
          <div class="metric-value">${formatNum(m.followers)}</div>
          <div class="metric-delta">${esc(m.followersDelta)}</div>
        </div>
        <div class="metric-card">
          <div class="metric-label">Views (7D)</div>
          <div class="metric-value">${formatNum(m.views7d)}</div>
          <div class="metric-delta">${esc(m.viewsDelta)}</div>
        </div>
        <div class="metric-card">
          <div class="metric-label">Likes</div>
          <div class="metric-value">${formatNum(m.likes)}</div>
          <div class="metric-delta">Sample</div>
        </div>
        <div class="metric-card">
          <div class="metric-label">Comments</div>
          <div class="metric-value">${formatNum(m.comments)}</div>
          <div class="metric-delta">Sample</div>
        </div>
      </section>

      <section class="card section-gap">
        <div class="card-title">Daily Views Trend (Sample)</div>
        <div class="chart-wrap"><canvas id="viewsBarChart" class="chart-canvas" aria-label="Daily views bar chart"></canvas></div>
      </section>

      <section class="card section-gap">
        <div class="card-title">Average Retention Curve (Sample)</div>
        <div class="card-sub">Percentage of viewers still watching at 0s, 3s, 10s, 20s, 30s, and 45s.</div>
        <div class="chart-wrap"><canvas id="retentionChart" class="chart-canvas" aria-label="Video retention line chart"></canvas></div>
      </section>
    `;
  }

  function renderCalendar() {
    const filters = ['ALL', 'DRAFT', 'SCHEDULED', 'POSTED'];
    const items = state.calendar.filter((c) => state.calendarFilter === 'ALL' || c.status === state.calendarFilter);

    return `
      <div class="page-header">
        <div>
          <h1 class="page-title">Content Calendar</h1>
          <p class="page-sub">Plan drafts, toggle reminders, and track posted videos (saved locally offline).</p>
        </div>
        <button type="button" class="btn btn-primary btn-sm" id="openNewDraftModal">+ New Draft</button>
      </div>

      <div class="chip-row">
        ${filters.map((f) => `<button type="button" class="chip ${state.calendarFilter === f ? 'active' : ''}" data-cal-filter="${f}">${f}</button>`).join('')}
      </div>

      <section class="stack section-gap">
        ${!items.length ? `<div class="card"><div class="card-sub">No items in this filter yet. Create a draft above.</div></div>` : items.map((c) => `
          <div class="card">
            <div class="row-between">
              <div>
                <div class="card-title">${esc(c.title)}</div>
                <div class="card-sub">${esc(c.accountHandle || '@creator')} · ${esc(c.scheduledDate)} · ${esc(c.language)}</div>
              </div>
              <span class="pill ${c.status === 'POSTED' ? 'pill-emerald' : c.status === 'SCHEDULED' ? 'pill-blue' : 'pill-purple'}">${esc(c.status)}</span>
            </div>
            ${c.caption ? `<p class="card-sub ${c.language === 'Urdu' ? 'rtl' : ''}" style="margin-top:8px">${esc(c.caption)}</p>` : ''}
            <div class="row-wrap" style="margin-top:12px">
              <button type="button" class="btn btn-secondary btn-sm" data-cal-reminder="${esc(c.id)}">
                ${c.reminder ? '🔔 Reminder On' : '🔕 Reminder Off'}
              </button>
              ${c.status !== 'POSTED' ? `<button type="button" class="btn btn-primary btn-sm" data-cal-post="${esc(c.id)}">Mark Posted</button>` : ''}
              <button type="button" class="btn btn-danger btn-sm" data-cal-del="${esc(c.id)}">Delete</button>
            </div>
          </div>
        `).join('')}
      </section>
    `;
  }

  function renderSettings() {
    const unread = state.notifications.filter((n) => !n.read).length;
    return `
      <div class="page-header">
        <div>
          <h1 class="page-title">Settings &amp; Notifications</h1>
          <p class="page-sub">Configure PWA installation, language, Demo Mode, and optional Gemini API key.</p>
        </div>
      </div>

      <section class="card">
        <div class="card-title">Preferences</div>
        <div class="switch-row">
          <div>
            <strong>Demo Mode (Sample Data)</strong>
            <div class="card-sub">Preview illustrative charts and sample TikTok accounts.</div>
          </div>
          <button type="button" class="toggle ${state.demoMode ? 'on' : ''}" id="toggleDemoBtn" aria-label="Toggle Demo Mode" aria-pressed="${state.demoMode}"></button>
        </div>
        <div class="switch-row">
          <div>
            <strong>Posting Reminders</strong>
            <div class="card-sub">Show reminder indicators in Content Calendar.</div>
          </div>
          <button type="button" class="toggle ${state.remindersEnabled ? 'on' : ''}" id="toggleRemindersBtn" aria-label="Toggle Reminders" aria-pressed="${state.remindersEnabled}"></button>
        </div>
        <div class="switch-row">
          <div>
            <strong>Default Studio Language</strong>
            <div class="card-sub">English, Urdu (اردو), or Roman Urdu.</div>
          </div>
          <select class="select" id="settingsLangSelect" style="width:auto;min-width:150px">
            ${['English', 'Urdu', 'Roman Urdu'].map((l) => `<option ${state.defaultLanguage === l ? 'selected' : ''}>${l}</option>`).join('')}
          </select>
        </div>
      </section>

      <section class="card section-gap">
        <div class="card-title">Optional Live Gemini API Key</div>
        <p class="card-sub" style="margin-bottom:10px">${MAX_CUSTOM_KEY_NOTE}</p>
        <div class="row-wrap">
          <input class="input" type="password" id="geminiKeyInput" placeholder="AIza... (optional)" value="${esc(state.userGeminiKey)}" style="flex:1;min-width:200px" />
          <button type="button" class="btn btn-primary btn-sm" id="saveKeyBtn">Save Key</button>
          ${state.userGeminiKey ? '<button type="button" class="btn btn-danger btn-sm" id="clearKeyBtn">Clear</button>' : ''}
        </div>
      </section>

      <section class="card section-gap">
        <div class="row-between">
          <div>
            <div class="card-title">Install ViralGrow AI Web App</div>
            <div class="card-sub">${isStandalone() ? 'Already running as an installed standalone PWA!' : 'Add ViralGrow AI to your phone or desktop home screen.'}</div>
          </div>
          <button type="button" class="btn btn-primary btn-sm" id="settingsInstallBtn" ${isStandalone() ? 'disabled' : ''}>
            ${isStandalone() ? '✓ Installed' : '⬇ Install App'}
          </button>
        </div>
      </section>

      <section class="card section-gap">
        <div class="card-title">Backup &amp; Restore Workspace</div>
        <p class="card-sub" style="margin-bottom:12px">Export your accounts, calendar drafts, and saved growth outputs as JSON to move between phone and PC. API keys are never included in backups.</p>
        <div class="row-wrap">
          <button type="button" class="btn btn-secondary btn-sm" id="exportBackupBtn">⬇ Export JSON Backup</button>
          <label class="btn btn-secondary btn-sm" style="cursor:pointer" for="importBackupInput">⬆ Import Backup</label>
          <input type="file" id="importBackupInput" accept="application/json,.json" class="hidden" />
        </div>
      </section>

      <section class="card section-gap">
        <div class="row-between" style="margin-bottom:10px">
          <div class="card-title">Notification Center (${unread} unread)</div>
          <button type="button" class="btn btn-secondary btn-sm" id="markAllReadBtn">Mark all read</button>
        </div>
        <div class="stack">
          ${state.notifications.map((n) => `
            <div class="banner ${n.read ? 'banner-info' : 'banner-install'}" style="margin:0;opacity:${n.read ? '0.72' : '1'}">
              <div>
                <strong>${esc(n.title)}</strong>
                <div class="card-sub">${esc(n.body)}</div>
              </div>
              ${n.read ? '' : `<button type="button" class="btn btn-secondary btn-sm" data-read-notif="${esc(n.id)}">Read</button>`}
            </div>
          `).join('')}
        </div>
      </section>

      <section class="card section-gap">
        <div class="card-title">TikTok OAuth &amp; Android App Notice</div>
        <p class="card-sub">
          Static PWAs run locally in your browser. For Google Sign-In, Firestore cloud sync, and built-in keyless Gemini AI, use the native Android APK included in this repository (<code>app/</code>).
        </p>
      </section>
    `;
  }

  function drawLineChart(canvasId, values, labels, strokeColor) {
    const canvas = document.getElementById(canvasId);
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    const dpr = window.devicePixelRatio || 1;
    const w = Math.max(260, Math.floor(rect.width));
    const h = Math.max(170, Math.floor(rect.height));
    canvas.width = w * dpr;
    canvas.height = h * dpr;
    const ctx = canvas.getContext('2d');
    ctx.scale(dpr, dpr);

    const pad = { top: 20, right: 16, bottom: 28, left: 46 };
    const cw = w - pad.left - pad.right;
    const ch = h - pad.top - pad.bottom;
    const min = Math.min(...values) * 0.94;
    const max = Math.max(...values) * 1.04;
    const range = Math.max(1, max - min);

    ctx.strokeStyle = 'rgba(167, 139, 250, 0.16)';
    ctx.lineWidth = 1;
    ctx.font = '11px -apple-system, sans-serif';
    ctx.fillStyle = '#817CA8';

    for (let i = 0; i <= 3; i++) {
      const y = pad.top + (ch * i) / 3;
      ctx.beginPath();
      ctx.moveTo(pad.left, y);
      ctx.lineTo(w - pad.right, y);
      ctx.stroke();
      const val = max - (range * i) / 3;
      ctx.fillText(val >= 1000 ? formatNum(Math.round(val)) : `${Math.round(val)}`, 6, y + 4);
    }

    const pts = values.map((v, idx) => ({
      x: pad.left + (cw * idx) / Math.max(1, values.length - 1),
      y: pad.top + ch - ((v - min) / range) * ch
    }));

    const grad = ctx.createLinearGradient(0, pad.top, 0, h - pad.bottom);
    grad.addColorStop(0, 'rgba(56, 189, 248, 0.36)');
    grad.addColorStop(1, 'rgba(139, 92, 246, 0.02)');

    ctx.beginPath();
    ctx.moveTo(pts[0].x, h - pad.bottom);
    pts.forEach((p) => ctx.lineTo(p.x, p.y));
    ctx.lineTo(pts[pts.length - 1].x, h - pad.bottom);
    ctx.closePath();
    ctx.fillStyle = grad;
    ctx.fill();

    ctx.beginPath();
    pts.forEach((p, idx) => (idx === 0 ? ctx.moveTo(p.x, p.y) : ctx.lineTo(p.x, p.y)));
    ctx.strokeStyle = strokeColor;
    ctx.lineWidth = 3;
    ctx.lineJoin = 'round';
    ctx.lineCap = 'round';
    ctx.stroke();

    pts.forEach((p, idx) => {
      ctx.beginPath();
      ctx.arc(p.x, p.y, 4, 0, Math.PI * 2);
      ctx.fillStyle = '#F8FAFC';
      ctx.fill();
      ctx.strokeStyle = '#8B5CF6';
      ctx.lineWidth = 2;
      ctx.stroke();

      ctx.fillStyle = '#817CA8';
      ctx.textAlign = 'center';
      ctx.fillText(labels[idx] || '', p.x, h - 8);
    });
  }

  function drawBarChart(canvasId, values, labels) {
    const canvas = document.getElementById(canvasId);
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    const dpr = window.devicePixelRatio || 1;
    const w = Math.max(260, Math.floor(rect.width));
    const h = Math.max(170, Math.floor(rect.height));
    canvas.width = w * dpr;
    canvas.height = h * dpr;
    const ctx = canvas.getContext('2d');
    ctx.scale(dpr, dpr);

    const pad = { top: 18, right: 14, bottom: 28, left: 46 };
    const cw = w - pad.left - pad.right;
    const ch = h - pad.top - pad.bottom;
    const max = Math.max(...values) * 1.15;
    const slot = cw / values.length;
    const barW = Math.min(36, slot * 0.56);

    ctx.font = '11px -apple-system, sans-serif';
    ctx.fillStyle = '#817CA8';
    ctx.strokeStyle = 'rgba(167, 139, 250, 0.14)';

    for (let i = 0; i <= 2; i++) {
      const y = pad.top + (ch * i) / 2;
      ctx.beginPath();
      ctx.moveTo(pad.left, y);
      ctx.lineTo(w - pad.right, y);
      ctx.stroke();
      ctx.fillText(formatNum(Math.round(max - (max * i) / 2)), 6, y + 4);
    }

    const barGrad = ctx.createLinearGradient(0, pad.top, 0, h - pad.bottom);
    barGrad.addColorStop(0, '#38BDF8');
    barGrad.addColorStop(1, '#8B5CF6');

    values.forEach((v, idx) => {
      const bh = (v / max) * ch;
      const x = pad.left + slot * idx + (slot - barW) / 2;
      const y = pad.top + ch - bh;
      ctx.fillStyle = barGrad;
      ctx.beginPath();
      ctx.roundRect ? ctx.roundRect(x, y, barW, bh, [8, 8, 2, 2]) : ctx.rect(x, y, barW, bh);
      ctx.fill();

      ctx.fillStyle = '#817CA8';
      ctx.textAlign = 'center';
      ctx.fillText(labels[idx] || '', x + barW / 2, h - 8);
    });
  }

  function drawActiveCharts() {
    const active = getActiveAccount();
    if (!state.demoMode || !active || !active.metrics) return;
    const m = active.metrics;
    const days = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
    if (state.screen === 'dashboard') {
      drawLineChart('dashLineChart', m.weeklyFollowers, days, '#38BDF8');
    } else if (state.screen === 'analytics') {
      drawBarChart('viewsBarChart', m.weeklyViews, days);
      drawLineChart('retentionChart', m.retention, ['0s', '3s', '10s', '20s', '30s', '45s'], '#A855F7');
    }
  }

  function openNewDraftModal(prefill = {}) {
    const modal = document.getElementById('modalRoot');
    const active = getActiveAccount();
    modal.innerHTML = `
      <form class="modal-card stack" id="newDraftForm">
        <div class="row-between">
          <h2 class="card-title">Create Calendar Draft</h2>
          <button type="button" class="icon-btn" id="closeModalBtn" aria-label="Close">✕</button>
        </div>
        <div class="field">
          <label for="draftTitle">Title *</label>
          <input class="input" id="draftTitle" value="${esc(prefill.title || '')}" required placeholder="e.g., 3 Hooks That Hold Watch Time" />
        </div>
        <div class="grid-2">
          <div class="field">
            <label for="draftDate">Date</label>
            <input class="input" type="date" id="draftDate" value="${new Date().toISOString().slice(0, 10)}" />
          </div>
          <div class="field">
            <label for="draftStatus">Status</label>
            <select class="select" id="draftStatus">
              <option value="DRAFT">DRAFT</option>
              <option value="SCHEDULED">SCHEDULED</option>
            </select>
          </div>
        </div>
        <div class="field">
          <label for="draftLang">Language</label>
          <select class="select" id="draftLang">
            ${['English', 'Urdu', 'Roman Urdu'].map((l) => `<option ${(prefill.language || state.defaultLanguage) === l ? 'selected' : ''}>${l}</option>`).join('')}
          </select>
        </div>
        <div class="field">
          <label for="draftCaption">Caption / Script</label>
          <textarea class="textarea" id="draftCaption" placeholder="Hook, body points, CTA...">${esc(prefill.caption || '')}</textarea>
        </div>
        <div class="row-wrap">
          <button type="submit" class="btn btn-primary">Save Draft</button>
          <button type="button" class="btn btn-secondary" id="cancelModalBtn">Cancel</button>
        </div>
      </form>
    `;
    modal.classList.remove('hidden');

    const close = () => modal.classList.add('hidden');
    document.getElementById('closeModalBtn').onclick = close;
    document.getElementById('cancelModalBtn').onclick = close;
    modal.onclick = (e) => { if (e.target === modal) close(); };

    document.getElementById('newDraftForm').onsubmit = (e) => {
      e.preventDefault();
      state.calendar.unshift({
        id: `cal_${Date.now()}`,
        title: document.getElementById('draftTitle').value.trim(),
        accountHandle: active ? active.handle : '@creator',
        language: document.getElementById('draftLang').value,
        status: document.getElementById('draftStatus').value,
        scheduledDate: document.getElementById('draftDate').value,
        reminder: state.remindersEnabled,
        caption: document.getElementById('draftCaption').value.trim()
      });
      saveState();
      close();
      showToast('Draft saved to Calendar.');
      if (state.screen !== 'calendar') go('calendar');
      else render();
    };
  }

  function render() {
    renderNav();
    updateInstallUi();

    const root = document.getElementById('screenRoot');
    switch (state.screen) {
      case 'landing': root.innerHTML = renderLanding(); break;
      case 'dashboard': root.innerHTML = renderDashboard(); break;
      case 'accounts': root.innerHTML = renderAccounts(); break;
      case 'add-account': root.innerHTML = renderAddAccount(); break;
      case 'growth': root.innerHTML = renderGrowthEngine(); break;
      case 'studio': root.innerHTML = renderStudio(); break;
      case 'hashtags': root.innerHTML = renderHashtags(); break;
      case 'analytics': root.innerHTML = renderAnalytics(); break;
      case 'calendar': root.innerHTML = renderCalendar(); break;
      case 'settings': root.innerHTML = renderSettings(); break;
      default: root.innerHTML = renderDashboard();
    }

    bindScreenEvents();
    requestAnimationFrame(drawActiveCharts);
  }

  function bindScreenEvents() {
    document.querySelectorAll('[data-go]').forEach((el) => {
      el.onclick = () => go(el.getAttribute('data-go'));
    });

    document.querySelectorAll('[data-select-acct]').forEach((el) => {
      el.onclick = () => {
        state.activeAccountId = el.getAttribute('data-select-acct');
        saveState();
        render();
        showToast('Active account switched.');
      };
    });

    const enableDemo = () => {
      state.demoMode = true;
      state.activeAccountId = DEMO_ACCOUNTS[0].id;
      saveState();
      showToast('Demo Mode enabled (sample data).');
      go('dashboard');
    };

    ['landingDemoBtn', 'stripEnableDemo', 'dashEnableDemoBtn', 'analyticsDemoBtn'].forEach((id) => {
      const btn = document.getElementById(id);
      if (btn) btn.onclick = enableDemo;
    });

    const landingInstallBtn = document.getElementById('landingInstallBtn');
    if (landingInstallBtn) landingInstallBtn.onclick = triggerInstall;

    const settingsInstallBtn = document.getElementById('settingsInstallBtn');
    if (settingsInstallBtn) settingsInstallBtn.onclick = triggerInstall;

    const addForm = document.getElementById('addAccountForm');
    if (addForm) {
      addForm.onsubmit = (e) => {
        e.preventDefault();
        let handle = document.getElementById('acctHandle').value.trim();
        if (!handle.startsWith('@')) handle = `@${handle}`;
        const acct = {
          id: `acct_${Date.now()}`,
          handle,
          displayName: document.getElementById('acctName').value.trim(),
          niche: document.getElementById('acctNiche').value,
          bio: document.getElementById('acctBio').value.trim(),
          oauthStatus: 'UNVERIFIED'
        };
        state.accounts.unshift(acct);
        state.demoMode = false;
        state.activeAccountId = acct.id;
        saveState();
        showToast(`${acct.handle} added (Unverified).`);
        go('accounts');
      };
    }

    document.querySelectorAll('[data-queue-oauth]').forEach((el) => {
      el.onclick = () => {
        const id = el.getAttribute('data-queue-oauth');
        const acct = state.accounts.find((a) => a.id === id);
        if (acct) {
          acct.oauthStatus = 'PENDING_OAUTH';
          saveState();
          render();
          showToast('Marked Pending OAuth (backend required).');
        }
      };
    });

    document.querySelectorAll('[data-remove-acct]').forEach((el) => {
      el.onclick = () => {
        const id = el.getAttribute('data-remove-acct');
        state.accounts = state.accounts.filter((a) => a.id !== id);
        if (state.activeAccountId === id) state.activeAccountId = state.accounts[0]?.id || null;
        saveState();
        render();
        showToast('Account removed.');
      };
    });

    document.querySelectorAll('[data-growth-tab]').forEach((el) => {
      el.onclick = () => {
        state.growthTab = el.getAttribute('data-growth-tab');
        saveState();
        render();
      };
    });

    document.querySelectorAll('[data-studio-tab]').forEach((el) => {
      el.onclick = () => {
        state.studioTab = el.getAttribute('data-studio-tab');
        saveState();
        render();
      };
    });

    const growthForm = document.getElementById('growthForm');
    if (growthForm) {
      growthForm.onsubmit = async (e) => {
        e.preventDefault();
        const topic = document.getElementById('growthTopic').value.trim();
        const lang = document.getElementById('growthLang').value;
        const kind = state.growthTab;
        aiBusy = true;
        render();

        let output = null;
        let live = false;
        try {
          const sys = 'You are ViralGrow AI, a TikTok organic-only growth strategist. No bots, fake views, or spam. Keep output practical and well-formatted.';
          const prompt = `Create a ${kind} in ${lang} for TikTok niche/topic: "${topic || 'general creator growth'}".`;
          const res = await callOptionalGemini(prompt, sys, false);
          if (res) {
            output = res;
            live = true;
          }
        } catch (err) {
          showToast(`Gemini error — loaded starter template. (${err.message})`);
        }
        if (!output) output = buildOfflineTemplate(kind, topic, topic, lang);
        state.aiHistory.unshift({
          id: `ai_${Date.now()}`,
          section: 'growth',
          kind,
          language: lang,
          live,
          output
        });
        aiBusy = false;
        saveState();
        render();
      };
    }

    const studioForm = document.getElementById('studioForm');
    if (studioForm) {
      studioForm.onsubmit = async (e) => {
        e.preventDefault();
        const topic = document.getElementById('studioTopic').value.trim();
        const lang = document.getElementById('studioLang').value;
        const kind = state.studioTab;
        aiBusy = true;
        render();

        let output = null;
        let live = false;
        try {
          const sys = 'You are ViralGrow AI Content Studio. Produce organic, high-retention TikTok copy in the exact requested language (English, Urdu script, or Roman Urdu).';
          const prompt = `Generate 3 concise ${kind} options in ${lang} for a TikTok video about "${topic}".`;
          const res = await callOptionalGemini(prompt, sys, false);
          if (res) {
            output = res;
            live = true;
          }
        } catch (err) {
          showToast(`Gemini error — loaded starter template. (${err.message})`);
        }
        if (!output) output = buildOfflineTemplate(kind, topic, topic, lang);
        state.aiHistory.unshift({
          id: `ai_${Date.now()}`,
          section: 'studio',
          kind,
          language: lang,
          live,
          output
        });
        aiBusy = false;
        saveState();
        render();
      };
    }

    const hashtagForm = document.getElementById('hashtagForm');
    if (hashtagForm) {
      hashtagForm.onsubmit = async (e) => {
        e.preventDefault();
        const topic = document.getElementById('hashtagTopic').value.trim();
        aiBusy = true;
        render();
        let tags = null;
        let live = false;
        try {
          const sys = 'Return ONLY a JSON array of 8 TikTok hashtags with keys: tag (starting with #), tier ("Niche"|"Core"|"Broad"), competition ("Low"|"Medium"|"High").';
          const res = await callOptionalGemini(`Hashtags for TikTok topic: "${topic}"`, sys, true);
          if (res) {
            const parsed = JSON.parse(res);
            if (Array.isArray(parsed) && parsed.length) {
              tags = parsed.slice(0, 12).map((t) => ({
                tag: String(t.tag || '#tiktok'),
                tier: String(t.tier || 'Core'),
                competition: String(t.competition || 'Medium')
              }));
              live = true;
            }
          }
        } catch (err) {
          showToast('Loaded starter hashtag pack.');
        }
        if (!tags) tags = buildOfflineHashtags(topic);
        state.lastHashtagPack = { topic, tags, live };
        aiBusy = false;
        saveState();
        render();
      };
    }

    const copyAllBtn = document.getElementById('copyAllTagsBtn');
    if (copyAllBtn && state.lastHashtagPack) {
      copyAllBtn.onclick = () => copyText(state.lastHashtagPack.tags.map((t) => t.tag).join(' '), 'All hashtags copied!');
    }

    document.querySelectorAll('[data-copy-tag]').forEach((el) => {
      el.onclick = () => copyText(el.getAttribute('data-copy-tag'), `Copied ${el.getAttribute('data-copy-tag')}`);
    });

    document.querySelectorAll('[data-copy-id]').forEach((el) => {
      el.onclick = () => {
        const item = state.aiHistory.find((h) => h.id === el.getAttribute('data-copy-id'));
        if (item) copyText(item.output);
      };
    });

    document.querySelectorAll('[data-save-draft]').forEach((el) => {
      el.onclick = () => {
        const item = state.aiHistory.find((h) => h.id === el.getAttribute('data-save-draft'));
        if (item) openNewDraftModal({ title: `${item.kind} Draft`, language: item.language, caption: item.output });
      };
    });

    document.querySelectorAll('[data-cal-filter]').forEach((el) => {
      el.onclick = () => {
        state.calendarFilter = el.getAttribute('data-cal-filter');
        saveState();
        render();
      };
    });

    const openDraftBtn = document.getElementById('openNewDraftModal');
    if (openDraftBtn) openDraftBtn.onclick = () => openNewDraftModal();

    document.querySelectorAll('[data-cal-reminder]').forEach((el) => {
      el.onclick = () => {
        const c = state.calendar.find((x) => x.id === el.getAttribute('data-cal-reminder'));
        if (c) { c.reminder = !c.reminder; saveState(); render(); }
      };
    });

    document.querySelectorAll('[data-cal-post]').forEach((el) => {
      el.onclick = () => {
        const c = state.calendar.find((x) => x.id === el.getAttribute('data-cal-post'));
        if (c) { c.status = 'POSTED'; saveState(); render(); showToast('Marked as Posted!'); }
      };
    });

    document.querySelectorAll('[data-cal-del]').forEach((el) => {
      el.onclick = () => {
        const id = el.getAttribute('data-cal-del');
        state.calendar = state.calendar.filter((x) => x.id !== id);
        saveState();
        render();
      };
    });

    const toggleDemo = document.getElementById('toggleDemoBtn');
    if (toggleDemo) {
      toggleDemo.onclick = () => {
        state.demoMode = !state.demoMode;
        state.activeAccountId = state.demoMode ? DEMO_ACCOUNTS[0].id : (state.accounts[0]?.id || null);
        saveState();
        render();
      };
    }

    const toggleRem = document.getElementById('toggleRemindersBtn');
    if (toggleRem) {
      toggleRem.onclick = () => {
        state.remindersEnabled = !state.remindersEnabled;
        saveState();
        render();
      };
    }

    const langSel = document.getElementById('settingsLangSelect');
    if (langSel) {
      langSel.onchange = () => {
        state.defaultLanguage = langSel.value;
        saveState();
        showToast(`Default language set to ${state.defaultLanguage}`);
      };
    }

    const saveKeyBtn = document.getElementById('saveKeyBtn');
    if (saveKeyBtn) {
      saveKeyBtn.onclick = () => {
        state.userGeminiKey = document.getElementById('geminiKeyInput').value.trim();
        saveState();
        render();
        showToast(state.userGeminiKey ? 'Gemini API key saved in this browser.' : 'API key cleared.');
      };
    }

    const clearKeyBtn = document.getElementById('clearKeyBtn');
    if (clearKeyBtn) {
      clearKeyBtn.onclick = () => {
        state.userGeminiKey = '';
        saveState();
        render();
        showToast('Gemini API key cleared.');
      };
    }

    const markAllBtn = document.getElementById('markAllReadBtn');
    if (markAllBtn) {
      markAllBtn.onclick = () => {
        state.notifications.forEach((n) => { n.read = true; });
        saveState();
        render();
      };
    }

    const exportBtn = document.getElementById('exportBackupBtn');
    if (exportBtn) {
      exportBtn.onclick = () => {
        const safeBackup = {
          app: 'ViralGrow AI PWA',
          version: 1,
          exportedAt: new Date().toISOString(),
          defaultLanguage: state.defaultLanguage,
          remindersEnabled: state.remindersEnabled,
          accounts: state.accounts,
          calendar: state.calendar,
          aiHistory: state.aiHistory,
          lastHashtagPack: state.lastHashtagPack
        };
        const blob = new Blob([JSON.stringify(safeBackup, null, 2)], { type: 'application/json' });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `viralgrow-ai-backup-${new Date().toISOString().slice(0, 10)}.json`;
        a.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
        showToast('Backup JSON downloaded (API key excluded).');
      };
    }

    const importInput = document.getElementById('importBackupInput');
    if (importInput) {
      importInput.onchange = (e) => {
        const file = e.target.files && e.target.files[0];
        if (!file) return;
        const reader = new FileReader();
        reader.onload = () => {
          try {
            const parsed = JSON.parse(String(reader.result || '{}'));
            if (Array.isArray(parsed.accounts)) state.accounts = parsed.accounts;
            if (Array.isArray(parsed.calendar)) state.calendar = parsed.calendar;
            if (Array.isArray(parsed.aiHistory)) state.aiHistory = parsed.aiHistory;
            if (parsed.lastHashtagPack && Array.isArray(parsed.lastHashtagPack.tags)) {
              state.lastHashtagPack = parsed.lastHashtagPack;
            }
            if (['English', 'Urdu', 'Roman Urdu'].includes(parsed.defaultLanguage)) {
              state.defaultLanguage = parsed.defaultLanguage;
            }
            if (typeof parsed.remindersEnabled === 'boolean') {
              state.remindersEnabled = parsed.remindersEnabled;
            }
            saveState();
            render();
            showToast('Backup restored successfully!');
          } catch {
            showToast('Invalid backup JSON file.');
          }
        };
        reader.readAsText(file);
      };
    }

    document.querySelectorAll('[data-read-notif]').forEach((el) => {
      el.onclick = () => {
        const n = state.notifications.find((x) => x.id === el.getAttribute('data-read-notif'));
        if (n) { n.read = true; saveState(); render(); }
      };
    });
  }

  // Global controls
  document.getElementById('exitDemoBtn').onclick = () => {
    state.demoMode = false;
    state.activeAccountId = state.accounts[0]?.id || null;
    saveState();
    render();
    showToast('Exited Demo Mode.');
  };

  document.getElementById('notifBellBtn').onclick = () => go('settings');
  document.getElementById('installTopBtn').onclick = triggerInstall;
  document.getElementById('installBannerBtn').onclick = triggerInstall;
  document.getElementById('dismissInstallBtn').onclick = () => {
    state.installDismissed = true;
    saveState();
    updateInstallUi();
  };

  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    deferredInstallPrompt = e;
    updateInstallUi();
  });

  window.addEventListener('appinstalled', () => {
    deferredInstallPrompt = null;
    updateInstallUi();
    showToast('ViralGrow AI installed to your home screen!');
  });

  window.addEventListener('resize', () => requestAnimationFrame(drawActiveCharts));

  const canRegisterSw =
    'serviceWorker' in navigator &&
    (location.protocol === 'https:' || location.protocol === 'http:') &&
    location.hostname !== 'appassets.androidplatform.net';

  if (canRegisterSw) {
    window.addEventListener('load', () => {
      navigator.serviceWorker.register('./sw.js').catch(() => {});
    });
  }

  render();
})();
