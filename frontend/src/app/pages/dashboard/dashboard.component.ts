import { Component, computed, inject, signal } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { catchError, of } from 'rxjs';
import { ClassProgressResponse } from '@core/dtos/responses/classes/class-progress.response';
import { ClassOverviewComponent } from '@pages/dashboard/classes-overview/overview.component';
import { ProgressOverviewComponent } from '@pages/dashboard/student-progress-overview/progress-overview.component';
import { ClassesService } from '@core/services/classes/classes.service';
import { StatusEnum } from '@core/enums/status.enum';
import { CreateMenuComponent } from '@shared/create-menu/create-menu.component';
import { CodelabProgressesService } from '@core/services/codelabProgresses/codelab-progresses.service';

@Component({
  imports: [ClassOverviewComponent, ProgressOverviewComponent, CreateMenuComponent],
  selector: 'app-dashboard',
  styleUrl: './dashboard.component.css',
  templateUrl: './dashboard.component.html',
})
export class DashboardComponent {
  private readonly _classesService = inject(ClassesService);
  private readonly _progressService = inject(CodelabProgressesService);

  readonly classProgress = rxResource({
    stream: () => this._progressService.getProgressAveragesOfMyClasses(),
  });

  protected readonly StatusEnum = StatusEnum;

  readonly classes = toSignal(
    this._classesService.getClassesByCoaches().pipe(catchError(() => of([]))),
    { initialValue: [] },
  );
  readonly progress = signal<ClassProgressResponse[]>([]);

  readonly view = signal<StatusEnum>(StatusEnum.ACTIVE);

  private readonly labels: Record<StatusEnum, string> = {
    [StatusEnum.ACTIVE]: 'active',
    [StatusEnum.PAST]: 'previous',
    [StatusEnum.FUTURE]: 'upcoming',
  };
  readonly label = computed(() => this.labels[this.view()]);

  readonly visibleClasses = computed(() => this.classes().filter((c) => c.status === this.view()));

  readonly visibleProgress = computed(() => {
    const ids = new Set(this.visibleClasses().map((c) => c.id));
    return this.progress().filter((p) => ids.has(p.classId));
  });
}
