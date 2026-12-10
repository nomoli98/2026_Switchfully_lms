import { Component, computed, inject } from '@angular/core';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { rxResource } from '@angular/core/rxjs-interop';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';

@Component({
  imports: [ItemListingComponent],
  selector: 'app-sub-module-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  private readonly _subModulesService = inject(SubModulesService);

  readonly subModules = rxResource({
    stream: () => this._subModulesService.getAllSubModulesAsListing(),
  });

  protected readonly items = computed<ListItem[] | undefined>(() =>
    this.subModules.hasValue()
      ? this.subModules.value().map((item) => ({
          id: item.id,
          name: item.name,
          link: ['/sub-modules', item.id, 'details'],
          ...(item.codelabCount != null
            ? {
                count: {
                  value: item.codelabCount,
                  singular: 'codelab',
                  plural: 'codelabs',
                },
              }
            : {}),
        }))
      : undefined,
  );
}
