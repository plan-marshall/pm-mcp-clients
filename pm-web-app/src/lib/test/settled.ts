import { tick } from 'svelte';

/**
 * Waits until the act that awaited an answer has run to its end. The answer reaches the act as
 * the settled promise of its request, and everything the act does with it is a continuation of
 * that promise; the message below is delivered as a task of its own, which the loop takes up
 * only once no continuation is left. So the page is looked at after the point where the late
 * answer would have acted, however many steps the act takes to get there: a test that asserts
 * what the answer did NOT do waits on this, never on a counted number of turns.
 *
 * @param request the promise the request of the act returned, settled by now; without one, only
 *   what is already settled runs to its end
 */
export async function actSettled(request?: Promise<unknown>): Promise<void> {
  await request?.catch(() => undefined);
  await new Promise<void>((resolve) => {
    const channel = new MessageChannel();
    channel.port1.onmessage = () => {
      channel.port1.close();
      resolve();
    };
    channel.port2.postMessage(null);
  });
  await tick();
}
