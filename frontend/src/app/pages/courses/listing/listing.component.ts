import { Component, input } from '@angular/core';
import { CourseSummaryResponse } from '@core/dtos/responses/courses/course-summary.response';

@Component({
  imports: [],
  selector: 'app-course-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  readonly courses = input.required<CourseSummaryResponse[] | undefined>();
}
