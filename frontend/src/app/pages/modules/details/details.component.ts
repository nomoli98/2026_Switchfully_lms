import { Component, computed, inject, input, numberAttribute } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { tap } from 'rxjs';
import Keycloak from 'keycloak-js';
import { hasAnyRole, Role } from '@core/auth/auth';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { ListingComponent } from '@pages/sub-modules/listing/listing.component';
import { AssignSelectComponent } from '@shared/assign-select/assign-select.component';
import { DetailHeaderComponent } from '@shared/detail-header/detail-header.component';
import { SelectOption } from '@shared/magic-select/magic-select.component';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';

@Component({
  imports: [
    DetailHeaderComponent,
    AssignSelectComponent,
    ListingComponent,
    RouterLink,
    ItemListingComponent,
  ],
  selector: 'app-module-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _learningModulesService = inject(LearningModulesService);
  private readonly _subModulesService = inject(SubModulesService);
  private readonly _keycloak = inject(Keycloak);

  readonly learningModuleId = input.required({ transform: numberAttribute });

  protected readonly isCoach = hasAnyRole(this._keycloak, [Role.Coach]);

  readonly learningModule = rxResource({
    params: () => this.learningModuleId(),
    stream: ({ params: id }) => this._learningModulesService.getCurrentLearningModule(id),
  });

  readonly editName = (updatedName: string) =>
    this._learningModulesService
      .updateLearningModuleName(this.learningModuleId(), { name: updatedName })
      .pipe(tap((response) => this.learningModule.value.set(response)));

  /** Sub-modules of this module. */
  readonly subModules = rxResource({
    params: () => this.learningModuleId(),
    stream: ({ params: id }) => this._subModulesService.getSubModulesByModule(id),
  });

  protected readonly subModuleItems = computed<ListItem[] | undefined>(() =>
    this.subModules.hasValue()
      ? this.subModules.value().map((subModule) => ({
          id: subModule.id,
          name: subModule.name,
          position: subModule.position,
          link: ['/sub-modules', subModule.id, 'details'],
          count: { value: subModule.codelabCount, singular: 'codelab', plural: 'codelabs' },
        }))
      : undefined,
  );

  /** Sub-modules that belong to no module yet: the options of the assign select (coaches only). */
  readonly availableSubModules = rxResource({
    params: () => (this.isCoach ? this.learningModuleId() : undefined),
    stream: () => this._subModulesService.getAvailableSubModules(),
  });

  protected readonly subModuleOptions = computed<SelectOption<number>[]>(() =>
    this.availableSubModules.hasValue()
      ? this.availableSubModules
          .value()
          .map((subModule) => ({ value: subModule.id, label: subModule.name }))
      : [],
  );

  protected readonly assignSubModules = (subModuleIds: number[]) =>
    this._subModulesService.assignSubModulesToModule(this.learningModuleId(), subModuleIds);

  protected readonly unassignSubModule = (subModuleId: number) =>
    this._subModulesService.unassignSubModuleFromModule(this.learningModuleId(), subModuleId);

  protected refresh(): void {
    this.subModules.reload();
    this.availableSubModules.reload();
  }
}
