import { Router } from '@angular/router';
import { Component, inject, input, numberAttribute, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { finalize, map } from 'rxjs';
import { CoursesService } from '@core/services/courses/courses.service';
import { ClassesService } from '@core/services/classes/classes.service';
import { CreateCourseRequest } from '@core/dtos/requests/courses/create-course.request';
import { FormComponent } from '@pages/courses/form/form.component';

@Component({
  imports: [FormComponent],
  selector: 'app-course-prefilled-create',
  styleUrl: './prefilled-create.component.css',
  templateUrl: './prefilled-create.component.html',
})
export class PrefilledCreateComponent {
  private readonly _router = inject(Router);
  private readonly _classesService = inject(ClassesService);
  private readonly _coursesService = inject(CoursesService);
  protected readonly isLoading = signal(false);
  readonly classId = input.required({ transform: numberAttribute });
  readonly schoolClass = rxResource({
    params: () => this.classId(),
    stream: ({ params: id }) =>
      this._classesService
        .getClassesByCoaches()
        .pipe(map((classes) => classes.find((c) => c.id === id) ?? null)),
  });

  protected create(request: CreateCourseRequest) {
    this.isLoading.set(true);
    this._coursesService
      .createCourse(request)
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: (created) => this._router.navigate(['/courses', created.id, 'details']),
        error: (err) => console.error('Create course failed', err),
      });
  }
}
