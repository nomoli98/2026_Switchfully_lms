import { Component, computed, inject, input, numberAttribute } from '@angular/core';
import { DatePipe, Location } from '@angular/common';
import { rxResource } from '@angular/core/rxjs-interop';
import { StudentProfilesService } from '@core/services/studentProfiles/student-profiles.service';
import { ProgressBarComponent } from '@shared/progress-bar/progress-bar.component';
import { CourseProgressComponent } from './course-progress/course-progress.component';

@Component({
  imports: [DatePipe, ProgressBarComponent, CourseProgressComponent],
  selector: 'app-student-profile',
  templateUrl: './student-profile.component.html',
})
export class StudentProfileComponent {
  private readonly _studentProfilesService = inject(StudentProfilesService);
  private readonly _location = inject(Location);

  readonly userId = input.required({ transform: numberAttribute });

  readonly profile = rxResource({
    params: () => this.userId(),
    stream: ({ params: id }) => this._studentProfilesService.getProfile(id),
  });

  protected readonly initials = computed(() =>
    (this.profile.hasValue() ? this.profile.value().displayName : '')
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((word) => word.charAt(0).toUpperCase())
      .join(''),
  );

  protected back(): void {
    this._location.back();
  }
}
