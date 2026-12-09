import { Component, inject, signal, viewChild } from '@angular/core';
import { FormComponent } from '@pages/sub-modules/form/form.component';
import { finalize } from 'rxjs';
import { CreateCodelabRequest } from '@core/dtos/requests/codelabs/create-codelab.request';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { FormComponent } from '@pages/codelabs/form/form.component';

@Component({
  imports: [FormComponent, FormComponent],
  selector: 'app-codelab-create',
  styleUrl: './create.component.css',
  templateUrl: './create.component.html',
})
export class CreateComponent {
  private readonly _codelabsService = inject(CodelabsService);
  private readonly form = viewChild.required(FormComponent);
  protected readonly isLoading = signal(false);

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
