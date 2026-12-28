// Replays one captured screen: the frame the address names, in the theme it names, and for a proposed version the
// change the board declares. A change is a function of window.CHANGES that rewrites the replayed page, so that
// "today" and "proposed" come from the same capture and differ only in what is proposed.
(function () {
  const want = Object.fromEntries(new URLSearchParams(location.hash.slice(1)));
  const key = `${want.frame}__${want.w}__${want.l}`;
  const data = document.createElement('script');
  data.src = `frames/${key}.js`;
  data.addEventListener('error', () => {
    document.body.textContent = `No frame ${key}: capture it with kit/capture.mjs.`;
  });
  data.addEventListener('load', () => {
    const frame = window.FRAMES?.[key];
    if (!frame) return;
    document.documentElement.lang = want.l;
    // The app reads its theme from this attribute, so one capture serves both themes.
    document.documentElement.dataset.theme = want.t;
    document.documentElement.style.colorScheme = want.t;
    document.title = frame.title;
    // The frame is the app's own page as the capture saved it, with scripts and event attributes removed there.
    // It is parsed apart from this document and only its nodes are moved in.
    const parsed = new DOMParser().parseFromString(`<body>${frame.html}</body>`, 'text/html');
    document.body.className = frame.bodyClass;
    document.body.replaceChildren(...parsed.body.childNodes);
    const change = want.v !== 'before' && want.change ? window.CHANGES?.[want.change] : undefined;
    if (change) change(document, { version: want.v, lang: want.l, theme: want.t, width: Number(want.w) });
    document.documentElement.dataset.ready = '1';
  });
  document.head.append(data);
})();
