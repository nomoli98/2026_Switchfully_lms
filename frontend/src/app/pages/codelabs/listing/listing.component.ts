import { Component, computed, inject } from '@angular/core';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { rxResource } from '@angular/core/rxjs-interop';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';

@Component({
  imports: [ItemListingComponent],
  selector: 'app-codelab-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  private readonly _codelabsService = inject(CodelabsService);

  readonly codelabs = rxResource({
    stream: () => this._codelabsService.getAllCodelabs(),
  });

  protected readonly items = computed<ListItem[] | undefined>(() =>
    this.codelabs.hasValue()
      ? this.codelabs.value().map((item) => ({
          id: item.id,
          name: item.name,
          link: ['/codelabs', item.id, 'details'],
        }))
      : undefined,
  );
}
