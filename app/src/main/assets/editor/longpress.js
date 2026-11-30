(function () {
  'use strict';

  var HOLD_MS = 750;
  var MOVE_PX = 12;
  var attached = new WeakSet();

  var style = document.createElement('style');
  style.textContent =
    '.excalidraw-container.poznote-longpress {' +
    ' outline: 2px solid var(--accent, #007db8);' +
    ' outline-offset: 4px;' +
    ' border-radius: 8px;' +
    ' }';
  if (document.head) document.head.appendChild(style);

  function containerIndex(element) {
    return Array.prototype.indexOf.call(
      document.querySelectorAll('.excalidraw-container'),
      element
    );
  }

  function notify(index) {
    try {
      var selection = window.getSelection && window.getSelection();
      if (selection) selection.removeAllRanges();
      if (document.activeElement && document.activeElement.blur) document.activeElement.blur();
    } catch (e) { /* ignore */ }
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

  function scan() {
    var nodes = document.querySelectorAll('.excalidraw-container');
    for (var i = 0; i < nodes.length; i += 1) attach(nodes[i]);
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
