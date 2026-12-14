import { Component, input, output, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { toSignal } from '@angular/core/rxjs-interop';
import { finalize, map, Observable } from 'rxjs';
import { MagicSelectComponent, SelectOption } from '@shared/magic-select/magic-select.component';

/**
 * "Assign existing …" multi-select + Assign button, as on the class page.
 *
 * The parent gives the options and an `assign` function that saves the chosen ids.
 * After a successful save the selection is cleared and `assigned` is emitted so the
 * parent can reload its listing and its options.
 *
 * Generic over the id type: numbers for courses, modules… (the default), Keycloak ids
 * (strings) for coaches. Angular infers T from the bound `options` and `assign`.
 * Options with `disabled: true` are shown greyed out and cannot be picked.
 */
@Component({
  imports: [MagicSelectComponent, ReactiveFormsModule],
  selector: 'app-assign-select',
  templateUrl: './assign-select.component.html',
  styleUrl: './assign-select.component.css',
})
export class AssignSelectComponent<T extends string | number = number> {
  readonly options = input.required<SelectOption<T>[]>();
  readonly loading = input(false);
  readonly loadError = input(false);
  /** E.g. "Assign existing courses". */
  readonly placeholder = input.required<string>();
  /** Shown in the list when every item is already assigned. */
  readonly allAssignedText = input('Everything is already assigned');
  /** Plural noun used in messages, e.g. "courses". */
  readonly itemsLabel = input('items');
  readonly assign = input.required<(ids: T[]) => Observable<unknown>>();

  /** Emits after a successful save. */
  readonly assigned = output<void>();

  /** Multiple mode → T[]. An empty array shows the placeholder. */
  protected readonly selection = new FormControl<T[]>([], { nonNullable: true });

  protected readonly selectedCount = toSignal(
    this.selection.valueChanges.pipe(map((ids) => ids.length)),
    { initialValue: 0 },
  );

  protected readonly isAssigning = signal(false);
  protected readonly error = signal<string | null>(null);

  protected emptyText(): string {
    if (this.loading()) return `Loading ${this.itemsLabel()}…`;
    if (this.loadError()) return `The ${this.itemsLabel()} could not be loaded`;
    return this.allAssignedText();
  }

  protected submit(): void {
    const ids = this.selection.value;
    if (ids.length === 0 || this.isAssigning()) return;

    this.isAssigning.set(true);
    this.error.set(null);

    this.assign()(ids)
      .pipe(finalize(() => this.isAssigning.set(false)))
      .subscribe({
        next: () => {
          this.selection.reset([]);
          this.assigned.emit();
        },
        error: (err: HttpErrorResponse) => {
          // The backend saves all or nothing, so the selection can be retried as is.
          this.error.set(
            err?.status === 409
              ? `One of these ${this.itemsLabel()} is already assigned. Refresh and try again.`
              : `The ${this.itemsLabel()} could not be assigned. Please try again.`,
          );
        },
      });
  }
}
