import { Router } from '@angular/router';
import { Component, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { CreateSubModuleRequest } from '@core/dtos/requests/subModules/create-sub-module.request';
import { FormComponent } from '@pages/sub-modules/form/form.component';

@Component({
  imports: [FormComponent, FormComponent],
  selector: 'app-sub-module-create',
  styleUrl: './create.component.css',
  templateUrl: './create.component.html',
})
export class CreateComponent {
  private readonly _router = inject(Router);
  private readonly subModuleService = inject(SubModulesService);
  protected readonly isLoading = signal(false);

  protected create(request: CreateSubModuleRequest) {
    this.isLoading.set(true);
    this.subModuleService
      .createSubModule(request)
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: (created) => this._router.navigate(['/sub-modules', created.id, 'details']),
        error: (err) => console.error('Create sub-module failed', err),
      });
  }
}
