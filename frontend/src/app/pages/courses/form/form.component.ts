import { Component, input, linkedSignal, output } from '@angular/core';
import { form, FormField, maxLength, readonly, required } from '@angular/forms/signals';
import { CreateCourseRequest } from '@core/dtos/requests/courses/create-course.request';

const EMPTY_COURSE: CreateCourseRequest = { name: '' };

@Component({
  imports: [FormField],
  selector: 'app-course-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  readonly method = input('Create new course');
  readonly initialValue = input<CreateCourseRequest | null | undefined>(null);
  readonly editable = input(true);
  readonly loading = input(false);
  readonly submitLabel = input('Submit');

  readonly save = output<CreateCourseRequest>();

  protected readonly model = linkedSignal<CreateCourseRequest>(() => {
    this.editable();
    return { ...(this.initialValue() ?? EMPTY_COURSE) };
  });

  protected readonly courseForm = form(this.model, (field) => {
    readonly(field, () => !this.editable());
    required(field.name, { message: 'Name is required' });
    maxLength(field.name, 100, { message: 'Course name is too long' });
  });

  protected onSubmit(event: Event) {
    event.preventDefault();
    if (!this.editable() || this.courseForm().invalid()) return;
    this.save.emit(this.courseForm().value());
  }

  reset() {
    this.model.set({ ...(this.initialValue() ?? EMPTY_COURSE) });
    this.courseForm().reset();
  }
}
