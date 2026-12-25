/**
 * The audio worklet of the recorder (PM-WF-24): hands the microphone's samples to the page in
 * blocks. The app serves this file itself, because the policy of the web listeners
 * (`script-src 'self'`) refuses a script from a `blob:` or `data:` address. It runs outside the
 * page and imports nothing.
 */

/** The frames of one block: about 40 ms, so a level meter stays lively and messages stay few. */
const BLOCK_FRAMES = 2048;

class RecorderProcessor extends AudioWorkletProcessor {
  constructor() {
    super();
    /** The block being filled, one array per channel. */
    this.channels = [];
    this.filled = 0;
  }

  /** Hands the filled part of the block to the page and begins the next. */
  flush() {
    if (this.filled > 0) {
      this.port.postMessage(this.channels.map((channel) => channel.slice(0, this.filled)));
      this.filled = 0;
    }
  }

  process([input]) {
    // Without a connected source there is no channel at all: nothing arrived, so nothing is sent.
    const frames = input?.[0]?.length ?? 0;
    if (frames > 0) {
      this.collect(input, frames);
    }
    return true;
  }

  collect(input, frames) {
    if (input.length !== this.channels.length || this.filled + frames > BLOCK_FRAMES) {
      this.flush();
    }
    if (input.length !== this.channels.length) {
      this.channels = input.map(() => new Float32Array(BLOCK_FRAMES));
    }
    for (const [index, channel] of input.entries()) {
      this.channels[index].set(channel, this.filled);
    }
    this.filled += frames;
    if (this.filled >= BLOCK_FRAMES) {
      this.flush();
    }
  }
}

registerProcessor('pm-recorder', RecorderProcessor);
