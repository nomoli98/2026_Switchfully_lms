import { Component, computed, inject, input, output, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import {
  CurrentClassProgressResponse,
  ProgressState,
} from '@core/dtos/responses/studentProfiles/student-profile.response';
import { ProgressBarComponent } from '@shared/progress-bar/progress-bar.component';
import { CodelabStatusesComponent } from '../codelab-statuses/codelab-statuses.component';
import { RouterLink } from '@angular/router';
// CHANGED: new imports
import { CommentNotificationsService } from '@core/services/commentNotifications/comment-notifications.service';
import { NewCommentsPillComponent } from '@shared/new-comments-pill/new-comments-pill.component';

/** The courses of the current class. Each one unfolds: course → modules → sub modules → codelabs. */
@Component({
  // CHANGED: added NewCommentsPillComponent
  imports: [
    DatePipe,
    ProgressBarComponent,
    CodelabStatusesComponent,
    RouterLink,
    NewCommentsPillComponent,
  ],
  selector: 'app-course-progress',
  styleUrl: './course-progress.component.css',
  templateUrl: './course-progress.component.html',
})
export class CourseProgressComponent {
  readonly studentId = input.required<number>();
  readonly progress = input.required<CurrentClassProgressResponse>();
  /** True on the student's own profile: they can change the status of their codelabs. */
  readonly own = input(false);
  /** Emitted after statuses were saved, so the averages can be reloaded. */
  readonly changed = output<void>();

  /** A module can be in two courses, so the keys contain the whole path, e.g. "3/12/40". */
  private readonly _open = signal<ReadonlySet<string>>(new Set());

  protected readonly courses = computed(() => {
    const { courses, modules, subModules } = this.progress();
    return courses.map((course) => ({
      ...course,
      key: `${course.id}`,
      modules: modules
        .filter((module) => module.courseId === course.id)
        .map((module) => ({
          ...module,
          key: `${course.id}/${module.id}`,
          subModules: subModules
            .filter((subModule) => subModule.moduleId === module.id)
            .map((subModule) => ({
              ...subModule,
              key: `${course.id}/${module.id}/${subModule.id}`,
            })),
        })),
    }));
  });

  // CHANGED: new, the unread threads of this student in this class
  private readonly _allNotifications = inject(CommentNotificationsService).notifications;
  private readonly _notifications = computed(() =>
    this._allNotifications().filter(
      (notification) => notification.enrollmentId === this.progress().enrollmentId,
    ),
  );

  // CHANGED: new, the unread threads on the codelabs of these sub modules
  protected newCommentsIn(subModules: { id: number }[]) {
    const ids = new Set<number | null>(subModules.map((subModule) => subModule.id));
    return this._notifications().filter((notification) => ids.has(notification.subModuleId));
  }

  // CHANGED: new, the same for a whole course
  protected newCommentsInCourse(modules: { subModules: { id: number }[] }[]) {
    return this.newCommentsIn(modules.flatMap((module) => module.subModules));
  }

  protected readonly states: Record<ProgressState, { label: string; badge: string }> = {
    NOT_STARTED: { label: 'Not started', badge: 'text-bg-light border' },
    IN_PROGRESS: { label: 'In progress', badge: 'text-bg-primary' },
    DONE: { label: 'Done', badge: 'text-bg-success' },
  };

  protected isOpen(key: string): boolean {
    return this._open().has(key);
  }

  protected toggle(key: string): void {
    this._open.update((open) => {
      const next = new Set(open);
      if (!next.delete(key)) next.add(key);
      return next;
    });
  }
}
