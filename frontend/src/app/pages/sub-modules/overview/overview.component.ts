import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';

/** Standalone page listing every sub-module, in the shared listing style. */
@Component({
  imports: [ItemListingComponent, RouterLink],
  selector: 'app-sub-modules-overview',
  templateUrl: './overview.component.html',
})
export class OverviewComponent {
  private readonly _subModulesService = inject(SubModulesService);

  readonly subModules = rxResource({
    stream: () => this._subModulesService.getSubModules(),
  });

  protected readonly subModuleItems = computed<ListItem[] | undefined>(() =>
    this.subModules.hasValue()
      ? this.subModules.value().map((subModule) => ({
          id: subModule.id,
          name: subModule.name,
          position: subModule.position,
          link: ['/sub-modules', subModule.id, 'details'],
        }))
      : undefined,
  );
}
