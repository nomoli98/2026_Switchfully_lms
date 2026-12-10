import { Component, input } from '@angular/core';
import { Observable } from 'rxjs';
import { EditableTitleComponent } from '@shared/editable-title/editable-title.component';

/**
 * Header card of every detail page (class, course, module, sub-module, codelab):
 * the type of item, its title (editable for coaches) and, on the right, the actions
 * the page projects (assign select, "+ Add new …" button…).
 *
 * Content projection:
 *  - `[headerTop]`: shown above the type label (e.g. a "‹ Back to …" link)
 *  - default slot: the actions on the right
 *  - `[headerBottom]`: full width under the title row
 */
@Component({
  imports: [EditableTitleComponent],
  selector: 'app-detail-header',
  templateUrl: './detail-header.component.html',
})
export class DetailHeaderComponent {
  /** The type of item, e.g. "Class". Shown as the small uppercase label. */
  readonly type = input.required<string>();
  /** Undefined while loading or when loading failed. */
  readonly title = input<string | undefined>(undefined);
  readonly loading = input(false);
  readonly loadError = input(false);
  /** Saves a new name. Without it (or with `canEdit` false) the title is read-only. */
  readonly editName = input<((name: string) => Observable<unknown>) | null>(null);
  readonly canEdit = input(true);
}
