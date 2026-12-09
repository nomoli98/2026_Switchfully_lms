import { Component, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { CoursesService } from '@core/services/courses/courses.service';
import { ListingComponent } from '@pages/courses/listing/listing.component';

/** Standalone page listing every course, in the shared listing style. */
@Component({
  imports: [ListingComponent, RouterLink],
  selector: 'app-courses-overview',
  templateUrl: './overview.component.html',
})
export class OverviewComponent {
  private readonly _coursesService = inject(CoursesService);

  readonly courses = rxResource({
    stream: () => this._coursesService.getAllCourses(),
  });
}
