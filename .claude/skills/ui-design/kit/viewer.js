// The viewer: shows the boards of window.BOARDS one state at a time, with language, theme, zoom and text size, and
// a second board beside the first. Its whole choice lives in the address, so a link names exactly what is shown.
// Every text of a board is written as text, never as markup.
(function () {
  const register = window.BOARDS ?? { groups: [] };
  const boards = register.groups.flatMap((group) => group.boards.map((board) => ({ ...board, group: group.title })));
  const byId = (id) => document.getElementById(id);
  const el = (tag, text, className) => {
    const node = document.createElement(tag);
    if (text !== undefined) node.textContent = text;
    if (className) node.className = className;
    return node;
  };
  /** The choice an address names; what it leaves out is the first board in its first state. */
  const read = () => {
    const choice = Object.fromEntries(new URLSearchParams(location.hash.slice(1)));
    return {
      board: choice.board ?? boards[0]?.id,
      board2: choice.board2 ?? boards[1]?.id ?? boards[0]?.id,
      case: choice.case,
      lang: choice.lang ?? (register.languages ?? ['en'])[0],
      theme: choice.theme ?? 'light',
      zoom: choice.zoom ?? '50',
      text: choice.text ?? '14',
      two: choice.two ?? '0',
      notes: choice.notes ?? '1',
    };
  };
  const state = read();
  document.title = `Boards: ${register.subject ?? ''} round ${register.round ?? ''}`;

  /** One board as a pane: its notes, then one screen per size and version, or its text. */
  function pane(board) {
    const section = el('section', undefined, 'pane');
    const head = el('h2', `${board.group}: ${board.title}`);
    if (board.asks?.length) head.append(el('span', `choice ${board.asks.join(', ')}`, 'asks'));
    const notes = el('div', undefined, 'notes');
    if (board.lead) notes.append(el('p', board.lead));
    if (board.look?.length) {
      const list = el('ul');
      for (const line of board.look) list.append(el('li', line));
      notes.append(list);
    }
    section.append(head, notes);
    for (const paragraph of board.text ?? []) section.append(el('p', paragraph));
    if (board.table) {
      const table = el('table');
      const headRow = el('tr');
      for (const cell of board.table.head) headRow.append(el('th', cell));
      table.append(headRow);
      for (const row of board.table.rows) {
        const line = el('tr');
        for (const cell of row) line.append(el('td', String(cell)));
        table.append(line);
      }
      section.append(table);
    }
    if (board.pictures?.length) {
      // Pictures that lie in the round's folder, side by side: terminal screens today and as proposed.
      const row = el('div', undefined, 'stage');
      for (const picture of board.pictures) {
        const figure = el('figure', undefined, 'shot');
        figure.append(el('figcaption', picture.title));
        const image = el('img');
        image.src = picture.file;
        image.alt = picture.title;
        image.style.width = `${Number(state.zoom) * 2}%`;
        figure.append(image);
        row.append(figure);
      }
      section.append(row);
    }
    const shown = (board.cases ?? []).find((entry) => entry.id === state.case) ?? board.cases?.[0];
    if (!shown) return section;
    const stage = el('div', undefined, 'stage');
    const scale = Number(state.zoom) / 100;
    for (const size of board.sizes ?? [{ id: '1440', w: 1440, h: 900 }]) {
      for (const [version, name] of board.versions ?? [['before', 'Today']]) {
        const figure = el('figure', undefined, 'shot');
        figure.append(el('figcaption', `${name} · ${shown.title} · ${size.w} px`));
        const frame = el('div', undefined, 'frame');
        frame.style.width = `${size.w * scale}px`;
        frame.style.height = `${size.h * scale}px`;
        const screen = el('iframe');
        screen.title = `${board.title}, ${name}, ${shown.title}, ${size.w} px`;
        screen.width = size.w;
        screen.height = size.h;
        screen.style.transform = `scale(${scale})`;
        const address = new URLSearchParams({
          frame: shown.frame,
          w: String(size.w),
          l: state.lang,
          t: state.theme,
          v: version,
          change: version === 'before' ? '' : (shown.change ?? board.change ?? ''),
        });
        screen.src = `screen.html#${address}`;
        frame.append(screen);
        figure.append(frame);
        stage.append(figure);
      }
    }
    section.append(stage);
    return section;
  }

  function fill(select, entries, value) {
    select.replaceChildren();
    for (const [id, title] of entries) {
      const option = el('option', title);
      option.value = id;
      select.append(option);
    }
    select.value = value;
  }

  function draw() {
    const first = boards.find((board) => board.id === state.board) ?? boards[0];
    if (!first) {
      byId('panes').replaceChildren(el('p', 'No board yet: add one to boards.js.'));
      return;
    }
    const cases = first.cases ?? [];
    if (!cases.some((entry) => entry.id === state.case)) state.case = cases[0]?.id ?? '';
    fill(byId('board'), boards.map((board) => [board.id, `${board.group}: ${board.title}`]), first.id);
    fill(byId('board2'), boards.map((board) => [board.id, `${board.group}: ${board.title}`]), state.board2);
    fill(byId('case'), cases.map((entry) => [entry.id, entry.title]), state.case);
    fill(byId('lang'), (register.languages ?? ['en']).map((lang) => [lang, lang]), state.lang);
    for (const id of ['theme', 'zoom', 'text']) byId(id).value = state[id];
    byId('two').checked = state.two === '1';
    byId('notes').checked = state.notes === '1';
    document.body.dataset.two = state.two;
    document.body.dataset.notes = state.notes;
    document.documentElement.style.setProperty('--text', `${state.text}px`);
    document.documentElement.style.colorScheme = state.theme;
    const second = boards.find((board) => board.id === state.board2);
    byId('panes').replaceChildren(pane(first), ...(state.two === '1' && second ? [pane(second)] : []));
    history.replaceState(null, '', `#${new URLSearchParams(state)}`);
    document.documentElement.dataset.ready = '1';
  }

  for (const id of ['board', 'board2', 'case', 'lang', 'theme', 'zoom', 'text']) {
    byId(id).addEventListener('input', (event) => {
      state[id] = event.target.value;
      draw();
    });
  }
  for (const id of ['two', 'notes']) {
    byId(id).addEventListener('input', (event) => {
      state[id] = event.target.checked ? '1' : '0';
      draw();
    });
  }
  // Left and right step through the states of the board, as long as no control has the keys.
  document.addEventListener('keydown', (event) => {
    if (event.target.matches('select, input') || !['ArrowLeft', 'ArrowRight'].includes(event.key)) return;
    const cases = boards.find((board) => board.id === state.board)?.cases ?? [];
    const next = cases[cases.findIndex((entry) => entry.id === state.case) + (event.key === 'ArrowRight' ? 1 : -1)];
    if (!next) return;
    state.case = next.id;
    draw();
  });
  // An address typed or followed in the same tab names another choice. The viewer's own writes of the address
  // replace the state and raise no such event.
  window.addEventListener('hashchange', () => {
    Object.assign(state, read());
    draw();
  });
  draw();
})();
