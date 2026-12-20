// Ambivalenton – das einzige Skript der Website.
// Beim Antippen eines Nebelknopfs läuft ein kleiner Lichtring vom Finger nach außen, wie in der App.
// Sonst ändert sich nichts: keine Farbwechsel, kein Nachleuchten. Ohne Skript bleibt alles bedienbar.
(() => {
  const still = matchMedia('(prefers-reduced-motion: reduce)');
  document.querySelectorAll('.nebula-btn').forEach((btn) => {
    btn.addEventListener('pointerdown', (event) => {
      if (still.matches) return;
      const box = btn.getBoundingClientRect();
      const ring = document.createElement('b');
      ring.className = 'ripple';
      ring.style.left = `${(event.clientX - box.left).toFixed(1)}px`;
      ring.style.top = `${(event.clientY - box.top).toFixed(1)}px`;
      btn.append(ring);
      ring.addEventListener('animationend', () => ring.remove(), { once: true });
    });
  });
})();
