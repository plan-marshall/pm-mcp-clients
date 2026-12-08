import { formatAddress } from '../routes';
import { navigateTo, openAttention, openRunningWork } from '../stores/runtime';
import type { ShellNavItem } from './nav';

/**
 * Canonical application href for a shell destination.
 *
 * @param item the destination descriptor
 * @returns the path and query for native link navigation
 */
export function navItemHref(item: ShellNavItem): string {
  if (item.id === 'needs') {
    return formatAddress({ route: 'inbox', lens: 'waits' }) ?? '/';
  }
  return formatAddress({ route: item.route }) ?? '/';
}

/**
 * Opens a shell destination on an unmodified primary click.
 *
 * @param item the destination descriptor
 */
export function activateNavItem(item: ShellNavItem): void {
  if (item.id === 'needs') {
    openAttention();
    return;
  }
  if (item.id === 'running') {
    void openRunningWork();
    return;
  }
  navigateTo(item.route);
}
