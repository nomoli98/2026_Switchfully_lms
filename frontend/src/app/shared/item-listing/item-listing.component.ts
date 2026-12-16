import { Component, computed, input, output, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { finalize, Observable } from 'rxjs';
// CHANGED: new imports
import { CommentNotificationResponse } from '@core/dtos/responses/codelabComments/comment-notification.response';
import { NewCommentsPillComponent } from '@shared/new-comments-pill/new-comments-pill.component';
import {ConfirmDialogComponent} from '@shared/confirm-dialog/confirm-dialog.component';

/** One row of a listing. */
export interface ListItem {
  id: number;
  name: string;
  /** Shown in the numbered badge. Falls back to the row number. */
  position?: number | null;
  /** Router link of the row, e.g. ['/courses', 3, 'details']. */
  link: unknown[];
  /** Optional pill on the right, e.g. { value: 2, singular: 'module', plural: 'modules' }. */
  count?: { value: number; singular: string; plural: string };
  // CHANGED: new
  /** Optional unread comments, shown as a pill that links to the newest thread. */
  newComments?: CommentNotificationResponse[];
}

let nextId = 0;

/** Lower case, no accents: "Géo" → "geo". */
function normalize(text: string): string {
  return text.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();
}

/**
 * Listing card used everywhere (same look as the sub-module listing):
 * header with a count badge, numbered rows linking to the detail page, an optional
 * count pill, a loading skeleton and an empty state.
 *
 * When `remove` is given, every row gets a "Remove" button that first asks for
 * confirmation in a dialog, then calls `remove(id)` and emits `removed`.
 *
 * Content projection: `[emptyAction]` is shown in the empty state (e.g. an "Add the first …" button).
 */
@Component({
  // CHANGED: added NewCommentsPillComponent
  imports: [RouterLink, ConfirmDialogComponent, NewCommentsPillComponent],
  selector: 'app-item-listing',
  templateUrl: './item-listing.component.html',
})
export class ItemListingComponent {
  /** E.g. "Courses". */
  readonly heading = input.required<string>();
  /** Undefined while loading. */
  readonly items = input.required<ListItem[] | undefined>();
  readonly loadError = input(false);
  /** E.g. "No course assigned yet." */
  readonly emptyText = input('Nothing here yet.');
  readonly emptyHint = input<string | null>(null);
  /** Router link of the create page, e.g. ['/courses', 'new']. Without it, no create button. */
  readonly createLink = input<unknown[] | string | null>(null);
  /** Text of the create button, e.g. "New course". */
  readonly createLabel = input('New');
  /** Optional query params for the create page, e.g. { courseId: 3 } to pre-select the parent. */
  readonly createQueryParams = input<Record<string, unknown> | null>(null);

  /** Removes one item from its parent. Without it, rows have no remove button. */
  readonly remove = input<((id: number) => Observable<unknown>) | null>(null);
  /** E.g. "this class": used in "Remove “Java” from this class?". */
  readonly removeFrom = input('this page');
  /** Second line of the confirmation, e.g. what happens to the item. */
  readonly removeHint = input<string | null>(null);

  /** Shows a text field that filters the rows by name. */
  readonly filterable = input(false);
  readonly filterPlaceholder = input('Filter by name');

  protected readonly query = signal('');

  readonly removed = output<number>();

  protected readonly headingId = `item-listing-${nextId++}`;

  protected readonly toConfirm = signal<ListItem | null>(null);
  protected readonly removing = signal(false);
  protected readonly removeError = signal<string | null>(null);

  protected readonly confirmMessage = computed(() => {
    const item = this.toConfirm();
    return item ? `Remove “${item.name}” from ${this.removeFrom()}?` : '';
  });

  protected askToRemove(item: ListItem): void {
    this.removeError.set(null);
    this.toConfirm.set(item);
  }

  protected cancelRemove(): void {
    this.toConfirm.set(null);
    this.removeError.set(null);
  }

  protected confirmRemove(): void {
    const item = this.toConfirm();
    const remove = this.remove();
    if (!item || !remove || this.removing()) return;

    this.removing.set(true);
    this.removeError.set(null);
    remove(item.id)
      .pipe(finalize(() => this.removing.set(false)))
      .subscribe({
        next: () => {
          this.toConfirm.set(null);
          this.removed.emit(item.id);
        },
        error: () => this.removeError.set('It could not be removed. Please try again.'),
      });
  }

  /** Rows to show, with their original number kept while filtering. */
  protected readonly rows = computed(() => {
    const q = normalize(this.query().trim());
    return (this.items() ?? [])
      .map((item, i) => ({ item, number: item.position ?? i + 1 }))
      .filter(({ item }) => !q || normalize(item.name).includes(q));
  });

  protected onQuery(event: Event): void {
    this.query.set((event.target as HTMLInputElement).value);
  }
}
