(function () {
  'use strict';

  var editor = document.getElementById('editor');
  var last = '';
  var timer = null;

  function currentHtml() {
    return editor ? editor.innerHTML : '';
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
    editor.innerHTML = html || '<p><br></p>';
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
    last = editor.innerHTML;
  };

  window.focusEditor = function () {
    editor.focus();
  };

  function exec(cmd, value) {
    editor.focus();
    try { document.execCommand(cmd, false, value || null); } catch (e) {}
    scheduleNotify();
  }

  window.applyFormat = function (action) {
    switch (action) {
      case 'bold': exec('bold'); break;
      case 'italic': exec('italic'); break;
      case 'underline': exec('underline'); break;
      case 'strikethrough': exec('strikeThrough'); break;
      case 'h1': exec('formatBlock', 'h1'); break;
      case 'h2': exec('formatBlock', 'h2'); break;
      case 'h3': exec('formatBlock', 'h3'); break;
      case 'paragraph': exec('formatBlock', 'p'); break;
      case 'list': exec('insertUnorderedList'); break;
      case 'ordered-list': exec('insertOrderedList'); break;
      case 'quote': exec('formatBlock', 'blockquote'); break;
      case 'code-block': exec('formatBlock', 'pre'); break;
      case 'inline-code': exec('foreColor', '#007db8'); break;
      case 'checklist': insertChecklist(); break;
      case 'link':
        exec('insertHTML', '<a href="https://">ссылка</a>');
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
    var html = '<ul class="task-list"><li><input type="checkbox"> Новый пункт</li></ul>';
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
    var lang = (language || '').replace(/[^A-Za-z0-9_+.#-]/g, '');
    var open = '<pre><code' + (lang ? ' class="language-' + lang + '"' : '') + '>\n</code></pre><p><br></p>';
    try { document.execCommand('insertHTML', false, open); } catch (e) {}
    scheduleNotify();
  };

  window.toggleChecklistItem = function (element) {
    var li = element && element.closest ? element.closest('li') : null;
    if (!li) return;
    li.style.textDecoration = element.checked ? 'line-through' : '';
    scheduleNotify();
  };
})();
