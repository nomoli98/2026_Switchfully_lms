import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';
import { CoursesService } from '@core/services/courses/courses.service';

@Component({
  imports: [ItemListingComponent],
  selector: 'app-course-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  private readonly _coursesService = inject(CoursesService);

  readonly courses = rxResource({
    stream: () => this._coursesService.getAllCourses(),
  });

  protected readonly items = computed<ListItem[] | undefined>(() =>
    this.courses.hasValue()
      ? this.courses.value().map((item) => ({
          id: item.id,
          name: item.name,
          link: ['/courses', item.id, 'details'],
          ...(item.moduleCount != null
            ? { count: { value: item.moduleCount, singular: 'module', plural: 'modules' } }
            : {}),
        }))
      : undefined,
  );
}
