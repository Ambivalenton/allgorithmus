const viewer = document.querySelector('#ansicht');
const screenshot = viewer.querySelector('img');
const caption = viewer.querySelector('h3');
let lastLink;

if (typeof viewer?.showModal === 'function') {
  document.querySelectorAll('.screen-link').forEach((link) => {
    link.addEventListener('click', (event) => {
      if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
      event.preventDefault();
      lastLink = link;
      caption.textContent = link.dataset.caption;
      screenshot.alt = link.querySelector('img').alt;
      screenshot.src = link.href;
      viewer.showModal();
    });
  });
  viewer.addEventListener('close', () => lastLink?.focus());
}
