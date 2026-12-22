// Ambivalenton – Bewegung für die Website.
// Bewegt werden nur transform und opacity. Bei „Bewegung reduzieren“ bleibt alles still und sichtbar.
(() => {
  const reduce = matchMedia('(prefers-reduced-motion: reduce)');
  const finePointer = matchMedia('(hover: hover) and (pointer: fine)');
  const still = () => reduce.matches;
  const number = (value) => value.toLocaleString('de-DE');

  // Alte Links zur Galerie und zum Download führen auf die passende App-Unterseite.
  if (document.body.dataset.page === 'home' && ['#einblicke', '#installation', '#install-titel'].includes(location.hash)) {
    location.replace('apps/allgorithmus/' + location.hash);
    return;
  }

  // ---------- Auftritte: Masken für Zeilen, sanftes Aufsteigen für Blöcke ----------
  document.querySelectorAll('[data-stagger]').forEach((group) => {
    [...group.children].forEach((child, i) => child.style.setProperty('--i', i));
  });
  document.querySelectorAll('.lines').forEach((heading) => {
    heading.querySelectorAll('.line > span').forEach((span, i) => span.style.setProperty('--i', i));
  });
  const onReveal = new Map();
  const revealer = new IntersectionObserver((entries) => {
    for (const entry of entries) {
      if (!entry.isIntersecting) continue;
      entry.target.classList.add('in');
      onReveal.get(entry.target)?.();
      revealer.unobserve(entry.target);
    }
  }, { rootMargin: '0px 0px -10% 0px', threshold: 0.06 });
  document.querySelectorAll('.reveal, .lines, .flap, .curve-box').forEach((el) => revealer.observe(el));

  // ---------- Lichtstimmung des Himmels je Abschnitt ----------
  const moods = [...document.querySelectorAll('.mood')];
  const moodWatch = new IntersectionObserver((entries) => {
    for (const entry of entries) {
      if (!entry.isIntersecting) continue;
      const name = entry.target.dataset.mood;
      moods.forEach((mood) => mood.classList.toggle('on', mood.dataset.name === name));
    }
  }, { rootMargin: '-48% 0px -48% 0px' });
  document.querySelectorAll('[data-mood]').forEach((section) => moodWatch.observe(section));

  // ---------- Scrollschleife: Himmel, Tiefenebenen, Laufzeilen, Rakete ----------
  const skyLayers = [...document.querySelectorAll('[data-sky]')].map((el) => ({
    el, speed: Number(el.dataset.sky), loop: Number(el.dataset.loop) || 0
  }));
  const depthLayers = [...document.querySelectorAll('[data-depth]')].map((el) => ({ el, amount: Number(el.dataset.depth), top: 0, height: 0 }));
  const driftLayers = [...document.querySelectorAll('[data-drift]')].map((el) => ({ el, amount: Number(el.dataset.drift), top: 0, height: 0 }));
  const rocket = document.querySelector('.flight-rocket');
  const trail = document.querySelector('.flight-trail');
  let viewport = innerHeight;
  let range = 1;
  let lastY = scrollY;
  let lean = 0;
  let queued = false;

  function measure() {
    viewport = innerHeight;
    range = Math.max(1, document.documentElement.scrollHeight - viewport);
    const y = scrollY;
    for (const layer of [...depthLayers, ...driftLayers]) {
      // Gemessen wird der unbewegte Elternteil, damit die eigene Verschiebung nicht mitzählt.
      const box = layer.el.parentElement.getBoundingClientRect();
      layer.top = box.top + y;
      layer.height = box.height;
    }
    queue();
  }

  function frame() {
    queued = false;
    const y = scrollY;
    if (!still()) {
      for (const { el, speed, loop } of skyLayers) {
        let shift = y * speed;
        if (loop) shift %= loop;
        else shift = Math.min(shift, viewport * 0.25);
        el.style.transform = `translate3d(0, ${(-shift).toFixed(1)}px, 0)`;
      }
      for (const layer of depthLayers) {
        const offset = (layer.top + layer.height / 2 - y - viewport / 2) / viewport;
        layer.el.style.translate = `0 ${(offset * layer.amount).toFixed(1)}px`;
      }
      for (const layer of driftLayers) {
        const offset = (layer.top + layer.height / 2 - y - viewport / 2) / viewport;
        layer.el.style.transform = `translate3d(${(offset * layer.amount).toFixed(1)}px, 0, 0)`;
      }
    }
    if (rocket && trail) {
      const progress = Math.min(1, Math.max(0, y / range));
      const velocity = y - lastY;
      lastY = y;
      lean += (Math.max(-14, Math.min(14, velocity * 0.5)) - lean) * 0.18;
      rocket.style.transform = `translate3d(${(progress * (document.documentElement.clientWidth - 40)).toFixed(1)}px, 0, 0) rotate(${lean.toFixed(2)}deg)`;
      trail.style.transform = `scaleX(${progress.toFixed(4)})`;
      if (Math.abs(lean) > 0.05) queue();
    }
  }

  function queue() {
    if (!queued) {
      queued = true;
      requestAnimationFrame(frame);
    }
  }

  addEventListener('scroll', queue, { passive: true });
  addEventListener('resize', measure);
  addEventListener('load', measure);
  if ('ResizeObserver' in window) new ResizeObserver(measure).observe(document.body);
  reduce.addEventListener('change', () => {
    if (still()) {
      skyLayers.forEach(({ el }) => { el.style.transform = ''; });
      depthLayers.forEach(({ el }) => { el.style.translate = ''; });
      driftLayers.forEach(({ el }) => { el.style.transform = ''; });
    }
    queue();
  });
  measure();

  // ---------- Nebel-Knöpfe ----------
  // Leichte Berührung: Licht sammelt sich an der Stelle, eine Welle läuft nach außen, der Nebel lehnt
  // sich ein wenig zum Finger. Ein Klick lässt eine helle Wolke aufblühen. Der Knopf selbst bewegt sich
  // nicht, damit der Nebel hinter dem übrigen Inhalt bleibt.
  const buttons = [...document.querySelectorAll('.nebula-btn')];
  buttons.forEach((btn) => {
    const cloud = btn.querySelector('.cloud');
    if (!cloud) return;
    const spot = document.createElement('b');
    spot.className = 'spot';
    cloud.append(spot);
    const place = (event) => {
      const box = btn.getBoundingClientRect();
      // Spot und Welle liegen im Nebel, der größer ist als der Knopf und mittig darüber sitzt.
      const x = event.clientX - box.left + (cloud.offsetWidth - box.width) / 2;
      const y = event.clientY - box.top + (cloud.offsetHeight - box.height) / 2;
      spot.style.transform = `translate(${x.toFixed(1)}px, ${y.toFixed(1)}px)`;
      // Der Nebel neigt sich ein paar Pixel zum Finger.
      const lx = ((event.clientX - box.left) / box.width - 0.5) * 10;
      const ly = ((event.clientY - box.top) / box.height - 0.5) * 6;
      cloud.style.translate = `calc(-50% + ${lx.toFixed(1)}px) calc(-50% + ${ly.toFixed(1)}px)`;
      return [x, y];
    };
    const release = () => {
      btn.classList.remove('touched');
      cloud.style.translate = '';
    };
    btn.addEventListener('pointerenter', (event) => {
      if (still()) return;
      place(event);
      btn.classList.add('touched');
    });
    btn.addEventListener('pointermove', (event) => { if (!still()) place(event); });
    btn.addEventListener('pointerleave', release);
    btn.addEventListener('pointercancel', release);
    btn.addEventListener('pointerup', (event) => { if (event.pointerType !== 'mouse') release(); });
    btn.addEventListener('pointerdown', (event) => {
      if (still()) return;
      const [x, y] = place(event);
      btn.classList.add('touched');
      const ripple = document.createElement('b');
      ripple.className = 'ripple';
      ripple.style.left = `${x.toFixed(1)}px`;
      ripple.style.top = `${y.toFixed(1)}px`;
      cloud.append(ripple);
      ripple.addEventListener('animationend', () => ripple.remove(), { once: true });
    });
    btn.addEventListener('click', () => {
      if (still()) return;
      const nova = document.createElement('b');
      nova.className = 'nova';
      cloud.append(nova);
      setTimeout(() => nova.remove(), 1700);
    });
  });

  // ---------- Neigung der Telefone zur Maus ----------
  const tilts = [...document.querySelectorAll('[data-tilt]')];
  let pointer = null;
  let tiltQueued = false;

  function tiltFrame() {
    tiltQueued = false;
    if (!pointer || still() || !finePointer.matches) return;
    for (const el of tilts) {
      const box = el.getBoundingClientRect();
      if (box.bottom < 0 || box.top > viewport) continue;
      const dx = (pointer.x - (box.left + box.width / 2)) / innerWidth;
      const dy = (pointer.y - (box.top + box.height / 2)) / innerHeight;
      el.style.transform = `perspective(1100px) rotateX(${(-dy * 9).toFixed(2)}deg) rotateY(${(dx * 12).toFixed(2)}deg)`;
      const glare = el.querySelector('.glare');
      if (glare) {
        glare.style.opacity = '1';
        glare.style.transform = `translate(${(dx * -40).toFixed(1)}%, ${(dy * -40).toFixed(1)}%)`;
      }
    }
  }

  addEventListener('pointermove', (event) => {
    if (event.pointerType !== 'mouse') return;
    pointer = { x: event.clientX, y: event.clientY };
    if (!tiltQueued) {
      tiltQueued = true;
      requestAnimationFrame(tiltFrame);
    }
  }, { passive: true });
  document.addEventListener('pointerleave', () => {
    pointer = null;
    for (const el of tilts) {
      el.style.transform = '';
      const glare = el.querySelector('.glare');
      if (glare) glare.style.opacity = '0';
    }
  });

  // ---------- Ein Lauf in drei Zügen: das Telefon wechselt mit dem Text ----------
  const shots = [...document.querySelectorAll('.run-sticky .phone img')];
  const halo = document.querySelector('.run-sticky .halo');
  const stepWatch = new IntersectionObserver((entries) => {
    for (const entry of entries) {
      if (!entry.isIntersecting) continue;
      const step = Number(entry.target.dataset.step);
      shots.forEach((shot, i) => shot.classList.toggle('on', i === step));
      if (halo) halo.style.transform = `translateY(${(step - 1) * 14}%) scale(${1 + step * 0.1})`;
    }
  }, { rootMargin: '-50% 0px -50% 0px' });
  document.querySelectorAll('.run-step').forEach((step) => stepWatch.observe(step));

  // ---------- Rollzähler: jede Ziffer ist ein Streifen von 0 bis 9 ----------
  function build(el, text) {
    el.textContent = '';
    el.dataset.shape = text.replace(/\d/g, '0');
    for (const char of text) {
      if (/\d/.test(char)) {
        const digit = document.createElement('span');
        digit.className = 'digit';
        const strip = document.createElement('span');
        strip.className = 'strip';
        for (let n = 0; n < 10; n++) {
          const cell = document.createElement('span');
          cell.textContent = n;
          strip.append(cell);
        }
        digit.append(strip);
        el.append(digit);
      } else {
        const sep = document.createElement('span');
        sep.className = 'sep';
        sep.textContent = char;
        el.append(sep);
      }
    }
    el.getBoundingClientRect();
  }

  function roll(el, value) {
    const text = number(value);
    if (el.dataset.shape !== text.replace(/\d/g, '0')) build(el, text);
    const digits = text.replace(/\D/g, '');
    el.querySelectorAll('.strip').forEach((strip, i) => {
      strip.style.transform = `translateY(${-Number(digits[i]) * 10}%)`;
    });
  }

  document.querySelectorAll('.odo[data-count]').forEach((el) => {
    const target = Number(el.dataset.count);
    const holder = el.closest('.reveal') || el;
    el.setAttribute('aria-hidden', 'true');
    const label = document.createElement('span');
    label.className = 'visually-hidden';
    label.textContent = number(target);
    el.after(label);
    if (still()) return;
    build(el, number(target));
    onReveal.set(holder, () => setTimeout(() => roll(el, target), 250));
    if (holder.classList.contains('in')) roll(el, target);
  });

  // ---------- Zünd-Demo: Module feuern nacheinander, der Zähler springt mit ----------
  document.querySelectorAll('[data-burn]').forEach((burn) => {
    const mods = [...burn.querySelectorAll('.burn-mods li')];
    const energyEl = burn.querySelector('.factor.e b');
    const focusEl = burn.querySelector('.factor.f b');
    const total = burn.querySelector('.burn-total .odo');
    const button = burn.querySelector('button');
    const label = button.querySelector('.label');
    const live = burn.querySelector('.burn-live');
    const base = { energy: Number(burn.dataset.energy), focus: Number(burn.dataset.focus) };
    let running = false;

    const bump = (el) => {
      el.classList.remove('bump');
      void el.offsetWidth;
      el.classList.add('bump');
      setTimeout(() => el.classList.remove('bump'), 280);
    };
    const show = (energy, focus) => {
      energyEl.textContent = number(energy);
      focusEl.textContent = number(focus);
      roll(total, energy * focus);
    };

    function run(byHand) {
      if (running) return;
      running = true;
      button.disabled = true;
      mods.forEach((mod) => mod.classList.remove('fire', 'done'));
      let energy = base.energy;
      let focus = base.focus;
      show(energy, focus);
      const gap = still() ? 0 : 780;
      mods.forEach((mod, k) => setTimeout(() => {
        mods.forEach((other) => other.classList.remove('fire'));
        if (k > 0) mods[k - 1].classList.add('done');
        mod.classList.add('fire');
        if (mod.dataset.energy) { energy += Number(mod.dataset.energy); bump(energyEl); }
        if (mod.dataset.focus) { focus += Number(mod.dataset.focus); bump(focusEl); }
        if (mod.dataset.times) { focus *= Number(mod.dataset.times); bump(focusEl); }
        show(energy, focus);
        if (byHand && navigator.vibrate) navigator.vibrate(k === mods.length - 1 ? [16, 50, 30] : 12);
      }, gap * (k + 1)));
      setTimeout(() => {
        mods.forEach((mod) => mod.classList.remove('fire'));
        mods.forEach((mod) => mod.classList.add('done'));
        running = false;
        button.disabled = false;
        label.textContent = 'Noch mal zünden';
        live.textContent = `Energie ${number(energy)} mal Multiplikator ${number(focus)} ergibt ${number(energy * focus)} Punkte.`;
      }, gap * (mods.length + 1));
    }

    build(total, number(base.energy * base.focus));
    roll(total, base.energy * base.focus);
    button.addEventListener('click', () => run(true));
    const once = new IntersectionObserver((entries) => {
      if (!entries.some((entry) => entry.isIntersecting)) return;
      once.disconnect();
      setTimeout(() => run(false), 500);
    }, { threshold: 0.7 });
    once.observe(burn);
  });

  // ---------- Fallblatt-Überschrift für Öpen‑V ----------
  document.querySelectorAll('.flap').forEach((flap) => {
    const text = flap.textContent.trim().replace(/\s+/g, ' ');
    flap.textContent = '';
    let i = 0;
    text.split(' ').forEach((word, w) => {
      if (w > 0) {
        const space = document.createElement('span');
        space.className = 'sp';
        flap.append(space);
      }
      const box = document.createElement('span');
      box.style.whiteSpace = 'nowrap';
      box.setAttribute('aria-hidden', 'true');
      for (const char of word) {
        const ch = document.createElement('span');
        ch.className = 'ch';
        ch.textContent = char;
        ch.style.setProperty('--i', i++);
        box.append(ch);
      }
      flap.append(box);
    });
    const spoken = document.createElement('span');
    spoken.className = 'visually-hidden';
    spoken.textContent = text;
    flap.append(spoken);
    if (still()) return;
    flap.classList.add('wait');
    onReveal.set(flap, () => requestAnimationFrame(() => flap.classList.remove('wait')));
  });

  // ---------- Züge im Öpen‑V-Netz ----------
  // Jeder Zug folgt seiner Linie. Die Bahn wird einmal abgetastet und als Transform-Animation abgespielt.
  document.querySelectorAll('.network').forEach((svg) => {
    const lines = [...svg.querySelectorAll('path')];
    svg.querySelectorAll('[data-train]').forEach((train) => {
      const path = lines[Number(train.dataset.train)];
      if (!path || still() || !train.animate) return;
      const length = path.getTotalLength();
      const back = train.hasAttribute('data-back');
      const frames = [];
      for (let i = 0; i <= 60; i++) {
        const point = path.getPointAtLength(length * (back ? 1 - i / 60 : i / 60));
        frames.push({ transform: `translate(${point.x.toFixed(2)}px, ${point.y.toFixed(2)}px)` });
      }
      const duration = Number(train.dataset.dur) || 15000;
      const ride = train.animate(frames, { duration, iterations: Infinity });
      ride.currentTime = duration * (Number(train.dataset.at) || 0);
      train.classList.add('run');
    });
  });

  // ---------- Lebendige Screenshots ----------
  // Echte App-Bilder bekommen eine eigene Bewegungsebene: Planeten kreisen, Züge pendeln, die Tafel klappt.
  // Ohne JavaScript oder bei „Bewegung reduzieren“ bleibt das unveränderte Original stehen.
  const SVG = 'http://www.w3.org/2000/svg';
  const ellipsePath = (cx, cy, rx, ry, deg) => {
    const t = (deg * Math.PI) / 180;
    const x = cx + rx * Math.cos(t), y = cy + ry * Math.sin(t);
    const ox = 2 * cx - x, oy = 2 * cy - y;
    return `M${x.toFixed(1)} ${y.toFixed(1)}A${rx} ${ry} 0 1 1 ${ox.toFixed(1)} ${oy.toFixed(1)}A${rx} ${ry} 0 1 1 ${x.toFixed(1)} ${y.toFixed(1)}`;
  };
  // Umfang einer Ellipse nach Ramanujan, für die Spur hinter dem Planeten
  const ellipseLength = (rx, ry) => Math.PI * (3 * (rx + ry) - Math.sqrt((3 * rx + ry) * (rx + 3 * ry)));
  const glint = (x, y, size, dur, delay) => `
    <g transform="translate(${x} ${y})"><path d="M0 -${size}Q.9 -.9 ${size} 0Q.9 .9 0 ${size}Q-.9 .9 -${size} 0Q-.9 -.9 0 -${size}Z" fill="#fff8e6" opacity="0">
      <animate attributeName="opacity" values="0;0;.95;0;0" keyTimes="0;.42;.5;.6;1" dur="${dur}s" begin="-${delay}s" repeatCount="indefinite"/>
      <animateTransform attributeName="transform" type="rotate" values="0;45" dur="${dur}s" begin="-${delay}s" repeatCount="indefinite"/></path></g>`;

  const scenes = {
    // Sternenkarte aus Allgorithmus: zwei Planeten ziehen ihre Bahn, Funkeln, Kurs zum Ziel
    sternenkarte: (root) => {
      const orbit = (id, cx, cy, rx, ry, deg, dur, sprite, size, trail) => {
        const len = ellipseLength(rx, ry);
        const d = ellipsePath(cx, cy, rx, ry, deg);
        const dash = (part, opacity, width) => `<path d="${d}" fill="none" stroke="${trail}" stroke-width="${width}" stroke-linecap="round" opacity="${opacity}" stroke-dasharray="${part} ${(len - part).toFixed(1)}" stroke-dashoffset="${part}">
          <animate attributeName="stroke-dashoffset" from="${part}" to="${(part - len).toFixed(1)}" dur="${dur}s" repeatCount="indefinite"/></path>`;
        return `<path id="${id}" d="${d}" fill="none"/>
          ${dash(150, 0.16, 3)}${dash(70, 0.28, 2.4)}
          <image href="${root}assets/live/${sprite}" width="${size}" height="${size}" x="${-size / 2}" y="${-size / 2}">
            <animateMotion dur="${dur}s" repeatCount="indefinite"><mpath href="#${id}"/></animateMotion></image>`;
      };
      return `
        <defs>
          <clipPath id="sk-gaps"><circle cx="566" cy="627" r="72"/><circle cx="657" cy="664" r="46"/></clipPath>
          <radialGradient id="sk-halo"><stop offset="0" stop-color="#ffe2a0" stop-opacity=".55"/><stop offset="1" stop-color="#ffe2a0" stop-opacity="0"/></radialGradient>
        </defs>
        <g clip-path="url(#sk-gaps)" fill="none" stroke="rgb(200,215,212)" stroke-opacity=".15" stroke-width="2">
          <ellipse cx="397.5" cy="714.5" rx="238.5" ry="124.5"/><ellipse cx="389.5" cy="739" rx="341.5" ry="122"/>
        </g>
        <circle cx="371" cy="712" r="70" fill="url(#sk-halo)">
          <animate attributeName="opacity" values=".35;.9;.35" dur="5s" repeatCount="indefinite"/>
          <animate attributeName="r" values="62;76;62" dur="5s" repeatCount="indefinite"/></circle>
        <circle cx="405" cy="793" r="30" fill="none" stroke="#ffd65a" stroke-width="2">
          <animate attributeName="r" values="30;52" dur="2.8s" repeatCount="indefinite"/>
          <animate attributeName="opacity" values=".7;0" dur="2.8s" repeatCount="indefinite"/></circle>
        <path id="sk-course" d="M50 430C88 540 150 630 226 662S350 765 398 789" fill="none"/>
        <circle r="5" fill="#ffe9a8"><animateMotion dur="3.6s" repeatCount="indefinite" keyPoints="0;1" keyTimes="0;1" calcMode="spline" keySplines=".5 0 .5 1"><mpath href="#sk-course"/></animateMotion>
          <animate attributeName="opacity" values="0;1;1;0" keyTimes="0;.12;.8;1" dur="3.6s" repeatCount="indefinite"/></circle>
        <circle cx="51" cy="442" r="5" fill="#ffb15a"><animate attributeName="opacity" values=".9;.3;.8;.4;.9" dur=".9s" repeatCount="indefinite"/>
          <animate attributeName="r" values="5;3.5;5.5;4;5" dur=".9s" repeatCount="indefinite"/></circle>
        ${orbit('sk-mid', 397.5, 714.5, 238.5, 124.5, -44.9, 46, 'planet-teal.png', 120, '#7fe3d8')}
        ${orbit('sk-out', 389.5, 739, 341.5, 122, -38, 78, 'planet-violet.png', 76, '#c9a6ff')}
        <image href="${root}assets/live/ziel-schild.png" x="310" y="839" width="192" height="44"/>
        ${[[400, 132, 7, 6.5, 0], [455, 399, 9, 8, 2.4], [674, 447, 8, 7.2, 4.1], [179, 485, 8, 9.4, 1.2], [560, 997, 7, 6.8, 3.3], [717, 738, 7, 8.6, 5.5], [500, 358, 6, 7.7, 6.1], [100, 1077, 6, 9, 2.9]]
          .map(([x, y, s, d, o]) => glint(x, y, s, d, o)).join('')}`;
    },
    // Netzplan aus Öpen-V: Züge pendeln zwischen den Lieblingsorten, Signale laufen über die Linien
    netzplan: () => {
      const lines = [
        ['np-g', 'M176 1072.5L228 1020.5C246 1002.5 262 990.5 300 990.5L626 990.5', 480, '#e2ff9c', '#a6d84a', 10.5, 0],
        ['np-y', 'M184 1200.5L354 1370.5', 240, '#fff3a0', '#e8d23c', 8, 3.1],
        ['np-t', 'M458 1415L626 1415', 168, '#c9fff4', '#5fd0bd', 7, 1.7]
      ];
      const flow = ([id, , len, light], i) => `
        <use href="#${id}" fill="none" stroke="${light}" stroke-width="7" stroke-linecap="round" opacity=".5" stroke-dasharray="34 ${len + 40}">
          <animate attributeName="stroke-dashoffset" from="34" to="${-len - 6}" dur="${2.4 + i * 0.5}s" begin="-${i * 0.9}s" repeatCount="indefinite"/></use>`;
      const train = ([id, , , , color, dur, delay]) => `
        <g color="${color}"><use href="#np-train"/>
          <animateMotion dur="${dur}s" begin="-${delay}s" repeatCount="indefinite" rotate="auto" keyPoints="0;1;1;0;0" keyTimes="0;.4;.5;.9;1"
            calcMode="spline" keySplines=".55 0 .45 1;0 0 1 1;.55 0 .45 1;0 0 1 1"><mpath href="#${id}"/></animateMotion></g>`;
      return `
        <defs>
          ${lines.map(([id, d]) => `<path id="${id}" d="${d}"/>`).join('')}
          <g id="np-train"><rect x="-19" y="-10" width="38" height="20" rx="10" fill="#1d1f2e" stroke="#f6f2ff" stroke-width="2.6"/>
            <rect x="-11" y="-3.6" width="22" height="7.2" rx="3.6" fill="currentColor"/></g>
        </defs>
        ${lines.map(flow).join('')}
        <g transform="translate(117 1132)"><rect x="-68" y="-68" width="136" height="136" rx="34" fill="none" stroke="#f0a8ff" stroke-width="3">
          <animateTransform attributeName="transform" type="scale" values="1;1.22" dur="2.6s" repeatCount="indefinite"/>
          <animate attributeName="opacity" values=".8;0" dur="2.6s" repeatCount="indefinite"/></rect></g>
        ${lines.map(train).join('')}`;
    }
  };

  // Fallblatt-Tafel aus Öpen-V als echte HTML-Ebene über dem Screenshot
  const tafel = (shot) => {
    const layer = document.createElement('div');
    layer.className = 'live-board';
    layer.setAttribute('aria-hidden', 'true');
    const widths = [4, 18, 5, 16];
    const pool = [
      ['RE3', 'Hamm (Westf)', 'Gleis 3'], ['U35', 'Schloss Strünkede', 'Gleis 2'], ['S2', 'Essen Hbf', 'Gleis 1'],
      ['323', 'Wanne-Eickel Hbf', 'Bussteig D'], ['RB43', 'Dortmund Hbf', 'Gleis 6'], ['311', 'Herten Mitte', 'Bussteig B'],
      ['RE3', 'Düsseldorf Hbf', 'Gleis 4'], ['U35', 'Bochum Hustadt', 'Gleis 1'], ['SB20', 'Recklinghausen Hbf', 'Bussteig A']
    ];
    let time = 23 * 60 + 25;
    const hhmm = (m) => `${String(Math.floor(m / 60) % 24).padStart(2, '0')}:${String(m % 60).padStart(2, '0')}`;
    const rows = [
      ['U35', 'Bochum Hustadt', 'Gleis 1', 2], ['311', 'Recklinghausen Hbf', 'Bussteig C', 7], ['RE3', 'Düsseldorf Hbf', 'Gleis 4 · +3 min', 8],
      ['S2', 'Dortmund Hbf', 'Gleis 2', 9], ['SB20', 'Herten Mitte', 'Bussteig A', 12], ['RB43', 'Dorsten', 'Gleis 5', 15]
    ].map(([a, b, c, m]) => [a, b, c, time + m]);
    const text = (row) => [row[0], row[1], hhmm(row[3]), row[2]].map((value, c) => {
      const up = String(value).toUpperCase();
      return (c === 2 ? up.padStart(widths[c]) : up.padEnd(widths[c])).slice(0, widths[c]);
    });
    const cells = rows.map((row, r) => {
      const li = document.createElement('div');
      li.className = 'lb-row';
      li.style.setProperty('--r', r);
      layer.append(li);
      return text(row).map((value, c) => {
        const cell = document.createElement('span');
        cell.className = `lb-c${c}`;
        li.append(cell);
        return [...value].map((char) => {
          const ch = document.createElement('i');
          ch.textContent = char;
          cell.append(ch);
          return ch;
        });
      });
    });
    const clock = document.createElement('b');
    clock.className = 'lb-clock';
    clock.textContent = `Stand ${hhmm(time)}`;
    layer.append(clock);
    const flip = (ch, char, delay) => {
      if (ch.textContent === char) return;
      if (!ch.animate) { ch.textContent = char; return; }
      const fold = ch.animate([{ transform: 'rotateX(0deg)' }, { transform: 'rotateX(-90deg)' }], { duration: 120, delay, easing: 'ease-in', fill: 'forwards' });
      fold.onfinish = () => {
        ch.textContent = char;
        fold.cancel();
        ch.animate([{ transform: 'rotateX(90deg)' }, { transform: 'rotateX(0deg)' }], { duration: 200, easing: 'cubic-bezier(.2, 1.5, .4, 1)' });
      };
    };
    const render = () => rows.forEach((row, r) => text(row).forEach((value, c) => cells[r][c].forEach((ch, k) => flip(ch, value[k], r * 90 + c * 50 + k * 22))));
    let next = 0;
    const tick = () => {
      time += 1;
      clock.textContent = `Stand ${hhmm(time)}`;
      if (rows[0][3] <= time) {
        rows.shift();
        const [line, to, where] = pool[next++ % pool.length];
        rows.push([line, to, where, rows[rows.length - 1][3] + 1 + Math.floor(Math.random() * 4)]);
      } else if (Math.random() < 0.3) {
        // Ab und zu ändert sich eine Prognose: Verspätung kommt dazu oder wird aufgeholt.
        const row = rows[1 + Math.floor(Math.random() * 4)];
        const late = Number((row[2].match(/\+(\d+)/) || [])[1] || 0);
        const shift = late && Math.random() < 0.5 ? -1 : 1;
        const now = Math.max(0, late + shift);
        row[2] = row[2].replace(/ · \+\d+ min$/, '') + (now ? ` · +${now} min` : '');
        row[3] += shift;
      }
      render();
    };
    shot.append(layer);
    return { start: () => setInterval(tick, 2600) };
  };

  document.querySelectorAll('[data-live]').forEach((shot) => {
    if (still()) return;
    const img = shot.querySelector('img');
    const kind = shot.dataset.live;
    const root = img.getAttribute('src').replace(/assets\/.*$/, '');
    const base = { sternenkarte: 'sternenkarte-live.webp', netzplan: 'netzplan-live.webp' }[kind];
    let timer = 0;
    let svg = null;
    let board = null;
    let visible = false;
    let built = false;
    const run = () => {
      const go = visible && !still() && !document.hidden;
      if (svg) go ? svg.unpauseAnimations() : svg.pauseAnimations();
      if (board) {
        clearInterval(timer);
        timer = go ? board.start() : 0;
      }
    };
    const build = () => {
      built = true;
      if (kind === 'tafel') {
        board = tafel(shot);
        shot.classList.add('is-live');
        run();
        return;
      }
      const view = kind === 'sternenkarte' ? '0 0 780 1688' : '0 0 800 1732';
      const next = new Image();
      next.src = `${root}assets/live/${base}`;
      next.decode().then(() => {
        svg = document.createElementNS(SVG, 'svg');
        svg.setAttribute('viewBox', view);
        svg.setAttribute('aria-hidden', 'true');
        svg.setAttribute('class', 'live-layer');
        svg.innerHTML = scenes[kind](root);
        img.src = next.src;
        shot.append(svg);
        shot.classList.add('is-live');
        run();
      }).catch(() => {});
    };
    new IntersectionObserver((entries) => {
      visible = entries.some((entry) => entry.isIntersecting);
      if (visible && !built) build();
      run();
    }, { rootMargin: '200px 0px' }).observe(shot);
    document.addEventListener('visibilitychange', run);
    reduce.addEventListener('change', run);
  });

  // Tafel-Designs: echte App-Ansichten klappen im Screenshot wie ein Blatt herunter.
  const tafelShot = document.querySelector('[data-live="tafel"]');
  const tafelButtons = [...document.querySelectorAll('.board-pick button[data-tafel]')];
  if (tafelShot && tafelButtons.length) {
    const shotImg = tafelShot.querySelector('img');
    const root = shotImg.getAttribute('src').replace(/assets\/.*$/, '');
    const face = document.createElement('div');
    face.className = 'lb-face';
    face.hidden = true;
    const pic = document.createElement('img');
    pic.alt = '';
    face.append(pic);
    tafelShot.append(face);
    let turn = 0;
    tafelButtons.forEach((button) => button.addEventListener('click', () => {
      tafelButtons.forEach((other) => other.setAttribute('aria-pressed', String(other === button)));
      shotImg.alt = `Anzeigetafel in der App für Herne Bf im Design ${button.textContent}, sechs Abfahrten mit Gleisen`;
      const name = button.dataset.tafel;
      const src = name ? `${root}assets/oepen-v/tafeln/${name}.webp` : '';
      const mine = ++turn;
      const loaded = src ? new Promise((done) => { const probe = new Image(); probe.onload = probe.onerror = done; probe.src = src; }) : Promise.resolve();
      loaded.then(() => {
        if (mine !== turn) return; // Ein neuerer Klick hat übernommen.
        const show = () => { face.hidden = !src; if (src) pic.src = src; };
        if (still() || !face.animate) { show(); return; }
        const fold = face.hidden ? Promise.resolve() : face.animate([{ transform: 'rotateX(0deg)' }, { transform: 'rotateX(90deg)' }], { duration: 200, easing: 'ease-in' }).finished;
        fold.then(() => {
          if (mine !== turn) return;
          show();
          if (src) face.animate([{ transform: 'rotateX(-100deg)' }, { transform: 'rotateX(8deg)', offset: .7 }, { transform: 'rotateX(0deg)' }], { duration: 520, easing: 'cubic-bezier(.3, .7, .4, 1)' });
        }).catch(() => {});
      });
    }));
  }

  // ---------- Bis ins Detail: Einstellungsseiten als Stapel ----------
  // Die gewählte Seite rückt nach vorn, die übrigen fächern sich dahinter auf. Ohne Eingriff blättert der Stapel langsam weiter.
  document.querySelectorAll('.tune-grid').forEach((grid) => {
    const buttons = [...grid.querySelectorAll('[data-tune]')];
    const shots = [...grid.querySelectorAll('[data-shot]')];
    const keys = buttons.map((button) => button.dataset.tune);
    let current = 0;
    let auto = 0;
    let touched = false;
    let visible = false;
    const pick = (index) => {
      current = index;
      buttons.forEach((button, i) => button.setAttribute('aria-pressed', String(i === index)));
      shots.forEach((shot) => {
        const k = (keys.indexOf(shot.dataset.shot) - index + keys.length) % keys.length;
        shot.style.setProperty('--k', k);
        shot.setAttribute('aria-hidden', String(k !== 0));
      });
    };
    const loop = () => {
      clearInterval(auto);
      auto = visible && !touched && !still() && !document.hidden ? setInterval(() => pick((current + 1) % keys.length), 4200) : 0;
    };
    buttons.forEach((button, i) => {
      button.addEventListener('click', () => { touched = true; loop(); pick(i); });
      button.addEventListener('mouseenter', () => { if (finePointer.matches) { touched = true; loop(); pick(i); } });
    });
    new IntersectionObserver((entries) => { visible = entries.some((entry) => entry.isIntersecting); loop(); }).observe(grid);
    document.addEventListener('visibilitychange', loop);
    pick(0);
  });

  // ---------- Bühne der Übersicht ----------
  // Beide App-Symbole kreisen auf einer geneigten Ellipse um die Galaxie. Vorn liegen sie über der Scheibe,
  // hinten verschwinden sie halb dahinter. Mit der Maus neigt sich die ganze Szene ein wenig.
  document.querySelectorAll('.home-scene').forEach((scene) => {
    const tilt = scene.querySelector('.scene-tilt');
    const orbit = scene.querySelector('.scene-orbit');
    const bodies = [...scene.querySelectorAll('.scene-body')].map((el) => ({ el, phase: Number(el.dataset.phase) || 0 }));
    const period = 60000;
    let visible = false;
    let raf = 0;
    let start = performance.now();
    let offset = 0;
    const place = (now) => {
      const w = orbit.offsetWidth, h = orbit.offsetHeight;
      const cx = orbit.offsetLeft + w / 2, cy = orbit.offsetTop;
      for (const body of bodies) {
        const angle = (body.phase + (now - start + offset) / period) * Math.PI * 2;
        const depth = Math.sin(angle); // -1 hinten, 1 vorn
        const scale = 0.68 + 0.32 * (depth + 1) / 2;
        body.el.style.transform = `translate(${(cx + Math.cos(angle) * w / 2).toFixed(1)}px, ${(cy + depth * h / 2).toFixed(1)}px) scale(${scale.toFixed(3)})`;
        body.el.style.zIndex = depth > 0 ? 2 : 0;
        body.el.style.opacity = (0.55 + 0.45 * (depth + 1) / 2).toFixed(2);
      }
    };
    const loop = (now) => { place(now); raf = requestAnimationFrame(loop); };
    const run = () => {
      cancelAnimationFrame(raf);
      raf = 0;
      if (visible && !still() && !document.hidden) raf = requestAnimationFrame(loop);
      else place(performance.now());
    };
    // Beim Pausieren bleibt die Stellung erhalten, statt beim Fortsetzen zu springen.
    const pauseClock = () => { offset += performance.now() - start; start = performance.now(); };
    new IntersectionObserver((entries) => {
      const was = visible;
      visible = entries.some((entry) => entry.isIntersecting);
      if (was && !visible) pauseClock();
      if (!was && visible) start = performance.now();
      run();
    }).observe(scene);
    document.addEventListener('visibilitychange', () => { if (document.hidden) pauseClock(); else start = performance.now(); run(); });
    reduce.addEventListener('change', run);
    addEventListener('resize', () => place(performance.now()));
    if (finePointer.matches) {
      addEventListener('pointermove', (event) => {
        if (still() || !visible) return;
        const x = event.clientX / innerWidth - 0.5, y = event.clientY / innerHeight - 0.5;
        tilt.style.transform = `rotateX(${(-y * 10).toFixed(2)}deg) rotateY(${(x * 14).toFixed(2)}deg)`;
      }, { passive: true });
    }
    place(performance.now());
  });

  // ---------- Vergrößerte Screenshots ----------
  const viewer = document.querySelector('dialog.viewer');
  if (viewer && typeof viewer.showModal === 'function') {
    const picture = viewer.querySelector('img');
    const caption = viewer.querySelector('h3');
    let lastLink = null;
    document.querySelectorAll('.screen-link').forEach((link) => {
      link.addEventListener('click', (event) => {
        if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        lastLink = link;
        caption.textContent = link.dataset.caption;
        picture.alt = link.querySelector('img').alt;
        picture.src = link.href;
        viewer.showModal();
      });
    });
    viewer.addEventListener('click', (event) => { if (event.target === viewer) viewer.close(); });
    viewer.addEventListener('close', () => lastLink?.focus());
  }
})();

// Die APK trägt ihre Version im Namen. Die Knöpfe zeigen deshalb auf die Release-Seite und holen sich,
// wenn GitHub antwortet, den direkten Link zur aktuellen Datei. Ohne Antwort bleibt die Release-Seite.
(() => {
  const keys = document.querySelectorAll('[data-apk]');
  if (!keys.length) return;
  fetch('https://api.github.com/repos/Ambivalenton/allgorithmus/releases/latest', { headers: { Accept: 'application/vnd.github+json' } })
    .then((r) => (r.ok ? r.json() : Promise.reject()))
    .then((release) => {
      const apk = release.assets.find((a) => /^Allgorithmus.*\.apk$/.test(a.name));
      const sum = release.assets.find((a) => /^Allgorithmus.*\.apk\.sha256$/.test(a.name));
      const version = release.tag_name.replace(/^allgorithmus-/, '');
      if (apk) keys.forEach((k) => { k.href = apk.browser_download_url; });
      if (apk) document.querySelectorAll('[data-apk-name]').forEach((n) => { n.textContent = apk.name; });
      if (sum) document.querySelectorAll('[data-apk-sum]').forEach((n) => { n.href = sum.browser_download_url; });
      document.querySelectorAll('[data-version]').forEach((n) => { n.textContent = version; });
    })
    .catch(() => {});
})();
