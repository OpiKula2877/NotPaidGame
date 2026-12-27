// Scene backgrounds. Each covers 2400x1400 px around the 1600x1000 stage (offset 400, 200),
// so wide and tall tablets never show an empty edge.
// Entry: { body, defs, decor: [[fluent image, x, y, size, flip?], ...] } in stage coordinates.
const V = (id, ...c) => `<linearGradient id="${id}" x1="0" y1="0" x2="0" y2="1">${c.map((k, i) => `<stop offset="${i / (c.length - 1)}" stop-color="${k}"/>`).join('')}</linearGradient>`;
const glow = (id, c, o = 1) => `<radialGradient id="${id}"><stop offset="0" stop-color="${c}" stop-opacity="${o}"/><stop offset="1" stop-color="${c}" stop-opacity="0"/></radialGradient>`;
const full = (f) => `<rect x="-400" y="-200" width="2400" height="1400" fill="${f}"/>`;
const rnd = (seed) => { let s = seed; for (let i = 0; i < 9; i++) s = (s * 16807) % 2147483647; return () => (s = (s * 16807) % 2147483647) / 2147483647; };
const cloud = (x, y, k = 1, o = .92) => `<g transform="translate(${x} ${y}) scale(${k})" fill="#fff" opacity="${o}"><circle cx="0" cy="0" r="46"/><circle cx="56" cy="-24" r="60"/><circle cx="122" cy="-4" r="48"/><rect x="-46" y="-4" width="216" height="50" rx="25"/></g>`;
const hill = (y, a, f, phase = 0, step = 600) => { let d = `M-400 1200V${y}`; for (let x = -400, i = phase; x < 2000; x += step, i++) d += `Q${x + step / 2} ${y + (i % 2 ? a : -a)} ${x + step} ${y}`; return `<path d="${d}V1200Z" fill="${f}"/>`; };
const grass = (seed, y0, y1, n, c) => { const q = rnd(seed); let o = ''; for (let i = 0; i < n; i++) { const x = -380 + q() * 2360, y = y0 + q() * (y1 - y0); o += `<path d="M${x} ${y}q-4-20-12-26M${x} ${y}q0-22 2-32M${x} ${y}q4-18 14-24" stroke="${c}" stroke-width="6" fill="none" stroke-linecap="round"/>`; } return o; };
const stars = (seed, n, y1 = 1200) => { const q = rnd(seed); let o = ''; for (let i = 0; i < n; i++) o += `<circle cx="${-400 + q() * 2400}" cy="${-200 + q() * (y1 + 200)}" r="${1.5 + q() * 4}" fill="#fff" opacity="${.4 + q() * .6}"/>`; return o; };
const pine = (x, y, k, c1, c2) => `<g transform="translate(${x} ${y}) scale(${k})"><rect x="-14" y="-30" width="28" height="60" rx="8" fill="#7E5136"/><path d="M0-330L92-190H56L120-90H74L140 0H-140L-74-90H-120L-56-190H-92Z" fill="${c1}" stroke="${c1}" stroke-width="16" stroke-linejoin="round"/><path d="M0-330L92-190H56L120-90H74L140 0H40Q70-160 0-330Z" fill="${c2}" opacity=".45"/></g>`;
const round = (x, y, k, c1, c2) => `<g transform="translate(${x} ${y}) scale(${k})"><rect x="-20" y="-120" width="40" height="140" rx="12" fill="#8A5A3A"/><circle cx="0" cy="-220" r="120" fill="${c1}"/><circle cx="-80" cy="-170" r="80" fill="${c1}"/><circle cx="84" cy="-170" r="84" fill="${c1}"/><circle cx="-36" cy="-266" r="40" fill="${c2}" opacity=".6"/><circle cx="-90" cy="-196" r="24" fill="${c2}" opacity=".6"/></g>`;
const plank = (y, c1, c2) => { let o = `<rect x="-400" y="${y}" width="2400" height="${1200 - y}" fill="${c1}"/>`; for (let i = 0, yy = y; yy < 1200; i++, yy += 66 + i * 12) { o += `<rect x="-400" y="${yy}" width="2400" height="6" fill="${c2}" opacity=".55"/>`; for (let x = -400 + (i % 2) * 210; x < 2000; x += 430 + i * 14) o += `<rect x="${x}" y="${yy}" width="6" height="${66 + i * 12}" fill="${c2}" opacity=".45"/>`; } return o; };
const win = (x, y, w, h, sky, extra = '') => `<rect x="${x - 22}" y="${y - 22}" width="${w + 44}" height="${h + 44}" rx="40" fill="#fff"/><rect x="${x}" y="${y}" width="${w}" height="${h}" rx="24" fill="${sky}"/>${extra}<rect x="${x + w / 2 - 7}" y="${y}" width="14" height="${h}" fill="#fff"/><rect x="${x}" y="${y + h / 2 - 7}" width="${w}" height="14" fill="#fff"/><rect x="${x - 40}" y="${y + h + 14}" width="${w + 80}" height="26" rx="13" fill="#fff"/>`;
const rug = (x, y, rx, ry, a, b, c) => `<ellipse cx="${x}" cy="${y}" rx="${rx}" ry="${ry}" fill="${a}"/><ellipse cx="${x}" cy="${y}" rx="${rx * .82}" ry="${ry * .8}" fill="${b}"/><ellipse cx="${x}" cy="${y}" rx="${rx * .6}" ry="${ry * .56}" fill="${c}"/>`;

export const backgrounds = {
  map: {
    defs: V('s', '#7FD3FF', '#D6F4FF') + V('g', '#A8E57A', '#5FC15E') + V('w', '#8ADEFF', '#3FA8EE') + V('p', '#FFE9BC', '#F3CC8B'),
    body: `${full('url(#w)')}${[0, 1, 2, 3, 4, 5].map((i) => `<path d="M${-360 + i * 420} ${-120 + (i % 3) * 60}q40-20 80 0t80 0" stroke="#fff" stroke-width="9" fill="none" stroke-linecap="round" opacity=".6"/>`).join('')}
      <path d="M-420 120Q-200 -40 160 10Q480 -80 800 0Q1160 -90 1500 20Q1860 0 2020 160V1220H-420Z" fill="#F7E0A8"/>
      <path d="M-420 160Q-180 0 170 48Q480 -40 800 42Q1160 -50 1490 60Q1840 40 2020 200V1220H-420Z" fill="url(#g)"/>
      <g fill="#8FD96C" opacity=".6"><ellipse cx="110" cy="560" rx="300" ry="90"/><ellipse cx="1500" cy="520" rx="320" ry="100"/><ellipse cx="800" cy="930" rx="420" ry="90"/><ellipse cx="800" cy="180" rx="260" ry="60"/></g>
      <g stroke="url(#p)" fill="none" stroke-linecap="round"><g stroke="#D9AE6C" stroke-width="92"><path d="M800 640Q600 560 340 440M800 640Q1010 540 1260 430M800 640Q620 740 360 880M800 640Q1000 760 1250 880M800 640V1240"/></g><g stroke="#FBE3B0" stroke-width="74"><path d="M800 640Q600 560 340 440M800 640Q1010 540 1260 430M800 640Q620 740 360 880M800 640Q1000 760 1250 880M800 640V1240"/></g></g>
      <ellipse cx="800" cy="640" rx="210" ry="112" fill="#D9AE6C"/><ellipse cx="800" cy="634" rx="200" ry="104" fill="#FFEFC9"/><ellipse cx="800" cy="634" rx="140" ry="70" fill="none" stroke="#F3CC8B" stroke-width="12" stroke-dasharray="40 26"/>
      <ellipse cx="800" cy="250" rx="180" ry="66" fill="#F0D8A0"/><ellipse cx="800" cy="246" rx="162" ry="54" fill="url(#w)"/>
      ${grass(5, 200, 1150, 60, '#4CAF55')}`,
    decor: [['tree', -40, 180, 170], ['tree', 90, 120, 120], ['evergreen', 520, 90, 150], ['evergreen', 600, 130, 110], ['tree', 1010, 60, 150], ['evergreen', 1500, 100, 150], ['tree', 1560, 560, 170], ['tree', -70, 620, 180], ['evergreen', 20, 690, 130], ['duck', 755, 195, 80], ['toadstool', 560, 800, 60], ['tulip', 1010, 790, 70], ['sunflower', 1060, 830, 80], ['tulip', 500, 520, 60], ['blossom', 1120, 620, 70], ['tree', -300, 380, 200], ['tree', 1750, 300, 200], ['evergreen', 1700, 760, 180], ['evergreen', -260, 800, 190], ['rock', 640, 270, 70]],
  },
  bedroom: {
    defs: V('w', '#C9D6FF', '#EDEBFF') + V('sk', '#79CCFF', '#D8F3FF'),
    body: `${full('url(#w)')}<g fill="#fff" opacity=".5">${Array.from({ length: 60 }, (_, i) => `<path transform="translate(${-340 + (i % 12) * 210 + (Math.floor(i / 12) % 2) * 105} ${-130 + Math.floor(i / 12) * 170}) scale(.9)" d="M0-20l6 13 14 2-10 10 3 14-13-7-13 7 3-14-10-10 14-2z"/>`).join('')}</g>
      <rect x="-400" y="640" width="2400" height="40" fill="#fff"/>${plank(676, '#F1C48F', '#C98F55')}${win(1080, 130, 320, 300, 'url(#sk)', cloud(1130, 230, .7))}
      <path d="M1040 90q90 40 60 200q-14 120-76 170zM1440 90q-90 40-60 200q14 120 76 170z" fill="#FF9BB0"/><rect x="1010" y="74" width="460" height="24" rx="12" fill="#D08C4A"/>${rug(800, 880, 560, 130, '#8E9BFF', '#B9C2FF', '#DDE2FF')}`,
    decor: [['picture', 230, 150, 210], ['light_bulb', 760, -10, 100]],
  },
  room: {
    defs: V('w', '#FFE7C9', '#FFF5E6'),
    body: `${full('url(#w)')}<g fill="#FFD7A6" opacity=".55">${Array.from({ length: 12 }, (_, i) => `<rect x="${-400 + i * 200}" y="-200" width="100" height="860"/>`).join('')}</g><rect x="-400" y="620" width="2400" height="36" fill="#fff"/>${plank(652, '#E9B47C', '#BE8148')}${rug(800, 850, 640, 150, '#5CC0B8', '#8FE0D8', '#C9F4EE')}`, decor: [],
  },
  bathroom: {
    defs: V('w', '#BFEFF2', '#E6FBFA') + `<pattern id="t" width="110" height="110" patternUnits="userSpaceOnUse"><rect width="110" height="110" fill="#A5DEE4"/><rect x="4" y="4" width="102" height="102" rx="14" fill="#D9F6F7"/><path d="M18 18h40" stroke="#fff" stroke-width="7" stroke-linecap="round"/></pattern>` + V('f', '#8FB6F2', '#6C93DA'),
    body: `${full('url(#t)')}<rect x="-400" y="-200" width="2400" height="300" fill="url(#w)"/><rect x="-400" y="92" width="2400" height="24" fill="#5CC0B8"/><rect x="-400" y="700" width="2400" height="30" fill="#fff"/><rect x="-400" y="730" width="2400" height="470" fill="url(#f)"/>${rug(800, 890, 520, 104, '#FF9DB2', '#FFC4D1', '#FFE3EA')}
      <rect x="1130" y="170" width="300" height="360" rx="150" fill="#fff"/><rect x="1152" y="192" width="256" height="316" rx="128" fill="#D3ECFF"/><path d="M1200 280L1290 230M1200 340L1340 250" stroke="#fff" stroke-width="13" stroke-linecap="round"/><rect x="130" y="330" width="330" height="26" rx="13" fill="#D08C4A"/><path d="M200 356V540H390V356Z" fill="#FFC93C"/><path d="M200 480H390V508H200Z" fill="#fff"/>`,
    decor: [['duck', 1500, 170, 0.1], ['soap', 160, 240, 96]],
  },
  sink: {
    defs: V('w', '#FFE9C7', '#FFF6E6') + V('b', '#CFE3F7', '#8FB4DE') + V('m', '#F2F6FC', '#B9C7DD') + V('wa', '#BDEBFF', '#7ECBF5'),
    body: `${full('url(#w)')}<g fill="#FFD79A" opacity=".5">${Array.from({ length: 24 }, (_, i) => `<circle cx="${-340 + i * 105}" cy="${(i % 2) * 120 - 40}" r="26"/><circle cx="${-340 + i * 105}" cy="${(i % 2) * 120 + 200}" r="26"/>`).join('')}</g><rect x="-400" y="330" width="2400" height="900" fill="#8A6FE0"/><rect x="-400" y="318" width="2400" height="56" rx="16" fill="#F2BC7E"/><rect x="-400" y="324" width="2400" height="10" fill="#fff" opacity=".5"/><rect x="250" y="360" width="1100" height="780" rx="90" fill="url(#m)"/><rect x="300" y="404" width="1000" height="760" rx="70" fill="url(#wa)"/><g fill="#fff" opacity=".65"><circle cx="370" cy="480" r="28"/><circle cx="420" cy="450" r="18"/><circle cx="1230" cy="500" r="32"/><circle cx="1180" cy="460" r="17"/><circle cx="1240" cy="930" r="26"/><circle cx="360" cy="920" r="30"/></g>`,
    decor: [['plant', 60, 170, 170], ['soap', 1400, 210, 130]],
  },
  forest: {
    defs: V('s', '#A6E6FF', '#EAFBE6') + V('g', '#9ADF72', '#57B75A') + glow('sun', '#FFF6C0'),
    body: `${full('url(#s)')}<circle cx="1250" cy="60" r="420" fill="url(#sun)"/>${cloud(200, 90, .9)}${cloud(980, 30, .7)}${hill(520, 90, '#BDE9A6')}
      ${[-330, -130, 60, 260, 470, 660, 880, 1080, 1290, 1500, 1690, 1880].map((x, i) => pine(x, 590 + (i % 3) * 14, .95 + (i % 4) * .14, i % 2 ? '#7CCB7E' : '#69BE76', '#3E9A63')).join('')}${hill(610, 46, '#86D46A', 1)}
      ${round(-160, 720, 1.5, '#4FB458', '#9CE070')}${round(150, 660, 1.1, '#58BC5C', '#A6E676')}${round(1480, 680, 1.25, '#58BC5C', '#A6E676')}${round(1790, 730, 1.6, '#4FB458', '#9CE070')}${hill(690, 26, 'url(#g)')}<path d="M-400 900Q400 800 900 880T2000 850V990Q1500 960 900 1010T-400 1020Z" fill="#F2D59A"/>${grass(8, 740, 830, 34, '#3E9F4E')}${grass(12, 1040, 1180, 34, '#3E9F4E')}`,
    decor: [['toadstool', 90, 700, 84], ['toadstool', 150, 730, 56], ['blossom', 1380, 710, 76], ['tulip', 1500, 1010, 90], ['toadstool', 1320, 1030, 70]],
  },
  meadow: {
    defs: V('s', '#79CEFF', '#E3F7FF') + V('g', '#A9E676', '#58BB57'),
    body: `${full('url(#s)')}${cloud(140, 130)}${cloud(720, 60, .8)}${cloud(1280, 170, 1.1)}${cloud(-280, 40, .9)}${cloud(1750, 60)}${hill(570, 130, '#C4EDA6', 1, 800)}${hill(620, 90, '#A5E183', 0, 700)}${hill(690, 36, 'url(#g)')}${grass(3, 740, 1180, 80, '#3FA24D')}`,
    decor: [['tree', -80, 470, 230], ['tree', 1500, 460, 230], ['blossom', 120, 800, 70], ['tulip', 1420, 830, 80], ['sunflower', 1560, 770, 110], ['blossom', 1300, 1020, 70], ['tulip', 260, 1010, 80], ['tree', -330, 500, 250], ['tree', 1800, 500, 250]],
  },
  garden: {
    defs: V('s', '#8AD6FF', '#EAF9FF') + V('g', '#A9E676', '#58BB57') + V('d', '#B5794C', '#8A5533'),
    body: `${full('url(#s)')}${cloud(300, 100)}${cloud(1080, 60, .8)}${hill(520, 70, '#B7E896', 0, 800)}<g>${Array.from({ length: 27 }, (_, i) => `<path d="M${-390 + i * 90} 660V440L${-355 + i * 90} 405L${-320 + i * 90} 440V660Z" fill="#fff"/>`).join('')}<rect x="-400" y="480" width="2400" height="26" fill="#EDF2FB"/><rect x="-400" y="580" width="2400" height="26" fill="#EDF2FB"/></g>${hill(650, 16, 'url(#g)')}<path d="M60 860Q800 790 1540 860L1610 1220H-10Z" fill="url(#d)"/><path d="M110 920Q800 850 1490 920M60 1010Q800 940 1540 1010" stroke="#744526" stroke-width="12" fill="none" opacity=".5"/>${grass(4, 690, 780, 40, '#3FA24D')}`,
    decor: [['barn', 1250, 250, 330], ['sunflower', -20, 560, 170], ['sunflower', 1540, 640, 150], ['butterfly', 520, 300, 80], ['tree', -320, 380, 300], ['tree', 1760, 380, 300]],
  },
  sky: {
    defs: V('s', '#4FB4FF', '#D8F3FF'),
    body: `${full('url(#s)')}${cloud(-300, 200, 1.4)}${cloud(120, 120, 1.1)}${cloud(560, 320, .9, .8)}${cloud(980, 100, 1.2)}${cloud(1380, 330, 1.5)}${cloud(1800, 120, 1.2)}${cloud(-200, 620, 1.6, .8)}${cloud(420, 720, 1.3, .75)}${cloud(1120, 680, 1.4, .75)}${cloud(1700, 760, 1.6)}<g fill="#fff">${Array.from({ length: 14 }, (_, i) => `<circle cx="${-380 + i * 185}" cy="${1140 + (i % 3) * 20}" r="${150 + (i % 4) * 22}"/>`).join('')}</g>`,
    decor: [],
  },
  underwater: {
    defs: V('s', '#6FD8F5', '#2C8FDB', '#2566B8') + V('sa', '#FFE7AE', '#EDBE75') + V('ray', '#ffffff', '#ffffff'),
    body: `${full('url(#s)')}<g fill="#fff" opacity=".13"><path d="M100-200L-150 1000H150L330-200ZM620-200L520 1000H860L820-200ZM1200-200L1250 1000H1600L1400-200Z"/></g>${hill(760, 110, '#2E7FC4', 0, 480)}${hill(830, 50, '#3D93CF', 1, 560)}${hill(880, 30, 'url(#sa)')}<g fill="#fff" opacity=".45">${[[200, 300, 16], [230, 240, 10], [1100, 420, 18], [1140, 350, 11], [1460, 260, 14], [620, 160, 12], [-200, 380, 18], [1800, 300, 18]].map(([x, y, r]) => `<circle cx="${x}" cy="${y}" r="${r}"/>`).join('')}</g><g stroke="#2F9A6E" stroke-width="26" fill="none" stroke-linecap="round"><path d="M40 960Q-10 840 50 760T40 600M110 960Q150 860 100 780M1520 960Q1570 840 1510 740T1530 600M1590 960Q1630 880 1590 800"/></g>`,
    decor: [['coral', 180, 800, 180], ['coral', 1330, 830, 150], ['shell', 420, 920, 80], ['coral', -260, 780, 220], ['coral', 1720, 790, 210], ['rock', 1180, 920, 90]],
  },
  space: {
    defs: V('s', '#241B5E', '#4B2F8F', '#7A3F9E') + glow('n1', '#FF7EC8', .4) + glow('n2', '#5CC8FF', .35),
    body: `${full('url(#s)')}<ellipse cx="300" cy="700" rx="700" ry="360" fill="url(#n1)"/><ellipse cx="1350" cy="250" rx="700" ry="380" fill="url(#n2)"/>${stars(21, 260)}`,
    decor: [['planet', 130, 110, 230], ['comet', 1330, 640, 130], ['planet', 1750, 200, 170]],
  },
  moon: {
    defs: V('s', '#1E1850', '#43307F') + V('g', '#F2ECFF', '#B4A7DD') + glow('e', '#7FC8FF', .4),
    body: `${full('url(#s)')}${stars(9, 200, 640)}<circle cx="1230" cy="190" r="210" fill="url(#e)"/><circle cx="1230" cy="190" r="112" fill="#4DA3FF"/><path d="M1150 130q50-50 90-26t10 50-50 30-50-54zM1250 200q60-24 74 14t-40 66-52-20 18-60zM1160 230q30 0 34 26t-20 20-14-46z" fill="#6FD166"/><path d="M1130 150q40-20 70-6M1240 290q40 4 70-20" stroke="#fff" stroke-width="12" stroke-linecap="round" opacity=".7" fill="none"/>${hill(640, 60, '#9A8CCB', 1, 800)}${hill(690, 40, 'url(#g)')}<g fill="#9C8EC9" opacity=".55"><ellipse cx="180" cy="820" rx="120" ry="34"/><ellipse cx="1340" cy="780" rx="100" ry="27"/><ellipse cx="780" cy="1010" rx="170" ry="42"/><ellipse cx="1660" cy="960" rx="150" ry="40"/><ellipse cx="-200" cy="980" rx="150" ry="40"/><ellipse cx="520" cy="760" rx="60" ry="16"/></g>`,
    decor: [],
  },
  winter: {
    defs: V('s', '#A9D8FF', '#F1F8FF') + V('g', '#FFFFFF', '#D3E4FB'),
    body: `${full('url(#s)')}${hill(540, 110, '#DCEBFC', 1, 700)}${[-300, -90, 130, 330, 1190, 1400, 1610, 1830].map((x, i) => pine(x, 640 + (i % 2) * 20, 1.05 + (i % 3) * .2, '#6FB3A4', '#3D8280') + `<g transform="translate(${x} ${640 + (i % 2) * 20}) scale(${1.05 + (i % 3) * .2})" fill="#fff"><path d="M0-338L46-262Q20-276 0-258Q-24-278-46-262ZM-92-190Q-50-214-10-196T60-196T92-190L64-168Q30-190 0-172T-64-168ZM-120-90Q-70-116-20-98T70-98T120-90L90-66Q50-90 10-72T-90-66Z"/></g>`).join('')}${hill(680, 40, 'url(#g)')}<g fill="#C3D8F6" opacity=".6"><ellipse cx="300" cy="900" rx="220" ry="24"/><ellipse cx="1300" cy="1000" rx="260" ry="26"/></g>`,
    decor: [],
  },
  party: {
    defs: V('w', '#FFD3E2', '#FFF0F5'),
    body: `${full('url(#w)')}<g opacity=".5">${Array.from({ length: 90 }, (_, i) => `<circle cx="${-380 + (i % 15) * 165 + (Math.floor(i / 15) % 2) * 80}" cy="${-150 + Math.floor(i / 15) * 140}" r="${12 + (i % 3) * 5}" fill="${['#FFB03A', '#8E9BFF', '#5CC0B8', '#FF8FB4'][i % 4]}"/>`).join('')}</g><rect x="-400" y="650" width="2400" height="34" fill="#fff"/>${plank(682, '#D9A0E0', '#A86AB8')}${rug(800, 900, 620, 120, '#FFC93C', '#FFDF82', '#FFF1C2')}`, decor: [],
  },
  stage: {
    defs: V('w', '#4B2A7B', '#7A3FA0') + V('c', '#F0475F', '#A81F48') + glow('l', '#FFF3B8', .75) + V('f', '#F0B873', '#B9743C'),
    body: `${full('url(#w)')}${stars(31, 60, 500)}<path d="M330-200L60 760H620ZM1270-200L980 760H1540ZM800-200L560 760H1040Z" fill="#FFF3B8" opacity=".17"/><rect x="-400" y="720" width="2400" height="500" fill="url(#f)"/><rect x="-400" y="712" width="2400" height="22" fill="#FFD79A"/>${Array.from({ length: 12 }, (_, i) => `<path d="M${-400 + i * 210} 734L${-560 + i * 240} 1200" stroke="#8E5530" stroke-width="6" opacity=".45"/>`).join('')}<ellipse cx="800" cy="840" rx="620" ry="110" fill="url(#l)"/>
      ${[-400, -300, -200, -100].map((x, i) => `<path d="M${x} -200H${x + 104}Q${x + 130 - i * 8} 300 ${x + 90} 800H${x}Z" fill="${i % 2 ? '#D8344F' : 'url(#c)'}"/>`).join('')}${[1600, 1700, 1800, 1900].map((x, i) => `<path d="M${x} -200H${x + 104}V800H${x + 10}Q${x - 26 + i * 8} 300 ${x} -200Z" fill="${i % 2 ? '#D8344F' : 'url(#c)'}"/>`).join('')}${Array.from({ length: 12 }, (_, i) => `<path d="M${-400 + i * 200} -200H${-200 + i * 200}V20Q${-300 + i * 200} 130 ${-400 + i * 200} 20Z" fill="${i % 2 ? '#D8344F' : '#C22B4A'}"/><path d="M${-400 + i * 200} 20Q${-300 + i * 200} 130 ${-200 + i * 200} 20" stroke="#FFD23F" stroke-width="13" fill="none"/>`).join('')}`, decor: [],
  },
  clinic: {
    defs: V('w', '#CDF1E2', '#EFFBF5') + V('t', '#FFFFFF', '#CFE0F2') + V('c', '#7FD0C4', '#4FA9A6'),
    body: `${full('url(#w)')}<g fill="#fff" opacity=".75">${Array.from({ length: 48 }, (_, i) => { const x = -330 + (i % 12) * 205 + (Math.floor(i / 12) % 2) * 100, y = -130 + Math.floor(i / 12) * 190; return `<path d="M${x - 9} ${y - 26}h18v17h17v18h-17v17h-18v-17h-17v-18h17z"/>`; }).join('')}</g><rect x="-400" y="640" width="2400" height="30" fill="#fff"/><rect x="-400" y="668" width="2400" height="540" fill="#9BC7EE"/><g fill="#B7DAF7">${Array.from({ length: 12 }, (_, i) => `<path d="M${-400 + i * 210} 668h105l-${20 + i * 2} 540h-150z"/>`).join('')}</g>${win(120, 120, 250, 250, '#A9E2FF', cloud(160, 250, .5))}<rect x="1180" y="90" width="320" height="330" rx="30" fill="#fff"/><rect x="1200" y="110" width="280" height="290" rx="20" fill="#D9F0FF"/><rect x="1200" y="246" width="280" height="16" fill="#fff"/><rect x="420" y="760" width="760" height="62" rx="30" fill="url(#t)"/><rect x="420" y="800" width="760" height="22" rx="11" fill="#A9C0DE"/><path d="M500 820L470 1210H560L570 820ZM1030 820L1040 1210H1130L1100 820Z" fill="url(#c)"/>`,
    decor: [['stethoscope', 1220, 130, 100], ['heart', 1360, 135, 90], ['soap', 1215, 275, 95], ['teddy', 1350, 268, 100]],
  },
  dressing: {
    defs: V('w', '#E3D0FF', '#F6EEFF') + V('m', '#D9F1FF', '#A9D6F7'),
    body: `${full('url(#w)')}<g fill="#fff" opacity=".4">${Array.from({ length: 12 }, (_, i) => `<rect x="${-400 + i * 200}" y="-200" width="90" height="900"/>`).join('')}</g><rect x="-400" y="690" width="2400" height="34" fill="#fff"/>${plank(722, '#F0BC80', '#C4854A')}<rect x="122" y="70" width="516" height="760" rx="258" fill="#FFC93C"/><rect x="150" y="98" width="460" height="704" rx="230" fill="url(#m)"/><path d="M230 330L390 190M230 430L470 220" stroke="#fff" stroke-width="22" stroke-linecap="round" opacity=".7"/>${rug(380, 890, 340, 84, '#FF8FB4', '#FFC0D4', '#FFE3EC')}`, decor: [],
  },
};
