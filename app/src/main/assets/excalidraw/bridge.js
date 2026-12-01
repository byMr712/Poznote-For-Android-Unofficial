(function () {
  'use strict';

  window.addEventListener('error', function (event) {
    try { Android.error('JS: ' + (event.message || 'unknown error')); } catch (e) {}
  });
  window.addEventListener('unhandledrejection', function (event) {
    try { Android.error('Promise: ' + (event.reason && event.reason.message ? event.reason.message : event.reason)); } catch (e) {}
  });

  var api = null;
  var baseline = '';
  var dirty = false;
  var poll = null;

  function normalizeTheme(theme) {
    return theme === 'dark' || theme === 'black' || theme === 'terminal' ? 'dark' : 'light';
  }

  function applyEditorTheme(theme, background) {
    var key = String(theme || 'light').toLowerCase();
    var normalized = normalizeTheme(key);
    if (/^#[0-9a-f]{6}$/i.test(String(background || ''))) {
      document.documentElement.style.setProperty('--poznote-bg', background);
    }
    document.documentElement.setAttribute('data-theme', key);
    document.documentElement.classList.toggle('poznote-dark', normalized === 'dark');
    if (document.body) {
      document.body.classList.toggle('poznote-dark', normalized === 'dark');
    }
    return normalized;
  }

  window.applyEditorTheme = function (theme, background) {
    applyEditorTheme(theme, background);
  };

  var androidHint = '';

  // Excalidraw's own hints describe a mouse and a keyboard ("hold Ctrl/Cmd",
  // "press Shift", "Space + drag"). The WebView is a touch device, so replace
  // those lines with one short gesture hint supplied by the Android app.
  function isPcHint(text) {
    return /Ctrl|Cmd|Alt|Shift|Delete|Enter|Esc|Space|mouse|wheel|trackpad|мыш|пробел|колес|клавиш/i.test(text);
  }

  function replacePcHint() {
    var hint = document.querySelector('.HintViewer > span');
    if (!hint || !androidHint) return;
    var text = hint.textContent || '';
    if (text !== androidHint && isPcHint(text)) {
      hint.textContent = androidHint;
    }
  }

  function watchHints() {
    var root = document.body;
    if (!root || !window.MutationObserver) return;
    if (window.__poznoteHintObserver) window.__poznoteHintObserver.disconnect();
    window.__poznoteHintObserver = new MutationObserver(replacePcHint);
    window.__poznoteHintObserver.observe(root, {
      childList: true,
      subtree: true,
      characterData: true
    });
    replacePcHint();
  }

  function serializeFiles(files) {
    var out = {};
    if (!files) return out;
    for (var id in files) {
      if (!Object.prototype.hasOwnProperty.call(files, id)) continue;
      var file = files[id];
      if (!file || !file.dataURL) continue;
      out[id] = {
        id: file.id || id,
        mimeType: file.mimeType || 'image/png',
        dataURL: file.dataURL,
        created: file.created || Date.now()
      };
    }
    return out;
  }

  function snapshot() {
    if (!api) return '';
    try {
      return JSON.stringify(api.getSceneElements());
    } catch (e) {
      return '';
    }
  }

  function setDirty(value) {
    if (dirty === value) return;
    dirty = value;
    try { Android.setDirty(value); } catch (e) { /* bridge not ready */ }
  }

  function startPolling() {
    if (poll) clearInterval(poll);
    poll = setInterval(function () {
      if (!api) return;
      var current = snapshot();
      if (!current) return;
      if (current !== baseline) {
        setDirty(true);
      } else {
        setDirty(false);
      }
    }, 800);
  }

  // The WebView reports the window height but resolves percentage heights
  // against 0, so pin html/body/#app to the measured viewport ourselves.
  function applyViewportHeight() {
    var height = Math.max(window.innerHeight || 0, document.documentElement.clientHeight || 0);
    if (height <= 0) return;
    document.documentElement.style.height = height + 'px';
    if (document.body) document.body.style.height = height + 'px';
    var app = document.getElementById('app');
    if (app) app.style.height = height + 'px';
    // Android WebView resolves vh units to 0 here; Excalidraw sizes its
    // dropdowns with max-height: calc(-150px + 100vh), so provide a real cap.
    document.documentElement.style.setProperty(
      '--poznote-menu-height',
      Math.max(180, Math.round(height * 0.65)) + 'px'
    );
  }

  window.addEventListener('resize', function () {
    applyViewportHeight();
    if (api && typeof api.updateScene === 'function') {
      api.updateScene({ appState: {} });
    }
  });

  window.startEditor = function (rawJson, theme, langCode, background, touchHintText) {
    if (window.__poznoteEditorStarted) return;
    window.__poznoteEditorStarted = true;
    applyViewportHeight();
    androidHint = touchHintText || '';
    var loading = document.getElementById('loading');
    if (loading) loading.parentNode.removeChild(loading);

    var normalizedTheme = applyEditorTheme(theme, background);

    var data = {};
    try {
      data = rawJson ? JSON.parse(rawJson) : {};
    } catch (e) {
      data = {};
    }

    var sourceState = data.appState || {};
    var appState = {
      viewBackgroundColor: 'transparent',
      zoom: sourceState.zoom && typeof sourceState.zoom.value === 'number' ? sourceState.zoom : { value: 1 },
      scrollX: Number(sourceState.scrollX) || 0,
      scrollY: Number(sourceState.scrollY) || 0,
      theme: normalizedTheme,
      currentItemStrokeColor: '#1e1e1e',
      currentItemBackgroundColor: 'transparent',
      exportBackground: false,
      exportWithDarkMode: false
    };

    var initialData = {
      elements: Array.isArray(data.elements) ? data.elements : [],
      appState: appState,
      files: data.files || {},
      libraryItems: Array.isArray(data.libraryItems) ? data.libraryItems : []
    };

    try {
      api = window.PoznoteExcalidraw.init('app', {
        initialData: initialData,
        langCode: langCode || 'en',
        theme: normalizedTheme,
        canvasBackgroundColor: 'transparent',
        currentItemStrokeColor: '#1e1e1e',
        currentItemBackgroundColor: 'transparent'
      });
    } catch (e) {
      try { Android.error(window.EditorI18n.t('excalidrawOpenError') + e); } catch (ignored) {}
      return;
    }
    window.__poznoteApi = api;

    setTimeout(function () {
      baseline = snapshot();
      setDirty(false);
    }, 250);
    startPolling();
    watchHints();
    try { Android.ready(); } catch (e) { /* ignored */ }
  };

  window.fitContent = function () {
    if (!api || typeof api.scrollToContent !== 'function') return;
    try {
      var elements = api.getSceneElements();
      if (!elements || !elements.length) return;
      api.scrollToContent(elements, { fitToContent: true, animate: false });
      baseline = snapshot();
      setDirty(false);
    } catch (e) { /* ignore: the diagram still opens at its saved position */ }
  };

  window.requestSave = function () {
    if (!api) {
      try { Android.error(window.EditorI18n.t('excalidrawNotReady')); } catch (e) {}
      return;
    }
    try {
      var elements = api.getSceneElements();
      var appState = api.getAppState() || {};
      var files = api.getFiles() || {};
      var libraryItems = api.getLibraryItems ? api.getLibraryItems() : [];

      var exportState = {
        viewBackgroundColor: 'transparent',
        zoom: appState.zoom && typeof appState.zoom.value === 'number' ? appState.zoom : { value: 1 },
        scrollX: Number(appState.scrollX) || 0,
        scrollY: Number(appState.scrollY) || 0,
        theme: 'light',
        currentItemStrokeColor: '#1e1e1e',
        currentItemBackgroundColor: 'transparent',
        exportBackground: false,
        exportWithDarkMode: false,
        exportEmbedScene: false,
        exportScale: 1
      };

      var data = {
        type: 'excalidraw',
        version: 2,
        source: 'https://excalidraw.com',
        elements: elements,
        appState: exportState,
        files: serializeFiles(files),
        libraryItems: libraryItems
      };

      window.PoznoteExcalidraw.exportToSvg({
        elements: elements,
        appState: exportState,
        files: files
      }).then(function (svg) {
        var svgText = new XMLSerializer().serializeToString(svg);
        try {
          Android.save(JSON.stringify(data), svgText);
        } catch (e) {
          try { Android.error(window.EditorI18n.t('excalidrawSaveError') + e); } catch (ignored) {}
        }
      }).catch(function (e) {
        try { Android.error(window.EditorI18n.t('excalidrawExportError') + e); } catch (ignored) {}
      });
    } catch (e) {
      try { Android.error(window.EditorI18n.t('excalidrawLocalSaveError') + e); } catch (ignored) {}
    }
  };

  window.isDirty = function () { return dirty; };

  // Excalidraw keeps the hand tool selected when its toolbar button is
  // pressed again, which traps touch input in pan mode on Android. Toggle
  // back to the selection tool on the second press.
  document.addEventListener('click', function (event) {
    var target = event.target;
    var hand = target && target.closest ? target.closest('[data-testid="toolbar-hand"]') : null;
    if (!hand || !api) return;
    try {
      var state = api.getAppState();
      if (state && state.activeTool && state.activeTool.type === 'hand') {
        event.preventDefault();
        event.stopPropagation();
        var selection = document.querySelector('[data-testid="toolbar-selection"]');
        if (selection) selection.click();
        hand.blur();
      }
    } catch (e) { /* ignore */ }
  }, true);
})();
