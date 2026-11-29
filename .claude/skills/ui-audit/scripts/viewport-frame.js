// Same-origin viewport frame for the UI audit's browser pass. The browser window cannot be made narrower than about
// 500 px and may refuse to grow, so every width is walked inside an iframe of exactly that size, over the app's page.
// Paste into the page's JavaScript tool once per tab, then call:
//   uiAuditFrame(390, 844, '/plans/PLAN-ID')   // opens the path at 390 x 844; returns the frame's window size
//   uiAuditFrame.close()                        // removes the frame
// The frame starts at the scroll origin, so a frame wider than the window stays reachable by scrolling.
// Theme and language are this browser's stored choice, so they apply inside the frame as well.
window.uiAuditFrame = function uiAuditFrame(width, height, path) {
  uiAuditFrame.close();
  const host = document.createElement('div');
  host.id = 'ui-audit-frame-host';
  host.style.cssText =
    'position:fixed;inset:0;z-index:2147483647;background:#808080;overflow:auto;display:flex;' +
    'align-items:flex-start;justify-content:flex-start;padding:8px';
  const frame = document.createElement('iframe');
  frame.id = 'ui-audit-frame';
  frame.src = new URL(path || location.pathname, location.origin).href;
  frame.style.cssText = `width:${width}px;height:${height}px;border:0;background:#fff;flex:none`;
  host.appendChild(frame);
  document.body.appendChild(host);
  return new Promise((resolve) => {
    frame.addEventListener('load', () =>
      resolve({ innerWidth: frame.contentWindow.innerWidth, innerHeight: frame.contentWindow.innerHeight }),
    );
  });
};
window.uiAuditFrame.close = function close() {
  document.getElementById('ui-audit-frame-host')?.remove();
};
