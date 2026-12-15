import { Component, input, output } from '@angular/core';
import { DatePipe } from '@angular/common';
import { StudentProfileResponse } from '@core/dtos/responses/studentProfiles/student-profile.response';
import { ProgressBarComponent } from '@shared/progress-bar/progress-bar.component';
import { CourseProgressComponent } from '../course-progress/course-progress.component';

/** Class average, courses and previous classes. Shared by the coach's view and the student's own profile. */
@Component({
  imports: [DatePipe, ProgressBarComponent, CourseProgressComponent],
  selector: 'app-progress-sections',
  templateUrl: './progress-sections.component.html',
  // the cards keep the spacing of the page they are in
  host: { style: 'display: contents' },
})
export class ProgressSectionsComponent {
  readonly profile = input.required<StudentProfileResponse>();
  /** True on the student's own profile: they can change the status of their codelabs. */
  readonly own = input(false);
  /** Emitted after statuses were saved, so the averages can be reloaded. */
  readonly changed = output<void>();
}
