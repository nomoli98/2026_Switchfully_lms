import { Component, computed, effect, inject, signal } from '@angular/core';
import { ClassSummaryResponse } from '@core/dtos/responses/classes/class-summary.response';
import { CourseSummaryResponse } from '@core/dtos/responses/courses/course-summary.response';
import { ClassProgressResponse } from '@core/dtos/responses/classes/class-progress.response';
import { ClassOverviewComponent } from '@pages/classes/overview/overview.component';
import { CourseOverviewComponent } from '@pages/courses/overview/overview.component';
import { ProgressOverviewComponent } from '@pages/users/progress-overview/progress-overview.component';
import { ClassesService } from '@core/services/classes/classes.service';
import { toSignal } from '@angular/core/rxjs-interop';

type DashboardView = 'active' | 'past';

@Component({
  imports: [ClassOverviewComponent, CourseOverviewComponent, ProgressOverviewComponent],
  selector: 'app-dashboard',
  styleUrl: './dashboard.component.css',
  templateUrl: './dashboard.component.html',
})
export class DashboardComponent {
  private readonly _classesService = inject(ClassesService)

  readonly classes = toSignal(this._classesService.getClassesByCoaches())
  readonly courses = signal<CourseSummaryResponse[]>([]);
  readonly progress = signal<ClassProgressResponse[]>([]);

  readonly view = signal<DashboardView>('active');
  private readonly showActive = computed(() => this.view() === 'active');

  readonly visibleClasses = computed(() =>
    this.classes()?.filter((c) => c.active === this.showActive()),
  );
  readonly visibleCourses = computed(() =>
    this.courses().filter((c) => c.active === this.showActive()),
  );
  readonly visibleProgress = computed(() => {
    const ids = new Set(this.visibleClasses()?.map((c) => c.id));
    return this.progress().filter((p) => ids.has(p.classId));
  });

}
