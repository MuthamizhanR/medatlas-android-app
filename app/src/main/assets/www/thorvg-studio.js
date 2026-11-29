/* ==========================================================================
   MedAtlas OS — Internal ThorVG Vector Graphics Renderer (thorvg.wasm)
   Powers Boot Splash, Focus Forest Growth, and Loading Animations silently
   ========================================================================== */
(() => {
  const WASM_URL = 'thorvg/thorvg.wasm';
  const blobCache = {};

  function hexToRgb01(hex) {
    const h = hex.replace('#', '');
    return [
      parseInt(h.slice(0, 2), 16) / 255,
      parseInt(h.slice(2, 4), 16) / 255,
      parseInt(h.slice(4, 6), 16) / 255,
      1
    ];
  }

  // 1. Boot Splash MedAtlas Pulse-Hexagon Lottie (60fps, 120 frames)
  function buildBootLottie() {
    return {
      v: "5.7.4", fr: 60, ip: 0, op: 120, w: 240, h: 240, nm: "MedAtlasBoot", ddd: 0, assets: [],
      layers: [
        {
          ddd: 0, ind: 1, ty: 4, nm: "PulseRing", sr: 1,
          ks: {
            o: { a: 1, k: [{ t: 0, s: [90] }, { t: 85, s: [0] }, { t: 120, s: [0] }] },
            r: { a: 0, k: 0 }, p: { a: 0, k: [120, 120, 0] }, a: { a: 0, k: [0, 0, 0] },
            s: { a: 1, k: [{ t: 0, s: [42, 42, 100] }, { t: 85, s: [130, 130, 100] }, { t: 120, s: [130, 130, 100] }] }
          },
          shapes: [
            { ty: "el", p: { a: 0, k: [0, 0] }, s: { a: 0, k: [164, 164] }, nm: "Ring" },
            { ty: "st", c: { a: 0, k: [0.176, 0.831, 0.749, 1] }, o: { a: 0, k: 100 }, w: { a: 0, k: 4.5 }, nm: "Stroke" }
          ],
          ip: 0, op: 120, st: 0
        },
        {
          ddd: 0, ind: 2, ty: 4, nm: "HexShield", sr: 1,
          ks: {
            o: { a: 0, k: 100 },
            r: { a: 1, k: [{ t: 0, s: [-18] }, { t: 45, s: [0] }, { t: 120, s: [0] }] },
            p: { a: 0, k: [120, 120, 0] }, a: { a: 0, k: [0, 0, 0] },
            s: { a: 1, k: [{ t: 0, s: [60, 60, 100] }, { t: 35, s: [104, 104, 100] }, { t: 55, s: [100, 100, 100] }, { t: 120, s: [100, 100, 100] }] }
          },
          shapes: [
            { ty: "sr", sy: 2, pt: { a: 0, k: 6 }, p: { a: 0, k: [0, 0] }, r: { a: 0, k: 0 }, or: { a: 0, k: 72 }, os: { a: 0, k: 8 }, nm: "Hex" },
            { ty: "fl", c: { a: 0, k: [0.08, 0.12, 0.22, 1] }, o: { a: 0, k: 95 }, nm: "Fill" },
            { ty: "st", c: { a: 0, k: [0.22, 0.74, 0.97, 1] }, o: { a: 0, k: 100 }, w: { a: 0, k: 4 }, nm: "Stroke" }
          ],
          ip: 0, op: 120, st: 0
        },
        {
          ddd: 0, ind: 3, ty: 4, nm: "CrossV", sr: 1,
          ks: {
            o: { a: 0, k: 100 }, r: { a: 0, k: 0 }, p: { a: 0, k: [120, 120, 0] }, a: { a: 0, k: [0, 0, 0] },
            s: { a: 1, k: [{ t: 0, s: [85, 85, 100] }, { t: 25, s: [108, 108, 100] }, { t: 50, s: [96, 96, 100] }, { t: 120, s: [96, 96, 100] }] }
          },
          shapes: [
            { ty: "rc", d: 1, s: { a: 0, k: [20, 68] }, p: { a: 0, k: [0, 0] }, r: { a: 0, k: 5 }, nm: "VBar" },
            { ty: "rc", d: 1, s: { a: 0, k: [68, 20] }, p: { a: 0, k: [0, 0] }, r: { a: 0, k: 5 }, nm: "HBar" },
            { ty: "fl", c: { a: 0, k: [0.176, 0.831, 0.749, 1] }, o: { a: 0, k: 100 }, nm: "Fill" }
          ],
          ip: 0, op: 120, st: 0
        }
      ]
    };
  }

  // 2. Focus Forest Botanical Growth Lottie (100 frames: 0=seed -> 100=full canopy bloom)
  function buildForestTreeLottie(leafHex, leaf2Hex) {
    const c1 = hexToRgb01(leafHex || '#2ecc71');
    const c2 = hexToRgb01(leaf2Hex || '#1e8449');
    return {
      v: "5.7.4", fr: 30, ip: 0, op: 100, w: 200, h: 200, nm: "ForestGrowth", ddd: 0, assets: [],
      layers: [
        {
          ddd: 0, ind: 1, ty: 4, nm: "Soil", sr: 1,
          ks: { o: { a: 0, k: 100 }, r: { a: 0, k: 0 }, p: { a: 0, k: [100, 168, 0] }, a: { a: 0, k: [0, 0, 0] }, s: { a: 0, k: [100, 100, 100] } },
          shapes: [
            { ty: "el", p: { a: 0, k: [0, 0] }, s: { a: 0, k: [110, 22] }, nm: "Mound" },
            { ty: "fl", c: { a: 0, k: [0.22, 0.17, 0.13, 1] }, o: { a: 0, k: 100 }, nm: "Fill" }
          ],
          ip: 0, op: 100, st: 0
        },
        {
          ddd: 0, ind: 2, ty: 4, nm: "Trunk", sr: 1,
          ks: {
            o: { a: 0, k: 100 }, r: { a: 0, k: 0 }, p: { a: 0, k: [100, 166, 0] }, a: { a: 0, k: [0, 42, 0] },
            s: { a: 1, k: [{ t: 0, s: [35, 18, 100] }, { t: 45, s: [75, 65, 100] }, { t: 100, s: [100, 100, 100] }] }
          },
          shapes: [
            { ty: "rc", d: 1, s: { a: 0, k: [14, 84] }, p: { a: 0, k: [0, 0] }, r: { a: 0, k: 6 }, nm: "Stem" },
            { ty: "fl", c: { a: 0, k: [0.55, 0.43, 0.38, 1] }, o: { a: 0, k: 100 }, nm: "Fill" }
          ],
          ip: 0, op: 100, st: 0
        },
        {
          ddd: 0, ind: 3, ty: 4, nm: "CanopyBack", sr: 1,
          ks: {
            o: { a: 1, k: [{ t: 0, s: [0] }, { t: 18, s: [95] }, { t: 100, s: [100] }] },
            r: { a: 0, k: 0 },
            p: { a: 1, k: [{ t: 0, s: [100, 148, 0] }, { t: 100, s: [100, 82, 0] }] },
            a: { a: 0, k: [0, 0, 0] },
            s: { a: 1, k: [{ t: 0, s: [20, 20, 100] }, { t: 50, s: [72, 72, 100] }, { t: 100, s: [112, 112, 100] }] }
          },
          shapes: [
            { ty: "el", p: { a: 0, k: [0, 0] }, s: { a: 0, k: [78, 74] }, nm: "Crown" },
            { ty: "fl", c: { a: 0, k: c2 }, o: { a: 0, k: 100 }, nm: "Fill" }
          ],
          ip: 0, op: 100, st: 0
        },
        {
          ddd: 0, ind: 4, ty: 4, nm: "CanopyFront", sr: 1,
          ks: {
            o: { a: 1, k: [{ t: 0, s: [35] }, { t: 25, s: [100] }, { t: 100, s: [100] }] },
            r: { a: 0, k: 0 },
            p: { a: 1, k: [{ t: 0, s: [100, 150, 0] }, { t: 100, s: [100, 74, 0] }] },
            a: { a: 0, k: [0, 0, 0] },
            s: { a: 1, k: [{ t: 0, s: [24, 24, 100] }, { t: 55, s: [78, 78, 100] }, { t: 100, s: [105, 105, 100] }] }
          },
          shapes: [
            { ty: "el", p: { a: 0, k: [-22, 14] }, s: { a: 0, k: [48, 46] }, nm: "LeftLeaf" },
            { ty: "el", p: { a: 0, k: [22, 14] }, s: { a: 0, k: [48, 46] }, nm: "RightLeaf" },
            { ty: "el", p: { a: 0, k: [0, -10] }, s: { a: 0, k: [54, 52] }, nm: "TopLeaf" },
            { ty: "fl", c: { a: 0, k: c1 }, o: { a: 0, k: 100 }, nm: "Fill" }
          ],
          ip: 0, op: 100, st: 0
        }
      ]
    };
  }

  function getBlob(key, builder) {
    if (!blobCache[key]) {
      blobCache[key] = URL.createObjectURL(new Blob([JSON.stringify(builder())], { type: 'application/json' }));
    }
    return blobCache[key];
  }

  function createPlayer(src, { width = 120, height = 120, autoplay = true, loop = true, renderer = 'sw' } = {}) {
    const lp = document.createElement('lottie-player');
    if (autoplay) lp.setAttribute('autoplay', '');
    if (loop) lp.setAttribute('loop', '');
    lp.setAttribute('mode', 'normal');
    lp.setAttribute('renderConfig', JSON.stringify({ renderer }));
    lp.setAttribute('wasmUrl', WASM_URL);
    lp.setAttribute('src', src);
    lp.style.cssText = `width:${width}px;height:${height}px;display:block;`;
    return lp;
  }

  window.ThorVGRenderer = {
    mountBootLogo(container) {
      if (!container || typeof customElements === 'undefined') return false;
      container.innerHTML = '';
      const src = getBlob('boot', buildBootLottie);
      container.appendChild(createPlayer(src, { width: 124, height: 124, autoplay: true, loop: true, renderer: 'sw' }));
      return true;
    },
    mountForestTree(container, leafHex, leaf2Hex) {
      if (!container || typeof customElements === 'undefined') return null;
      const key = `tree_${leafHex}_${leaf2Hex}`;
      const src = getBlob(key, () => buildForestTreeLottie(leafHex, leaf2Hex));
      container.innerHTML = '';
      const lp = createPlayer(src, { width: 146, height: 146, autoplay: false, loop: false, renderer: 'sw' });
      container.appendChild(lp);
      return lp;
    },
    seekProgress(playerEl, progress01) {
      if (!playerEl) return;
      try {
        const frame = Math.max(1, Math.min(99, Math.round(progress01 * 99)));
        if (typeof playerEl.seek === 'function') playerEl.seek(frame);
      } catch (_) {}
    }
  };
})();
