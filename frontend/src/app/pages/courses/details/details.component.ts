import { Component, computed, inject, input, numberAttribute, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { tap } from 'rxjs';
import Keycloak from 'keycloak-js';
import { EditableTitleComponent } from '@shared/editable-title/editable-title.component';
import { CoursesService } from '@core/services/courses/courses.service';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { LearningModuleSummaryResponse } from '@core/dtos/responses/learningModules/learning-module-summary.response';
import { hasAnyRole, Role } from '@core/auth/auth';
import { ListingComponent } from '@pages/modules/listing/listing.component';
import { AssignComponent } from '@pages/modules/assign/assign.component';

@Component({
  imports: [EditableTitleComponent, ListingComponent, AssignComponent],
  selector: 'app-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _coursesService = inject(CoursesService);
  private readonly _learningModulesService = inject(LearningModulesService);
  private readonly _keycloak = inject(Keycloak);

  readonly courseId = input.required({ transform: numberAttribute });

  protected readonly isCoach = hasAnyRole(this._keycloak, [Role.Coach]);

  readonly course = rxResource({
    params: () => this.courseId(),
    stream: ({ params: id }) => this._coursesService.getCurrentCourse(id),
  });

  readonly courseModules = rxResource({
    params: () => this.courseId(),
    stream: ({ params: id }) => this._learningModulesService.getLearningModulesByCourse(id),
  });

  protected readonly listedModules = computed<LearningModuleSummaryResponse[] | undefined>(() =>
    this.courseModules.hasValue() ? this.courseModules.value() : undefined,
  );
  protected readonly assignedModuleIds = computed(() =>
    (this.listedModules() ?? []).map((module) => module.id),
  );

  protected readonly assigning = signal(false);
  protected readonly removeError = signal<string | null>(null);

  readonly editName = (updatedName: string) =>
    this._coursesService
      .updateCourseName(this.courseId(), { name: updatedName })
      .pipe(tap((response) => this.course.value.set(response)));

  protected openAssignPanel(): void {
    this.assigning.set(true);
  }

  protected onAssigned(modules: LearningModuleSummaryResponse[]): void {
    this.courseModules.value.set(modules);
    this.assigning.set(false);
  }

  protected removeModule(moduleId: number): void {
    this.removeError.set(null);
    this._learningModulesService.removeModuleFromCourse(this.courseId(), moduleId).subscribe({
      next: () => this.courseModules.reload(),
      error: () => this.removeError.set('Could not remove the module. Please try again.'),
    });
  }
}
