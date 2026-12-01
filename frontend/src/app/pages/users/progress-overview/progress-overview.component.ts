import { Component, signal } from '@angular/core';

@Component({
  imports: [],
  selector: 'app-progress-overview',
  styleUrl: './progress-overview.component.css',
  templateUrl: './progress-overview.component.html',
})
export class ProgressOverviewComponent {
  protected students = signal([
    {
      name: 'Bob',
      progess: 10,
    },
    {
      name: 'Helen',
      progess: 50,
    },
  ]);
}
