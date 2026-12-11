import { Component, computed, input, signal } from '@angular/core';
import {
  ClassProgressResponse,
  StudentProgressResponse,
} from '@core/dtos/responses/classes/class-progress.response';

@Component({
  imports: [],
  selector: 'app-student-progress-overview',
  styleUrl: './progress-overview.component.css',
  templateUrl: './progress-overview.component.html',
})
export class ProgressOverviewComponent {
  readonly classes = input<ClassProgressResponse[]>([]);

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

  percent(student: StudentProgressResponse): number {
    if (!student.totalCount) return 0; // avoid dividing by 0
    return Math.min(100, (student.doneCount / student.totalCount) * 100);
  }
}
