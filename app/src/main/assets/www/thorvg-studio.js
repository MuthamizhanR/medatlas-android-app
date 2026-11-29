/* ==========================================================================
   MedAtlas OS v4.1 — Offline ThorVG (WASM / WebGL / WebGPU) Vector & Lottie Studio
   Powered by @thorvg/lottie-player (thorvg/thorvg.wasm)
   ========================================================================== */
(() => {
  // Built-in offline Lottie JSON v5.7 clinical animations (zero external URLs)
  const BUILTIN_LOTTIES = {
    pulse: {
      v: "5.7.4", fr: 60, ip: 0, op: 120, w: 300, h: 300, nm: "MedAtlas Clinical Pulse", ddd: 0, assets: [],
      layers: [
        {
          ddd: 0, ind: 1, ty: 4, nm: "OuterWave", sr: 1,
          ks: {
            o: { a: 1, k: [{ t: 0, s: [85] }, { t: 90, s: [0] }, { t: 120, s: [0] }] },
            r: { a: 0, k: 0 }, p: { a: 0, k: [150, 150, 0] }, a: { a: 0, k: [0, 0, 0] },
            s: { a: 1, k: [{ t: 0, s: [35, 35, 100] }, { t: 90, s: [125, 125, 100] }, { t: 120, s: [125, 125, 100] }] }
          },
          shapes: [
            { ty: "el", p: { a: 0, k: [0, 0] }, s: { a: 0, k: [180, 180] }, nm: "Ring" },
            { ty: "st", c: { a: 0, k: [0.176, 0.831, 0.749, 1] }, o: { a: 0, k: 100 }, w: { a: 0, k: 6 }, nm: "Stroke" }
          ],
          ip: 0, op: 120, st: 0
        },
        {
          ddd: 0, ind: 2, ty: 4, nm: "CoreOrb", sr: 1,
          ks: {
            o: { a: 0, k: 100 }, r: { a: 0, k: 0 }, p: { a: 0, k: [150, 150, 0] }, a: { a: 0, k: [0, 0, 0] },
            s: { a: 1, k: [{ t: 0, s: [88, 88, 100] }, { t: 25, s: [112, 112, 100] }, { t: 55, s: [88, 88, 100] }, { t: 120, s: [88, 88, 100] }] }
          },
          shapes: [
            { ty: "el", p: { a: 0, k: [0, 0] }, s: { a: 0, k: [88, 88] }, nm: "Core" },
            { ty: "fl", c: { a: 0, k: [0.22, 0.74, 0.97, 1] }, o: { a: 0, k: 100 }, nm: "Fill" }
          ],
          ip: 0, op: 120, st: 0
        }
      ]
    },
    synapse: {
      v: "5.7.4", fr: 60, ip: 0, op: 120, w: 300, h: 300, nm: "Synaptic Focus Ring", ddd: 0, assets: [],
      layers: [
        {
          ddd: 0, ind: 1, ty: 4, nm: "HexFrame", sr: 1,
          ks: {
            o: { a: 0, k: 100 },
            r: { a: 1, k: [{ t: 0, s: [0] }, { t: 120, s: [360] }] },
            p: { a: 0, k: [150, 150, 0] }, a: { a: 0, k: [0, 0, 0] }, s: { a: 0, k: [100, 100, 100] }
          },
          shapes: [
            { ty: "sr", sy: 2, pt: { a: 0, k: 6 }, p: { a: 0, k: [0, 0] }, r: { a: 0, k: 0 }, or: { a: 0, k: 96 }, os: { a: 0, k: 10 }, nm: "Hex" },
            { ty: "st", c: { a: 0, k: [0.18, 0.8, 0.44, 1] }, o: { a: 0, k: 100 }, w: { a: 0, k: 7 }, nm: "Stroke" }
          ],
          ip: 0, op: 120, st: 0
        },
        {
          ddd: 0, ind: 2, ty: 4, nm: "InnerStar", sr: 1,
          ks: {
            o: { a: 0, k: 95 },
            r: { a: 1, k: [{ t: 0, s: [360] }, { t: 120, s: [0] }] },
            p: { a: 0, k: [150, 150, 0] }, a: { a: 0, k: [0, 0, 0] }, s: { a: 0, k: [100, 100, 100] }
          },
          shapes: [
            { ty: "sr", sy: 1, pt: { a: 0, k: 5 }, p: { a: 0, k: [0, 0] }, r: { a: 0, k: 0 }, ir: { a: 0, k: 24 }, or: { a: 0, k: 54 }, is: { a: 0, k: 0 }, os: { a: 0, k: 0 }, nm: "Star" },
            { ty: "fl", c: { a: 0, k: [0.83, 0.67, 0.05, 1] }, o: { a: 0, k: 100 }, nm: "Fill" }
          ],
          ip: 0, op: 120, st: 0
        }
      ]
    }
  };

  function toBlobUrl(jsonObj) {
    return URL.createObjectURL(new Blob([JSON.stringify(jsonObj)], { type: 'application/json' }));
  }

  function mountThorVgStudio() {
    if (document.getElementById('ma-thorvg-modal')) return;

    // Add compact ThorVG launcher button right inside .ma-topbar-group (zero screen obstruction!)
    const grp = document.querySelector('.ma-topbar-group') || document.querySelector('.os-topbar');
    const topBtn = document.createElement('button');
    topBtn.id = 'ma-thorvg-topbtn';
    topBtn.title = 'ThorVG Vector & Lottie Studio (WASM / WebGL / WebGPU)';
    topBtn.style.cssText = 'display:inline-flex;align-items:center;justify-content:center;height:30px;padding:0 9px;border-radius:9px;border:1px solid rgba(56,189,248,0.35);background:rgba(26,82,118,0.55);color:#e6eaf0;font-size:12px;font-weight:700;cursor:pointer;';
    topBtn.textContent = '🎨 TVG';
    if (grp) grp.appendChild(topBtn);

    const modal = document.createElement('div');
    modal.id = 'ma-thorvg-modal';
    modal.className = 'ma-modal-backdrop';
    modal.innerHTML = `
      <div class="ma-modal-card" style="width:min(520px,95vw);">
        <div class="ma-forest-header">
          <h3>🎨 ThorVG Vector & Lottie Studio</h3>
          <button class="ma-chip" id="tvgCloseBtn">✕</button>
        </div>
        <div style="font-size:12px;color:var(--ma-dim);margin-bottom:10px;">
          Powered offline by <b>thorvg.wasm</b> · Switch rendering backends or load any <code>.json</code> / <code>.lottie</code> / <code>.svg</code> animation.
        </div>

        <div id="tvgStage" style="width:100%;height:260px;border-radius:16px;border:1px solid var(--ma-line);background:#070812;display:grid;place-items:center;overflow:hidden;margin-bottom:12px;"></div>

        <div class="ma-forest-row" id="tvgBackendRow">
          <button class="ma-chip active" data-rm="sw">CPU · Software 2D</button>
          <button class="ma-chip" data-rm="gl">GPU · WebGL</button>
          <button class="ma-chip" data-rm="wg">GPU · WebGPU</button>
        </div>

        <div class="ma-forest-row" id="tvgPresetRow">
          <button class="ma-chip active" data-preset="pulse">💓 Clinical Pulse</button>
          <button class="ma-chip" data-preset="synapse">🧠 Synaptic Ring</button>
          <label class="ma-chip" style="cursor:pointer;border-color:#38bdf8;color:#7dd3fc;">
            📂 Load .json / .svg
            <input id="tvgFileInput" type="file" accept=".json,.lottie,.svg,application/json,image/svg+xml" style="display:none;" />
          </label>
        </div>

        <div class="ma-forest-row" style="align-items:center;">
          <button class="ma-chip" id="tvgPlayBtn">⏯ Play/Pause</button>
          <button class="ma-chip" id="tvgSpeedBtn">⚡ 1.0x</button>
          <span id="tvgStatusLbl" style="font-size:11.5px;color:#76d7c4;font-weight:700;">Ready · thorvg.wasm</span>
        </div>
      </div>
    `;
    document.body.appendChild(modal);

    const stage = modal.querySelector('#tvgStage');
    const statusLbl = modal.querySelector('#tvgStatusLbl');
    let curSrc = toBlobUrl(BUILTIN_LOTTIES.pulse);
    let curBackend = 'sw';
    let curSpeed = 1.0;
    let isPlaying = true;
    let playerEl = null;

    function mountPlayer(srcUrl, backend) {
      stage.innerHTML = '';
      if (srcUrl.startsWith('data:image/svg') || srcUrl.endsWith('.svg')) {
        const img = document.createElement('img');
        img.src = srcUrl;
        img.style.cssText = 'max-width:90%;max-height:240px;object-fit:contain;';
        stage.appendChild(img);
        statusLbl.textContent = 'SVG Vector Loaded';
        return;
      }
      const lp = document.createElement('lottie-player');
      lp.setAttribute('autoplay', '');
      lp.setAttribute('loop', '');
      lp.setAttribute('mode', 'normal');
      lp.setAttribute('renderConfig', JSON.stringify({ renderer: backend }));
      lp.setAttribute('wasmUrl', 'thorvg/thorvg.wasm');
      lp.setAttribute('src', srcUrl);
      lp.style.cssText = 'width:240px;height:240px;';
      stage.appendChild(lp);
      playerEl = lp;
      isPlaying = true;
      statusLbl.textContent = `ThorVG (${backend.toUpperCase()}) · Active`;
    }

    modal.querySelector('#tvgBackendRow').addEventListener('click', (e) => {
      const b = e.target.closest('[data-rm]'); if (!b) return;
      curBackend = b.dataset.rm;
      modal.querySelectorAll('#tvgBackendRow .ma-chip').forEach(x => x.classList.remove('active'));
      b.classList.add('active');
      mountPlayer(curSrc, curBackend);
    });

    modal.querySelector('#tvgPresetRow').addEventListener('click', (e) => {
      const b = e.target.closest('[data-preset]'); if (!b) return;
      const key = b.dataset.preset;
      modal.querySelectorAll('#tvgPresetRow [data-preset]').forEach(x => x.classList.remove('active'));
      b.classList.add('active');
      curSrc = toBlobUrl(BUILTIN_LOTTIES[key]);
      mountPlayer(curSrc, curBackend);
    });

    modal.querySelector('#tvgFileInput').addEventListener('change', (e) => {
      const f = e.target.files?.[0]; if (!f) return;
      curSrc = URL.createObjectURL(f);
      mountPlayer(curSrc, curBackend);
      statusLbl.textContent = `Loaded: ${f.name.slice(0, 22)}`;
      e.target.value = '';
    });

    modal.querySelector('#tvgPlayBtn').addEventListener('click', () => {
      if (!playerEl) return;
      try {
        if (isPlaying) { playerEl.pause(); isPlaying = false; statusLbl.textContent = 'Paused'; }
        else { playerEl.play(); isPlaying = true; statusLbl.textContent = `ThorVG (${curBackend.toUpperCase()}) · Playing`; }
      } catch (_) {}
    });

    const speeds = [0.5, 1.0, 1.5, 2.0, 3.0];
    let sIdx = 1;
    modal.querySelector('#tvgSpeedBtn').addEventListener('click', (e) => {
      sIdx = (sIdx + 1) % speeds.length;
      curSpeed = speeds[sIdx];
      e.currentTarget.textContent = `⚡ ${curSpeed}x`;
      try { if (playerEl && playerEl.setSpeed) playerEl.setSpeed(curSpeed); } catch (_) {}
    });

    const openStudio = () => {
      modal.classList.add('open');
      if (!playerEl) mountPlayer(curSrc, curBackend);
    };
    topBtn.addEventListener('click', openStudio);
    modal.querySelector('#tvgCloseBtn').addEventListener('click', () => modal.classList.remove('open'));
    modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });
    window.__openThorVgStudio = openStudio;
  }

  const boot = () => setTimeout(mountThorVgStudio, 150);
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', boot);
  else boot();
})();
