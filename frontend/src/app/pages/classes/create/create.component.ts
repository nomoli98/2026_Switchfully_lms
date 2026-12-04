import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';
import { FormComponent } from '@pages/classes/form/form.component';
import { ClassesService } from '@core/services/classes/classes.service';
import { CreateClassRequest } from '@core/dtos/requests/classes/create-class.request';

@Component({
  imports: [FormComponent],
  selector: 'app-class-create',
  styleUrl: './create.component.css',
  templateUrl: './create.component.html',
})
export class CreateComponent {
  private readonly classesService = inject(ClassesService);
  private readonly router = inject(Router);
  protected readonly isLoading = signal(false);

  protected create(request: CreateClassRequest) {
    this.isLoading.set(true);
    this.classesService
      .createClass(request)
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: (created) => {
          alert('New class created');
          this.router.navigate(['/course', created.id]);
        },
        error: (err) => console.error('Create class failed', err),
      });
  }
}
