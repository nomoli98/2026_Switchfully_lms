import { Component, computed, inject, input, numberAttribute } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { tap } from 'rxjs';
import Keycloak from 'keycloak-js';
import { hasAnyRole, Role } from '@core/auth/auth';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { StudentProfilesService } from '@core/services/studentProfiles/student-profiles.service';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { AssignSelectComponent } from '@shared/assign-select/assign-select.component';
import { DetailHeaderComponent } from '@shared/detail-header/detail-header.component';
import { SelectOption } from '@shared/magic-select/magic-select.component';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';
import { CodelabStatusesComponent } from '@pages/student-profile/codelab-statuses/codelab-statuses.component';

@Component({
  imports: [
    DetailHeaderComponent,
    AssignSelectComponent,
    RouterLink,
    ItemListingComponent,
    CodelabStatusesComponent,
  ],
  selector: 'app-sub-module-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _subModulesService = inject(SubModulesService);
  private readonly _codelabsService = inject(CodelabsService);
  private readonly _studentProfilesService = inject(StudentProfilesService);
  private readonly _keycloak = inject(Keycloak);

  readonly subModuleId = input.required({ transform: numberAttribute });

  protected readonly isCoach = hasAnyRole(this._keycloak, [Role.Coach]);
  private readonly _isStudent = !this.isCoach && hasAnyRole(this._keycloak, [Role.Student]);

  readonly subModule = rxResource({
    params: () => this.subModuleId(),
    stream: ({ params: id }) => this._subModulesService.getCurrentSubModule(id),
  });

  /** Only loaded for a student: tells which class they are in and if it is running. */
  protected readonly myProfile = rxResource({
    params: () => (this._isStudent ? true : undefined),
    stream: () => this._studentProfilesService.getMyProfile(),
  });

  /** null when this sub-module is not in the current class of the student: there is no status to change. */
  protected readonly myProgress = computed(() => {
    if (!this.myProfile.hasValue()) return null;
    const { id: studentId, currentClass } = this.myProfile.value();
    const subModuleId = this.subModuleId();
    if (!currentClass?.subModules.some((subModule) => subModule.id === subModuleId)) return null;
    return { studentId, enrollmentId: currentClass.enrollmentId, running: currentClass.running };
  });

  readonly editName = (updatedName: string) =>
    this._subModulesService
      .updateSubModuleName(this.subModuleId(), { name: updatedName })
      .pipe(tap((response) => this.subModule.value.set(response)));

  readonly codelabs = rxResource({
    params: () => this.subModuleId(),
    stream: ({ params: id }) => this._codelabsService.getCodelabsBySubModule(id),
  });

  protected readonly codelabItems = computed<ListItem[] | undefined>(() =>
    this.codelabs.hasValue()
      ? this.codelabs.value().map((codelab) => ({
          id: codelab.id,
          name: codelab.name,
          position: codelab.position,
          link: ['/codelabs', codelab.id, 'details'],
        }))
      : undefined,
  );

  readonly availableCodelabs = rxResource({
    params: () => (this.isCoach ? this.subModuleId() : undefined),
    stream: () => this._codelabsService.getAvailableCodelabs(),
  });

  protected readonly codelabOptions = computed<SelectOption<number>[]>(() =>
    this.availableCodelabs.hasValue()
      ? this.availableCodelabs
          .value()
          .map((codelab) => ({ value: codelab.id, label: codelab.name }))
      : [],
  );

  protected readonly assignCodelabs = (codelabIds: number[]) =>
    this._codelabsService.assignCodelabsToSubModule(this.subModuleId(), codelabIds);

  protected readonly unassignCodelab = (codelabId: number) =>
    this._codelabsService.unassignCodelabFromSubModule(this.subModuleId(), codelabId);

  protected refresh(): void {
    this.codelabs.reload();
    this.availableCodelabs.reload();
  }
}
