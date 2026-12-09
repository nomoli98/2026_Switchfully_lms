import { Component, inject, input, numberAttribute, signal, viewChild } from '@angular/core';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { rxResource } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { CreateCodelabRequest } from '@core/dtos/requests/codelabs/create-codelab.request';
import { FormComponent } from '@pages/codelabs/form/form.component';

@Component({
  imports: [FormComponent, FormComponent],
  selector: 'app-codelab-prefilled-create',
  styleUrl: './prefilled-create.component.css',
  templateUrl: './prefilled-create.component.html',
})
export class PrefilledCreateComponent {
  private readonly _subModulesService = inject(SubModulesService);
  private readonly _codelabsService = inject(CodelabsService);
  private readonly form = viewChild.required(FormComponent);
  protected readonly isLoading = signal(false);
  readonly subModuleId = input.required({ transform: numberAttribute });
  readonly subModule = rxResource({
    params: () => this.subModuleId(),
    stream: ({ params: id }) => this._subModulesService.getCurrentSubModule(id),
  });

  protected create(request: CreateCodelabRequest) {
    this.isLoading.set(true);
    this._codelabsService
      .createCodelab(request)
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: () => {
          alert('New codelab created');
          this.form().reset();
        },
        error: (err) => console.error('Create codelab failed', err),
      });
  }
}
