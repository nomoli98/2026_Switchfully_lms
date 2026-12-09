import { Component, effect, ElementRef, input, output, viewChild } from '@angular/core';

let nextId = 0;

/**
 * "Are you sure?" dialog, styled with Bootstrap's modal classes (no Bootstrap JS needed).
 *
 * The parent decides when it is open. Cancel, Escape and a click on the backdrop emit
 * `cancelled`; the confirm button emits `confirmed`. While `busy` is true the dialog
 * cannot be closed and the confirm button shows a spinner.
 */
@Component({
  selector: 'app-confirm-dialog',
  templateUrl: './confirm-dialog.component.html',
  host: {
    '(document:keydown.escape)': 'cancel()',
  },
})
export class ConfirmDialogComponent {
  readonly open = input(false);
  readonly title = input('Are you sure?');
  readonly message = input('');
  /** Optional second line, e.g. what happens to the item afterwards. */
  readonly hint = input<string | null>(null);
  readonly confirmLabel = input('Remove');
  readonly cancelLabel = input('Cancel');
  readonly busy = input(false);
  /** Error to show inside the dialog, e.g. when the removal failed. */
  readonly error = input<string | null>(null);

  readonly confirmed = output<void>();
  readonly cancelled = output<void>();

  protected readonly titleId = `confirm-dialog-${nextId++}-title`;
  protected readonly messageId = `${this.titleId}-message`;

  private readonly cancelButton = viewChild<ElementRef<HTMLButtonElement>>('cancelButton');

  constructor() {
    // Put the focus on the safe choice as soon as the dialog opens.
    effect(() => {
      if (this.open()) this.cancelButton()?.nativeElement.focus();
    });
  }

  protected confirm(): void {
    if (this.busy()) return;
    this.confirmed.emit();
  }

  cancel(): void {
    if (!this.open() || this.busy()) return;
    this.cancelled.emit();
  }
}
