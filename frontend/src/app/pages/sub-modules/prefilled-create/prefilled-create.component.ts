import { Component, inject, input, numberAttribute, signal, viewChild } from '@angular/core';
import { finalize } from 'rxjs';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { CreateSubModuleRequest } from '@core/dtos/requests/subModules/create-sub-module.request';
import { FormComponent } from '@pages/sub-modules/form/form.component';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { rxResource } from '@angular/core/rxjs-interop';

@Component({
  imports: [FormComponent, FormComponent],
  selector: 'app-sub-module-prefilled-create',
  styleUrl: './prefilled-create.component.css',
  templateUrl: './prefilled-create.component.html',
})
export class PrefilledCreateComponent {
  private readonly _learningModulesService = inject(LearningModulesService);
  private readonly _subModulesService = inject(SubModulesService);
  private readonly form = viewChild.required(FormComponent);
  protected readonly isLoading = signal(false);
  readonly moduleId = input.required({ transform: numberAttribute });
  readonly module = rxResource({
    params: () => this.moduleId(),
    stream: ({ params: id }) => this._learningModulesService.getCurrentLearningModule(id),
  });

  protected create(request: CreateSubModuleRequest) {
    this.isLoading.set(true);
    this._subModulesService
      .createSubModule(request)
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: () => {
          alert('New sub-module created');
          this.form().reset();
        },
        error: (err) => console.error('Create sub-module failed', err),
      });
  }
}
