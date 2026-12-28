// Draws a terminal screen on an exact character grid: one fixed cell per character, the text and attributes as they
// were captured, nothing corrected. Loaded into a browser page by render.mjs and compare.mjs (a classic script, so
// that it also loads from disk); it exposes window.Grid.
(function () {
  const CELL_WIDTH = 8;
  const CELL_HEIGHT = 17;
  const FONT_SIZE = 13;
  // The client sends the basic colours only and the terminal's theme decides the shade, so a picture names its
  // theme: dark is xterm's default on black, light is the "Basic" profile of the macOS terminal.
  const PALETTES = {
    dark: {
      background: '#000000',
      text: '#e5e5e5',
      colours: ['#000000', '#cd0000', '#00cd00', '#cdcd00', '#0000ee', '#cd00cd', '#00cdcd', '#e5e5e5', '#7f7f7f', '#ff0000', '#00ff00', '#ffff00', '#5c5cff', '#ff00ff', '#00ffff', '#ffffff'],
    },
    light: {
      background: '#ffffff',
      text: '#000000',
      colours: ['#000000', '#990000', '#00a600', '#999900', '#0000b2', '#b200b2', '#00a6b2', '#bfbfbf', '#666666', '#e50000', '#00d900', '#e5e500', '#0000ff', '#e500e5', '#00e5e5', '#e5e5e5'],
    },
  };
  const WIDE = [[0x1100, 0x115f], [0x2e80, 0xa4cf], [0xac00, 0xd7a3], [0xf900, 0xfaff], [0xfe30, 0xfe6f], [0xff00, 0xff60], [0xffe0, 0xffe6], [0x1f300, 0x1faff]];

  /** Whether a character takes two cells. */
  function isWide(character) {
    const code = character.codePointAt(0);
    return WIDE.some(([from, to]) => code >= from && code <= to);
  }

  /** Mixes two #rrggbb colours; share is the part of the first. */
  function mix(first, second, share) {
    const channel = (colour, index) => parseInt(colour.slice(1 + 2 * index, 3 + 2 * index), 16);
    return `#${[0, 1, 2].map((i) => Math.round(channel(first, i) * share + channel(second, i) * (1 - share)).toString(16).padStart(2, '0')).join('')}`;
  }

  /** The colours of a run such as "bdc4g1": bold, dim, reverse, colour 4 on background 1. */
  function styleOf(run, palette) {
    const colour = /c(\d+)/.exec(run)?.[1];
    const ground = /g(\d+)/.exec(run)?.[1];
    const flags = run.replace(/[cg]\d+/g, '');
    let text = colour ? palette.colours[Number(colour) % 16] : palette.text;
    let background = ground ? palette.colours[Number(ground) % 16] : palette.background;
    if (flags.includes('d')) text = mix(text, background, 0.5);
    if (flags.includes('r')) [text, background] = [background, text];
    return { text, background, bold: flags.includes('b') };
  }

  /** The cells of a capture: its .txt lines and its .attrs.txt runs ("row N: start-end style"), by row and column. */
  function cellsOf(capture) {
    const lines = capture.text.split('\n');
    const runs = {};
    for (const line of capture.attributes.split('\n')) {
      const match = /^row (\d+):(.*)$/.exec(line);
      if (match) runs[Number(match[1]) - 1] = [...match[2].matchAll(/(\d+)-(\d+) (\S+)/g)].map((run) => [Number(run[1]), Number(run[2]), run[3]]);
    }
    const rows = [];
    for (let y = 0; y < capture.rows; y += 1) {
      const placed = [];
      let x = 0;
      for (const character of lines[y] ?? '') {
        placed[x] = character;
        x += isWide(character) ? 2 : 1;
      }
      rows.push(
        Array.from({ length: capture.columns }, (_, column) => ({
          character: placed[column] ?? ' ',
          run: ((runs[y] ?? []).find(([from, to]) => column >= from && column <= to) ?? [0, 0, '-'])[2],
        })),
      );
    }
    return rows;
  }

  /** Paints the background of one cell. */
  function ground(context, cell, x, y, palette) {
    const style = styleOf(cell.run, palette);
    if (style.background === palette.background) return;
    context.fillStyle = style.background;
    context.fillRect(x, y, CELL_WIDTH, CELL_HEIGHT);
  }

  /** Paints the character of one cell; the backgrounds are there already, so that a wide one keeps its second half. */
  function paint(context, cell, x, y, palette) {
    const style = styleOf(cell.run, palette);
    if (cell.character === ' ' || cell.character === '') return;
    context.fillStyle = style.text;
    context.font = `${style.bold ? 'bold ' : ''}${FONT_SIZE}px Menlo, monospace`;
    context.textBaseline = 'alphabetic';
    // A rule is drawn as a line, so that the rules of neighbouring cells join whatever the font does.
    if (cell.character === '─') {
      context.fillRect(x, y + 8, CELL_WIDTH, 1);
      return;
    }
    context.save();
    context.beginPath();
    context.rect(x, y, isWide(cell.character) ? 2 * CELL_WIDTH : CELL_WIDTH, CELL_HEIGHT);
    context.clip();
    context.fillText(cell.character, x, y + 13);
    context.restore();
  }

  /** A canvas of the given cells in a palette. */
  function draw(rows, paletteName) {
    const palette = PALETTES[paletteName];
    const canvas = document.createElement('canvas');
    canvas.width = rows[0].length * CELL_WIDTH;
    canvas.height = rows.length * CELL_HEIGHT;
    const context = canvas.getContext('2d', { willReadFrequently: true });
    context.fillStyle = palette.background;
    context.fillRect(0, 0, canvas.width, canvas.height);
    rows.forEach((row, y) => row.forEach((cell, x) => ground(context, cell, x * CELL_WIDTH, y * CELL_HEIGHT, palette)));
    rows.forEach((row, y) => row.forEach((cell, x) => paint(context, cell, x * CELL_WIDTH, y * CELL_HEIGHT, palette)));
    return canvas;
  }

  window.Grid = { CELL_WIDTH, CELL_HEIGHT, PALETTES, cellsOf, draw, png: (capture, palette) => draw(cellsOf(capture), palette).toDataURL('image/png') };
})();
