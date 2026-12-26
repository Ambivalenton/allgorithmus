'use strict';

const $ = (selector, root = document) => root.querySelector(selector);
const all = (selector, root = document) => [...root.querySelectorAll(selector)];
const reduced = matchMedia('(prefers-reduced-motion: reduce)');

// A regular release link works even if the API is unreachable or rate limited.
async function updateDownload() {
  const repo = 'Ambivalenton/allgorithmus';
  try {
    const response = await fetch('https://api.github.com/repos/' + repo + '/releases/latest', {
      credentials: 'omit', referrerPolicy: 'no-referrer'
    });
    if (!response.ok) return;
    const release = await response.json();
    const version = /^allgorithmus-(\d+(?:\.\d+){1,3})$/.exec(release.tag_name)?.[1];
    if (!version || release.draft || release.prerelease) return;
    const prefix = 'https://github.com/' + repo + '/releases/download/' + release.tag_name + '/';
    const find = name => release.assets.find(a => a.name === name && a.state === 'uploaded' &&
      a.browser_download_url === prefix + name);
    const name = 'Allgorithmus-' + version + '.apk';
    const apk = find(name);
    if (!apk) return;
    all('[data-apk]').forEach(a => { a.href = apk.browser_download_url; });
    $('[data-version]').textContent = ' · Version ' + version;
    const hash = find(name + '.sha256');
    if (hash) $('[data-hash]').href = hash.browser_download_url;
  } catch { /* Leave the static links in place. */ }
}
updateDownload();

const rail = $('.rail');
const posters = all('.poster',rail);
const buttons = all('[data-step]', $('.gallery'));
function refreshControls() {
  buttons[0].disabled = rail.scrollLeft <= 2;
  buttons[1].disabled = rail.scrollLeft >= rail.scrollWidth - rail.clientWidth - 2;
}
$('.gallery .controls').hidden = false;
rail.addEventListener('scroll',refreshControls,{passive:true});
window.addEventListener('resize',refreshControls);
document.documentElement.classList.add('enhanced');
refreshControls();

function screenOffset(index) {
  return posters[index].parentElement.offsetLeft - posters[0].parentElement.offsetLeft;
}
function toScreen(index, animate = true) {
  rail.scrollTo({left: screenOffset(index),
    behavior: reduced.matches || !animate ? 'instant' : 'smooth'});
}
buttons.forEach(b => b.addEventListener('click',() => {
  // Use measured positions so fractional column widths never accumulate rounding errors.
  const forward = b.dataset.step === '1';
  const position = rail.scrollLeft;
  const after = posters.findIndex((_, i) => screenOffset(i) > position + 2);
  const current = posters.findIndex((_, i) => screenOffset(i) >= position - 2);
  const index = forward ? after : current - 1;
  if (index >= 0) toScreen(index);
}));

// Keep bookmarks from earlier editions useful.
const anchors = {
  abflug:'installation', installation:'installation', 'install-titel':'installation',
  geschichte:'einblicke', crew:'hangar', lauf:'kartentisch', farbe:'quiz', neu:'funktionen',
  endlos:'sternenkarte', lernkern:'ergebnisse', quiz:'quiz', katalog:'lexikon',
  feste:'funktionen', prompts:'fg-themen'
};
function followBookmark() {
  const id = anchors[location.hash.slice(1)];
  if (typeof id !== 'string') return;
  const i = posters.findIndex(p => p.dataset.screen === id);
  if (i >= 0) toScreen(i,false);
  document.getElementById(i >= 0 ? 'einblicke' : id)?.scrollIntoView({behavior:'instant'});
}
window.addEventListener('hashchange',followBookmark);
followBookmark();

const viewer = $('#bild');
let screenIndex = 0;
function showImage(index) {
  screenIndex = (index + posters.length) % posters.length;
  const p = posters[screenIndex];
  const photo = $('.full',viewer);
  photo.src = p.href;
  photo.alt = $('img',p).alt;
  $('#bildtitel').textContent = $('h3',p).textContent;
  $('.legend p',viewer).textContent = p.nextElementSibling.textContent;
  $('.counter',viewer).textContent = (screenIndex + 1) + ' / ' + posters.length;
  viewer.scrollTop = 0;
}
if (typeof viewer.showModal === 'function') {
  $('.legend',viewer).setAttribute('aria-live','polite');
  for (const link of all('[data-screen]')) {
    link.setAttribute('aria-haspopup','dialog');
    link.addEventListener('click',e => {
      if (e.ctrlKey || e.metaKey || e.shiftKey || e.altKey) return;
      e.preventDefault();
      showImage(posters.findIndex(p => p.dataset.screen === link.dataset.screen));
      viewer.showModal();
    });
  }
  for(const popup of all('dialog')) {
    $('[data-close]',popup).addEventListener('click',() => popup.close());
    popup.addEventListener('click',e => { if(e.target === popup) popup.close(); });
  }
  all('[data-step]',viewer).forEach(b => b.addEventListener('click',() => {
    showImage(screenIndex + Number(b.dataset.step));
  }));
  viewer.addEventListener('keydown',e => {
    if (e.key === 'ArrowLeft' || e.key === 'ArrowRight') {
      e.preventDefault();
      showImage(screenIndex + (e.key === 'ArrowLeft' ? -1 : 1));
    }
  });
  let start;
  viewer.addEventListener('touchstart',e => { start = e.touches.length === 1 ? e.touches[0] : null; }, {passive:true});
  viewer.addEventListener('touchend',e => {
    if (!start || e.touches.length) return;
    const end = e.changedTouches[0];
    const dx = end.clientX - start.clientX;
    if (Math.abs(dx) > 55 && Math.abs(dx) > Math.abs(end.clientY - start.clientY)*1.5)
      showImage(screenIndex + (dx > 0 ? -1 : 1));
    start = null;
  }, {passive:true});
  $('.try').hidden = false;
}

// Three short examples, answered entirely in the browser.
const examples = [
  ['Datenbanken','Warum speichert man die Postleitzahl 01067 als Text?',
    ['Text braucht weniger Speicher.', 'Die führende Null bleibt erhalten.', 'Zahlen lassen sich nicht sortieren.'],1,
    'Als ganze Zahl würde aus 01067 die Zahl 1067. Bei einer Postleitzahl zählt jede Stelle.'],
  ['BWL','Ein Monitor kostet netto 250 €. Der Händler gibt 12 % Rabatt. Welcher Nettopreis bleibt?',
    ['220 €','230 €','238 €'],0,
    '12 % von 250 € sind 30 €. Ziehst du den Rabatt vom Nettopreis ab, bleiben 220 €.'],
  ['Projekte','Ein Vorgang auf dem kritischen Pfad dauert zwei Tage länger. Alles andere bleibt gleich. Was passiert?',
    ['Der Zeitpuffer fängt die Verzögerung auf.', 'Das Projekt endet trotzdem pünktlich.', 'Das Projekt endet zwei Tage später.'],2,
    'Vorgänge auf dem kritischen Pfad haben keinen Zeitpuffer. Die Verzögerung verschiebt deshalb den Endtermin.']
];
const quiz = $('#quiz'), next = $('.next',quiz);
let round, score;
function question() {
  const [subject, prompt, choices, correct, reason] = examples[round];
  $('.eyebrow',quiz).textContent = subject + ' · ' + (round+1) + ' / ' + examples.length;
  $('#frage').textContent = prompt;
  $('.feedback',quiz).textContent = '';
  next.hidden = true;
  $('.answers',quiz).replaceChildren(...choices.map((label,i) => {
    const answer = document.createElement('button');
    answer.type = 'button';
    answer.textContent = label;
    answer.addEventListener('click',() => {
      const options = all('.answers button',quiz);
      options.forEach(b => { b.disabled = true; });
      options[correct].classList.add('hit');
      if(i === correct) score++; else answer.classList.add('miss');
      $('.feedback',quiz).textContent = (i === correct ? 'Richtig! ' : 'Leider falsch. ') + reason;
      next.hidden = false;
      next.focus({preventScroll:true});
    });
    return answer;
  }));
  $('#frage').focus({preventScroll:true});
  quiz.scrollTop = 0;
}
$('.try').addEventListener('click',() => {
  round = score = 0;
  quiz.showModal();
  question();
});
next.addEventListener('click',() => {
  round++;
  if(round < examples.length) return question();
  $('.eyebrow',quiz).textContent = 'Quiz beendet';
  $('#frage').textContent = score + ' von ' + examples.length + ' richtig';
  $('.feedback',quiz).textContent = 'In der App kannst du deine Fehler gezielt wiederholen oder eine eigene Runde zusammenstellen.';
  const close = document.createElement('button');
  close.className = 'button';
  close.textContent = 'Zurück zur Seite';
  close.addEventListener('click',() => quiz.close());
  $('.answers',quiz).replaceChildren();
  $('.feedback',quiz).after(close);
  quiz.addEventListener('close',() => close.remove(), {once:true});
  next.hidden = true;
  $('#frage').focus();
});
