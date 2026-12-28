/**
 * Marks the edges of a box that scrolls sideways behind which its content goes on.
 *
 * Content that leaves its box needs a visible sign. The mark is an attribute: `data-scroll-start`
 * while content lies before the visible part and `data-scroll-end` while content follows it; the
 * shared stylesheet fades the content towards a marked edge (`base.css`). A box that holds all of
 * its content carries neither. The marks follow the scroll position, the box's size and its content.
 *
 * It is an attachment (`{@attach scrollEdges}`).
 *
 * @param node the box that scrolls
 * @returns the cleanup that stops following the box
 */
export function scrollEdges(node: HTMLElement): () => void {
  const measure = (): void => {
    const hidden = node.scrollWidth - node.clientWidth;
    // A right-to-left box counts its scroll position downwards from zero.
    const passed = Math.abs(node.scrollLeft);
    node.toggleAttribute('data-scroll-start', hidden > 1 && passed > 1);
    node.toggleAttribute('data-scroll-end', hidden > 1 && hidden - passed > 1);
  };
  measure();
  node.addEventListener('scroll', measure, { passive: true });
  const content = new MutationObserver(measure);
  content.observe(node, { childList: true, subtree: true, characterData: true });
  const size = typeof ResizeObserver === 'undefined' ? null : new ResizeObserver(measure);
  size?.observe(node);
  return () => {
    node.removeEventListener('scroll', measure);
    content.disconnect();
    size?.disconnect();
  };
}
