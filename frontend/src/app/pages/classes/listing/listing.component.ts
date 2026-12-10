import { Component, computed, input, output } from '@angular/core';
import { Observable } from 'rxjs';
import { ClassSummaryResponse } from '@core/dtos/responses/classes/class-summary.response';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';

/** Classes listing, in the shared listing style. Presentational: the parent loads the data. */
@Component({
  imports: [ItemListingComponent],
  selector: 'app-class-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  /** Undefined while loading. Only id and name are required, the rest is shown when present. */
  readonly schoolClasses = input.required<
    (Pick<ClassSummaryResponse, 'id' | 'name'> & Partial<ClassSummaryResponse>)[] | undefined
  >();
  readonly loadError = input(false);
  readonly heading = input('Classes');
  readonly emptyText = input('No class found.');
  readonly emptyHint = input<string | null>(null);
  /** Unassigns one item from its parent. Without it, rows have no remove button. */
  readonly remove = input<((id: number) => Observable<unknown>) | null>(null);
  readonly removeFrom = input('this page');
  readonly removeHint = input<string | null>(null);

  readonly removed = output<number>();

  protected readonly items = computed<ListItem[] | undefined>(() =>
    this.schoolClasses()?.map((item) => ({
      id: item.id,
      name: item.name,
      link: ['/classes', item.id, 'details'],
      ...(item.courseCount != null
        ? { count: { value: item.courseCount, singular: 'course', plural: 'courses' } }
        : {}),
    })),
  );
}
