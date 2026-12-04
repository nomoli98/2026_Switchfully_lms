import { Component, inject, input, signal } from '@angular/core';
import { CreateClassRequest } from '@core/dtos/requests/classes/create-class.request';
import { form, FormField, maxLength, required, validate } from '@angular/forms/signals';
import { ClassesService } from '@core/services/classes/classes.service';
import { Router } from '@angular/router';

@Component({
  imports: [FormField],
  selector: 'app-class-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  protected readonly _classesService = inject(ClassesService);
  isLoading = signal(false);
  private router = inject(Router);

  readonly method = input('Create new Class');

  protected emptyForm = signal<CreateClassRequest>({
    name: '',
    startDate: '',
    endDate: '',
  });

  protected createForm = form(this.emptyForm, (field) => {
    required(field.name, { message: 'Name is required' });
    required(field.startDate, { message: 'Start date is required' });
    required(field.endDate, { message: 'End date is required' });

    maxLength(field.name, 100, { message: 'Class name is too long' });
    validate(field.startDate, ({ value }) => {
      if (!value()) return null;
      const today = new Date().toISOString().slice(0, 10);
      if (value() < today) {
        return {
          kind: 'invalidDate',
          message: 'Start date cannot be before today',
        };
      }
      return null;
    });
    validate(field.endDate, ({ value, valueOf }) => {
      const endDate = value();
      const startDate = valueOf(field.startDate);
      if (new Date(endDate) <= new Date(startDate)) {
        return {
          kind: 'invalidDate',
          message: 'End date cannot be before or the same as start date',
        };
      }
      return null;
    });
  });

  onSubmit(event: Event) {
    event.preventDefault();
    if (this.createForm().invalid()) return;

    this.isLoading.set(true);

    this._classesService.createClass(this.createForm().value()).subscribe({
      next: (created) => {
        alert('New class created');
        this.resetForm();
        this.isLoading.set(false);
        this.router.navigate(['/course', created.id]);
      },
      error: (err) => {
        console.error('Create class failed', err);
        this.isLoading.set(false);
      },
    });
  }

  resetForm() {
    this.emptyForm.set({
      name: '',
      startDate: '',
      endDate: '',
    });
    this.createForm().reset();
  }
}
