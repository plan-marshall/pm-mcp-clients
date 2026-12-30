import { createUnsavedChangesGuard, registerLeaveGuard } from '../forms';

/** A form with unsaved changes as a test mounts it, with its question in the test's hand. */
export interface HeldForm {
  /** @returns whether the question is on screen */
  asked: () => boolean;
  /** @param leave the operator's answer to the question on screen */
  settle: (leave: boolean) => Promise<void>;
  /** Takes the form away again. */
  unmount: () => void;
}

/**
 * Mounts the guard of a form with unsaved changes, as `UnsavedChangesGuard` registers it, without
 * the component: a test of a navigation holds the question itself.
 *
 * @returns the form's question and its unmount
 */
export function mountDirtyForm(): HeldForm {
  let answer: ((leave: boolean) => void) | null = null;
  const guard = createUnsavedChangesGuard({
    isDirty: () => true,
    ask: () =>
      new Promise<boolean>((resolve) => {
        answer = resolve;
      }),
  });
  const unmount = registerLeaveGuard({ guard, asking: () => answer !== null });
  return {
    asked: () => answer !== null,
    async settle(leave: boolean): Promise<void> {
      const resolve = answer;
      answer = null;
      resolve?.(leave);
      await Promise.resolve();
      await Promise.resolve();
    },
    unmount,
  };
}
