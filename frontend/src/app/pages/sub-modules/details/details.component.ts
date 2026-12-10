import { Component, computed, inject, input, numberAttribute } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { tap } from 'rxjs';
import Keycloak from 'keycloak-js';
import { hasAnyRole, Role } from '@core/auth/auth';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { ListingComponent } from '@pages/codelabs/listing/listing.component';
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
  selector: 'app-sub-module-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _subModulesService = inject(SubModulesService);
  private readonly _codelabsService = inject(CodelabsService);
  private readonly _keycloak = inject(Keycloak);

  readonly subModuleId = input.required({ transform: numberAttribute });

  protected readonly isCoach = hasAnyRole(this._keycloak, [Role.Coach]);

  readonly subModule = rxResource({
    params: () => this.subModuleId(),
    stream: ({ params: id }) => this._subModulesService.getCurrentSubModule(id),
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
