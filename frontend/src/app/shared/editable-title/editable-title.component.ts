import { Component, effect, ElementRef, input, signal, viewChild } from '@angular/core';
import { Observable } from 'rxjs';

@Component({
  selector: 'app-editable-title',
  templateUrl: './editable-title.component.html',
})
export class EditableTitleComponent {
  /** The title to display. */
  readonly title = input.required<string>();
  /** Called with the new name when the tick is clicked; should return the PATCH call. */
  readonly editName = input.required<(name: string) => Observable<unknown>>();
  readonly maxLength = input<number>(100);

  protected readonly current = signal('');
  protected readonly draft = signal('');
  protected readonly editing = signal(false);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);

  private readonly inputEl = viewChild<ElementRef<HTMLInputElement>>('titleInput');

  constructor() {
    // Keep in sync with the parent's value
    effect(() => this.current.set(this.title()));
    // Focus the input as soon as it appears
    effect(() => this.inputEl()?.nativeElement.focus());
  }

  startEdit(): void {
    this.draft.set(this.current());
    this.error.set(null);
    this.editing.set(true);
  }

  cancel(): void {
    if (this.saving()) return;
    this.editing.set(false);
    this.error.set(null);
  }

  confirm(): void {
    const name = this.draft().trim();
    if (!name) {
      this.error.set('Name is required.');
      return;
    }
    if (name === this.current()) {
      this.editing.set(false);
      return;
    }

    this.saving.set(true);
    this.error.set(null);
    this.editName()(name).subscribe({
      next: () => {
        this.current.set(name);
        this.editing.set(false);
        this.saving.set(false);
      },
      error: () => {
        this.error.set('Could not save the name. Please try again.');
        this.saving.set(false);
      },
    });
  }
}
