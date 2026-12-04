import { Component, inject, input } from '@angular/core';
import { CoursesService } from '@core/services/courses/courses.service';
import { toSignal } from '@angular/core/rxjs-interop';
import { Observable } from 'rxjs';

@Component({
  imports: [],
  selector: 'app-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  protected readonly _coursesService = inject(CoursesService);
  classId = input.required<number>();
  readonly courses = toSignal(this._coursesService.getCoursesByClass(1));


}
