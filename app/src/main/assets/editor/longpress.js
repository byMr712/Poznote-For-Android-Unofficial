(function () {
  'use strict';

  var HOLD_MS = 750;
  var TABLE_HOLD_MS = 1000;
  var MOVE_PX = 12;
  var attached = new WeakSet();

  var style = document.createElement('style');
  style.textContent =
    '.excalidraw-container.poznote-longpress {' +
    ' outline: 2px solid var(--accent, #007db8);' +
    ' outline-offset: 4px;' +
    ' border-radius: 8px;' +
    ' }' +
    'table.poznote-table-longpress {' +
    ' outline: 2px solid var(--accent, #007db8);' +
    ' outline-offset: 2px;' +
    ' }' +
    '.mermaid.poznote-mermaid-longpress {' +
    ' outline: 2px solid var(--accent, #007db8);' +
    ' outline-offset: 4px;' +
    ' border-radius: 8px;' +
    ' }';
  if (document.head) document.head.appendChild(style);

  function clearSelection() {
    try {
      var selection = window.getSelection && window.getSelection();
      if (selection) selection.removeAllRanges();
      if (document.activeElement && document.activeElement.blur) document.activeElement.blur();
    } catch (e) { /* ignore */ }
  }

  function containerIndex(element) {
    return Array.prototype.indexOf.call(
      document.querySelectorAll('.excalidraw-container'),
      element
    );
  }

  function notify(index) {
    clearSelection();
    try {
      if (window.Android && typeof window.Android.onExcalidrawLongPress === 'function') {
        window.Android.onExcalidrawLongPress(index);
      }
    } catch (e) {
      /* the page also runs in a plain browser preview */
    }
  }

  function attach(element) {
    if (!element || attached.has(element)) return;
    attached.add(element);
    element.setAttribute('data-poznote-longpress', '1');

    var timer = null;
    var startX = 0;
    var startY = 0;
    var fired = false;

    function cancel() {
      if (timer) {
        clearTimeout(timer);
        timer = null;
      }
      element.classList.remove('poznnote-longpress');
    }

    function begin(x, y) {
      cancel();
      fired = false;
      startX = x;
      startY = y;
      timer = setTimeout(function () {
        timer = null;
        fired = true;
        element.classList.remove('poznnote-longpress');
        notify(containerIndex(element));
      }, HOLD_MS);
      element.classList.add('poznnote-longpress');
    }

    element.addEventListener('touchstart', function (event) {
      if (event.touches.length !== 1) {
        cancel();
        return;
      }
      begin(event.touches[0].clientX, event.touches[0].clientY);
    }, { passive: true });

    element.addEventListener('touchmove', function (event) {
      if (!timer || event.touches.length !== 1) {
        cancel();
        return;
      }
      var dx = event.touches[0].clientX - startX;
      var dy = event.touches[0].clientY - startY;
      if (Math.abs(dx) > MOVE_PX || Math.abs(dy) > MOVE_PX) cancel();
    }, { passive: true });

    element.addEventListener('touchend', function (event) {
      if (fired) {
        event.preventDefault();
        event.stopPropagation();
        fired = false;
      }
      cancel();
    });

    element.addEventListener('touchcancel', cancel);

    element.addEventListener('pointerdown', function (event) {
      if (event.pointerType === 'touch') return;
      begin(event.clientX, event.clientY);
    });
    element.addEventListener('pointermove', function (event) {
      if (event.pointerType === 'touch' || !timer) return;
      var dx = event.clientX - startX;
      var dy = event.clientY - startY;
      if (Math.abs(dx) > MOVE_PX || Math.abs(dy) > MOVE_PX) cancel();
    });
    element.addEventListener('pointerup', cancel);
    element.addEventListener('pointercancel', cancel);
    element.addEventListener('pointerleave', cancel);

    element.addEventListener('contextmenu', function (event) {
      event.preventDefault();
      cancel();
      fired = true;
      notify(containerIndex(element));
    });
  }

  function tablePayload(table) {
    var rows = [];
    var aligns = [];
    for (var r = 0; r < table.rows.length; r += 1) {
      var row = table.rows[r];
      var cells = [];
      for (var c = 0; c < row.cells.length; c += 1) {
        var cell = row.cells[c];
        cells.push((cell.innerText || cell.textContent || '').replace(/\s+/g, ' ').trim());
        if (r === 0) {
          var align = cell.style.textAlign || '';
          if (!align && window.getComputedStyle) {
            var computed = window.getComputedStyle(cell).textAlign;
            if (computed === 'left' || computed === 'center' || computed === 'right') align = computed;
          }
          aligns.push(align);
        }
      }
      rows.push(cells);
    }
    return JSON.stringify({ rows: rows, aligns: aligns });
  }

  function notifyTable(table) {
    clearSelection();
    var tables = document.querySelectorAll('table');
    var index = Array.prototype.indexOf.call(tables, table);
    var startLine = parseInt(table.getAttribute('data-start-line') || '', 10);
    if (isNaN(startLine)) startLine = -1;
    try {
      if (window.Android && typeof window.Android.onTableLongPress === 'function') {
        window.Android.onTableLongPress(index, startLine, tablePayload(table));
      }
    } catch (e) {
      /* the page also runs in a plain browser preview */
    }
  }

  function attachTable(table) {
    if (!table || table.getAttribute('data-poznote-table-longpress') === '1') return;
    table.setAttribute('data-poznote-table-longpress', '1');

    var timer = null;
    var startX = 0;
    var startY = 0;
    var fired = false;

    function cancel() {
      if (timer) {
        clearTimeout(timer);
        timer = null;
      }
      table.classList.remove('poznnote-table-longpress');
    }

    function begin(x, y) {
      cancel();
      fired = false;
      startX = x;
      startY = y;
      timer = setTimeout(function () {
        timer = null;
        fired = true;
        table.classList.remove('poznnote-table-longpress');
        notifyTable(table);
      }, TABLE_HOLD_MS);
      table.classList.add('poznnote-table-longpress');
    }

    table.addEventListener('touchstart', function (event) {
      if (event.touches.length !== 1) {
        cancel();
        return;
      }
      begin(event.touches[0].clientX, event.touches[0].clientY);
    }, { passive: true });

    table.addEventListener('touchmove', function (event) {
      if (!timer || event.touches.length !== 1) {
        cancel();
        return;
      }
      var dx = event.touches[0].clientX - startX;
      var dy = event.touches[0].clientY - startY;
      if (Math.abs(dx) > MOVE_PX || Math.abs(dy) > MOVE_PX) cancel();
    }, { passive: true });

    table.addEventListener('touchend', function (event) {
      if (fired) {
        event.preventDefault();
        event.stopPropagation();
        fired = false;
      }
      cancel();
    });

    table.addEventListener('touchcancel', cancel);

    table.addEventListener('contextmenu', function (event) {
      event.preventDefault();
      cancel();
      fired = true;
      notifyTable(table);
    });
  }

  function notifyMermaid(node) {
    clearSelection();
    var source = node.getAttribute('data-mermaid-source') || '';
    if (!source) return;
    var index = parseInt(node.getAttribute('data-mermaid-index') || '-1', 10);
    if (isNaN(index) || index < 0) {
      index = Array.prototype.indexOf.call(document.querySelectorAll('.mermaid'), node);
    }
    try {
      if (window.Android && typeof window.Android.onMermaidLongPress === 'function') {
        window.Android.onMermaidLongPress(index, source);
      }
    } catch (e) {
      /* the page also runs in a plain browser preview */
    }
  }

  function attachMermaid(node) {
    if (!node || node.getAttribute('data-poznote-mermaid-longpress') === '1') return;
    if (!node.querySelector('svg')) return;
    node.setAttribute('data-poznote-mermaid-longpress', '1');

    var timer = null;
    var startX = 0;
    var startY = 0;
    var fired = false;

    function cancel() {
      if (timer) {
        clearTimeout(timer);
        timer = null;
      }
      node.classList.remove('poznnote-mermaid-longpress');
    }

    function begin(x, y) {
      cancel();
      fired = false;
      startX = x;
      startY = y;
      timer = setTimeout(function () {
        timer = null;
        fired = true;
        node.classList.remove('poznnote-mermaid-longpress');
        notifyMermaid(node);
      }, HOLD_MS);
      node.classList.add('poznnote-mermaid-longpress');
    }

    node.addEventListener('touchstart', function (event) {
      if (event.touches.length !== 1) {
        cancel();
        return;
      }
      begin(event.touches[0].clientX, event.touches[0].clientY);
    }, { passive: true });

    node.addEventListener('touchmove', function (event) {
      if (!timer || event.touches.length !== 1) {
        cancel();
        return;
      }
      var dx = event.touches[0].clientX - startX;
      var dy = event.touches[0].clientY - startY;
      if (Math.abs(dx) > MOVE_PX || Math.abs(dy) > MOVE_PX) cancel();
    }, { passive: true });

    node.addEventListener('touchend', function (event) {
      if (fired) {
        event.preventDefault();
        event.stopPropagation();
        fired = false;
      }
      cancel();
    });

    node.addEventListener('touchcancel', cancel);

    node.addEventListener('contextmenu', function (event) {
      event.preventDefault();
      cancel();
      fired = true;
      notifyMermaid(node);
    });
  }

  function scan() {
    var nodes = document.querySelectorAll('.excalidraw-container');
    for (var i = 0; i < nodes.length; i += 1) attach(nodes[i]);
    var tables = document.querySelectorAll('table');
    for (var t = 0; t < tables.length; t += 1) attachTable(tables[t]);
    var diagrams = document.querySelectorAll('.mermaid');
    for (var d = 0; d < diagrams.length; d += 1) attachMermaid(diagrams[d]);
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', scan);
  } else {
    scan();
  }

  var observer = new MutationObserver(function () {
    scan();
  });
  observer.observe(document.documentElement, { childList: true, subtree: true });
})();
