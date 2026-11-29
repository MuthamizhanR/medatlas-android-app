/* ==========================================================================
   MedAtlas OS v4.0 — Zero-Obstruction Topbar Forest Focus, Persistent Data,
   FSRS Cards, Gesture Video Studio & Native Offline Samsung Notes PDF Editor
   ========================================================================== */
(() => {
  const bridge = () => window.AndroidBridge || window.MedAtlasNative || {};
  const haptic = (type = 'tick') => {
    try { const b = bridge(); if (typeof b.haptic === 'function') b.haptic(type); } catch (_) {}
  };

  /* ------------------------------------------------------------------------
     0. PERSISTENT DATA FOLDER SYNC (MedAtlasData)
     ------------------------------------------------------------------------ */
  const DataStore = {
    save(key, obj) {
      const json = typeof obj === 'string' ? obj : JSON.stringify(obj);
      try { localStorage.setItem(key, json); } catch (_) {}
      try { const b = bridge(); if (typeof b.saveDataFile === 'function') b.saveDataFile(`${key}.json`, json); } catch (_) {}
    },
    load(key, fallback) {
      try { const l = localStorage.getItem(key); if (l) return JSON.parse(l); } catch (_) {}
      try {
        const b = bridge();
        if (typeof b.loadDataFile === 'function') {
          const d = b.loadDataFile(`${key}.json`);
          if (d) { localStorage.setItem(key, d); return JSON.parse(d); }
        }
      } catch (_) {}
      return fallback;
    }
  };

  /* ------------------------------------------------------------------------
     1. ANIMATED BOOT / LOADING SCREEN
     ------------------------------------------------------------------------ */
  function mountBootSplash() {
    if (document.getElementById('ma-boot-splash')) return;
    const splash = document.createElement('div');
    splash.id = 'ma-boot-splash';
    splash.innerHTML = `
      <div class="ma-boot-logo-wrap">
        <div class="ma-boot-ring"></div>
        <svg width="84" height="84" viewBox="0 0 108 108" fill="none">
          <defs>
            <linearGradient id="maGrad" x1="28" y1="22" x2="80" y2="86" gradientUnits="userSpaceOnUse">
              <stop offset="0%" stop-color="#38BDF8"/>
              <stop offset="100%" stop-color="#2DD4BF"/>
            </linearGradient>
          </defs>
          <path d="M54 14L86 32.5V69.5L54 88L22 69.5V32.5L54 14Z" stroke="url(#maGrad)" stroke-width="2.5" fill="rgba(20,20,31,0.85)"/>
          <path d="M48 31H60V45H74V57H60V71H48V57H34V45H48V31Z" fill="url(#maGrad)" opacity="0.92"/>
          <path class="ma-boot-ecg" d="M26 51H41L45 40L51 62L57 37L62 56L66 51H82" stroke="#0a0a14" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
      </div>
      <div class="ma-boot-title">MEDATLAS OS</div>
      <div class="ma-boot-sub">Offline Clinical Studio · v4.0</div>
      <div class="ma-boot-bar-track"><div class="ma-boot-bar-fill" id="ma-boot-fill"></div></div>
    `;
    document.body.appendChild(splash);
    const fill = splash.querySelector('#ma-boot-fill');
    requestAnimationFrame(() => { fill.style.width = '48%'; });
    setTimeout(() => { fill.style.width = '86%'; }, 240);
    setTimeout(() => { fill.style.width = '100%'; }, 520);
    setTimeout(() => {
      splash.classList.add('ma-boot-exit');
      haptic('confirm');
      setTimeout(() => splash.remove(), 500);
    }, 760);
  }

  document.addEventListener('click', (e) => {
    if (e.target.closest('button, .pill, .os-btn, [data-view], .q-opt, .ma-chip, .sn-btn, .sn-nib-btn')) haptic('tick');
  }, { passive: true });

  /* ------------------------------------------------------------------------
     2. PROCEDURAL WEB AUDIO AMBIENT ENGINE
     ------------------------------------------------------------------------ */
  let audioCtx = null, noiseNode = null;
  function setAmbientSound(mode) {
    try {
      if (noiseNode) { noiseNode.stop(); noiseNode.disconnect(); noiseNode = null; }
      if (mode === 'off') return;
      const AC = window.AudioContext || window.webkitAudioContext;
      if (!audioCtx) audioCtx = new AC();
      if (audioCtx.state === 'suspended') audioCtx.resume();
      const bufSize = audioCtx.sampleRate * 3;
      const buffer = audioCtx.createBuffer(1, bufSize, audioCtx.sampleRate);
      const data = buffer.getChannelData(0);
      let lastOut = 0;
      for (let i = 0; i < bufSize; i++) {
        const w = Math.random() * 2 - 1;
        if (mode === 'brown') { data[i] = (lastOut + 0.02 * w) / 1.02; lastOut = data[i]; data[i] *= 2.8; }
        else { data[i] = (lastOut * 0.72 + w * 0.28) * 0.55; lastOut = data[i]; }
      }
      noiseNode = audioCtx.createBufferSource();
      noiseNode.buffer = buffer;
      noiseNode.loop = true;
      const g = audioCtx.createGain();
      g.gain.value = 0.14;
      noiseNode.connect(g).connect(audioCtx.destination);
      noiseNode.start();
    } catch (_) {}
  }

  /* ------------------------------------------------------------------------
     3. ZERO-OBSTRUCTION TOPBAR FOCUS FOREST + COMMAND PALETTE
     ------------------------------------------------------------------------ */
  const SPECIES = [
    { id: 'cedar',  name: 'Clinical Cedar',  emoji: '🌲', leaf: '#2ecc71', leaf2: '#1e8449' },
    { id: 'sakura', name: 'Sakura Synapse',  emoji: '🌸', leaf: '#f48fb1', leaf2: '#d81b60' },
    { id: 'ginkgo', name: 'Ginkgo Focus',    emoji: '🌿', leaf: '#f4d03f', leaf2: '#d4ac0d' },
    { id: 'cypress',name: 'Emerald Cypress', emoji: '🌴', leaf: '#2dd4bf', leaf2: '#117a65' }
  ];

  function renderTreeSvg(progress, sp) {
    const stage = progress < 0.2 ? 0 : progress < 0.45 ? 1 : progress < 0.75 ? 2 : 3;
    const trunkH = 22 + progress * 46, trunkY = 122 - trunkH, sc = Math.max(0.25, progress);
    return `
      <svg class="ma-forest-tree-svg" viewBox="0 0 150 150" fill="none">
        <ellipse cx="75" cy="126" rx="46" ry="11" fill="#1e293b" stroke="${sp.leaf2}" stroke-opacity="0.35"/>
        <ellipse cx="75" cy="124" rx="34" ry="7" fill="#2d241c"/>
        ${stage === 0 ? `
          <ellipse cx="75" cy="120" rx="7" ry="5" fill="#d4ac0d"/>
          <path d="M75 118 Q75 104 66 99" stroke="${sp.leaf}" stroke-width="3.2" stroke-linecap="round"/>
          <path d="M75 118 Q76 106 85 101" stroke="${sp.leaf}" stroke-width="3.2" stroke-linecap="round"/>
        ` : `
          <path d="M75 123 L75 ${trunkY}" stroke="#8d6e63" stroke-width="${4 + progress * 5}" stroke-linecap="round"/>
          ${stage >= 2 ? `
            <path d="M75 ${trunkY + 24} L${75 - 16 * sc} ${trunkY + 10}" stroke="#8d6e63" stroke-width="3.5" stroke-linecap="round"/>
            <path d="M75 ${trunkY + 18} L${75 + 17 * sc} ${trunkY + 5}" stroke="#8d6e63" stroke-width="3.5" stroke-linecap="round"/>
          ` : ''}
          <circle cx="75" cy="${trunkY - 6}" r="${18 + 20 * sc}" fill="${sp.leaf2}" opacity="0.92"/>
          <circle cx="${75 - 16 * sc}" cy="${trunkY + 4}" r="${12 + 13 * sc}" fill="${sp.leaf}" opacity="0.9"/>
          <circle cx="${75 + 16 * sc}" cy="${trunkY + 4}" r="${12 + 13 * sc}" fill="${sp.leaf}" opacity="0.9"/>
          <circle cx="75" cy="${trunkY - 14 * sc}" r="${11 + 14 * sc}" fill="${sp.leaf}" opacity="0.95"/>
          ${stage === 3 ? `<circle cx="48" cy="46" r="2.8" fill="#fef08a"/><circle cx="104" cy="52" r="2.4" fill="#fef08a"/><circle cx="76" cy="24" r="3" fill="#fef08a"/>` : ''}
        `}
      </svg>`;
  }

  let openForestModal = () => {}, openFsrsModal = () => {}, openCmdModal = () => {};

  function mountTopbarControls() {
    const todayKey = new Date().toISOString().slice(0, 10);
    let garden = DataStore.load('medatlas_forest_garden', { date: todayKey, trees: [], totalMins: 0 });
    if (garden.date !== todayKey) garden = { date: todayKey, trees: [], totalMins: 0 };

    let durationMins = 25, remainingSec = 25 * 60, timerId = null, speciesIdx = 0, soundMode = 'off';

    // Mount cleanly inside .os-topbar (ZERO bottom screen obstruction!)
    const topbar = document.querySelector('.os-topbar');
    const grp = document.createElement('div');
    grp.className = 'ma-topbar-group';
    grp.innerHTML = `
      <button id="ma-forest-topbtn" title="Open Focus Forest">
        <span id="ma-top-emoji">🌱</span>
        <span id="ma-top-time">25:00</span>
      </button>
      <button id="ma-cmd-topbtn" title="Command Palette (Ctrl+K)">⌘</button>
    `;
    if (topbar) topbar.appendChild(grp);
    else document.body.appendChild(grp);

    const topForestBtn = grp.querySelector('#ma-forest-topbtn');
    const topCmdBtn = grp.querySelector('#ma-cmd-topbtn');

    const modal = document.createElement('div');
    modal.id = 'ma-forest-modal';
    modal.className = 'ma-modal-backdrop';
    modal.innerHTML = `
      <div class="ma-modal-card">
        <div class="ma-forest-header">
          <h3>🌲 MedAtlas Focus Forest</h3>
          <button class="ma-chip" id="ma-forest-close">✕</button>
        </div>
        <div class="ma-forest-stage">
          <svg class="ma-forest-ring-svg" width="210" height="210" viewBox="0 0 210 210">
            <circle cx="105" cy="105" r="94" stroke="rgba(154,165,180,0.14)" stroke-width="8" fill="none"/>
            <circle id="ma-ring-prog" cx="105" cy="105" r="94" stroke="#2ecc71" stroke-width="8" stroke-linecap="round"
              fill="none" stroke-dasharray="590.6" stroke-dashoffset="590.6" style="transition:stroke-dashoffset .6s ease;"/>
          </svg>
          <div id="ma-tree-holder"></div>
        </div>
        <div class="ma-forest-clock" id="ma-forest-clock">25:00</div>
        <div class="ma-forest-stage-label" id="ma-forest-stage-lbl">Plant a seed · Stay focused to grow your tree</div>
        <div class="ma-forest-row" id="ma-dur-row">
          ${[15, 25, 50, 90].map(m => `<button class="ma-chip ${m === 25 ? 'active' : ''}" data-dur="${m}">${m}m</button>`).join('')}
        </div>
        <div class="ma-forest-row" id="ma-sp-row">
          ${SPECIES.map((s, i) => `<button class="ma-chip ${i === 0 ? 'active' : ''}" data-sp="${i}">${s.emoji} ${s.name.split(' ')[0]}</button>`).join('')}
        </div>
        <div class="ma-forest-row" id="ma-snd-row">
          <button class="ma-chip active" data-snd="off">🔕 Silent</button>
          <button class="ma-chip" data-snd="rain">🌧️ Rain</button>
          <button class="ma-chip" data-snd="brown">🌊 Brown Noise</button>
        </div>
        <button class="ma-forest-cta" id="ma-forest-toggle">🌱 Plant Tree & Focus</button>
        <div class="ma-garden-plot">
          <div style="display:flex;justify-content:space-between;font-size:12px;color:var(--ma-dim);font-weight:700;">
            <span>TODAY'S CLINICAL FOREST</span>
            <span id="ma-garden-stats" style="color:#a7f3d0;">${garden.trees.length} trees · ${garden.totalMins}m</span>
          </div>
          <div class="ma-garden-trees" id="ma-garden-trees"></div>
        </div>
      </div>`;
    document.body.appendChild(modal);

    const fmt = (s) => `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
    const ringEl = modal.querySelector('#ma-ring-prog');
    const treeHolder = modal.querySelector('#ma-tree-holder');
    const clockEl = modal.querySelector('#ma-forest-clock');
    const stageLbl = modal.querySelector('#ma-forest-stage-lbl');
    const toggleBtn = modal.querySelector('#ma-forest-toggle');
    const gardenTreesEl = modal.querySelector('#ma-garden-trees');
    const gardenStatsEl = modal.querySelector('#ma-garden-stats');

    const updateUI = () => {
      const sp = SPECIES[speciesIdx], total = durationMins * 60;
      const prog = Math.max(0, Math.min(1, (total - remainingSec) / total));
      const tStr = fmt(remainingSec);
      clockEl.textContent = tStr;
      topForestBtn.querySelector('#ma-top-time').textContent = tStr;
      topForestBtn.querySelector('#ma-top-emoji').textContent = timerId ? sp.emoji : '🌱';
      topForestBtn.classList.toggle('running', Boolean(timerId));

      ringEl.style.stroke = sp.leaf;
      ringEl.style.strokeDashoffset = String(590.6 * (1 - prog));
      treeHolder.innerHTML = renderTreeSvg(timerId ? Math.max(0.08, prog) : 0.05, sp);

      if (!timerId) stageLbl.textContent = `Ready to plant ${sp.name} (${durationMins} min)`;
      else if (prog < 0.25) stageLbl.textContent = '🌱 Sprouting — stay in deep focus...';
      else if (prog < 0.65) stageLbl.textContent = '🌿 Growing strong — keep pushing!';
      else stageLbl.textContent = '🌳 Almost full bloom — finish strong!';

      gardenStatsEl.textContent = `${garden.trees.length} trees · ${garden.totalMins}m focused`;
      gardenTreesEl.innerHTML = garden.trees.length
        ? garden.trees.map(t => `<span title="${t.mins}m ${t.species}">${t.emoji}</span>`).join('')
        : '<span style="font-size:12px;color:var(--ma-dim);">Complete a session to plant your first tree today.</span>';
    };

    toggleBtn.addEventListener('click', () => {
      if (timerId) {
        clearInterval(timerId); timerId = null; setAmbientSound('off');
        remainingSec = durationMins * 60; toggleBtn.textContent = '🌱 Plant Tree & Focus'; toggleBtn.classList.remove('stop');
        haptic('error'); updateUI(); return;
      }
      haptic('confirm'); setAmbientSound(soundMode);
      toggleBtn.textContent = '✕ Give Up Session'; toggleBtn.classList.add('stop');
      timerId = setInterval(() => {
        if (remainingSec > 1) { remainingSec--; updateUI(); }
        else {
          clearInterval(timerId); timerId = null; setAmbientSound('off');
          const sp = SPECIES[speciesIdx];
          garden.trees.push({ emoji: sp.emoji, species: sp.name, mins: durationMins, at: Date.now() });
          garden.totalMins += durationMins;
          DataStore.save('medatlas_forest_garden', garden);
          remainingSec = durationMins * 60; toggleBtn.textContent = '🌱 Plant Another Tree'; toggleBtn.classList.remove('stop');
          haptic('heavy'); updateUI(); stageLbl.textContent = `🎉 ${sp.name} planted in your Clinical Forest!`;
        }
      }, 1000);
      updateUI();
    });

    modal.querySelector('#ma-dur-row').addEventListener('click', (e) => {
      const b = e.target.closest('[data-dur]'); if (!b || timerId) return;
      durationMins = Number(b.dataset.dur); remainingSec = durationMins * 60;
      modal.querySelectorAll('#ma-dur-row .ma-chip').forEach(x => x.classList.remove('active')); b.classList.add('active'); updateUI();
    });
    modal.querySelector('#ma-sp-row').addEventListener('click', (e) => {
      const b = e.target.closest('[data-sp]'); if (!b) return;
      speciesIdx = Number(b.dataset.sp);
      modal.querySelectorAll('#ma-sp-row .ma-chip').forEach(x => x.classList.remove('active')); b.classList.add('active'); updateUI();
    });
    modal.querySelector('#ma-snd-row').addEventListener('click', (e) => {
      const b = e.target.closest('[data-snd]'); if (!b) return;
      soundMode = b.dataset.snd;
      modal.querySelectorAll('#ma-snd-row .ma-chip').forEach(x => x.classList.remove('active')); b.classList.add('active');
      if (timerId) setAmbientSound(soundMode);
    });

    openForestModal = () => { modal.classList.add('open'); updateUI(); };
    topForestBtn.addEventListener('click', openForestModal);
    modal.querySelector('#ma-forest-close').addEventListener('click', () => modal.classList.remove('open'));
    modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });
    updateUI();

    // Command Palette Modal
    const cmdModal = document.createElement('div');
    cmdModal.id = 'ma-cmd-modal';
    cmdModal.className = 'ma-modal-backdrop';
    cmdModal.innerHTML = `<div class="ma-modal-card" style="padding:14px;"><input class="ma-cmd-input" id="ma-cmd-search" placeholder="Jump to Focus Forest, Samsung Notes PDF, FSRS Cards, Videos..." /><div id="ma-cmd-list"></div></div>`;
    document.body.appendChild(cmdModal);
    const actions = [
      { label: '🌲 Open Focus Forest Garden', run: () => openForestModal() },
      { label: '✍️ Open Samsung Notes Offline PDF Studio', run: () => document.querySelector('[data-view="pdf"]')?.click() },
      { label: '🧠 Open FSRS Active-Recall Flashcards', run: () => openFsrsModal() },
      { label: '🎬 Open Video Lecture Studio', run: () => document.querySelector('[data-view="videos"], [data-view="video"]')?.click() },
      { label: '⚡ Switch to QBank / MCQs', run: () => document.querySelector('[data-view="atlas"], [data-view="qbank"]')?.click() },
      { label: '📺 Enter Picture-in-Picture (PiP)', run: () => { const b = bridge(); if (b.enterPip) b.enterPip(); } },
      { label: '💾 Show Persistent MedAtlasData Folder', run: () => { const b = bridge(); alert('Persistent Data Folder:\n' + (b.getDataDirPath ? b.getDataDirPath() : 'IndexedDB / localStorage')); } }
    ];
    const listEl = cmdModal.querySelector('#ma-cmd-list'), searchEl = cmdModal.querySelector('#ma-cmd-search');
    const renderList = (q = '') => {
      const n = q.trim().toLowerCase(); listEl.innerHTML = '';
      actions.filter(a => a.label.toLowerCase().includes(n)).forEach(a => {
        const btn = document.createElement('button'); btn.className = 'ma-cmd-item';
        btn.innerHTML = `<span>${a.label}</span><span style="opacity:.4">↵</span>`;
        btn.onclick = () => { cmdModal.classList.remove('open'); haptic('confirm'); a.run(); };
        listEl.appendChild(btn);
      });
    };
    searchEl.addEventListener('input', () => renderList(searchEl.value));
    openCmdModal = () => { cmdModal.classList.add('open'); renderList(''); searchEl.value = ''; searchEl.focus(); };
    topCmdBtn.addEventListener('click', openCmdModal);
    cmdModal.addEventListener('click', (e) => { if (e.target === cmdModal) cmdModal.classList.remove('open'); });
    document.addEventListener('keydown', (e) => { if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') { e.preventDefault(); openCmdModal(); } });
  }

  /* ------------------------------------------------------------------------
     4. FSRS ACTIVE-RECALL FLASHCARD STUDIO
     ------------------------------------------------------------------------ */
  function mountFsrsStudio() {
    let cards = DataStore.load('medatlas_fsrs_cards', [
      { id: 'c1', front: 'Classic Triad of Normal Pressure Hydrocephalus (NPH)?', back: 'Wet (incontinence), Wobbly (magnetic gait), Wacky (dementia)', due: 0, reps: 0 },
      { id: 'c2', front: 'First-line cardiac membrane stabilizer in Severe Hyperkalemia?', back: 'IV Calcium Gluconate 10% (acts in 1–3 min)', due: 0, reps: 0 }
    ]);
    const modal = document.createElement('div');
    modal.id = 'ma-fsrs-modal'; modal.className = 'ma-modal-backdrop';
    modal.innerHTML = `
      <div class="ma-modal-card">
        <div class="ma-forest-header"><h3>🧠 FSRS Active-Recall Deck</h3><button class="ma-chip" id="ma-fsrs-close">✕</button></div>
        <div id="ma-fsrs-count" style="font-size:12px;color:var(--ma-dim);"></div>
        <div class="ma-fsrs-card" id="ma-fsrs-card"></div>
        <div class="ma-fsrs-rate-row" id="ma-fsrs-rates" style="display:none;">
          <button class="ma-fsrs-btn" data-grade="1" style="border-color:#c0392b;color:#f5b7b1;">Again · 1m</button>
          <button class="ma-fsrs-btn" data-grade="2" style="border-color:#d4ac0d;color:#f9e79f;">Hard · 10m</button>
          <button class="ma-fsrs-btn" data-grade="3" style="border-color:#1e8449;color:#a9dfbf;">Good · 1d</button>
          <button class="ma-fsrs-btn" data-grade="4" style="border-color:#1a5276;color:#aed6f1;">Easy · 4d</button>
        </div>
        <button class="ma-chip" id="ma-fsrs-add" style="width:100%;margin-top:12px;">+ New Clinical Pearl Card</button>
      </div>`;
    document.body.appendChild(modal);
    let activeCard = null, revealed = false;
    const cardEl = modal.querySelector('#ma-fsrs-card'), ratesEl = modal.querySelector('#ma-fsrs-rates'), countEl = modal.querySelector('#ma-fsrs-count');
    const renderDeck = () => {
      const due = cards.filter(c => (c.due || 0) <= Date.now());
      countEl.textContent = `${due.length} due now · ${cards.length} total cards`;
      activeCard = due[0] || cards[0] || null; revealed = false; ratesEl.style.display = 'none';
      cardEl.innerHTML = activeCard
        ? `<div style="font-size:11px;text-transform:uppercase;letter-spacing:.12em;color:#76d7c4;">Tap to reveal</div><div style="font-size:16px;font-weight:700;color:#fff;">${activeCard.front}</div>`
        : `<div style="color:var(--ma-dim);">No flashcards yet.</div>`;
    };
    cardEl.addEventListener('click', () => {
      if (!activeCard || revealed) return; revealed = true; haptic('confirm');
      cardEl.innerHTML = `<div style="font-size:13px;color:var(--ma-dim);">${activeCard.front}</div><div style="width:40px;height:1px;background:var(--ma-line);"></div><div style="font-size:15px;font-weight:700;color:#a7f3d0;">${activeCard.back}</div>`;
      ratesEl.style.display = 'grid';
    });
    ratesEl.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-grade]'); if (!btn || !activeCard) return;
      const g = Number(btn.dataset.grade);
      activeCard.due = Date.now() + (g === 1 ? 1 : g === 2 ? 10 : g === 3 ? 1440 : 5760) * 60000;
      DataStore.save('medatlas_fsrs_cards', cards); haptic('confirm'); renderDeck();
    });
    modal.querySelector('#ma-fsrs-add').addEventListener('click', () => {
      const front = prompt('Flashcard Question:'); if (!front) return;
      const back = prompt('High-Yield Answer:'); if (!back) return;
      cards.unshift({ id: `c_${Date.now()}`, front, back, due: 0, reps: 0 });
      DataStore.save('medatlas_fsrs_cards', cards); renderDeck();
    });
    openFsrsModal = () => { modal.classList.add('open'); renderDeck(); };
    modal.querySelector('#ma-fsrs-close').addEventListener('click', () => modal.classList.remove('open'));
    modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });
  }

  /* ------------------------------------------------------------------------
     5. AUTHENTIC SAMSUNG NOTES OFFLINE PDF STUDIO (Native PdfRenderer)
     ------------------------------------------------------------------------ */
  function mountSamsungNotesPdfStudio() {
    const wrap = document.getElementById('pdfStudioWrap');
    if (!wrap || document.getElementById('ma-snotes-shell')) return;

    // Hide legacy iframe & generic overlay canvas
    const oldFrame = document.getElementById('pdfFrame');
    const oldCanvas = document.getElementById('pdfAnnotCanvas');
    if (oldFrame) oldFrame.style.display = 'none';
    if (oldCanvas) oldCanvas.style.display = 'none';

    const shell = document.createElement('div');
    shell.id = 'ma-snotes-shell';
    shell.innerHTML = `
      <div class="sn-topbar">
        <div class="sn-doc-meta">
          <button class="sn-btn" id="snThumbToggle" title="Pages">📑</button>
          <span class="sn-doc-title" id="snDocTitle">Select a PDF</span>
          <span class="sn-status-pill" id="snStatusPill">Offline Ready</span>
        </div>
        <div class="sn-controls">
          <button class="sn-btn" id="snPrevPage">◀</button>
          <span id="snPageLbl" style="font-size:12px;font-weight:700;color:#e6eaf0;min-width:68px;text-align:center;">0 / 0</span>
          <button class="sn-btn" id="snNextPage">▶</button>
          <button class="sn-btn active" id="snModeBtn">✍️ S-Pen Edit</button>
          <button class="sn-btn" id="snZoomOut">−</button>
          <span id="snZoomLbl" style="font-size:11.5px;color:var(--ma-dim);min-width:38px;text-align:center;">100%</span>
          <button class="sn-btn" id="snZoomIn">+</button>
          <button class="sn-btn" id="snUndoBtn">↶</button>
          <button class="sn-btn" id="snClearPageBtn">🗑</button>
          <button class="sn-btn primary" id="snExportBtn">💾 Export</button>
        </div>
      </div>

      <div class="sn-pen-bar">
        <button class="sn-nib-btn active" data-tool="fountain">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 19l7-7 3 3-7 7-3-3z"/><path d="M18 13l-1.5-7.5L2 2l3.5 14.5L13 18l5-5z"/></svg>
          <span>Fountain</span>
        </button>
        <button class="sn-nib-btn" data-tool="ballpoint">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 3a2.83 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5L17 3z"/></svg>
          <span>Ballpoint</span>
        </button>
        <button class="sn-nib-btn" data-tool="highlighter">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 11l-6 6v3h9l3-3"/><path d="M22 12l-4.6 4.6a2 2 0 0 1-2.8 0l-5.2-5.2a2 2 0 0 1 0-2.8L14 4"/></svg>
          <span>Highlight</span>
        </button>
        <button class="sn-nib-btn" data-tool="arrow">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="5" y1="19" x2="19" y2="5"/><polyline points="9 5 19 5 19 15"/></svg>
          <span>Arrow</span>
        </button>
        <button class="sn-nib-btn" data-tool="rect">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="5" width="18" height="14" rx="2"/></svg>
          <span>Box</span>
        </button>
        <button class="sn-nib-btn" data-tool="text">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="4 7 4 4 20 4 20 7"/><line x1="9" y1="20" x2="15" y2="20"/><line x1="12" y1="4" x2="12" y2="20"/></svg>
          <span>Text</span>
        </button>
        <button class="sn-nib-btn" data-tool="sticky">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M15.5 3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V8.5L15.5 3Z"/><polyline points="15 3 15 9 21 9"/></svg>
          <span>Sticky</span>
        </button>
        <button class="sn-nib-btn" data-tool="eraser">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 20H7L3 16c-1-1-1-2.5 0-3.4L13.4 2.2c1-1 2.5-1 3.4 0l5 5c1 1 1 2.5 0 3.4L12 20"/></svg>
          <span>Eraser</span>
        </button>

        <div class="sn-divider"></div>
        <!-- Favorite Pen Presets (Samsung Notes signature) -->
        <button class="sn-fav-btn" data-fav="fountain|#1a5276|2.5"><span class="sn-fav-dot" style="background:#38bdf8"></span>Blue Pen</button>
        <button class="sn-fav-btn" data-fav="highlighter|#facc15|14"><span class="sn-fav-dot" style="background:#facc15"></span>Yellow Hi</button>
        <button class="sn-fav-btn" data-fav="ballpoint|#e74c3c|3"><span class="sn-fav-dot" style="background:#e74c3c"></span>Red Note</button>

        <div class="sn-divider"></div>
        <span class="sn-swatch active" data-color="#1a5276" style="background:#1a5276"></span>
        <span class="sn-swatch" data-color="#e74c3c" style="background:#e74c3c"></span>
        <span class="sn-swatch" data-color="#1e8449" style="background:#1e8449"></span>
        <span class="sn-swatch" data-color="#facc15" style="background:#facc15"></span>
        <span class="sn-swatch" data-color="#884ea0" style="background:#884ea0"></span>
        <span class="sn-swatch" data-color="#111827" style="background:#111827"></span>
        <input id="snSizeRange" type="range" min="1" max="18" value="3" style="width:66px;accent-color:#38bdf8;" />
      </div>

      <div class="sn-workspace">
        <div class="sn-thumb-rail" id="snThumbRail"></div>
        <div class="sn-canvas-viewport" id="snViewport">
          <div class="sn-offline-gate" id="snOfflineGate" style="display:none;">
            <div style="font-size:38px;">📥</div>
            <h3 id="snGateTitle" style="font-family:var(--serif);color:#fff;font-size:17px;">Offline PDF Required</h3>
            <p id="snGateDesc" style="font-size:13px;color:var(--ma-dim);line-height:1.5;">MedAtlas downloads PDFs once into your persistent <b>MedAtlasData</b> folder so you can view & annotate with S-Pen 100% offline — zero Google Drive redirects.</p>
            <button class="sn-btn primary" id="snDownloadBtn" style="padding:11px 20px;font-size:13.5px;">⬇ Download Offline Now</button>
            <div id="snGateErr" style="font-size:12px;color:#f5b7b1;display:none;"></div>
          </div>

          <div class="sn-page-frame" id="snPageFrame" style="display:none;width:100%;max-width:860px;">
            <img class="sn-page-img" id="snPageImg" alt="PDF Page" />
            <canvas class="sn-ink-canvas edit-active" id="snInkCanvas"></canvas>
          </div>
        </div>
      </div>
    `;
    wrap.appendChild(shell);

    // State
    let curPdf = null, pageIdx = 0, pageCount = 0, zoom = 1.0, editMode = true;
    let tool = 'fountain', color = '#1a5276', size = 3;
    const undoStack = [];

    const docTitleEl = shell.querySelector('#snDocTitle');
    const statusPill = shell.querySelector('#snStatusPill');
    const pageLbl = shell.querySelector('#snPageLbl');
    const zoomLbl = shell.querySelector('#snZoomLbl');
    const thumbRail = shell.querySelector('#snThumbRail');
    const gate = shell.querySelector('#snOfflineGate');
    const gateTitle = shell.querySelector('#snGateTitle');
    const gateErr = shell.querySelector('#snGateErr');
    const dlBtn = shell.querySelector('#snDownloadBtn');
    const pageFrame = shell.querySelector('#snPageFrame');
    const pageImg = shell.querySelector('#snPageImg');
    const inkCanvas = shell.querySelector('#snInkCanvas');

    const inkStorageKey = () => curPdf ? `sn_ink_${curPdf.id}_p${pageIdx}` : null;

    function saveCurrentPageInk() {
      const k = inkStorageKey();
      if (!k || !inkCanvas.width || !inkCanvas.height) return;
      try { DataStore.save(k, inkCanvas.toDataURL('image/png')); } catch (_) {}
    }

    function restoreCurrentPageInk() {
      const ctx = inkCanvas.getContext('2d');
      ctx.clearRect(0, 0, inkCanvas.width, inkCanvas.height);
      undoStack.length = 0;
      const k = inkStorageKey();
      if (!k) return;
      const saved = DataStore.load(k, null);
      if (typeof saved === 'string' && saved.startsWith('data:image/')) {
        const im = new Image();
        im.onload = () => ctx.drawImage(im, 0, 0, inkCanvas.width, inkCanvas.height);
        im.src = saved;
      }
    }

    function renderThumbRail() {
      thumbRail.innerHTML = '';
      for (let i = 0; i < pageCount; i++) {
        const item = document.createElement('button');
        item.className = `sn-thumb-item ${i === pageIdx ? 'active' : ''}`;
        item.textContent = `Page ${i + 1}`;
        item.onclick = () => { saveCurrentPageInk(); pageIdx = i; renderCurrentPage(); };
        thumbRail.appendChild(item);
      }
    }

    function renderCurrentPage() {
      if (!curPdf || pageCount <= 0) return;
      const b = bridge();
      pageLbl.textContent = `${pageIdx + 1} / ${pageCount}`;
      thumbRail.querySelectorAll('.sn-thumb-item').forEach((el, idx) => el.classList.toggle('active', idx === pageIdx));
      const targetW = Math.min(2000, Math.round(Math.max(900, window.innerWidth * 1.45)));
      const dataUrl = typeof b.renderPdfPage === 'function' ? b.renderPdfPage(curPdf.id, pageIdx, targetW) : '';
      if (!dataUrl) return;
      gate.style.display = 'none';
      pageFrame.style.display = 'block';
      pageImg.onload = () => {
        inkCanvas.width = pageImg.naturalWidth || 1000;
        inkCanvas.height = pageImg.naturalHeight || 1400;
        restoreCurrentPageInk();
      };
      pageImg.src = dataUrl;
    }

    window.__openSamsungNotesPdf = (pdfObj) => {
      if (!pdfObj) return;
      saveCurrentPageInk();
      curPdf = pdfObj;
      pageIdx = 0;
      docTitleEl.textContent = pdfObj.title || 'MedAtlas PDF';
      const b = bridge();
      const cached = typeof b.isPdfCached === 'function' && b.isPdfCached(pdfObj.id);
      if (cached) {
        pageCount = typeof b.getPdfPageCount === 'function' ? b.getPdfPageCount(pdfObj.id) : 0;
        if (pageCount > 0) {
          statusPill.textContent = `✓ Offline · ${pageCount}p`;
          renderThumbRail();
          renderCurrentPage();
          return;
        }
      }
      // Show Offline Download Gate (NEVER redirect to Google Drive!)
      pageFrame.style.display = 'none';
      gate.style.display = 'flex';
      gateTitle.textContent = pdfObj.title || 'Download PDF Offline';
      gateErr.style.display = 'none';
      statusPill.textContent = 'Not Downloaded';
      dlBtn.disabled = false;
      dlBtn.textContent = '⬇ Download Offline Now';
    };

    dlBtn.addEventListener('click', () => {
      if (!curPdf) return;
      const b = bridge();
      if (typeof b.downloadPdfOffline !== 'function') {
        gateErr.style.display = 'block';
        gateErr.textContent = 'Native Android bridge required for offline PDF downloads.';
        return;
      }
      dlBtn.disabled = true;
      dlBtn.textContent = '⏳ Downloading to MedAtlasData…';
      gateErr.style.display = 'none';
      setTimeout(() => {
        const resRaw = b.downloadPdfOffline(curPdf.downloadUrl || curPdf.url, curPdf.id);
        let res = { ok: false, error: 'Unknown error' };
        try { res = JSON.parse(resRaw); } catch (_) {}
        if (res.ok && res.pages > 0) {
          pageCount = res.pages;
          pageIdx = 0;
          statusPill.textContent = `✓ Offline · ${pageCount}p`;
          haptic('confirm');
          renderThumbRail();
          renderCurrentPage();
        } else {
          dlBtn.disabled = false;
          dlBtn.textContent = '↻ Retry Offline Download';
          gateErr.style.display = 'block';
          gateErr.textContent = `Download failed: ${res.error || 'Check internet connection or open a Local PDF via 📂 Open Local PDF.'}`;
          haptic('error');
        }
      }, 40);
    });

    // Toolbar events
    shell.querySelector('#snThumbToggle').onclick = () => thumbRail.classList.toggle('open');
    shell.querySelector('#snPrevPage').onclick = () => { if (pageIdx > 0) { saveCurrentPageInk(); pageIdx--; renderCurrentPage(); } };
    shell.querySelector('#snNextPage').onclick = () => { if (pageIdx < pageCount - 1) { saveCurrentPageInk(); pageIdx++; renderCurrentPage(); } };
    shell.querySelector('#snModeBtn').onclick = (e) => {
      editMode = !editMode;
      e.currentTarget.classList.toggle('active', editMode);
      e.currentTarget.textContent = editMode ? '✍️ S-Pen Edit' : '📖 Read Only';
      inkCanvas.classList.toggle('edit-active', editMode);
    };
    const applyZoom = () => {
      pageFrame.style.width = `${Math.round(100 * zoom)}%`;
      pageFrame.style.maxWidth = `${Math.round(860 * zoom)}px`;
      zoomLbl.textContent = `${Math.round(zoom * 100)}%`;
    };
    shell.querySelector('#snZoomIn').onclick = () => { zoom = Math.min(2.5, +(zoom + 0.25).toFixed(2)); applyZoom(); };
    shell.querySelector('#snZoomOut').onclick = () => { zoom = Math.max(0.75, +(zoom - 0.25).toFixed(2)); applyZoom(); };
    shell.querySelector('#snUndoBtn').onclick = () => {
      if (!undoStack.length) return;
      inkCanvas.getContext('2d').putImageData(undoStack.pop(), 0, 0);
      saveCurrentPageInk();
    };
    shell.querySelector('#snClearPageBtn').onclick = () => {
      const ctx = inkCanvas.getContext('2d');
      undoStack.push(ctx.getImageData(0, 0, inkCanvas.width, inkCanvas.height));
      ctx.clearRect(0, 0, inkCanvas.width, inkCanvas.height);
      saveCurrentPageInk();
    };
    shell.querySelector('#snExportBtn').onclick = () => {
      if (!pageImg.src) return;
      const out = document.createElement('canvas');
      out.width = inkCanvas.width; out.height = inkCanvas.height;
      const octx = out.getContext('2d');
      octx.drawImage(pageImg, 0, 0, out.width, out.height);
      octx.drawImage(inkCanvas, 0, 0, out.width, out.height);
      const a = document.createElement('a');
      a.href = out.toDataURL('image/png');
      a.download = `${(curPdf?.title || 'MedAtlas').replace(/[^a-zA-Z0-9_-]/g, '_')}_p${pageIdx + 1}.png`;
      a.click();
      haptic('confirm');
    };

    // Pen Nib & Favorite Presets
    shell.querySelectorAll('.sn-nib-btn').forEach(btn => {
      btn.onclick = () => {
        tool = btn.dataset.tool;
        shell.querySelectorAll('.sn-nib-btn').forEach(b => b.classList.remove('active'));
        btn.classList.add('active');
      };
    });
    shell.querySelectorAll('.sn-swatch').forEach(sw => {
      sw.onclick = () => {
        color = sw.dataset.color;
        shell.querySelectorAll('.sn-swatch').forEach(s => s.classList.remove('active'));
        sw.classList.add('active');
      };
    });
    shell.querySelector('#snSizeRange').oninput = (e) => { size = Number(e.target.value); };
    shell.querySelectorAll('.sn-fav-btn').forEach(fb => {
      fb.onclick = () => {
        const [ft, fc, fs] = fb.dataset.fav.split('|');
        tool = ft; color = fc; size = Number(fs);
        shell.querySelector('#snSizeRange').value = String(size);
        shell.querySelectorAll('.sn-nib-btn').forEach(b => b.classList.toggle('active', b.dataset.tool === tool));
        haptic('confirm');
      };
    });

    // Samsung Notes Smooth Quadratic Bezier Ink + Hardware S-Pen Palm Rejection
    let drawing = false, startPt = null, prevPt = null, midPt = null, snapshot = null;
    const toCanvasPt = (e) => {
      const r = inkCanvas.getBoundingClientRect();
      return {
        x: (e.clientX - r.left) * (inkCanvas.width / Math.max(1, r.width)),
        y: (e.clientY - r.top) * (inkCanvas.height / Math.max(1, r.height)),
        cssX: e.clientX - r.left,
        cssY: e.clientY - r.top
      };
    };

    inkCanvas.addEventListener('pointerdown', (e) => {
      // S-Pen draws even in Read Mode; finger touch pans when Read Mode is active!
      if (e.pointerType === 'touch' && !editMode) return;
      const pt = toCanvasPt(e);
      if (tool === 'sticky' || tool === 'text') {
        const el = document.createElement('div');
        el.className = tool === 'sticky' ? 'sn-sticky-note' : 'sn-text-box';
        el.contentEditable = 'true';
        el.textContent = tool === 'sticky' ? 'High-yield pearl...' : 'Label...';
        el.style.left = `${pt.cssX}px`; el.style.top = `${pt.cssY}px`;
        pageFrame.appendChild(el); el.focus(); haptic('confirm'); return;
      }
      const ctx = inkCanvas.getContext('2d');
      undoStack.push(ctx.getImageData(0, 0, inkCanvas.width, inkCanvas.height));
      if (undoStack.length > 25) undoStack.shift();
      snapshot = ctx.getImageData(0, 0, inkCanvas.width, inkCanvas.height);
      drawing = true; startPt = pt; prevPt = pt; midPt = pt;
      inkCanvas.setPointerCapture(e.pointerId);
    });

    inkCanvas.addEventListener('pointermove', (e) => {
      if (!drawing) return;
      const pt = toCanvasPt(e), ctx = inkCanvas.getContext('2d');
      const scaleFactor = inkCanvas.width / Math.max(1, inkCanvas.getBoundingClientRect().width);
      const pressure = e.pointerType === 'pen' ? Math.max(0.25, e.pressure || 0.55) : 0.72;
      const strokeW = size * scaleFactor;

      if (tool === 'arrow' || tool === 'rect') {
        ctx.putImageData(snapshot, 0, 0);
        ctx.save(); ctx.strokeStyle = color; ctx.lineWidth = strokeW; ctx.lineCap = 'round';
        ctx.beginPath();
        if (tool === 'rect') ctx.strokeRect(startPt.x, startPt.y, pt.x - startPt.x, pt.y - startPt.y);
        else {
          ctx.moveTo(startPt.x, startPt.y); ctx.lineTo(pt.x, pt.y);
          const ang = Math.atan2(pt.y - startPt.y, pt.x - startPt.x);
          const head = 14 * scaleFactor;
          ctx.lineTo(pt.x - head * Math.cos(ang - 0.5), pt.y - head * Math.sin(ang - 0.5));
          ctx.moveTo(pt.x, pt.y);
          ctx.lineTo(pt.x - head * Math.cos(ang + 0.5), pt.y - head * Math.sin(ang + 0.5));
          ctx.stroke();
        }
        ctx.restore(); return;
      }

      const newMid = { x: (prevPt.x + pt.x) / 2, y: (prevPt.y + pt.y) / 2 };
      ctx.save(); ctx.lineCap = 'round'; ctx.lineJoin = 'round';
      if (tool === 'eraser') {
        ctx.globalCompositeOperation = 'destination-out';
        ctx.lineWidth = strokeW * 5.5;
      } else if (tool === 'highlighter') {
        ctx.globalCompositeOperation = 'multiply';
        ctx.strokeStyle = color; ctx.globalAlpha = 0.28; ctx.lineWidth = strokeW * 4.8;
      } else if (tool === 'ballpoint') {
        ctx.strokeStyle = color; ctx.lineWidth = strokeW;
      } else {
        // Fountain pen pressure curve
        ctx.strokeStyle = color; ctx.lineWidth = Math.max(1.2, strokeW * (0.5 + pressure * 1.25));
      }
      ctx.beginPath();
      ctx.moveTo(midPt.x, midPt.y);
      ctx.quadraticCurveTo(prevPt.x, prevPt.y, newMid.x, newMid.y);
      ctx.stroke(); ctx.restore();
      prevPt = pt; midPt = newMid;
    });

    const endDraw = () => { if (!drawing) return; drawing = false; saveCurrentPageInk(); };
    inkCanvas.addEventListener('pointerup', endDraw);
    inkCanvas.addEventListener('pointercancel', endDraw);
  }

  /* ------------------------------------------------------------------------
     6. GESTURE VIDEO STUDIO (Direct MP4/WebM)
     ------------------------------------------------------------------------ */
  function enhanceVideo(video) {
    if (!video || video.dataset.maEnhanced) return;
    video.dataset.maEnhanced = '1';
    const parent = video.parentElement; if (!parent) return;
    parent.classList.add('ma-vid-shell');
    const toast = document.createElement('div'); toast.className = 'ma-vid-toast'; parent.appendChild(toast);
    let tmr = null;
    const showToast = (msg) => { toast.textContent = msg; toast.classList.add('show'); clearTimeout(tmr); tmr = setTimeout(() => toast.classList.remove('show'), 900); };
    const hud = document.createElement('div'); hud.className = 'ma-vid-hud-bar';
    const speeds = [0.75, 1, 1.25, 1.5, 1.75, 2, 2.5, 3]; let sIdx = 1, loopA = null, loopB = null;
    hud.innerHTML = `
      <div style="display:flex;gap:5px;"><button class="ma-vid-chip" data-act="back">-10s</button><button class="ma-vid-chip" data-act="fwd">+10s</button><button class="ma-vid-chip" data-act="speed">1.0x</button><button class="ma-vid-chip" data-act="ab">A-B</button></div>
      <div style="display:flex;gap:5px;"><button class="ma-vid-chip" data-act="snap">📸 Bookmark</button><button class="ma-vid-chip" data-act="pip">📺 PiP</button></div>`;
    parent.appendChild(hud);
    video.addEventListener('timeupdate', () => { if (loopA !== null && loopB !== null && video.currentTime >= loopB) video.currentTime = loopA; });
    hud.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-act]'); if (!btn) return;
      const b = bridge(), act = btn.dataset.act;
      if (act === 'back') { video.currentTime = Math.max(0, video.currentTime - 10); showToast('⏪ -10s'); }
      if (act === 'fwd')  { video.currentTime = Math.min(video.duration || 99999, video.currentTime + 10); showToast('⏩ +10s'); }
      if (act === 'speed') { sIdx = (sIdx + 1) % speeds.length; video.playbackRate = speeds[sIdx]; btn.textContent = `${speeds[sIdx]}x`; showToast(`⚡ ${speeds[sIdx]}x`); }
      if (act === 'ab') {
        if (loopA === null) { loopA = video.currentTime; btn.textContent = 'A✓ → B'; btn.classList.add('active'); showToast('Loop A set'); }
        else if (loopB === null) { loopB = Math.max(loopA + 1, video.currentTime); btn.textContent = 'A-B ON'; showToast('🔁 A-B Active'); }
        else { loopA = loopB = null; btn.textContent = 'A-B'; btn.classList.remove('active'); showToast('Loop Off'); }
      }
      if (act === 'pip') { if (b.enterPip) b.enterPip(); else if (document.pictureInPictureEnabled) video.requestPictureInPicture().catch(() => {}); }
      if (act === 'snap') {
        const ts = `${Math.floor(video.currentTime / 60)}:${String(Math.floor(video.currentTime % 60)).padStart(2, '0')}`;
        const saved = DataStore.load('medatlas_video_bookmarks', []);
        saved.unshift({ time: ts, seconds: video.currentTime, created: Date.now() });
        DataStore.save('medatlas_video_bookmarks', saved.slice(0, 80));
        haptic('confirm'); showToast(`📸 Saved @ ${ts}`);
      }
    });
    const gest = document.createElement('div'); gest.className = 'ma-vid-gesture-layer'; parent.appendChild(gest);
    let lastTap = 0, startY = 0, mode = null, startVal = 0.5;
    gest.addEventListener('pointerdown', (e) => {
      const now = Date.now(), rect = gest.getBoundingClientRect(), b = bridge();
      const isLeft = (e.clientX - rect.left) < rect.width / 2;
      if (now - lastTap < 280) {
        if (isLeft) { video.currentTime = Math.max(0, video.currentTime - 10); showToast('⏪ -10s'); }
        else { video.currentTime = Math.min(video.duration || 99999, video.currentTime + 10); showToast('⏩ +10s'); }
        haptic('confirm'); lastTap = 0; return;
      }
      lastTap = now; startY = e.clientY; mode = isLeft ? 'bright' : 'vol';
      startVal = isLeft ? (b.getBrightness ? b.getBrightness() : 0.5) : (b.getVolume ? b.getVolume() : 50);
    });
    gest.addEventListener('pointermove', (e) => {
      if (!mode) return; const dy = startY - e.clientY, b = bridge(); if (Math.abs(dy) < 18) return;
      if (mode === 'bright' && b.setBrightness) { const n = Math.max(0.05, Math.min(1, startVal + dy / 260)); b.setBrightness(n); showToast(`☀️ ${Math.round(n * 100)}%`); }
      else if (mode === 'vol' && b.adjustVolume) { const n = Math.max(0, Math.min(100, Math.round(startVal + dy / 2.6))); b.adjustVolume(n); showToast(`🔊 ${n}%`); }
    });
    const endG = () => { mode = null; }; gest.addEventListener('pointerup', endG); gest.addEventListener('pointercancel', endG);
  }

  /* ------------------------------------------------------------------------
     BOOT
     ------------------------------------------------------------------------ */
  const init = () => {
    mountBootSplash();
    mountTopbarControls();
    mountFsrsStudio();
    mountSamsungNotesPdfStudio();
    const scanVids = () => document.querySelectorAll('video').forEach(enhanceVideo);
    scanVids();
    new MutationObserver(scanVids).observe(document.body, { childList: true, subtree: true });
  };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();
