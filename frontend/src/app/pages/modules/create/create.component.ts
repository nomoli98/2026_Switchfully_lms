import { Router } from '@angular/router';
import { Component, inject, signal } from '@angular/core';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { CreateLearningModuleRequest } from '@core/dtos/requests/learningModules/create-learning-module.request';
import { finalize } from 'rxjs';
import { FormComponent, LearningModuleFormValue } from '@pages/modules/form/form.component';

@Component({
  imports: [FormComponent],
  selector: 'app-module-create',
  styleUrl: './create.component.css',
  templateUrl: './create.component.html',
})
export class CreateComponent {
  private readonly _router = inject(Router);
  private readonly learningModulesService = inject(LearningModulesService);
  protected readonly isLoading = signal(false);

  protected create({ name, courseId }: LearningModuleFormValue) {
    this.isLoading.set(true);
    this.learningModulesService
      .createLearningModuleInCourse({ name }, courseId)
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: (created) => this._router.navigate(['/modules', created.id, 'details']),
        error: (err) => console.error('Create learning module failed', err),
      });
  }
}
