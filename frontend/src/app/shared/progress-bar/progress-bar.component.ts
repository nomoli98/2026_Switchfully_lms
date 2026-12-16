import { Component, input } from '@angular/core';

/** A Bootstrap progress bar with its percentage next to it. Green when it is complete. */
@Component({
  selector: 'app-progress-bar',
  templateUrl: './progress-bar.component.html',
})
export class ProgressBarComponent {
  readonly percentage = input.required<number>();
  /** Read by screen readers, e.g. "Progress in Java". */
  readonly label = input.required<string>();
}
