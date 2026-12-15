import { Component, inject, input, linkedSignal, output } from '@angular/core';
import { form, FormField, maxLength, readonly, required } from '@angular/forms/signals';
import { CourseResponse } from '@core/dtos/responses/courses/course.response';
import { CoursesService } from '@core/services/courses/courses.service';
import { toSignal } from '@angular/core/rxjs-interop';

export type LearningModuleFormValue = { name: string; courseId: number };

type LearningModuleFormModel = { name: string; courseId: string };
const EMPTY_LEARNING_MODULE: LearningModuleFormModel = { name: '', courseId: '' };
function toFormModel(value: LearningModuleFormValue | null | undefined): LearningModuleFormModel {
  return value
    ? { name: value.name, courseId: String(value.courseId) }
    : { ...EMPTY_LEARNING_MODULE };
}
@Component({
  imports: [FormField],
  selector: 'app-module-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  readonly method = input('Create new module');
  readonly initialValue = input<LearningModuleFormValue | null | undefined>(null);
  readonly editable = input(true);
  readonly loading = input(false);
  readonly editableCourse = input<boolean>(true);
  readonly selectedCourse = input<CourseResponse>();
  readonly submitLabel = input('Submit');

  private readonly _coursesService = inject(CoursesService);
  readonly save = output<LearningModuleFormValue>();
  readonly courses = toSignal(this._coursesService.getAllCourses());

  protected readonly model = linkedSignal<LearningModuleFormModel>(() => {
    this.editable();
    return this.defaultModel();
  });

  protected readonly learningModuleForm = form(this.model, (field) => {
    readonly(field, () => !this.editable());
    readonly(field.courseId, () => !this.editableCourse());
    required(field.name, { message: 'Name is required' });
    maxLength(field.name, 100, { message: 'Learning module name is too long' });
    required(field.courseId, { message: 'You need to select an option' });
  });

  protected onSubmit(event: Event) {
    event.preventDefault();
    if (!this.editable() || this.learningModuleForm().invalid()) return;
    const { name, courseId } = this.learningModuleForm().value();
    const selectedCourse = this.selectedCourse();
    if (!this.editableCourse() && selectedCourse) {
      this.save.emit({ name, courseId: selectedCourse.id });
    } else {
      this.save.emit({ name, courseId: Number(courseId) });
    }
  }

  reset() {
    this.model.set(this.defaultModel());
    this.learningModuleForm().reset();
  }

  private defaultModel(): LearningModuleFormModel {
    const model = toFormModel(this.initialValue());
    const selectedCourse = this.selectedCourse();
    return selectedCourse ? { ...model, courseId: String(selectedCourse.id) } : model;
  }
}
