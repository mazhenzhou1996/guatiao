/* 瓜条网页版 · 封面插画（渐变配色 + 场景 SVG，与 App 首页封面风格一致） */
(function () {
  'use strict';
  var PALETTES = window.GUATIAO_SEED.PALETTES;
  function paletteOf(index) {
    var i = ((Number(index) || 0) % PALETTES.length + PALETTES.length) % PALETTES.length;
    return PALETTES[i];
  }
  function sceneFor(title, paletteIndex) {
    if (title.indexOf('烟花') !== -1) return 'FIREWORKS';
    if (title.indexOf('樱') !== -1) return 'SAKURA';
    if (/猫|狗|毛孩子|宠物/.test(title)) return 'PET';
    if (/咖啡|早餐|炸鸡|营养|食/.test(title)) return 'FOOD';
    if (/桌面|办公|自律|效率|居家|窗边|绿植|笔记/.test(title)) return 'DESK';
    if (/城市|日落/.test(title)) return 'CITY';
    if (/海|湖/.test(title)) return 'SEA';
    switch (paletteIndex % 5) {
      case 0: return 'LANDSCAPE';
      case 1: return 'SEA';
      case 2: return 'CITY';
      case 3: return 'PLANT';
      default: return 'LANDSCAPE';
    }
  }

  var coverUid = 0;

  function sceneSvg(scene, p, uid) {
    var topId = 'homeTopLight-' + uid;
    var shadeId = 'homeBottomShade-' + uid;
    var s = '';
    // 柔和日光
    s += '<circle cx="228" cy="88" r="30" fill="#ffffff" opacity="0.38"/>';
    switch (scene) {
      case 'DESK': s += svgDesk(); break;
      case 'CITY': s += svgCity(); break;
      case 'SEA': s += svgSea(p); break;
      case 'PLANT': s += svgPlant(); break;
      case 'FOOD': s += svgFood(); break;
      case 'PET': s += svgPet(); break;
      case 'FIREWORKS': s += svgFireworks(); break;
      case 'SAKURA': s += svgSakura(); break;
      default: s += svgLandscape(p); break;
    }
    // 顶部柔光 + 底部轻微压暗，更接近照片质感
    s += '<rect x="0" y="0" width="300" height="400" fill="url(#' + topId + ')"/>';
    s += '<rect x="0" y="0" width="300" height="400" fill="url(#' + shadeId + ')"/>';
    return '<svg viewBox="0 0 300 400" preserveAspectRatio="xMidYMid slice" aria-hidden="true">' +
      '<defs>' +
      '<linearGradient id="' + topId + '" x1="0" y1="0" x2="0" y2="1">' +
      '<stop offset="0" stop-color="#ffffff" stop-opacity="0.14"/>' +
      '<stop offset="0.28" stop-color="#ffffff" stop-opacity="0"/></linearGradient>' +
      '<linearGradient id="' + shadeId + '" x1="0" y1="0" x2="0" y2="1">' +
      '<stop offset="0.64" stop-color="#000000" stop-opacity="0"/>' +
      '<stop offset="1" stop-color="#000000" stop-opacity="0.12"/></linearGradient>' +
      '</defs>' + s + '</svg>';
  }

  function svgLandscape(p) {
    return '' +
      '<path d="M0 256 L48 160 L93 228 L150 120 L213 232 L300 168 L300 400 L0 400 Z" fill="' + p[0] + '" opacity="0.42"/>' +
      '<path d="M0 296 L66 224 L129 288 L198 208 L300 280 L300 400 L0 400 Z" fill="#263A35" opacity="0.48"/>' +
      '<rect x="0" y="316" width="300" height="84" fill="#ffffff" opacity="0.13"/>' +
      '<line x1="42" y1="340" x2="258" y2="340" stroke="#ffffff" stroke-opacity="0.22" stroke-width="2"/>' +
      '<line x1="42" y1="358" x2="258" y2="358" stroke="#ffffff" stroke-opacity="0.22" stroke-width="2"/>' +
      '<line x1="42" y1="376" x2="258" y2="376" stroke="#ffffff" stroke-opacity="0.22" stroke-width="2"/>';
  }

  function svgCity() {
    var buildings = [
      [12, 33], [51, 24], [81, 42], [129, 30], [165, 48], [219, 27], [252, 36]
    ];
    var out = '';
    buildings.forEach(function (b, index) {
      var x = b[0], w = b[1];
      var bh = 52 + (index % 3) * 32;
      var top = 280 - bh;
      out += '<rect x="' + x + '" y="' + top + '" width="' + w + '" height="' + (400 - top) + '" fill="#29323F" opacity="0.56"/>';
      for (var row = 0; row < 3; row++) {
        for (var col = 0; col < 2; col++) {
          out += '<rect x="' + (x + w * (0.18 + col * 0.42)).toFixed(1) + '" y="' + (top + 20 + row * 28).toFixed(1) +
            '" width="5.4" height="8.8" fill="#FFE2A6" opacity="0.65"/>';
        }
      }
    });
    out += '<rect x="0" y="320" width="300" height="80" fill="#ffffff" opacity="0.12"/>';
    out += '<line x1="30" y1="304" x2="270" y2="304" stroke="#FFD9A0" stroke-opacity="0.55" stroke-width="2"/>';
    return out;
  }

  function svgSea(p) {
    return '' +
      '<rect x="0" y="220" width="300" height="180" fill="' + p[2] + '" opacity="0.42"/>' +
      '<line x1="0" y1="220" x2="300" y2="220" stroke="#ffffff" stroke-opacity="0.5" stroke-width="2"/>' +
      '<circle cx="204" cy="160" r="36" fill="#FFF0C2" opacity="0.86"/>' +
      '<rect x="192" y="232" width="24" height="80" fill="#FFF0C2" opacity="0.22"/>' +
      '<line x1="36" y1="256" x2="216" y2="256" stroke="#ffffff" stroke-opacity="0.28" stroke-width="2"/>' +
      '<line x1="48" y1="284" x2="207" y2="284" stroke="#ffffff" stroke-opacity="0.28" stroke-width="2"/>' +
      '<line x1="60" y1="312" x2="198" y2="312" stroke="#ffffff" stroke-opacity="0.28" stroke-width="2"/>' +
      '<line x1="72" y1="340" x2="189" y2="340" stroke="#ffffff" stroke-opacity="0.28" stroke-width="2"/>';
  }

  function svgPlant() {
    return '' +
      '<rect x="30" y="48" width="102" height="160" fill="#ffffff" opacity="0.16"/>' +
      '<line x1="81" y1="48" x2="81" y2="208" stroke="#ffffff" stroke-opacity="0.4" stroke-width="3"/>' +
      '<line x1="30" y1="128" x2="132" y2="128" stroke="#ffffff" stroke-opacity="0.4" stroke-width="3"/>' +
      '<rect x="180" y="264" width="48" height="64" rx="6" fill="#C97B4A"/>' +
      '<ellipse cx="192" cy="204" rx="14" ry="52" fill="#4F9462" opacity="0.95"/>' +
      '<ellipse cx="219" cy="182" rx="15" ry="60" fill="#70B17F" opacity="0.95"/>' +
      '<ellipse cx="174" cy="226" rx="15" ry="44" fill="#3F7E52" opacity="0.9"/>';
  }

  function svgDesk() {
    return '' +
      '<rect x="0" y="272" width="300" height="128" fill="#B98B5E" opacity="0.5"/>' +
      '<rect x="87" y="160" width="102" height="100" rx="7" fill="#454B55" opacity="0.9"/>' +
      '<rect x="96" y="172" width="84" height="72" rx="3" fill="#DDE9F5" opacity="0.92"/>' +
      '<rect x="72" y="256" width="132" height="12" rx="4" fill="#343941"/>' +
      '<circle cx="234" cy="240" r="26" fill="#ffffff" opacity="0.9"/>' +
      '<circle cx="234" cy="240" r="16" fill="#8B5A3C"/>' +
      '<rect x="27" y="236" width="25" height="40" fill="#C97B4A"/>' +
      '<ellipse cx="36" cy="210" rx="12" ry="26" fill="#5E9E6A" opacity="0.9"/>' +
      '<ellipse cx="52" cy="212" rx="11" ry="26" fill="#7DB987" opacity="0.9"/>';
  }

  function svgFood() {
    return '' +
      '<rect x="0" y="248" width="300" height="152" fill="#A9774B" opacity="0.55"/>' +
      '<circle cx="150" cy="240" r="92" fill="#ffffff" opacity="0.92"/>' +
      '<circle cx="132" cy="224" r="48" fill="#F2C56B" opacity="0.95"/>' +
      '<circle cx="171" cy="252" r="34" fill="#D97931" opacity="0.92"/>' +
      '<circle cx="180" cy="208" r="20" fill="#7FAE62" opacity="0.9"/>' +
      '<circle cx="120" cy="264" r="16" fill="#FFF4D8" opacity="0.9"/>';
  }

  function svgPet() {
    return '' +
      '<rect x="0" y="280" width="300" height="120" fill="#8FAE7A" opacity="0.42"/>' +
      '<ellipse cx="144" cy="252" rx="48" ry="40" fill="#E8C79A"/>' +
      '<circle cx="192" cy="216" r="48" fill="#E8C79A"/>' +
      '<path d="M165 192 L162 144 L186 180 Z" fill="#D4AA76"/>' +
      '<circle cx="183" cy="208" r="5" fill="#3B2A1F"/>' +
      '<circle cx="204" cy="208" r="5" fill="#3B2A1F"/>' +
      '<circle cx="193.5" cy="228" r="7" fill="#3B2A1F"/>' +
      '<rect x="126" y="288" width="48" height="18" rx="6" fill="#F7F1E6" opacity="0.85"/>';
  }

  function svgFireworks() {
    var out = '<rect x="0" y="0" width="300" height="400" fill="#151C2C" opacity="0.58"/>';
    var cx = 156, cy = 144;
    for (var i = 0; i < 16; i++) {
      var angle = Math.PI * 2 * i / 16;
      var inner = 24;
      var outer = (i % 2 === 0) ? 112 : 80;
      var color = (i % 2 === 0) ? '#FFD36A' : '#FF9EC4';
      out += '<line x1="' + (cx + Math.cos(angle) * inner).toFixed(1) + '" y1="' + (cy + Math.sin(angle) * inner).toFixed(1) +
        '" x2="' + (cx + Math.cos(angle) * outer).toFixed(1) + '" y2="' + (cy + Math.sin(angle) * outer).toFixed(1) +
        '" stroke="' + color + '" stroke-opacity="0.85" stroke-width="3"/>';
      out += '<circle cx="' + (cx + Math.cos(angle) * (outer + 12)).toFixed(1) + '" cy="' + (cy + Math.sin(angle) * (outer + 12)).toFixed(1) +
        '" r="3" fill="' + color + '" opacity="0.9"/>';
    }
    out += '<circle cx="156" cy="144" r="9" fill="#ffffff" opacity="0.92"/>';
    var widths = [0.08, 0.1, 0.07, 0.12, 0.09, 0.11, 0.08];
    var x = 0.02;
    widths.forEach(function (bw, index) {
      var bh = 28 + (index % 3) * 14;
      out += '<rect x="' + (300 * x).toFixed(1) + '" y="' + (328 - bh) + '" width="' + (300 * bw).toFixed(1) +
        '" height="' + (400 - (328 - bh)) + '" fill="#0C1220" opacity="0.72"/>';
      x += bw + 0.025;
    });
    return out;
  }

  function svgSakura() {
    var out = '<rect x="0" y="0" width="300" height="400" fill="#FFD7E5" opacity="0.32"/>';
    out += '<path d="M24 304 L108 156 L150 208 L198 144 L285 304 Z" fill="#6A708B" opacity="0.48"/>';
    out += '<path d="M90 204 L108 156 L129 184 L150 208 L132 196 L117 212 L105 192 Z" fill="#ffffff" opacity="0.55"/>';
    for (var i = 0; i < 20; i++) {
      var x = 300 * ((i * 37 + 11) % 100) / 100;
      var y = 400 * ((i * 53 + 7) % 72) / 100;
      var r = (i % 3 === 0) ? 7.2 : 4.8;
      out += '<circle cx="' + x.toFixed(1) + '" cy="' + y.toFixed(1) + '" r="' + r + '" fill="' +
        (i % 2 === 0 ? '#FFF4F8' : '#FFC2D8') + '" opacity="' + (i % 2 === 0 ? 0.85 : 0.8) + '"/>';
    }
    out += '<rect x="0" y="312" width="300" height="88" fill="#ffffff" opacity="0.1"/>';
    return out;
  }

  function coverGradientStyle(paletteIndex) {
    var p = paletteOf(paletteIndex);
    return 'background:linear-gradient(180deg,' + p[0] + ' 0%,' + p[1] + ' 52%,' + p[2] + ' 100%)';
  }

  function coverHtml(paletteIndex, title, className, innerHtml) {
    var p = paletteOf(paletteIndex);
    var scene = sceneFor(title, paletteIndex);
    return '<div class="' + (className || 'cover') + '" style="' + coverGradientStyle(paletteIndex) + '">' +
      sceneSvg(scene, p, ++coverUid) + (innerHtml || '') + '</div>';
  }

  // -------------------------------------------------------------------------
  window.GT = { paletteOf: paletteOf, sceneFor: sceneFor, coverHtml: coverHtml, coverGradientStyle: coverGradientStyle };
})();
