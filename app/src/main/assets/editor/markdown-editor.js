(function () {
  'use strict';

  var api = window.PoznoteMarkdownCodeMirror;
  var host = null;
  var lastValue = '';

  function notify() {
    if (!host || !api) return;
    var value = api.getValue(host);
    if (value === lastValue) return;
    lastValue = value;
    if (window.Android && window.Android.onContentChanged) {
      window.Android.onContentChanged(value);
    }
  }

  window.initEditor = function (value, themeName, readOnly, baseUrl) {
    var base = document.getElementById('base');
    if (base && baseUrl) base.href = baseUrl;
    if (!api) {
      document.getElementById('host').innerHTML =
        '<pre style="padding:16px;color:#b91c1c">Не удалось загрузить редактор Markdown.</pre>';
      return;
    }
    document.documentElement.setAttribute('data-theme', themeName || 'light');
    host = document.getElementById('host');
    host.innerHTML = '';
    lastValue = value || '';
    api.createEditor(host, {
      value: value || '',
      readOnly: !!readOnly,
      livePreview: false,
      lineWrapping: true,
      placeholder: 'Начни писать…'
    });
    host.addEventListener('input', notify);
    host.addEventListener('markdown-selection-change', function () {});
    setTimeout(function () { api.focus(host); }, 80);
  };

  window.setReadOnly = function (readOnly) {
    if (host && api) {
      api.setReadOnly(host, !!readOnly);
      if (!readOnly) setTimeout(function () { api.focus(host); }, 60);
    }
  };

  window.setTheme = function (themeName) {
    document.documentElement.setAttribute('data-theme', themeName || 'light');
  };

  window.getContent = function () {
    return host && api ? api.getValue(host) : '';
  };

  window.setContent = function (value) {
    if (!host || !api) return;
    lastValue = value || '';
    api.setValue(host, value || '', { preserveSelection: false });
  };

  window.focusEditor = function () {
    if (host && api) api.focus(host);
  };

  window.applyFormat = function (action) {
    if (!host || !api) return;
    switch (action) {
      case 'bold': api.wrapSelection(host, '**', '**'); break;
      case 'italic': api.wrapSelection(host, '*', '*'); break;
      case 'strikethrough': api.wrapSelection(host, '~~', '~~'); break;
      case 'inline-code': api.wrapSelection(host, '`', '`'); break;
      case 'h1': api.wrapSelection(host, '# ', ''); break;
      case 'h2': api.wrapSelection(host, '## ', ''); break;
      case 'list': api.wrapSelection(host, '- ', ''); break;
      case 'ordered-list': api.wrapSelection(host, '1. ', ''); break;
      case 'checklist': api.wrapSelection(host, '- [ ] ', ''); break;
      case 'quote': api.wrapSelection(host, '> ', ''); break;
      case 'code-block': api.wrapSelection(host, '```\n', '\n```'); break;
      case 'link': api.replaceRange(host, api.getSelectionOffsets(host).start, api.getSelectionOffsets(host).end, '[текст](https://)'); break;
      case 'undo': api.undo(host); break;
      case 'redo': api.redo(host); break;
      default: break;
    }
    notify();
  };

  window.insertImage = function (url, alt) {
    if (!host || !api) return;
    var selection = api.getSelectionOffsets(host) || { start: 0, end: 0 };
    api.replaceRange(host, selection.start, selection.end, '![' + (alt || '') + '](' + url + ')');
    notify();
  };

  window.insertText = function (text) {
    if (!host || !api) return;
    var selection = api.getSelectionOffsets(host) || { start: 0, end: 0 };
    api.replaceRange(host, selection.start, selection.end, text);
    notify();
  };

  window.insertInlineCode = function () {
    if (!host || !api) return;
    api.wrapSelection(host, '`', '`');
    notify();
  };

  window.insertCodeBlock = function (language) {
    if (!host || !api) return;
    var lang = (language || '').replace(/[^A-Za-z0-9_+.#-]/g, '');
    var selection = api.getSelectionOffsets(host) || { start: 0, end: 0 };
    var value = api.getValue(host) || '';
    var before = value.slice(0, selection.start);
    var prefix = before.length && before.charAt(before.length - 1) !== '\n' ? '\n' : '';
    var block = prefix + '```' + lang + '\n\n```\n\n';
    api.replaceRange(host, selection.start, selection.end, block);
    var caret = selection.start + block.length;
    api.setSelection(host, caret, caret);
    notify();
  };
})();
