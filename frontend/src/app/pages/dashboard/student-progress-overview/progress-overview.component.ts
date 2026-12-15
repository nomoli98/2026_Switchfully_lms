import { Component, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ProgressAveragesByStudentResponse } from '@core/dtos/responses/codelabProgresses/progress-averages-by-student.responses';
import { ProgressAveragesByClassResponse } from '@core/dtos/responses/codelabProgresses/progress-averages-by-class.responses';
// CHANGED: new imports
import { CommentNotificationResponse } from '@core/dtos/responses/codelabComments/comment-notification.response';
import { CommentNotificationsService } from '@core/services/commentNotifications/comment-notifications.service';
import { NewCommentsPillComponent } from '@shared/new-comments-pill/new-comments-pill.component';

@Component({
  // CHANGED: added NewCommentsPillComponent
  imports: [RouterLink, NewCommentsPillComponent],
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

  // CHANGED: new, the unread threads of a student in the selected class
  private readonly _notifications = inject(CommentNotificationsService).notifications;

  protected newCommentsOf(studentId: number): CommentNotificationResponse[] {
    const classId = this.selectedClass()?.classId;
    return this._notifications().filter(
      (notification) => notification.studentId === studentId && notification.classId === classId,
    );
  }

  // CHANGED: new, unread comments per class id. Only counts students who have a card in that class.
  protected readonly newPerClass = computed(() => {
    const counts = new Map<number, number>();
    for (const { classId, students } of this.classes()) {
      const studentIds = new Set(students.map((student) => student.studentId));
      const count = this._notifications()
        .filter((n) => n.classId === classId && studentIds.has(n.studentId))
        .reduce((total, n) => total + n.unreadCount, 0);
      if (count) counts.set(classId, count);
    }
    return counts;
  });

  // CHANGED: new, the total for the classes that are not selected
  protected readonly newInOtherClasses = computed(() => {
    const selectedId = this.selectedClass()?.classId;
    return [...this.newPerClass()]
      .filter(([classId]) => classId !== selectedId)
      .reduce((total, [, count]) => total + count, 0);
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
