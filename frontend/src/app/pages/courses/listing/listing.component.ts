import { Component, computed, input, output } from '@angular/core';
import { Observable } from 'rxjs';
import { CourseSummaryResponse } from '@core/dtos/responses/courses/course-summary.response';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';

/** Courses listing, in the shared listing style. Presentational: the parent loads the data. */
@Component({
  imports: [ItemListingComponent],
  selector: 'app-course-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  /** Undefined while loading. Only id and name are required, the rest is shown when present. */
  readonly courses = input.required<
    (Pick<CourseSummaryResponse, 'id' | 'name'> & Partial<CourseSummaryResponse>)[] | undefined
  >();
  readonly loadError = input(false);
  readonly heading = input('Courses');
  readonly emptyText = input('No course found.');
  readonly emptyHint = input<string | null>(null);
  /** Unassigns one item from its parent. Without it, rows have no remove button. */
  readonly remove = input<((id: number) => Observable<unknown>) | null>(null);
  readonly removeFrom = input('this page');
  readonly removeHint = input<string | null>(null);

  readonly removed = output<number>();

  protected readonly items = computed<ListItem[] | undefined>(() =>
    this.courses()?.map((item) => ({
      id: item.id,
      name: item.name,
      link: ['/courses', item.id, 'details'],
      ...(item.moduleCount != null
        ? { count: { value: item.moduleCount, singular: 'module', plural: 'modules' } }
        : {}),
    })),
  );
}
