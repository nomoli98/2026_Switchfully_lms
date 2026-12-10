import { Component, computed, inject, input, numberAttribute, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { finalize, map, switchMap } from 'rxjs';
import { CoursesService } from '@core/services/courses/courses.service';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { CreateLearningModuleRequest } from '@core/dtos/requests/learningModules/create-learning-module.request';
import { FormComponent } from '@pages/modules/form/form.component';

/** "+ Add new module" from a course page: creates the module, then assigns it to that course. */
@Component({
  imports: [FormComponent],
  selector: 'app-module-prefilled-create',
  templateUrl: './prefilled-create.component.html',
})
export class PrefilledCreateComponent {
  private readonly _router = inject(Router);
  private readonly _coursesService = inject(CoursesService);
  private readonly _learningModulesService = inject(LearningModulesService);

  readonly courseId = input.required({ transform: numberAttribute });

  readonly course = rxResource({
    params: () => this.courseId(),
    stream: ({ params: id }) => this._coursesService.getCurrentCourse(id),
  });

  protected readonly title = computed(() =>
    this.course.hasValue()
      ? `Create new module in ${this.course.value().name}`
      : 'Create new module',
  );

  protected readonly isLoading = signal(false);

  protected create(request: CreateLearningModuleRequest): void {
    this.isLoading.set(true);
    this._learningModulesService
      .createLearningModule(request)
      .pipe(
        switchMap((module) =>
          this._learningModulesService
            .assignModulesToCourse(this.courseId(), [module.id])
            .pipe(map(() => module)),
        ),
        finalize(() => this.isLoading.set(false)),
      )
      .subscribe({
        next: (created) => this._router.navigate(['/modules', created.id, 'details']),
        error: (err) => console.error('Create learning module failed', err),
      });
  }
}
