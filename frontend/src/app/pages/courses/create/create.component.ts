import { Router } from '@angular/router';
import { Component, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { FormComponent } from '@pages/courses/form/form.component';
import { CoursesService } from '@core/services/courses/courses.service';
import { CreateCourseRequest } from '@core/dtos/requests/courses/create-course.request';

@Component({
  imports: [FormComponent],
  selector: 'app-course-create',
  styleUrl: './create.component.css',
  templateUrl: './create.component.html',
})
export class CreateComponent {
  private readonly _router = inject(Router);
  private readonly coursesService = inject(CoursesService);
  protected readonly isLoading = signal(false);

  protected create(request: CreateCourseRequest) {
    this.isLoading.set(true);
    this.coursesService
      .createCourse(request)
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: (created) => this._router.navigate(['/courses', created.id, 'details']),
        error: (err) => console.error('Create course failed', err),
      });
  }
}
