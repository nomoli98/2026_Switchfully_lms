import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CourseSummaryResponse } from '@core/dtos/responses/courses/course-summary.response';

@Component({
  imports: [RouterLink],
  selector: 'app-course-overview',
  styleUrl: './overview.component.css',
  templateUrl: './overview.component.html',
})
export class CourseOverviewComponent {
  readonly courses = input<CourseSummaryResponse[]>([]);
  readonly heading = input('Courses');
  readonly emptyMessage = input('No course yet.');
  readonly compact = input(false);
}
