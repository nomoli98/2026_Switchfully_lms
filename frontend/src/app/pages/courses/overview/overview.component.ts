import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { CoursesService } from '@core/services/courses/courses.service';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';

/** Standalone page listing every course, in the shared listing style. */
@Component({
  imports: [ItemListingComponent, RouterLink],
  selector: 'app-courses-overview',
  templateUrl: './overview.component.html',
})
export class OverviewComponent {
  private readonly _coursesService = inject(CoursesService);

  readonly courses = rxResource({
    stream: () => this._coursesService.getAllCourses(),
  });

  protected readonly courseItems = computed<ListItem[] | undefined>(() =>
    this.courses.hasValue()
      ? this.courses.value().map((course) => ({
          id: course.id,
          name: course.name,
          link: ['/courses', course.id, 'details'],
          count: { value: course.moduleCount, singular: 'module', plural: 'modules' },
        }))
      : undefined,
  );
}
