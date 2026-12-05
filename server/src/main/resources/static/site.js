// Скрипт сайта «Онлайн 06»: баннеры, корзина, данные клиента, выбор темы.
// Корзина и данные хранятся в браузере (localStorage), как в приложении они хранятся на телефоне.
(function () {
  'use strict';

  var CART_KEY = 'o06.cart';
  var CUSTOMER_KEY = 'o06.customer';
  var THEME_KEY = 'o06.theme';
  var FAV_KEY = 'o06.fav';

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


  // ---------- избранное ----------
  var HEART = '<svg viewBox="0 0 24 24"><path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"/></svg>';
  var Fav = {
    ids: function () { return read(FAV_KEY, []); },
    has: function (id) { return Fav.ids().indexOf(id) >= 0; },
    toggle: function (id) {
      var a = Fav.ids(), i = a.indexOf(id);
      if (i >= 0) a.splice(i, 1); else a.push(id);
      write(FAV_KEY, a);
      return i < 0;
    },
    paint: function () {
      var ids = Fav.ids();
      Array.prototype.forEach.call(document.querySelectorAll('[data-fav]'), function (b) {
        var on = ids.indexOf(b.getAttribute('data-fav')) >= 0;
        b.classList.toggle('on', on);
        b.setAttribute('aria-label', on ? 'Убрать из избранного' : 'В избранное');
      });
    }
  };
  Fav.paint();
  document.addEventListener('click', function (e) {
    var b = e.target.closest ? e.target.closest('[data-fav]') : null;
    if (!b) return;
    e.preventDefault();
    var added = Fav.toggle(b.getAttribute('data-fav'));
    Fav.paint();
    toast(added ? 'Добавлено в избранное' : 'Убрано из избранного');
    if (document.getElementById('fav-root')) drawFavorites();
  });

  function cardHtml(p) {
    var cat = KNOWN[p.category] ? p.category : 'other';
    var disc = p.oldPrice && p.oldPrice > p.price ? Math.floor((p.oldPrice - p.price) * 100 / p.oldPrice) : 0;
    var st = p.stock <= 0 ? ['stock-out', 'Нет в наличии'] : p.stock <= 3 ? ['stock-low', 'Осталось мало: ' + p.stock + ' шт.'] : ['stock-in', 'В наличии: ' + p.stock + ' шт.'];
    var img = p.images && p.images[0] && /^https?:\/\//.test(p.images[0]) ? '<img src="' + esc(p.images[0]) + '" alt="' + esc(p.name) + '" loading="lazy" onerror="this.remove()">' : '';
    var attrs = ' data-add="1" data-id="' + esc(p.id) + '" data-name="' + esc(p.name) + '" data-price="' + p.price + '" data-stock="' + p.stock + '" data-cat="' + esc(p.category) + '"';
    return '<div class="card"><a href="/product/' + encodeURIComponent(p.id) + '" class="card-link"><div class="card-img ph ph-' + cat + '">' +
      (disc >= 1 ? '<div class="badge">Скидка ' + disc + '%</div>' : '') + '<div class="ph-icon">' + (ICONS[cat] || '•••') + '</div>' + img + '</div>' +
      '<div class="card-name">' + esc(p.name) + '</div><div class="card-stock ' + st[0] + '">' + st[1] + '</div>' +
      '<div class="price-row"><span class="price">' + rub(p.price) + '</span>' + (disc >= 1 ? '<span class="old">' + rub(p.oldPrice) + '</span>' : '') + '</div></a>' +
      '<button type="button" class="fav" data-fav="' + esc(p.id) + '">' + HEART + '</button>' +
      '<button type="button" class="add-btn"' + attrs + (p.stock <= 0 ? ' disabled' : '') + '>' + (p.stock <= 0 ? 'Нет в наличии' : 'В корзину') + '</button></div>';
  }

  var favProducts = null;
  function drawFavorites() {
    var box = document.getElementById('fav-root');
    var ids = Fav.ids();
    var list = (favProducts || []).filter(function (p) { return ids.indexOf(p.id) >= 0; });
    if (!list.length) {
      box.innerHTML = '<div class="empty"><h2>В избранном пусто</h2><p>Нажимайте на сердечко в карточке товара — он появится здесь.</p><a class="btn green" href="/catalog">Перейти в каталог</a></div>';
      return;
    }
    box.innerHTML = '<div class="grid">' + list.map(cardHtml).join('') + '</div>';
    Fav.paint();
  }
  if (document.getElementById('fav-root')) {
    fetch('/api/catalog', { cache: 'no-store' }).then(function (r) { return r.json(); }).then(function (d) {
      favProducts = d.products; drawFavorites();
    }).catch(function () {
      document.getElementById('fav-root').innerHTML = '<div class="empty"><h2>Не удалось загрузить данные</h2></div>';
    });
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
      phone: root.getAttribute('data-phone'), phoneDisplay: root.getAttribute('data-phone-display'),
      warehouse: root.getAttribute('data-warehouse'), hours: root.getAttribute('data-hours')
    };
    var mode = 'courier';
    var customer = read(CUSTOMER_KEY, { name: '', phone: '', address: '' });
    var comment = '';
    var agreed = false;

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
        mode === 'courier' ? 'Получение: курьер, ' + customer.address : 'Получение: самовывоз' + (cfg.warehouse ? ' (' + cfg.warehouse + ')' : ''),
        'Оплата: наличными при получении'];
      if (comment) out.push('Комментарий: ' + comment);
      out.push('', 'Товары:');
      out = out.concat(lines);
      out.push('', 'Товары: ' + rub(t.goods), 'Доставка: ' + (t.fee ? rub(t.fee) : 'бесплатно'), 'Итого: ' + rub(t.sum));
      return out.join('\n');
    }

    // Кнопки отправки показываются только для тех способов связи, что заданы в настройках сервера.
    function sendButtons() {
      var b = '';
      if (cfg.wa) b += '<button type="button" class="btn wa" data-send="wa">Отправить в WhatsApp</button>';
      if (cfg.tg) b += '<button type="button" class="btn tg" data-send="tg">Отправить в Telegram</button>';
      if (cfg.max) b += '<button type="button" class="btn max" data-send="max">Отправить в Max</button>';
      if (!b) {
        return '<div class="warn">Приём заказов через сайт ещё не настроен.' +
          (cfg.phone ? ' Позвоните нам, чтобы оформить заказ.' : '') + '</div>' +
          (cfg.phone ? '<div class="send-btns"><a class="btn price" href="tel:' + esc(cfg.phone) + '">Позвонить ' + esc(cfg.phoneDisplay) + '</a></div>' : '');
      }
      return '<div class="send-btns">' + b + '</div>';
    }

    function validate() {
      var bad = {};
      if ((customer.name || '').trim().length < 2) bad.name = 'Введите имя — минимум 2 символа';
      if ((customer.phone || '').replace(/\D/g, '').length < 11) bad.phone = 'Введите телефон полностью: 11 цифр';
      if (mode === 'courier' && (customer.address || '').trim().length < 5) bad.address = 'Укажите адрес — от 5 символов';
      return bad;
    }

    var agreeBad = false;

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
          '<div class="hint">' + (cfg.warehouse ? 'Адрес склада: ' + esc(cfg.warehouse) : 'Адрес склада уточняйте у менеджера') + (cfg.hours ? '<br>Часы работы: ' + esc(cfg.hours) : '') + '</div>') + '</div>' +
        '<div class="box"><h3>Данные клиента</h3>' +
        '<label class="fld" data-f="name">Имя и фамилия<input name="name" value="' + esc(customer.name) + '" autocomplete="name"><div class="e"></div></label>' +
        '<label class="fld" data-f="phone">Телефон<input name="phone" type="tel" placeholder="+7 (___) ___-__-__" value="' + esc(customer.phone) + '" autocomplete="tel"><div class="e"></div></label>' +
        (mode === 'courier' ? '<label class="fld" data-f="address">Адрес доставки<input name="address" placeholder="Город, улица, дом, квартира" value="' + esc(customer.address) + '" autocomplete="street-address"><div class="e"></div></label>' : '') +
        '<label class="fld">Комментарий к заказу<textarea name="comment" rows="2">' + esc(comment) + '</textarea></label>' +
        '<div class="hint">Оплата: наличными при получении</div></div>' +
        '<div class="box"><div class="sum-row"><span>Товары (' + Cart.count() + ')</span><span>' + rub(t.goods) + '</span></div>' +
        '<div class="sum-row"><span>Доставка</span><span>' + (t.fee ? rub(t.fee) : (mode === 'pickup' ? '—' : 'бесплатно')) + '</span></div>' +
        '<div class="sum-row total"><span>Итого</span><span>' + rub(t.sum) + '</span></div>' + hint + minWarn +
        '<label class="check' + (agreeBad ? ' bad' : '') + '" data-agree><input type="checkbox" name="agree"' + (agreed ? ' checked' : '') + '><span>Я даю <a href="/consent" target="_blank">согласие на обработку персональных данных</a>, ознакомлен(а) с <a href="/privacy" target="_blank">политикой конфиденциальности</a> и <a href="/terms" target="_blank">условиями продажи</a></span></label>' +
        sendButtons() +
        '<div class="hint">Заказ уходит менеджеру в мессенджер, он свяжется с вами для подтверждения.</div></div></div></div>';
    }

    root.addEventListener('input', function (e) {
      var n = e.target.name;
      if (n === 'agree') { agreed = e.target.checked; agreeBad = false; var lab = e.target.closest('.check'); if (lab) lab.classList.remove('bad'); return; }
      if (n === 'comment') comment = e.target.value;
      else if (n === 'name' || n === 'phone' || n === 'address') customer[n] = e.target.value;
    });
    root.addEventListener('change', function (e) {
      if (e.target.name === 'mode') { mode = e.target.value; draw(); }
      if (e.target.name === 'agree') { agreed = e.target.checked; agreeBad = false; var l = e.target.closest('.check'); if (l) l.classList.remove('bad'); }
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
      if (!agreed) {
        agreeBad = true; draw();
        toast('Поставьте галочку согласия на обработку данных');
        return;
      }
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
  // Имя в шапке профиля: берём из «Моих данных» этого браузера, иначе остаётся логин или «Гость».
  var profName = document.getElementById('prof-name');
  if (profName) {
    var saved = read(CUSTOMER_KEY, { name: '' });
    if (saved && (saved.name || '').trim()) profName.textContent = saved.name.trim();
  }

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

  // ---------- баннеры: точки и автопрокрутка раз в 4,5 с ----------
  var banners = document.querySelector('.banners');
  if (banners && banners.children.length > 1) {
    var dots = document.createElement('div');
    dots.className = 'dots';
    for (var d = 0; d < banners.children.length; d++) dots.appendChild(document.createElement('i'));
    banners.parentNode.insertBefore(dots, banners.nextSibling);
    var index = 0, paused = false;
    var mark = function (i) {
      Array.prototype.forEach.call(dots.children, function (el, k) { el.classList.toggle('on', k === i); });
    };
    mark(0);
    banners.addEventListener('scroll', function () {
      var best = 0, bestDist = Infinity;
      Array.prototype.forEach.call(banners.children, function (el, k) {
        var dist = Math.abs(el.offsetLeft - banners.offsetLeft - banners.scrollLeft);
        if (dist < bestDist) { bestDist = dist; best = k; }
      });
      index = best; mark(best);
    });
    if (!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches)) {
      banners.addEventListener('pointerdown', function () { paused = true; });
      banners.addEventListener('mouseenter', function () { paused = true; });
      banners.addEventListener('mouseleave', function () { paused = false; });
      setInterval(function () {
        if (paused) return;
        var next = (index + 1) % banners.children.length;
        banners.scrollTo({ left: banners.children[next].offsetLeft - banners.offsetLeft, behavior: 'smooth' });
      }, 4500);
    }
  }

  // ---------- профиль: очистить данные браузера ----------
  document.addEventListener('click', function (e) {
    var b = e.target.closest ? e.target.closest('[data-clear-all]') : null;
    if (!b) return;
    if (!window.confirm('Удалить корзину, избранное и сохранённые данные на этом устройстве?')) return;
    [CART_KEY, FAV_KEY, CUSTOMER_KEY].forEach(function (k) { try { localStorage.removeItem(k); } catch (err) { /* ничего */ } });
    Cart.badge(); Fav.paint();
    var f = document.getElementById('customer-form');
    if (f) f.reset();
    toast('Данные очищены');
  });
})();

// Кнопки Telegram и Max на странице товара: текст «интересует товар…» копируется в буфер, его остаётся вставить в чат.
document.addEventListener('click', function (e) {
  var a = e.target.closest && e.target.closest('a[data-copy]');
  if (!a) return;
  var text = a.getAttribute('data-copy');
  try {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text);
    } else {
      var t = document.createElement('textarea');
      t.value = text; t.style.position = 'fixed'; t.style.opacity = '0';
      document.body.appendChild(t); t.select(); document.execCommand('copy'); document.body.removeChild(t);
    }
    var n = document.createElement('div');
    n.className = 'toast show'; n.textContent = 'Текст скопирован — вставьте его в чат';
    document.body.appendChild(n);
    setTimeout(function () { n.remove(); }, 2500);
  } catch (err) { /* без копирования чат всё равно откроется */ }
});
