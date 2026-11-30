(function () {
  'use strict';

  window.POZNOTE_CONFIG = window.POZNOTE_CONFIG || {};
  window.POZNOTE_CONFIG.attachmentLinksAsCards = false;

  var content = document.getElementById('content');

  function renderMath() {
    if (typeof katex === 'undefined') return;
    document.querySelectorAll('[data-math]').forEach(function (node) {
      var value = node.getAttribute('data-math') || '';
      if (!value) return;
      try {
        katex.render(value, node, {
          throwOnError: false,
          displayMode: node.classList.contains('math-block') || node.classList.contains('math-display')
        });
      } catch (e) {}
    });
  }

  function renderMermaid(themeName) {
    if (typeof mermaid === 'undefined') return;
    var nodes = document.querySelectorAll('.mermaid');
    if (!nodes.length) return;
    Array.prototype.forEach.call(nodes, function (node, index) {
      if (!node.getAttribute('data-mermaid-source')) {
        node.setAttribute('data-mermaid-source', node.textContent || '');
      }
      node.setAttribute('data-mermaid-index', String(index));
    });
    try {
      mermaid.initialize({
        startOnLoad: false,
        securityLevel: 'strict',
        theme: themeName === 'light' || themeName === 'sepia' ? 'default' : 'dark'
      });
      mermaid.run({ nodes: Array.prototype.slice.call(nodes) }).catch(function () {});
    } catch (e) {}
  }

  window.renderMarkdown = function (value, themeName, baseUrl, preserveScroll) {
    var base = document.getElementById('base');
    if (base && baseUrl) base.href = baseUrl;
    var scrollY = preserveScroll ? (window.scrollY || document.documentElement.scrollTop || 0) : 0;
    document.documentElement.setAttribute('data-theme', themeName || 'light');
    try {
      content.innerHTML = window.parseMarkdown ? window.parseMarkdown(value || '') : escapeHtml(value || '');
    } catch (e) {
      content.innerHTML = '<pre>' + escapeHtml(value || '') + '</pre>';
    }
    renderMath();
    renderMermaid(themeName);
    document.querySelectorAll('a').forEach(function (a) {
      a.setAttribute('target', '_blank');
      a.setAttribute('rel', 'noopener');
    });
    document.querySelectorAll('input[type="checkbox"]').forEach(function (box) {
      box.addEventListener('change', function () {
        var li = box.closest('li');
        if (li) li.style.textDecoration = box.checked ? 'line-through' : '';
      });
    });
    window.scrollTo(0, scrollY);
  };

  function escapeHtml(text) {
    return String(text).replace(/[&<>"']/g, function (ch) {
      return ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[ch];
    });
  }
})();
