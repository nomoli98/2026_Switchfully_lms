import { Component, inject, input, linkedSignal, output } from '@angular/core';
import { form, FormField, maxLength, readonly, required } from '@angular/forms/signals';
import { toSignal } from '@angular/core/rxjs-interop';
import { CreateCourseRequest } from '@core/dtos/requests/courses/create-course.request';
import { ClassesService } from '@core/services/classes/classes.service';

type SelectableClass = { id: number; name: string };
type CourseFormModel = { name: string; classId: string };
const EMPTY_COURSE: CourseFormModel = { name: '', classId: '' };

function toFormModel(value: CreateCourseRequest | null | undefined): CourseFormModel {
  return value
    ? { name: value.name, classId: value.classId != null ? String(value.classId) : '' }
    : { ...EMPTY_COURSE };
}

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
  readonly editableClass = input<boolean>(true);
  readonly selectedClass = input<SelectableClass>();
  readonly submitLabel = input('Submit');
  private readonly _classesService = inject(ClassesService);

  readonly save = output<CreateCourseRequest>();

  readonly classes = toSignal(this._classesService.getClassesByCoaches());

  protected readonly model = linkedSignal<CourseFormModel>(() => {
    this.editable();
    return this.defaultModel();
  });

  protected readonly courseForm = form(this.model, (field) => {
    readonly(field, () => !this.editable());
    readonly(field.classId, () => !this.editableClass());
    required(field.name, { message: 'Name is required' });
    maxLength(field.name, 100, { message: 'Course name is too long' });
  });

  protected onSubmit(event: Event) {
    event.preventDefault();
    if (!this.editable() || this.courseForm().invalid()) return;
    const { name, classId } = this.courseForm().value();
    const selected = this.selectedClass();
    if (!this.editableClass() && selected) {
      this.save.emit({ name, classId: Number(selected.id) });
    } else {
      this.save.emit({ name, classId: classId ? Number(classId) : null });
    }
  }

  reset() {
    this.model.set(this.defaultModel());
    this.courseForm().reset();
  }

  private defaultModel(): CourseFormModel {
    const model = toFormModel(this.initialValue());
    const selected = this.selectedClass();
    return selected ? { ...model, classId: String(selected.id) } : model;
  }
}
