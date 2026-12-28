// A second terminal, written apart from the project's AnsiScreen: it replays the raw output of a capture and says
// what stands in every cell. cli/compare.mjs holds the pictures against it, so that a fault of the project's own
// screen reader cannot pass as a correct picture. It shares no code with cli/grid.js on purpose.
// usage: node cli/emulate.mjs <raw output file> <COLUMNSxROWS>      prints the screen
import fs from 'node:fs';
import { fileURLToPath } from 'node:url';

const BLANK = [' ', '-'];
const LINE_DRAWING = { q: '─', x: '│', l: '┌', k: '┐', m: '└', j: '┘', t: '├', u: '┤' };
const TOKEN =
  // CSI | OSC | DCS, APC, PM, SOS | charset G0 | other charset | two-byte escape | control | character
  /\x1b\[([?>=!]?)([0-9;]*)(?:[ -/]+[@-~]|([@-~]))|\x1b\][^\x07\x1b]*(?:\x07|\x1b\\)|\x1b[P_^X][^\x1b]*\x1b\\|\x1b\(([0B])|\x1b[)*+].|\x1b(.)|([\x00-\x1f\x7f])|(.)/gsu;

/**
 * The number of cells a character takes: none for a combining mark or a joiner, two for a wide one.
 * @param {string} character one character
 * @returns {number} 0, 1 or 2
 */
function widthOf(character) {
  if (/^[\p{Mn}\p{Me}\u200b\u200d\ufe0f]$/u.test(character)) return 0;
  return /^[\u1100-\u115f\u2e80-\ua4cf\uac00-\ud7a3\uf900-\ufaff\ufe30-\ufe6f\uff00-\uff60\uffe0-\uffe6\u{1f300}-\u{1faff}]$/u.test(character) ? 2 : 1;
}

/** The terminal: two screens, a cursor, a pen, a scroll region. */
class Terminal {
  constructor(columns, rows) {
    this.columns = columns;
    this.rows = rows;
    this.main = this.blank();
    this.alternate = this.blank();
    this.screen = this.main;
    this.onAlternate = false;
    this.x = 0;
    this.y = 0;
    this.pen = {};
    this.wrapNext = false;
    this.lineDrawing = false;
    this.top = 0;
    this.bottom = rows - 1;
    this.saved = [0, 0];
  }

  blank() {
    return Array.from({ length: this.rows }, () => this.blankRow());
  }

  /** An erased cell: a space in the background of the pen, as an xterm leaves it (its bce capability). */
  erased() {
    return this.pen?.g === undefined ? BLANK : [' ', `g${this.pen.g}`];
  }

  blankRow() {
    return Array.from({ length: this.columns }, () => this.erased());
  }

  /** The pen as the project writes a run: bold, dim, reverse, colour, background. */
  attribute() {
    const { pen } = this;
    const text = ['b', 'd', 'r'].filter((flag) => pen[flag]).join('') + (pen.c === undefined ? '' : `c${pen.c}`) + (pen.g === undefined ? '' : `g${pen.g}`);
    return text || '-';
  }

  lineFeed() {
    if (this.y === this.bottom) {
      this.screen.splice(this.top, 1);
      this.screen.splice(this.bottom, 0, this.blankRow());
    } else this.y = Math.min(this.rows - 1, this.y + 1);
  }

  put(character) {
    const width = widthOf(character);
    if (width === 0) return;
    if (this.wrapNext || this.x + width > this.columns) {
      this.x = 0;
      this.wrapNext = false;
      this.lineFeed();
    }
    const shown = this.lineDrawing ? (LINE_DRAWING[character] ?? character) : character;
    this.screen[this.y][this.x] = [shown, this.attribute()];
    if (width === 2 && this.x + 1 < this.columns) this.screen[this.y][this.x + 1] = ['', this.attribute()];
    this.x += width;
    if (this.x >= this.columns) {
      this.x = this.columns - 1;
      this.wrapNext = true;
    }
  }

  graphics(parameters) {
    const list = parameters.length > 0 ? parameters : [0];
    for (let index = 0; index < list.length; index += 1) {
      const value = list[index];
      if (value === 0) this.pen = {};
      else if (value === 1) this.pen.b = true;
      else if (value === 2) this.pen.d = true;
      else if (value === 7) this.pen.r = true;
      else if (value === 21 || value === 22) {
        delete this.pen.b;
        delete this.pen.d;
      } else if (value === 27) delete this.pen.r;
      else if (value >= 30 && value <= 37) this.pen.c = value - 30;
      else if (value >= 90 && value <= 97) this.pen.c = value - 82;
      else if (value === 39) delete this.pen.c;
      else if (value >= 40 && value <= 47) this.pen.g = value - 40;
      else if (value >= 100 && value <= 107) this.pen.g = value - 92;
      else if (value === 49) delete this.pen.g;
      else if (value === 38 || value === 48) index += list[index + 1] === 5 ? 2 : 4;
    }
  }

  control(prefix, text, final) {
    const parameters = text ? text.split(';').map((part) => Number(part || 0)) : [];
    const count = Math.max(1, parameters[0] ?? 1);
    const row = this.screen[this.y];
    if (final !== 'm' && !prefix) this.wrapNext = false;
    if (prefix === '?') {
      if (parameters.some((value) => [1049, 1047, 47].includes(value))) {
        const enter = final === 'h';
        if (enter && !this.onAlternate) {
          this.saved = [this.x, this.y];
          this.alternate = this.blank();
        }
        this.onAlternate = enter;
        this.screen = enter ? this.alternate : this.main;
        if (!enter) [this.x, this.y] = this.saved;
      }
      return;
    }
    if (prefix) return;
    const clamp = (value, low, high) => Math.min(high, Math.max(low, value));
    const eraseRow = (from, to) => {
      for (let column = from; column < to; column += 1) row[column] = this.erased();
    };
    switch (final) {
      case 'm': this.graphics(parameters); break;
      case 'H': case 'f':
        this.y = clamp(parameters[0] || 1, 1, this.rows) - 1;
        this.x = clamp(parameters[1] || 1, 1, this.columns) - 1;
        break;
      case 'A': this.y = Math.max(0, this.y - count); break;
      case 'B': this.y = Math.min(this.rows - 1, this.y + count); break;
      case 'C': this.x = Math.min(this.columns - 1, this.x + count); break;
      case 'D': this.x = Math.max(0, this.x - count); break;
      case 'G': this.x = Math.min(this.columns, count) - 1; break;
      case 'd': this.y = Math.min(this.rows, count) - 1; break;
      case 'K': {
        const mode = parameters[0] ?? 0;
        if (mode === 0) eraseRow(this.x, this.columns);
        else if (mode === 1) eraseRow(0, this.x + 1);
        else eraseRow(0, this.columns);
        break;
      }
      case 'J': {
        const mode = parameters[0] ?? 0;
        if (mode === 0) {
          eraseRow(this.x, this.columns);
          for (let y = this.y + 1; y < this.rows; y += 1) this.screen[y] = this.blankRow();
        } else if (mode === 1) {
          eraseRow(0, this.x + 1);
          for (let y = 0; y < this.y; y += 1) this.screen[y] = this.blankRow();
        } else for (let y = 0; y < this.rows; y += 1) this.screen[y] = this.blankRow();
        break;
      }
      case 'P':
        row.splice(this.x, count);
        while (row.length < this.columns) row.push(this.erased());
        break;
      case '@':
        row.splice(this.x, 0, ...Array.from({ length: count }, () => this.erased()));
        row.length = this.columns;
        break;
      case 'X': eraseRow(this.x, Math.min(this.columns, this.x + count)); break;
      case 'L':
        for (let n = 0; n < count; n += 1) {
          this.screen.splice(this.y, 0, this.blankRow());
          this.screen.splice(this.bottom + 1, 1);
        }
        break;
      case 'M':
        for (let n = 0; n < count; n += 1) {
          this.screen.splice(this.y, 1);
          this.screen.splice(this.bottom, 0, this.blankRow());
        }
        break;
      case 'r':
        if (parameters.length > 0) {
          this.top = Math.max(1, parameters[0]) - 1;
          this.bottom = Math.min(this.rows, parameters[1] || this.rows) - 1;
          this.x = 0;
          this.y = 0;
        }
        break;
      case 'S':
        for (let n = 0; n < count; n += 1) {
          this.screen.splice(this.top, 1);
          this.screen.splice(this.bottom, 0, this.blankRow());
        }
        break;
      default:
    }
  }

  feed(text) {
    for (const match of text.matchAll(TOKEN)) {
      const [whole, prefix, parameters, final, charset, escape, control, character] = match;
      if (whole.startsWith('\x1b[')) {
        if (final) this.control(prefix, parameters, final);
      } else if (charset) this.lineDrawing = charset === '0';
      else if (escape) {
        if (escape === '7') this.saved = [this.x, this.y];
        else if (escape === '8') [this.x, this.y] = this.saved;
        else if (escape === 'M') this.y = Math.max(0, this.y - 1);
      } else if (control) {
        if (control === '\n') this.lineFeed();
        else if (control === '\r') {
          this.x = 0;
          this.wrapNext = false;
        } else if (control === '\b') {
          this.x = Math.max(0, this.x - 1);
          this.wrapNext = false;
        } else if (control === '\t') this.x = Math.min(this.columns - 1, (Math.floor(this.x / 8) + 1) * 8);
        else if (control === '\x0e') this.lineDrawing = true;
        else if (control === '\x0f') this.lineDrawing = false;
      } else if (character) this.put(character);
    }
  }
}

/**
 * Replays raw terminal output.
 * @param {string} raw the output as the terminal received it
 * @param {number} columns the width of the terminal
 * @param {number} rows its height
 * @returns {Array<Array<[string, string]>>} every cell as its character and its attribute run
 */
export function replay(raw, columns, rows) {
  const terminal = new Terminal(columns, rows);
  terminal.feed(raw);
  return terminal.screen;
}

// Run as a command (also through a link or a path with a space), not when imported.
if (process.argv[1] && fs.realpathSync(process.argv[1]) === fs.realpathSync(fileURLToPath(import.meta.url))) {
  const [columns, rows] = (process.argv[3] ?? '').split('x').map(Number);
  if (!process.argv[2] || !columns || !rows) {
    console.error('usage: node cli/emulate.mjs <raw output file> <COLUMNSxROWS>');
    process.exit(2);
  }
  const screen = replay(fs.readFileSync(process.argv[2], 'utf8'), columns, rows);
  console.log(screen.map((row) => row.map(([character]) => character).join('').trimEnd()).join('\n'));
}
