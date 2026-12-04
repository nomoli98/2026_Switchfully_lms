import { Component, inject, input, signal } from '@angular/core';
import { form, FormField, maxLength, required } from '@angular/forms/signals';
import { CoursesService } from '@core/services/courses/courses.service';
import {CreateCourseRequest} from '@core/dtos/requests/courses/create-course.request';

@Component({
  imports: [FormField],
  selector: 'app-course-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  protected readonly _coursesService = inject(CoursesService);

  protected method = input('Create new course');
  protected isLoading = signal(false);

  protected readonly emptyForm = signal<CreateCourseRequest>({ name: '' });

  protected readonly createForm = form(this.emptyForm, (field) => {
    required(field.name, { message: 'Name is required' });
    maxLength(field.name, 100, { message: 'Course name is too long' });
  });

  protected onSubmit(event: Event) {
    event.preventDefault();
    if (this.createForm().invalid()) return;

    this.isLoading.set(true);

    this._coursesService.createCourse(this.createForm().value()).subscribe({
      next: (created) => {
        alert('New course created');
        this.resetForm();
        this.isLoading.set(false);
      },
      error: (err) => {
        console.error('Create course failed', err);
        this.isLoading.set(false);
      },
    });
  }

  resetForm() {
    this.emptyForm.set({
      name: ''
    });
    this.createForm().reset();
  }
}
