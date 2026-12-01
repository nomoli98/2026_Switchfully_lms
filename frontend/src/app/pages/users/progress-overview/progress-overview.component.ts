import { Component, signal } from '@angular/core';

@Component({
  imports: [],
  selector: 'app-progress-overview',
  styleUrl: './progress-overview.component.css',
  templateUrl: './progress-overview.component.html',
})
export class ProgressOverviewComponent {
  students = signal([
    { name: 'Alice', current: 1, max: 4 },
    { name: 'Bob', current: 4, max: 7 },
  ]);

  percent(s: { name: string; current: number; max: number }): number {
    if (!s.max) return 0; // avoid dividing by 0
    return Math.min(100, (s.current / s.max) * 100);
  }
}
