// The window heights of the widths the audit and the design boards use: one table for the capture and for the replay
// of a capture, so that a board shows a screen in the window it was taken in. Needs no session.
export const HEIGHT = { 1440: 900, 1024: 768, 768: 1024, 390: 844, 320: 640 };

/**
 * The height of the window at a width.
 * @param {number} width the width in pixels
 * @returns {number} the height in pixels
 */
export const heightOf = (width) => HEIGHT[width] ?? 800;
