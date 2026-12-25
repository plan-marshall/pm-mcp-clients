import workletUrl from './recorder-worklet.js?url';
import type { SampleSource } from './recorder';

/**
 * The microphone of this browser as a source of samples (PM-WF-24). It is opened on the operator's
 * press only; the browser asks for the permission on first use.
 */

/** @returns whether this browser lets the page record: a page not served securely has no devices */
export function canRecord(): boolean {
  return (
    typeof navigator !== 'undefined' &&
    typeof navigator.mediaDevices?.getUserMedia === 'function' &&
    typeof AudioContext !== 'undefined' &&
    typeof AudioWorkletNode !== 'undefined'
  );
}

/**
 * Opens the microphone.
 *
 * @param onsamples receives each block of samples, one array per channel
 * @returns the open microphone; rejects with the browser's error where it cannot be opened
 */
export async function openMicrophone(
  onsamples: (channels: readonly Float32Array[]) => void,
): Promise<SampleSource> {
  const context = new AudioContext();
  let stream: MediaStream | null = null;

  function close(): void {
    stream?.getTracks().forEach((track) => track.stop());
    if (context.state !== 'closed') {
      void context.close();
    }
  }

  try {
    stream = await navigator.mediaDevices.getUserMedia({ audio: true });
    await context.audioWorklet.addModule(workletUrl);
    const [track] = stream.getAudioTracks();
    const node = new AudioWorkletNode(context, 'pm-recorder');
    node.port.onmessage = (event: MessageEvent<Float32Array[]>) => {
      // The graph runs on with zeros once the device is unplugged (`ended`) or muted by the system
      // (`muted`): those are no samples of a quiet room, so they are not passed on.
      if (track.readyState === 'live' && !track.muted) {
        onsamples(event.data);
      }
    };
    // The node writes no output, so nothing is heard; a browser may run only what leads somewhere.
    context.createMediaStreamSource(stream).connect(node).connect(context.destination);
    if (context.state === 'suspended') {
      await context.resume();
    }
    return {
      sampleRate: context.sampleRate,
      close(): void {
        node.port.onmessage = null;
        close();
      },
    };
  } catch (error) {
    close();
    throw error;
  }
}
