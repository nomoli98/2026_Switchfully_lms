import { Component, inject, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { switchMap } from 'rxjs';
import { CoursesService } from '@core/services/courses/courses.service';

@Component({
  imports: [],
  selector: 'app-course-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  private readonly _coursesService = inject(CoursesService);

  readonly classId = input.required<number>();

  readonly courses = toSignal(
    toObservable(this.classId).pipe(
      switchMap((classId) => this._coursesService.getCoursesByClass(classId)),
    ),
  );
}
