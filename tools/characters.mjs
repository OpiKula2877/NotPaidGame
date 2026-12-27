// Builds the layered animals: heads without faces, limbs, tails and clothes.
// Line ranges point at eyes and mouths in the Fluent SVGs; the game draws those itself.
export const heads = {
  fox: [[24, 33], [46, 53]],
  panda: [[33, 56]],
  lion: [[40, 48]],
  monkey: [[37, 47], [58, 63]],
  rabbit: [[30, 34], [38, 40], [53, 55]],
  bear: [[23, 34], [42, 47]],
  cat: [[62, 78]],
  dog: [[21, 34], [44, 56]],
};
export function headWithoutFace(svg, ranges) {
  return svg.split('\n').filter((_, i) => !ranges.some(([a, b]) => i + 1 >= a && i + 1 <= b)).join('\n');
}

const shade = (hex, f) => '#' + [1, 3, 5].map((i) => {
  const v = parseInt(hex.slice(i, i + 2), 16);
  return Math.round(f < 0 ? v * (1 + f) : v + (255 - v) * f).toString(16).padStart(2, '0');
}).join('');
const wrap = (w, h, body, defs = '') =>
  `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${w} ${h}" width="${w}" height="${h}"><defs>${defs}</defs>${body}</svg>`;
const side = (id, c) => `<linearGradient id="${id}" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="${shade(c, .22)}"/><stop offset=".55" stop-color="${c}"/><stop offset="1" stop-color="${shade(c, -.2)}"/></linearGradient>`;
const ball = (id, c) => `<radialGradient id="${id}" cx=".35" cy=".25" r=".9"><stop offset="0" stop-color="${shade(c, .35)}"/><stop offset=".6" stop-color="${c}"/><stop offset="1" stop-color="${shade(c, -.22)}"/></radialGradient>`;

const species = {
  fox: ['#F9762B', '#4A2F3A'], panda: ['#5E5290', '#463A70'], lion: ['#F6A940', '#FFD382'], monkey: ['#8F5648', '#F2B9A8'],
  rabbit: ['#E3DEEA', '#FAF7FF'], bear: ['#A06A5B', '#7E4D49'], cat: ['#F5B32A', '#FFE48E'], dog: ['#EDB78F', '#FFE6C0'], dragon: ['#4DBE7C', '#C8F2A6'],
};
const forearm = ([limb, paw]) => wrap(120, 250, `<path d="M32 60L36 190H84L88 60Z" fill="url(#f)"/><path d="M34 172q8 12 14 2t12 4 12-4 14-2V210H34Z" fill="url(#p)"/><ellipse cx="60" cy="208" rx="36" ry="32" fill="url(#p)"/><path d="M48 224v12M66 226v12" stroke="${shade(paw, -.35)}" stroke-width="5" stroke-linecap="round"/>`, side('f', limb) + ball('p', paw));
const leg = ([limb, paw]) => wrap(150, 170, `<path d="M36 0H108L104 130H40Z" fill="url(#f)"/><path d="M34 112Q30 92 60 96H100Q142 104 144 138Q144 166 112 166H52Q26 166 26 140Q26 122 34 112Z" fill="url(#p)"/><path d="M112 146v14M94 148v14" stroke="${shade(paw, -.3)}" stroke-width="5" stroke-linecap="round"/>`, side('f', limb) + ball('p', paw));
const tails = {
  fox: null, // art/own/tail.svg
  lion: ([c]) => wrap(260, 340, `<path d="M14 300Q150 320 176 200Q190 130 176 90" stroke="url(#t)" stroke-width="30" fill="none" stroke-linecap="round"/><path d="M176 10Q226 40 208 96Q194 128 172 124Q138 118 142 74Q146 34 176 10Z" fill="url(#m)"/>`, side('t', c) + ball('m', '#844649')),
  monkey: ([c]) => wrap(260, 340, `<path d="M14 300Q170 330 200 200Q214 90 140 80Q84 80 90 132Q98 168 136 152" stroke="url(#t)" stroke-width="28" fill="none" stroke-linecap="round"/>`, side('t', c)),
  rabbit: ([, c]) => wrap(260, 340, `<circle cx="56" cy="280" r="50" fill="url(#t)"/>`, ball('t', c)),
  cat: ([c]) => wrap(260, 340, `<path d="M14 300Q150 316 160 210Q166 130 196 60" stroke="url(#t)" stroke-width="40" fill="none" stroke-linecap="round"/><path d="M188 84Q190 72 196 60" stroke="#FFE48E" stroke-width="40" stroke-linecap="round"/>`, side('t', c)),
  dog: ([c]) => wrap(260, 340, `<path d="M14 300Q120 306 150 200" stroke="url(#t)" stroke-width="44" fill="none" stroke-linecap="round"/>`, side('t', c)),
  dragon: ([c]) => wrap(260, 340, `<path d="M4 260Q130 260 176 150Q196 100 222 84Q220 200 150 280Q90 336 8 330Z" fill="url(#t)"/><path d="M222 40L252 92L206 104Z" fill="url(#s)"/><path d="M160 164l34 2-22 28zM128 210l36 6-28 24z" fill="url(#s)"/>`, ball('t', c) + ball('s', '#FFB03A')),
};

const shirts = {
  blue: ['#3D8DF0', ''], red: ['#F0475F', ''], green: ['#3FBF72', ''], yellow: ['#FFC22E', ''],
  stripes: ['#FF6F87', '<g stroke="#fff" stroke-width="22"><path d="M20 120H340M20 180H340M20 240H340"/></g>'],
  sailor: ['#F6F8FF', '<g stroke="#3D6BD8" stroke-width="16"><path d="M20 130H340M20 176H340M20 222H340M20 268H340"/></g>'],
  dots: ['#8E6BF2', '<g fill="#FFE27A"><circle cx="90" cy="120" r="17"/><circle cx="180" cy="110" r="17"/><circle cx="270" cy="120" r="17"/><circle cx="130" cy="180" r="17"/><circle cx="225" cy="180" r="17"/><circle cx="85" cy="238" r="17"/><circle cx="180" cy="244" r="17"/><circle cx="275" cy="238" r="17"/></g>'],
  star: ['#2F4BB8', '<path d="M180 96l25 52 57 8-41 40 10 57-51-27-51 27 10-57-41-40 57-8z" fill="#FFD23F"/>'],
  heart: ['#FFD9E3', '<path d="M180 240c-52-34-72-60-72-86 0-38 52-48 72-10 20-38 72-28 72 10 0 26-20 52-72 86z" fill="#F0475F"/>'],
  rainbow: ['#FFFFFF', '<g><path d="M20 90H340V126H20Z" fill="#FF6B6B"/><path d="M20 126H340V162H20Z" fill="#FFB03A"/><path d="M20 162H340V198H20Z" fill="#FFE04A"/><path d="M20 198H340V234H20Z" fill="#5BD07C"/><path d="M20 234H340V270H20Z" fill="#4DA3FF"/></g>'],
  space: ['#3A2F7A', '<g fill="#fff"><circle cx="80" cy="130" r="5"/><circle cx="270" cy="110" r="7"/><circle cx="110" cy="230" r="6"/><circle cx="290" cy="220" r="5"/><circle cx="220" cy="256" r="4"/></g><circle cx="180" cy="170" r="44" fill="#FF9F5A"/><path d="M112 190Q180 214 250 148" stroke="#FFE27A" stroke-width="12" fill="none" stroke-linecap="round"/>'],
  pajama: ['#9FD0FF', '<g fill="#FFF6C9"><path d="M96 110a26 26 0 1 0 22 40a22 22 0 0 1-22-40zM236 180a26 26 0 1 0 22 40a22 22 0 0 1-22-40z"/><circle cx="250" cy="116" r="8"/><circle cx="110" cy="230" r="8"/><circle cx="180" cy="180" r="8"/></g>'],
  dragon: ['#4DBE7C', '<ellipse cx="180" cy="210" rx="100" ry="130" fill="#CFF5AE"/><path d="M96 170Q180 196 264 170M86 224Q180 250 274 224" stroke="#A9DB8A" stroke-width="8" fill="none"/>'],
  knit: ['#D9484F', '<g stroke="#fff" stroke-width="9" fill="none" stroke-linejoin="round"><path d="M10 120l24-20 24 20 24-20 24 20 24-20 24 20 24-20 24 20 24-20 24 20 24-20 24 20 24-20 24 20"/><path d="M10 240l24-20 24 20 24-20 24 20 24-20 24 20 24-20 24 20 24-20 24 20 24-20 24 20 24-20 24 20"/></g><g fill="#fff"><path d="M180 140l12 24 26 4-19 18 5 26-24-12-24 12 5-26-19-18 26-4z"/></g>'],
};
const torsoPath = 'M120 24Q60 34 46 100Q26 200 30 268Q32 296 62 296H298Q328 296 330 268Q334 200 314 100Q300 34 240 24Q180 10 120 24Z';
const torso = ([c, deco]) => wrap(360, 300, `<path d="${torsoPath}" fill="url(#s)"/><g clip-path="url(#c)">${deco}<path d="M20 0H340V300H20Z" fill="url(#v)"/></g><path d="M66 100Q50 160 50 250" stroke="#fff" stroke-width="12" stroke-linecap="round" fill="none" opacity=".35"/><path d="M118 26Q180 62 242 26" stroke="${shade(c, -.18)}" stroke-width="12" fill="none" stroke-linecap="round"/>`,
  ball('s', c) + `<clipPath id="c"><path d="${torsoPath}"/></clipPath><linearGradient id="v" x1="0" y1="0" x2="1" y2="0"><stop offset=".55" stop-color="#2A2060" stop-opacity="0"/><stop offset="1" stop-color="#2A2060" stop-opacity=".22"/></linearGradient>`);
const sleeve = ([c]) => wrap(120, 250, `<path d="M60 12Q104 12 102 64L98 122Q60 138 22 122L18 64Q16 12 60 12Z" fill="url(#s)"/><path d="M23 110Q60 126 97 110" stroke="${c === '#FFFFFF' ? '#FF6B6B' : shade(c, .55)}" stroke-width="9" fill="none" stroke-linecap="round"/>`, side('s', c));

const dragonHead = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32" width="32" height="32"><defs>${ball('g', '#4DBE7C')}${ball('m', '#CFF5AE')}${ball('h', '#FFC04D')}${ball('e', '#3EA869')}</defs>
<path d="M9 9Q6.5 5 8 1.5Q12 3 13 8Z" fill="url(#h)"/><path d="M23 9Q25.5 5 24 1.5Q20 3 19 8Z" fill="url(#h)"/>
<path d="M5.5 17Q0 14 1 9.5Q6 9.500 8.500 13Z" fill="url(#e)"/><path d="M26.500 17Q32 14 31 9.500Q26 9.500 23.500 13Z" fill="url(#e)"/>
<path d="M16 5Q26 5 27 15Q31 19 29 24.500Q26 30 16 30Q6 30 3 24.500Q1 19 5 15Q6 5 16 5Z" fill="url(#g)"/>
<path d="M16 18Q25.500 18 26.500 23Q26 28.800 16 28.800Q6 28.800 5.500 23Q6.500 18 16 18Z" fill="url(#m)"/>
<path d="M14.600 5.200L16 2.200L17.400 5.200L16 9Z" fill="url(#h)"/><ellipse cx="13.400" cy="20.600" rx=".7" ry=".9" fill="#3B7A50"/><ellipse cx="18.600" cy="20.600" rx=".7" ry=".9" fill="#3B7A50"/></svg>`;

const H = (body, defs = '') => wrap(260, 220, body, defs);
const wear = {
  hat_beanie: H(`<path d="M34 170Q26 50 130 46Q234 50 226 170Z" fill="url(#a)"/><circle cx="130" cy="38" r="30" fill="url(#w)"/><path d="M80 64Q62 110 62 160M130 52V160M180 64Q198 110 198 160" stroke="#fff" stroke-width="9" opacity=".35" fill="none"/><rect x="22" y="150" width="216" height="50" rx="25" fill="url(#w)"/>`, ball('a', '#2FA9C9') + ball('w', '#FFF2E0')),
  hat_pirate: H(`<path d="M130 24Q206 24 214 120L250 150Q226 206 130 200Q34 206 10 150L46 120Q54 24 130 24Z" fill="url(#a)"/><path d="M12 152Q130 196 248 152" stroke="#FFD23F" stroke-width="11" fill="none" stroke-linecap="round"/><circle cx="130" cy="98" r="30" fill="#fff"/><rect x="116" y="116" width="28" height="22" rx="8" fill="#fff"/><circle cx="119" cy="98" r="8" fill="#2C2740"/><circle cx="141" cy="98" r="8" fill="#2C2740"/>`, ball('a', '#3B3458')),
  hat_wizard: H(`<path d="M140 2Q160 70 206 164H54Q86 70 140 2Z" fill="url(#a)"/><ellipse cx="130" cy="176" rx="124" ry="30" fill="url(#a)"/><path d="M58 158Q130 184 202 158" stroke="#FFD23F" stroke-width="16" fill="none"/><path d="M130 76l9 19 21 3-15 15 4 21-19-10-19 10 4-21-15-15 21-3z" fill="#FFE27A"/>`, ball('a', '#6B4BD8')),
  hat_flowers: H(`<path d="M20 170Q130 110 240 170" stroke="#4CAF60" stroke-width="22" fill="none" stroke-linecap="round"/>${[[36, 160, '#FF7FA6'], [83, 138, '#FFC93C'], [130, 130, '#B48CFF'], [177, 138, '#FF7FA6'], [224, 160, '#6CC5FF']].map(([x, y, c]) => `<g fill="${c}">${[0, 72, 144, 216, 288].map((a) => `<circle cx="${x + 17 * Math.cos(a / 57.3)}" cy="${y + 17 * Math.sin(a / 57.3)}" r="15"/>`).join('')}</g><circle cx="${x}" cy="${y}" r="11" fill="#fff3c4"/>`).join('')}`),
  hat_party: H(`<path d="M130 26L204 192Q130 214 56 192Z" fill="url(#a)"/><path d="M106 68L160 84M84 124L182 146" stroke="#FFE27A" stroke-width="18"/><circle cx="130" cy="28" r="22" fill="#FFE27A"/>`, ball('a', '#FF5D8F')),
  hat_bunny: H(`<path d="M30 190Q130 120 230 190" stroke="#FF8FB4" stroke-width="16" fill="none"/><path d="M84 150Q40 40 74 8Q116 20 112 140ZM176 150Q220 40 186 8Q144 20 148 140Z" fill="url(#a)"/><path d="M88 130Q62 50 78 32Q100 50 102 128ZM172 130Q198 50 182 32Q160 50 158 128Z" fill="#FFB3C9"/>`, ball('a', '#FFF7FB')),
  hat_knight: H(`<path d="M40 196V120Q40 40 130 36Q220 40 220 120V196H176V130H84V196Z" fill="url(#a)"/><path d="M130 40V130" stroke="#8C99B8" stroke-width="10"/><path d="M126 38Q120 -4 176 6Q210 14 214 44Q170 30 134 40Z" fill="#F0475F"/><path d="M84 130H176" stroke="#8C99B8" stroke-width="10"/>`, ball('a', '#C9D3E8')),
  eyes_star: wrap(320, 120, `<path d="M130 58H190" stroke="#E08A00" stroke-width="14"/>${[74, 246].map((x) => `<path transform="translate(${x} 60)" d="M0-54l16 34 37 5-27 26 7 37L0 30l-33 18 7-37-27-26 37-5z" fill="#FFC92E" stroke="#E08A00" stroke-width="8" stroke-linejoin="round"/><circle cx="${x}" cy="62" r="20" fill="#4B2E83" opacity=".55"/>`).join('')}`),
  eyes_heart: wrap(320, 120, `<path d="M130 50H190" stroke="#C81E55" stroke-width="14"/>${[74, 246].map((x) => `<path transform="translate(${x} 58)" d="M0 50C-40 24-54 4-54-16-54-48-12-54 0-22 12-54 54-48 54-16 54 4 40 24 0 50Z" fill="#FF6FA0" stroke="#D9306A" stroke-width="8"/><path d="M${x - 30} 34q8-12 18-8" stroke="#fff" stroke-width="7" fill="none" stroke-linecap="round"/>`).join('')}`),
  eyes_round: wrap(320, 120, `<path d="M126 52Q160 34 194 52" stroke="#E5484D" stroke-width="13" fill="none"/>${[74, 246].map((x) => `<circle cx="${x}" cy="60" r="48" fill="#CFF0FF" fill-opacity=".3" stroke="#E5484D" stroke-width="13"/>`).join('')}`),
  neck_scarf: wrap(260, 170, `<path d="M20 20Q130 84 240 20Q258 60 226 78Q130 116 34 78Q2 60 20 20Z" fill="url(#a)"/><path d="M160 76L212 66L226 158Q200 172 172 160Z" fill="url(#a)"/><path d="M174 138l48-10" stroke="#fff" stroke-width="10"/><path d="M60 44l-8 40M110 60l-4 42M170 58l6 40" stroke="#fff" stroke-width="10" opacity=".9"/>`, ball('a', '#FF8A3C')),
  neck_bow: wrap(260, 170, `<path d="M130 60Q60 0 44 30Q30 70 44 104Q60 128 130 80Q200 128 216 104Q230 70 216 30Q200 0 130 60Z" fill="url(#a)"/><rect x="108" y="46" width="44" height="46" rx="18" fill="url(#b)"/><g fill="#fff" opacity=".85"><circle cx="76" cy="50" r="8"/><circle cx="70" cy="84" r="8"/><circle cx="184" cy="50" r="8"/><circle cx="190" cy="84" r="8"/></g>`, ball('a', '#F0475F') + ball('b', '#C92B4B')),
  neck_kerchief: wrap(260, 170, `<path d="M26 16Q130 70 234 16Q244 44 224 58Q180 82 130 84Q80 82 36 58Q16 44 26 16Z" fill="url(#a)"/><path d="M116 76L84 140Q108 142 130 108Q152 142 176 140L144 76Z" fill="#D92B57"/><circle cx="130" cy="80" r="17" fill="#FF7E7E"/>`, ball('a', '#F0475F')),
  neck_medal: wrap(260, 170, `<path d="M50 10L120 100M210 10L140 100" stroke="#4D7DF0" stroke-width="22"/><circle cx="130" cy="116" r="44" fill="url(#a)"/><path d="M130 88l8 17 19 3-14 13 3 19-16-9-16 9 3-19-14-13 19-3z" fill="#FFF3B0"/>`, ball('a', '#FFB92E')),
  neck_cape: wrap(460, 420, `<path d="M130 20Q230 60 330 20Q420 200 450 390Q400 420 350 392Q290 424 230 394Q170 424 110 392Q60 420 10 390Q40 200 130 20Z" fill="url(#a)"/><path d="M150 60Q110 220 90 380M310 60Q350 220 370 380M230 60V380" stroke="#8E1536" stroke-width="7" opacity=".4" fill="none"/>`, ball('a', '#E0314F')),
  apron: wrap(360, 300, `<path d="M118 30L112 110Q84 130 82 296H278Q276 130 248 110L242 30" fill="url(#a)"/><path d="M112 110Q180 128 248 110" fill="none" stroke="#CFCBE8" stroke-width="5"/><path d="M180 214c-30-20-42-34-42-50 0-22 30-28 42-6 12-22 42-16 42 6 0 16-12 30-42 50z" fill="#FF6F87"/>`, `<linearGradient id="a" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#E4E2F4"/></linearGradient>`),
  shorts: wrap(300, 120, `<path d="M12 0H288L292 96Q222 116 164 100L150 60L136 100Q78 116 8 96Z" fill="url(#a)"/><path d="M12 82Q74 100 134 86M288 82Q226 100 166 86" stroke="#9FB6F5" stroke-width="6" fill="none"/>`, ball('a', '#4A63C8')),
  dragon_wings: wrap(560, 300, `<path d="M280 210Q240 60 60 20Q10 20 14 60Q60 90 60 130Q100 120 120 170Q160 150 190 210Q230 190 280 250Q330 190 370 210Q400 150 440 170Q460 120 500 130Q500 90 546 60Q550 20 500 20Q320 60 280 210Z" fill="url(#a)"/>`, ball('a', '#FFB03A')),
};

/** name -> [svg, width in px] */
export function characterSprites() {
  const out = {};
  for (const [n, c] of Object.entries(species)) {
    out[`forearm_${n}`] = [forearm(c), 240];
    out[`leg_${n}`] = [leg(c), 280];
    if (tails[n]) out[`tail_${n}`] = [tails[n](c), 480];
  }
  for (const [n, c] of Object.entries(shirts)) {
    out[`shirt_${n}`] = [torso(c), 700];
    out[`sleeve_${n}`] = [sleeve(c), 240];
  }
  for (const [n, s] of Object.entries(wear)) out[n] = [s, 520];
  out.head_dragon = [dragonHead, 900];
  return out;
}
