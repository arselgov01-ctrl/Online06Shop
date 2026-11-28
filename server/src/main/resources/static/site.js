// Скрипт сайта «Онлайн 06»: баннеры, корзина, данные клиента, выбор темы.
// Корзина и данные хранятся в браузере (localStorage), как в приложении они хранятся на телефоне.
(function () {
  'use strict';

  var CART_KEY = 'o06.cart';
  var CUSTOMER_KEY = 'o06.customer';
  var THEME_KEY = 'o06.theme';

  function read(key, fallback) {
    try { var v = localStorage.getItem(key); return v ? JSON.parse(v) : fallback; } catch (e) { return fallback; }
  }
  function write(key, value) {
    try { localStorage.setItem(key, JSON.stringify(value)); } catch (e) { /* приватный режим: просто не сохраняем */ }
  }
  function esc(s) {
    return String(s).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  }
  function rub(n) {
    return String(Math.round(n)).replace(/\B(?=(\d{3})+(?!\d))/g, ' ') + ' ₽';
  }
  var ICONS = { tools: '🔧', bikes: '🚲', pools: '🏊', audio: '🎧', home: '🛋️' };
  var KNOWN = { tools: 1, bikes: 1, pools: 1, audio: 1, home: 1, other: 1 };

  // ---------- всплывающая подсказка ----------
  var toastTimer;
  function toast(text) {
    var el = document.getElementById('toast');
    if (!el) { el = document.createElement('div'); el.id = 'toast'; el.className = 'toast'; document.body.appendChild(el); }
    el.textContent = text;
    el.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { el.classList.remove('show'); }, 2200);
  }

  // ---------- корзина ----------
  var Cart = {
    items: function () { return read(CART_KEY, {}); },
    save: function (c) { write(CART_KEY, c); Cart.badge(); },
    count: function () {
      var c = Cart.items(), n = 0;
      Object.keys(c).forEach(function (k) { n += c[k].qty; });
      return n;
    },
    total: function () {
      var c = Cart.items(), t = 0;
      Object.keys(c).forEach(function (k) { t += c[k].qty * c[k].price; });
      return t;
    },
    add: function (p, qty) {
      var c = Cart.items();
      var cur = c[p.id] ? c[p.id].qty : 0;
      var q = Math.min(cur + (qty || 1), p.stock);
      if (q <= 0) return false;
      c[p.id] = { id: p.id, name: p.name, price: p.price, stock: p.stock, cat: p.cat, qty: q };
      Cart.save(c);
      return q > cur;
    },
    setQty: function (id, qty) {
      var c = Cart.items();
      if (!c[id]) return;
      if (qty <= 0) delete c[id]; else c[id].qty = Math.min(qty, c[id].stock);
      Cart.save(c);
    },
    clear: function () { Cart.save({}); },
    badge: function () {
      var el = document.getElementById('cart-badge');
      if (!el) return;
      var n = Cart.count();
      el.textContent = n > 99 ? '99+' : String(n);
      el.style.display = n > 0 ? 'flex' : 'none';
    }
  };
  Cart.badge();

  // кнопки «В корзину»
  document.addEventListener('click', function (e) {
    var b = e.target.closest ? e.target.closest('[data-add]') : null;
    if (!b || b.disabled) return;
    e.preventDefault();
    var qtyEl = document.getElementById('buy-qty');
    var qty = b.hasAttribute('data-useqty') && qtyEl ? parseInt(qtyEl.textContent, 10) || 1 : 1;
    var item = {
      id: b.getAttribute('data-id'), name: b.getAttribute('data-name'),
      price: parseInt(b.getAttribute('data-price'), 10), stock: parseInt(b.getAttribute('data-stock'), 10),
      cat: b.getAttribute('data-cat')
    };
    var ok = Cart.add(item, qty);
    toast(ok ? 'Добавлено в корзину' : 'Больше нет в наличии');
    if (ok) {
      var old = b.textContent; b.classList.add('added'); b.textContent = 'В корзине ✓';
      setTimeout(function () { b.classList.remove('added'); b.textContent = old; }, 1400);
    }
  });

  // степпер количества на странице товара
  var buy = document.querySelector('.buybar');
  if (buy) {
    var qtyEl = document.getElementById('buy-qty');
    var sumEl = document.getElementById('buy-total');
    var price = parseInt(buy.getAttribute('data-price'), 10);
    var stock = parseInt(buy.getAttribute('data-stock'), 10);
    var q = 1;
    var render = function () {
      qtyEl.textContent = String(q);
      sumEl.textContent = rub(price * q);
      buy.querySelector('[data-step="-1"]').disabled = q <= 1;
      buy.querySelector('[data-step="1"]').disabled = q >= stock;
    };
    buy.addEventListener('click', function (e) {
      var s = e.target.closest ? e.target.closest('[data-step]') : null;
      if (!s) return;
      q = Math.max(1, Math.min(stock, q + parseInt(s.getAttribute('data-step'), 10)));
      render();
    });
    render();
  }

  // ---------- страница корзины ----------
  var root = document.getElementById('cart-root');
  if (root) initCartPage(root);

  function initCartPage(root) {
    var cfg = {
      delivery: parseInt(root.getAttribute('data-delivery'), 10),
      freeFrom: parseInt(root.getAttribute('data-free-from'), 10),
      minOrder: parseInt(root.getAttribute('data-min-order'), 10),
      wa: root.getAttribute('data-wa'), tg: root.getAttribute('data-tg'), max: root.getAttribute('data-max'),
      warehouse: root.getAttribute('data-warehouse'), hours: root.getAttribute('data-hours')
    };
    var mode = 'courier';
    var customer = read(CUSTOMER_KEY, { name: '', phone: '', address: '' });
    var comment = '';

    // Подтягиваем свежие цены и остатки с сервера, убираем исчезнувшие товары.
    fetch('/api/catalog', { cache: 'no-store' }).then(function (r) { return r.json(); }).then(function (data) {
      var byId = {};
      data.products.forEach(function (p) { byId[p.id] = p; });
      var c = Cart.items(), changed = false;
      Object.keys(c).forEach(function (id) {
        var p = byId[id];
        if (!p) { delete c[id]; changed = true; return; }
        if (c[id].price !== p.price || c[id].stock !== p.stock || c[id].name !== p.name) {
          c[id].price = p.price; c[id].stock = p.stock; c[id].name = p.name; changed = true;
        }
        if (c[id].qty > p.stock) { c[id].qty = Math.max(p.stock, 0); changed = true; }
        if (c[id].qty <= 0) delete c[id];
      });
      if (changed) Cart.save(c);
      draw();
    }).catch(function () { draw(); });

    function totals() {
      var goods = Cart.total();
      var fee = mode === 'courier' && goods > 0 && goods < cfg.freeFrom ? cfg.delivery : 0;
      return { goods: goods, fee: fee, sum: goods + fee };
    }

    function orderText(t) {
      var c = Cart.items(), lines = [], i = 1;
      Object.keys(c).forEach(function (id) {
        var it = c[id];
        lines.push((i++) + '. ' + it.name + ' — ' + it.qty + ' шт. × ' + rub(it.price) + ' = ' + rub(it.qty * it.price));
      });
      var out = ['Новый заказ с сайта Онлайн 06', '',
        'Имя: ' + customer.name, 'Телефон: ' + customer.phone,
        mode === 'courier' ? 'Получение: курьер, ' + customer.address : 'Получение: самовывоз (' + cfg.warehouse + ')',
        'Оплата: наличными при получении'];
      if (comment) out.push('Комментарий: ' + comment);
      out.push('', 'Товары:');
      out = out.concat(lines);
      out.push('', 'Товары: ' + rub(t.goods), 'Доставка: ' + (t.fee ? rub(t.fee) : 'бесплатно'), 'Итого: ' + rub(t.sum));
      return out.join('\n');
    }

    function validate() {
      var bad = {};
      if ((customer.name || '').trim().length < 2) bad.name = 'Введите имя — минимум 2 символа';
      if ((customer.phone || '').replace(/\D/g, '').length < 11) bad.phone = 'Введите телефон полностью: 11 цифр';
      if (mode === 'courier' && (customer.address || '').trim().length < 5) bad.address = 'Укажите адрес — от 5 символов';
      return bad;
    }

    function draw() {
      var c = Cart.items(), ids = Object.keys(c);
      if (ids.length === 0) {
        root.innerHTML = '<div class="empty"><h2>В корзине пусто</h2><p>Выберите товары в каталоге — привезём по Ингушетии или оставим на складе.</p>' +
          '<a class="btn green" href="/catalog">Перейти в каталог</a></div>';
        return;
      }
      var t = totals();
      var list = ids.map(function (id) {
        var it = c[id], cat = KNOWN[it.cat] ? it.cat : 'other';
        return '<div class="citem" data-id="' + esc(id) + '">' +
          '<a class="citem-img ph ph-' + cat + '" href="/product/' + encodeURIComponent(id) + '"><div class="ph-icon">' + (ICONS[cat] || '•••') + '</div></a>' +
          '<div class="citem-body"><a class="citem-name" href="/product/' + encodeURIComponent(id) + '">' + esc(it.name) + '</a>' +
          '<div class="citem-row"><span class="price">' + rub(it.price * it.qty) + '</span>' +
          '<span class="stepper"><button type="button" data-q="-1" aria-label="Меньше">−</button><span class="qty">' + it.qty +
          '</span><button type="button" data-q="1" aria-label="Больше"' + (it.qty >= it.stock ? ' disabled' : '') + '>+</button></span></div></div>' +
          '<button type="button" class="citem-del" data-del aria-label="Удалить из корзины">✕</button></div>';
      }).join('');

      var hint = '';
      if (mode === 'courier' && t.goods < cfg.freeFrom) hint = '<div class="hint">До бесплатной доставки: ' + rub(cfg.freeFrom - t.goods) + '</div>';
      var minWarn = t.goods < cfg.minOrder ? '<div class="warn">Минимальная сумма заказа — ' + rub(cfg.minOrder) + '</div>' : '';

      root.innerHTML = '<div class="cart-layout"><div>' +
        '<div class="sec-head"><h2>Корзина</h2><a href="#" class="sec-all" data-clear>Очистить</a></div>' + list + '</div>' +
        '<div><div class="box"><h3>Способ получения</h3><div class="seg">' +
        '<label><input type="radio" name="mode" value="courier"' + (mode === 'courier' ? ' checked' : '') + '><span>Курьер</span></label>' +
        '<label><input type="radio" name="mode" value="pickup"' + (mode === 'pickup' ? ' checked' : '') + '><span>Самовывоз</span></label></div>' +
        (mode === 'courier' ? '<div class="hint">Доставим по Ингушетии. Стоимость: ' + rub(cfg.delivery) + '</div>' :
          '<div class="hint">Адрес склада: ' + esc(cfg.warehouse) + '<br>Часы работы: ' + esc(cfg.hours) + '</div>') + '</div>' +
        '<div class="box"><h3>Данные клиента</h3>' +
        '<label class="fld" data-f="name">Имя и фамилия<input name="name" value="' + esc(customer.name) + '" autocomplete="name"><div class="e"></div></label>' +
        '<label class="fld" data-f="phone">Телефон<input name="phone" type="tel" placeholder="+7 (___) ___-__-__" value="' + esc(customer.phone) + '" autocomplete="tel"><div class="e"></div></label>' +
        (mode === 'courier' ? '<label class="fld" data-f="address">Адрес доставки<input name="address" placeholder="Город, улица, дом, квартира" value="' + esc(customer.address) + '" autocomplete="street-address"><div class="e"></div></label>' : '') +
        '<label class="fld">Комментарий к заказу<textarea name="comment" rows="2">' + esc(comment) + '</textarea></label>' +
        '<div class="hint">Оплата: наличными при получении</div></div>' +
        '<div class="box"><div class="sum-row"><span>Товары (' + Cart.count() + ')</span><span>' + rub(t.goods) + '</span></div>' +
        '<div class="sum-row"><span>Доставка</span><span>' + (t.fee ? rub(t.fee) : (mode === 'pickup' ? '—' : 'бесплатно')) + '</span></div>' +
        '<div class="sum-row total"><span>Итого</span><span>' + rub(t.sum) + '</span></div>' + hint + minWarn +
        '<div class="send-btns"><button type="button" class="btn wa" data-send="wa">Отправить в WhatsApp</button>' +
        '<button type="button" class="btn tg" data-send="tg">Отправить в Telegram</button>' +
        '<button type="button" class="btn max" data-send="max">Отправить в Max</button></div>' +
        '<div class="hint">Заказ уходит менеджеру в мессенджер, он свяжется с вами для подтверждения.</div></div></div></div>';
    }

    root.addEventListener('input', function (e) {
      var n = e.target.name;
      if (n === 'comment') comment = e.target.value;
      else if (n === 'name' || n === 'phone' || n === 'address') customer[n] = e.target.value;
    });
    root.addEventListener('change', function (e) {
      if (e.target.name === 'mode') { mode = e.target.value; draw(); }
    });
    root.addEventListener('click', function (e) {
      var t = e.target;
      if (!t.closest) return;
      var q = t.closest('[data-q]');
      if (q) {
        var id = q.closest('.citem').getAttribute('data-id');
        Cart.setQty(id, Cart.items()[id].qty + parseInt(q.getAttribute('data-q'), 10));
        draw(); return;
      }
      var del = t.closest('[data-del]');
      if (del) { Cart.setQty(del.closest('.citem').getAttribute('data-id'), 0); draw(); return; }
      if (t.closest('[data-clear]')) { e.preventDefault(); Cart.clear(); draw(); return; }
      var send = t.closest('[data-send]');
      if (send) sendOrder(send.getAttribute('data-send'));
    });

    function sendOrder(kind) {
      var tot = totals();
      if (tot.goods < cfg.minOrder) { toast('Минимальная сумма заказа — ' + rub(cfg.minOrder)); return; }
      var bad = validate();
      var fields = root.querySelectorAll('.fld[data-f]');
      Array.prototype.forEach.call(fields, function (f) {
        var key = f.getAttribute('data-f');
        f.classList.toggle('bad', !!bad[key]);
        f.querySelector('.e').textContent = bad[key] || '';
      });
      if (Object.keys(bad).length) { toast('Проверьте выделенные поля'); return; }
      write(CUSTOMER_KEY, customer);
      var text = orderText(tot);
      if (kind === 'wa') {
        window.open('https://wa.me/' + cfg.wa + '?text=' + encodeURIComponent(text), '_blank');
      } else {
        var url = kind === 'tg' ? cfg.tg : cfg.max;
        var open = function () { window.open(url, '_blank'); };
        if (navigator.clipboard && navigator.clipboard.writeText) {
          navigator.clipboard.writeText(text).then(function () { toast('Текст заказа скопирован — вставьте его в чат'); open(); }, open);
        } else { open(); }
      }
    }
  }

  // ---------- профиль: данные клиента и тема ----------
  var form = document.getElementById('customer-form');
  if (form) {
    var cust = read(CUSTOMER_KEY, { name: '', phone: '', address: '' });
    ['name', 'phone', 'address'].forEach(function (k) { form.elements[k].value = cust[k] || ''; });
    form.addEventListener('submit', function (e) {
      e.preventDefault();
      write(CUSTOMER_KEY, { name: form.elements.name.value.trim(), phone: form.elements.phone.value.trim(), address: form.elements.address.value.trim() });
      toast('Данные сохранены');
    });
  }

  var themeBox = document.getElementById('theme-chips');
  function applyTheme(mode) {
    var el = document.documentElement;
    if (mode === 'light' || mode === 'dark') el.setAttribute('data-theme', mode); else el.removeAttribute('data-theme');
    try { localStorage.setItem(THEME_KEY, mode); } catch (e) { /* ничего */ }
    if (themeBox) Array.prototype.forEach.call(themeBox.children, function (b) {
      b.classList.toggle('on', b.getAttribute('data-theme-set') === mode);
    });
  }
  if (themeBox) {
    var saved = 'system';
    try { saved = localStorage.getItem(THEME_KEY) || 'system'; } catch (e) { /* ничего */ }
    applyTheme(saved);
    themeBox.addEventListener('click', function (e) {
      var b = e.target.closest ? e.target.closest('[data-theme-set]') : null;
      if (b) applyTheme(b.getAttribute('data-theme-set'));
    });
  }

  // ---------- баннеры: автопрокрутка раз в 4,5 с ----------
  var banners = document.querySelector('.banners');
  if (banners && banners.children.length > 1 &&
      !(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches)) {
    var index = 0, paused = false;
    banners.addEventListener('pointerdown', function () { paused = true; });
    banners.addEventListener('mouseenter', function () { paused = true; });
    banners.addEventListener('mouseleave', function () { paused = false; });
    setInterval(function () {
      if (paused) return;
      index = (index + 1) % banners.children.length;
      banners.scrollTo({ left: banners.children[index].offsetLeft - banners.offsetLeft, behavior: 'smooth' });
    }, 4500);
  }
})();
