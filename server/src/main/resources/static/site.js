// Автопрокрутка баннеров на главной (как в приложении, раз в 4,5 секунды).
// Если у человека включено «уменьшить движение» — не прокручиваем.
(function () {
  var box = document.querySelector('.banners');
  if (!box || box.children.length < 2) return;
  if (window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
  var index = 0;
  var paused = false;
  box.addEventListener('pointerdown', function () { paused = true; });
  box.addEventListener('mouseenter', function () { paused = true; });
  box.addEventListener('mouseleave', function () { paused = false; });
  setInterval(function () {
    if (paused) return;
    index = (index + 1) % box.children.length;
    box.scrollTo({ left: box.children[index].offsetLeft - box.offsetLeft, behavior: 'smooth' });
  }, 4500);
})();
