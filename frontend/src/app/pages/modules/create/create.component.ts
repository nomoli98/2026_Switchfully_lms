import { Component, inject, signal, viewChild } from '@angular/core';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { CreateLearningModuleRequest } from '@core/dtos/requests/learningModules/create-learning-module.request';
import { finalize } from 'rxjs';
import { FormComponent } from '@pages/modules/form/form.component';

@Component({
  imports: [FormComponent],
  selector: 'app-module-create',
  styleUrl: './create.component.css',
  templateUrl: './create.component.html',
})
export class CreateComponent {
  private readonly learningModulesService = inject(LearningModulesService);
  private readonly form = viewChild.required(FormComponent);
  protected readonly isLoading = signal(false);

  protected create(request: CreateLearningModuleRequest) {
    this.isLoading.set(true);
    this.learningModulesService
      .createLearningModule(request)
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: () => {
          alert('New learning module created');
          this.form().reset();
        },
        error: (err) => console.error('Create learning module failed', err),
      });
  }
}
