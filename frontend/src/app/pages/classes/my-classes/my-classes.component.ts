import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { CHANGE_CLASS_URL } from '@core/auth/auth';
import { ClassSummaryResponse } from '@core/dtos/responses/classes/class-summary.response';
import { StatusEnum } from '@core/enums/status.enum';
import { ClassesService } from '@core/services/classes/classes.service';
import { ClassOverviewComponent } from '@pages/dashboard/classes-overview/overview.component';

const byStatus = (classes: ClassSummaryResponse[], status: StatusEnum) =>
  classes.filter((schoolClass) => schoolClass.status === status);

@Component({
  imports: [ClassOverviewComponent, RouterLink],
  selector: 'app-my-classes',
  styleUrl: './my-classes.component.css',
  templateUrl: './my-classes.component.html',
})
export class MyClassesComponent {
  private readonly _classesService = inject(ClassesService);
  protected readonly CHANGE_CLASS_URL = CHANGE_CLASS_URL;

  readonly classes = rxResource({
    stream: () => this._classesService.getMyEnrolledClasses(),
  });

  private readonly all = computed(() => (this.classes.hasValue() ? this.classes.value() : []));

  protected readonly active = computed(() => byStatus(this.all(), StatusEnum.ACTIVE));
  protected readonly upcoming = computed(() => byStatus(this.all(), StatusEnum.FUTURE));
  /** Most recent first. */
  protected readonly previous = computed(() => byStatus(this.all(), StatusEnum.PAST).reverse());
}
