const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
const scenes = [...document.querySelectorAll('[data-motion]')].map((element) => ({
  element,
  layers: [...element.querySelectorAll('[data-depth]')].map((layer) => ({
    element: layer,
    depth: Number(layer.dataset.depth)
  }))
}));

let frame;
function positionScenes() {
  frame = undefined;
  const height = document.documentElement.clientHeight;
  const positions = scenes.map(({ element }) => element.getBoundingClientRect());
  scenes.forEach(({ layers }, index) => {
    const { top, bottom, height: sceneHeight } = positions[index];
    if (bottom < 0 || top > height) return;
    const distance = (height / 2 - top - sceneHeight / 2) / ((height + sceneHeight) / 2);
    layers.forEach(({ element, depth }) => {
      element.style.setProperty('--shift', `${(distance * depth).toFixed(2)}px`);
    });
  });
}

function requestPosition() {
  if (frame === undefined) frame = requestAnimationFrame(positionScenes);
}

function updateMotionPreference() {
  if (reduceMotion.matches) {
    window.removeEventListener('scroll', requestPosition);
    window.removeEventListener('resize', requestPosition);
    cancelAnimationFrame(frame);
    frame = undefined;
    scenes.forEach(({ layers }) => layers.forEach(({ element }) => element.style.removeProperty('--shift')));
    return;
  }
  window.addEventListener('scroll', requestPosition, { passive: true });
  window.addEventListener('resize', requestPosition);
  requestPosition();
}

if (scenes.length) {
  reduceMotion.addEventListener('change', updateMotionPreference);
  updateMotionPreference();
}
