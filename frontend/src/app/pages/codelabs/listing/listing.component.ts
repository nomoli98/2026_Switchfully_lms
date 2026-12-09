import { Component, computed, input, output } from '@angular/core';
import { Observable } from 'rxjs';
import { CodelabSummaryResponse } from '@core/dtos/responses/codelabs/codelab-summary.response';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';

/** Codelabs listing, in the shared listing style. Presentational: the parent loads the data. */
@Component({
  imports: [ItemListingComponent],
  selector: 'app-codelab-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  /** Undefined while loading. Only id and name are required, the rest is shown when present. */
  readonly codelabs = input.required<
    (Pick<CodelabSummaryResponse, 'id' | 'name'> & Partial<CodelabSummaryResponse>)[] | undefined
  >();
  readonly loadError = input(false);
  readonly heading = input('Codelabs');
  readonly emptyText = input('No codelab found.');
  readonly emptyHint = input<string | null>(null);
  /** Unassigns one item from its parent. Without it, rows have no remove button. */
  readonly remove = input<((id: number) => Observable<unknown>) | null>(null);
  readonly removeFrom = input('this page');
  readonly removeHint = input<string | null>(null);

  readonly removed = output<number>();

  protected readonly items = computed<ListItem[] | undefined>(() =>
    this.codelabs()?.map((item) => ({
      id: item.id,
      name: item.name,
      position: item.position,
      link: ['/codelabs', item.id, 'details'],
    })),
  );
}
