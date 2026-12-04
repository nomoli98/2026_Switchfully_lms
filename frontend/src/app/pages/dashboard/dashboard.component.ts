import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { CourseSummaryResponse } from '@core/dtos/responses/courses/course-summary.response';
import { ClassProgressResponse } from '@core/dtos/responses/classes/class-progress.response';
import { ClassOverviewComponent } from '@pages/classes/overview/overview.component';
import { CourseOverviewComponent } from '@pages/courses/overview/overview.component';
import { ProgressOverviewComponent } from '@pages/users/progress-overview/progress-overview.component';
import { ClassesService } from '@core/services/classes/classes.service';
import { StatusEnum } from '@core/enums/status.enum';

@Component({
  imports: [ClassOverviewComponent, CourseOverviewComponent, ProgressOverviewComponent],
  selector: 'app-dashboard',
  styleUrl: './dashboard.component.css',
  templateUrl: './dashboard.component.html',
})
export class DashboardComponent {
  private readonly _classesService = inject(ClassesService);

  protected readonly StatusEnum = StatusEnum;

  readonly classes = toSignal(this._classesService.getClassesByCoaches(), { initialValue: [] });
  readonly courses = signal<CourseSummaryResponse[]>([]);
  readonly progress = signal<ClassProgressResponse[]>([]);

  readonly view = signal<StatusEnum>(StatusEnum.ACTIVE);

  private readonly labels: Record<StatusEnum, string> = {
    [StatusEnum.ACTIVE]: 'active',
    [StatusEnum.PAST]: 'past',
    [StatusEnum.FUTURE]: 'upcoming',
  };
  readonly label = computed(() => this.labels[this.view()]);

  readonly visibleClasses = computed(() => this.classes().filter((c) => c.status === this.view()));

  readonly visibleCourses = computed(() =>
    this.courses().filter((c) => c.active === (this.view() === StatusEnum.ACTIVE)),
  );

  readonly visibleProgress = computed(() => {
    const ids = new Set(this.visibleClasses().map((c) => c.id));
    return this.progress().filter((p) => ids.has(p.classId));
  });
}
