(function () {
  'use strict';

  var editor = document.getElementById('editor');
  var last = '';
  var timer = null;

  function currentHtml() {
    return editor ? editor.innerHTML : '';
  }

  function escapeHtml(value) {
    return String(value).replace(/[&<>"']/g, function (ch) {
      return ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[ch];
    });
  }

  // Old notes may only carry code.language-x. The badge reads the PRE, so copy
  // the language there once, before the note is rendered or saved again.
  function decorateCodeBlocks() {
    if (!editor) return;
    Array.prototype.forEach.call(editor.querySelectorAll('pre'), function (pre) {
      var code = pre.querySelector('code');
      if (!code) return;
      var language = pre.getAttribute('data-language') || code.getAttribute('data-language') || '';
      if (!language) {
        var classes = (code.className || '').split(/\s+/);
        for (var i = 0; i < classes.length; i++) {
          if (classes[i].indexOf('language-') === 0) {
            language = classes[i].slice('language-'.length);
            break;
          }
        }
      }
      if (!language) return;
      if (!pre.getAttribute('data-language')) pre.setAttribute('data-language', language);
      if (!code.getAttribute('data-language')) code.setAttribute('data-language', language);
    });
  }

  function notify() {
    var html = currentHtml();
    if (html === last) return;
    last = html;
    if (window.Android && window.Android.onContentChanged) {
      window.Android.onContentChanged(html);
    }
  }

  function scheduleNotify() {
    clearTimeout(timer);
    timer = setTimeout(notify, 280);
  }

  window.initEditor = function (html, themeName, readOnly, baseUrl) {
    var base = document.getElementById('base');
    if (base && baseUrl) base.href = baseUrl;
    document.documentElement.setAttribute('data-theme', themeName || 'light');
    document.documentElement.style.setProperty(
      '--editor-placeholder',
      JSON.stringify(window.EditorI18n.t('placeholder'))
    );
    editor.innerHTML = html || '<p><br></p>';
    decorateCodeBlocks();
    last = editor.innerHTML;
    editor.setAttribute('contenteditable', readOnly ? 'false' : 'true');
    editor.addEventListener('input', scheduleNotify);
    editor.addEventListener('blur', notify);
    editor.addEventListener('paste', function (event) {
      // Keep pasted text but strip scripts/iframes. Server sanitizes again on save.
      var text = (event.clipboardData || window.clipboardData).getData('text/plain');
      if (text) {
        event.preventDefault();
        document.execCommand('insertText', false, text);
      }
    });
    setTimeout(function () {
      if (!readOnly) editor.focus();
    }, 60);
  };

  window.setReadOnly = function (readOnly) {
    editor.setAttribute('contenteditable', readOnly ? 'false' : 'true');
    if (!readOnly) setTimeout(function () { editor.focus(); }, 60);
  };

  window.setTheme = function (themeName) {
    document.documentElement.setAttribute('data-theme', themeName || 'light');
  };

  window.getContent = function () {
    return currentHtml();
  };

  window.setContent = function (html) {
    editor.innerHTML = html || '<p><br></p>';
    decorateCodeBlocks();
    last = editor.innerHTML;
  };

  function scrollingElement() {
    return document.scrollingElement || document.documentElement;
  }

  window.getScrollFraction = function () {
    var el = scrollingElement();
    var max = el.scrollHeight - el.clientHeight;
    return max > 0 ? Math.max(0, Math.min(1, el.scrollTop / max)) : 0;
  };

  window.setScrollFraction = function (fraction) {
    var value = Math.max(0, Math.min(1, Number(fraction) || 0));
    requestAnimationFrame(function () {
      requestAnimationFrame(function () {
        var el = scrollingElement();
        var max = el.scrollHeight - el.clientHeight;
        if (max > 0) el.scrollTop = value * max;
      });
    });
  };

  var scrollFrame = 0;
  window.addEventListener('scroll', function () {
    if (scrollFrame) return;
    scrollFrame = requestAnimationFrame(function () {
      scrollFrame = 0;
      if (window.Android && window.Android.onEditorScroll) {
        window.Android.onEditorScroll(window.getScrollFraction());
      }
    });
  }, { passive: true });

  window.focusEditor = function () {
    editor.focus();
  };

  function exec(cmd, value) {
    editor.focus();
    try { document.execCommand(cmd, false, value || null); } catch (e) {}
    scheduleNotify();
  }

  function currentBlock() {
    try {
      return String(document.queryCommandValue('formatBlock') || '')
        .toLowerCase()
        .replace(/[<>]/g, '')
        .trim();
    } catch (e) {
      return '';
    }
  }

  function toggleBlock(tag) {
    // The same block action again returns the line to a normal paragraph.
    exec('formatBlock', currentBlock() === tag ? 'p' : tag);
  }

  window.applyFormat = function (action) {
    switch (action) {
      case 'bold': exec('bold'); break;
      case 'italic': exec('italic'); break;
      case 'underline': exec('underline'); break;
      case 'strikethrough': exec('strikeThrough'); break;
      case 'h1': toggleBlock('h1'); break;
      case 'h2': toggleBlock('h2'); break;
      case 'h3': toggleBlock('h3'); break;
      case 'paragraph': exec('formatBlock', 'p'); break;
      case 'list': exec('insertUnorderedList'); break;
      case 'ordered-list': exec('insertOrderedList'); break;
      case 'quote': toggleBlock('blockquote'); break;
      case 'code-block': exec('formatBlock', 'pre'); break;
      case 'inline-code': insertInlineCode(); break;
      case 'checklist': insertChecklist(); break;
      case 'link':
        exec('insertHTML', '<a href="https://">' + window.EditorI18n.t('linkText') + '</a>');
        break;
      case 'color': exec('foreColor', '#dc3545'); break;
      case 'highlight': exec('hiliteColor', '#fff59d'); break;
      case 'align-left': exec('justifyLeft'); break;
      case 'align-center': exec('justifyCenter'); break;
      case 'align-right': exec('justifyRight'); break;
      case 'clear': exec('removeFormat'); break;
      case 'undo': exec('undo'); break;
      case 'redo': exec('redo'); break;
      default: break;
    }
  };

  function insertChecklist() {
    editor.focus();
    var html = '<ul class="task-list"><li><input type="checkbox"> ' + window.EditorI18n.t('newTask') + '</li></ul>';
    try { document.execCommand('insertHTML', false, html); } catch (e) {}
    scheduleNotify();
  }

  window.insertImage = function (url, alt) {
    editor.focus();
    var html = '<img src="' + url.replace(/"/g, '&quot;') + '" alt="' + (alt || '').replace(/"/g, '&quot;') + '">';
    try { document.execCommand('insertHTML', false, html); } catch (e) {}
    scheduleNotify();
  };

  window.insertText = function (text) {
    editor.focus();
    try { document.execCommand('insertText', false, text); } catch (e) {}
    scheduleNotify();
  };

  window.insertCodeBlock = function (language) {
    editor.focus();
    var value = (language || '').replace(/[^A-Za-z0-9_+.#-]/g, '');
    var plain = !value;
    var badge = plain ? '' : (value === 'code' || value === 'normal' ? 'CODE' : value);
    var className = !plain && badge !== 'CODE' ? ' class="language-' + value + '"' : '';
    var preAttrs = plain ? ' class="plain-block"' : (badge ? ' data-language="' + badge + '"' : '');
    var codeAttrs = className + (badge ? ' data-language="' + badge + '"' : '');
    var open = '<pre' + preAttrs + '><code' + codeAttrs + '>\n</code></pre><p><br></p>';
    try { document.execCommand('insertHTML', false, open); } catch (e) {}
    scheduleNotify();
  };

  window.insertInlineCode = function () {
    editor.focus();
    var selected = '';
    try { selected = String(window.getSelection() || ''); } catch (e) {}
    var html = '<code>' + escapeHtml(selected) + '</code>';
    try { document.execCommand('insertHTML', false, html); } catch (e) {}
    scheduleNotify();
  };

  window.toggleChecklistItem = function (element) {
    var li = element && element.closest ? element.closest('li') : null;
    if (!li) return;
    li.style.textDecoration = element.checked ? 'line-through' : '';
    scheduleNotify();
  };
})();
