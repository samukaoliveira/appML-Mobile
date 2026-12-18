(function () {
  'use strict';
  var profile = __PROFILE_URL__;
  function install() {
    var nav = document.querySelector('nav .navbar-nav');
    if (!nav) return -1;
    // Keep Devise submissions in the WebView's normal navigation lifecycle.
    var forms = document.querySelectorAll('form');
    for (var f = 0; f < forms.length; f++) {
      if (/\/usuarios\/sign_in\/?(?:[?#]|$)/.test(forms[f].action) ||
          forms[f].querySelector('input[name="usuario[current_password]"]')) {
        forms[f].setAttribute('data-turbo', 'false');
      }
    }
    var links = nav.querySelectorAll('a');
    var logout = null, login = false;
    for (var i = 0; i < links.length; i++) {
      var a = links[i], text = (a.textContent || '').trim().toLowerCase();
      if (text === 'logout' || /\/usuarios\/sign_out\/?$/.test(a.pathname)) logout = a;
      if (text === 'login' || /\/usuarios\/sign_in\/?$/.test(a.pathname)) login = true;
    }
    function add(id, label, href, before) {
      if (document.getElementById(id)) return;
      var li = document.createElement('li');
      li.id = id; li.className = 'nav-item';
      var link = document.createElement('a');
      link.className = 'nav-link'; link.textContent = label; link.href = href;
      li.appendChild(link);
      if (before) nav.insertBefore(li, before);
      else nav.appendChild(li);
    }
    if (logout) {
      logout.removeAttribute('data-method');
      logout.removeAttribute('data-turbo-method');
      logout.setAttribute('data-turbo', 'false');
      var existingProfile = false;
      for (var j = 0; j < links.length; j++) {
        if (links[j].href === profile) existingProfile = true;
      }
      if (!existingProfile) add('appml-mobile-profile', 'Meu perfil', profile, logout.parentNode);
      add('appml-mobile-bible', 'Leitura anual da Bíblia', 'appml-bible://open', logout.parentNode);
      return 1;
    }
    var profileItem = document.getElementById('appml-mobile-profile');
    if (profileItem && profileItem.parentNode) profileItem.parentNode.removeChild(profileItem);
    add('appml-mobile-bible', 'Leitura anual da Bíblia', 'appml-bible://open', null);
    return login ? 0 : -1;
  }
  if (!window.__appmlMobileInstalled) {
    window.__appmlMobileInstalled = true;
    document.addEventListener('turbo:load', install);
    document.addEventListener('click', function (event) {
      var target = event.target;
      var button = target && target.closest ? target.closest('.copiar[data-pix-id]') : null;
      if (!button) return;
      var input = document.getElementById(button.getAttribute('data-pix-id'));
      if (!input) return;
      event.preventDefault(); event.stopImmediatePropagation();
      // Native clipboard fallback also works when the legacy site uses HTTP.
      window.prompt('appml-copy-v1', input.value);
    }, true);
  }
  return install();
})()
