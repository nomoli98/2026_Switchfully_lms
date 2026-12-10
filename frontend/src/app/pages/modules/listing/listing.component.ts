import { Component, computed, input, output } from '@angular/core';
import { Observable } from 'rxjs';
import { LearningModuleSummaryResponse } from '@core/dtos/responses/learningModules/learning-module-summary.response';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';

/** Modules listing, in the shared listing style. Presentational: the parent loads the data. */
@Component({
  imports: [ItemListingComponent],
  selector: 'app-module-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  /** Undefined while loading. Only id and name are required, the rest is shown when present. */
  readonly modules = input.required<
    | (Pick<LearningModuleSummaryResponse, 'id' | 'name'> &
        Partial<LearningModuleSummaryResponse>)[]
    | undefined
  >();
  readonly loadError = input(false);
  readonly heading = input('Modules');
  readonly emptyText = input('No module found.');
  readonly emptyHint = input<string | null>(null);
  /** Unassigns one item from its parent. Without it, rows have no remove button. */
  readonly remove = input<((id: number) => Observable<unknown>) | null>(null);
  readonly removeFrom = input('this page');
  readonly removeHint = input<string | null>(null);

  readonly removed = output<number>();

  protected readonly items = computed<ListItem[] | undefined>(() =>
    this.modules()?.map((item) => ({
      id: item.id,
      name: item.name,
      position: item.position,
      link: ['/modules', item.id, 'details'],
      ...(item.subModuleCount != null
        ? { count: { value: item.subModuleCount, singular: 'sub-module', plural: 'sub-modules' } }
        : {}),
    })),
  );
}
