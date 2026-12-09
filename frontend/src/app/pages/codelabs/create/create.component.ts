import { Router } from '@angular/router';
import { Component, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { CreateCodelabRequest } from '@core/dtos/requests/codelabs/create-codelab.request';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { FormComponent } from '@pages/codelabs/form/form.component';

@Component({
  imports: [FormComponent],
  selector: 'app-codelab-create',
  styleUrl: './create.component.css',
  templateUrl: './create.component.html',
})
export class CreateComponent {
  private readonly _router = inject(Router);
  private readonly _codelabsService = inject(CodelabsService);
  protected readonly isLoading = signal(false);

  protected create(request: CreateCodelabRequest) {
    this.isLoading.set(true);
    this._codelabsService
      .createCodelab(request)
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: (created) => this._router.navigate(['/codelabs', created.id, 'details']),
        error: (err) => console.error('Create codelab failed', err),
      });
  }
}
