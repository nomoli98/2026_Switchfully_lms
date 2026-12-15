import { Component, computed, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  ClassProgressResponse,
  StudentProgressResponse,
} from '@core/dtos/responses/classes/class-progress.response';
import {
  ProgressAveragesByStudentResponse
} from '@core/dtos/responses/codelabProgresses/progress-averages-by-student.responses';
import {
  ProgressAveragesByClassResponse
} from '@core/dtos/responses/codelabProgresses/progress-averages-by-class.responses';

@Component({
  imports: [RouterLink],
  selector: 'app-student-progress-overview',
  styleUrl: './progress-overview.component.css',
  templateUrl: './progress-overview.component.html',
})
export class ProgressOverviewComponent {
  readonly classes = input<ProgressAveragesByClassResponse[]>([]);

  percent(student: ProgressAveragesByStudentResponse): number {
    return Math.min(100, Math.max(0, student.percentage));
  }
  private readonly selectedClassId = signal<number | null>(null);

  readonly selectedClass = computed(() => {
    const classes = this.classes();
    return classes.find((c) => c.classId === this.selectedClassId()) ?? classes[0] ?? null;
  });

  selectClass(event: Event): void {
    this.selectedClassId.set(Number((event.target as HTMLSelectElement).value));
  }

  initials(name: string): string {
    return name
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((part) => part[0].toUpperCase())
      .join('');
  }
}
