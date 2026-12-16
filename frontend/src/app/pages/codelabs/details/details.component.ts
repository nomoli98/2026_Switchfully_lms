import { Component, computed, inject, input, numberAttribute } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { tap } from 'rxjs';
import Keycloak from 'keycloak-js';
import { hasAnyRole, Role } from '@core/auth/auth';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { StudentProfilesService } from '@core/services/studentProfiles/student-profiles.service';
import { DetailHeaderComponent } from '@shared/detail-header/detail-header.component';
import { CodelabCommentsComponent } from '@pages/codelab-comments/codelab-comments.component';
import { CodelabStatusesComponent } from '@pages/student-profile/codelab-statuses/codelab-statuses.component';

@Component({
  imports: [DetailHeaderComponent, RouterLink, CodelabCommentsComponent, CodelabStatusesComponent],
  selector: 'app-codelab-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _codelabsService = inject(CodelabsService);
  private readonly _studentProfilesService = inject(StudentProfilesService);
  private readonly _keycloak = inject(Keycloak);

  readonly codelabId = input.required({ transform: numberAttribute });

  protected readonly isCoach = hasAnyRole(this._keycloak, [Role.Coach]);
  private readonly _isStudent = !this.isCoach && hasAnyRole(this._keycloak, [Role.Student]);

  readonly codelab = rxResource({
    params: () => this.codelabId(),
    stream: ({ params: id }) => this._codelabsService.getCurrentCodelab(id),
  });

  /** Only loaded for a student: tells which class they are in and if it is running. */
  protected readonly myProfile = rxResource({
    params: () => (this._isStudent ? true : undefined),
    stream: () => this._studentProfilesService.getMyProfile(),
  });

  /** null when this codelab is not in the current class of the student: there is no status to change. */
  protected readonly myProgress = computed(() => {
    if (!this.codelab.hasValue() || !this.myProfile.hasValue()) return null;
    const { id: studentId, currentClass } = this.myProfile.value();
    const subModuleId = this.codelab.value().subModuleId;
    if (!currentClass?.subModules.some((subModule) => subModule.id === subModuleId)) return null;
    return { studentId, enrollmentId: currentClass.enrollmentId, running: currentClass.running };
  });

  readonly editName = (updatedName: string) =>
    this._codelabsService
      .updateCodelab(this.codelabId(), { name: updatedName })
      .pipe(tap((response) => this.codelab.value.set(response)));
}
