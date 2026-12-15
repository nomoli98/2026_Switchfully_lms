import { Component, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { StudentProfilesService } from '@core/services/studentProfiles/student-profiles.service';
import { ProgressSectionsComponent } from '@pages/student-profile/progress-sections/progress-sections.component';

/** The progress of the logged in student, where they can change the status of their codelabs. */
@Component({
  imports: [ProgressSectionsComponent],
  selector: 'app-my-progress',
  templateUrl: './my-progress.component.html',
  host: { style: 'display: contents' },
})
export class MyProgressComponent {
  private readonly _studentProfilesService = inject(StudentProfilesService);

  readonly profile = rxResource({
    stream: () => this._studentProfilesService.getMyProfile(),
  });
}
