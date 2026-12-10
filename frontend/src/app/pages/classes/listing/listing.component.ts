import { Component, inject } from '@angular/core';
import { ClassesService } from '@core/services/classes/classes.service';

/** Page listing every class. Each row links to its details page. */
@Component({
  imports: [],
  selector: 'app-class-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  private readonly _classesService = inject(ClassesService);

  // readonly classes = rxResource({
  //   stream: () => this._classesService.getAllClasses(),
  // });
  //
  // protected readonly items = computed<ListItem[] | undefined>(() =>
  //   this.classes.hasValue()
  //     ? this.classes.value().map((item) => ({
  //         id: item.id,
  //         name: item.name,
  //         link: ['/classes', item.id, 'details'],
  //         ...(item.courseCount != null
  //           ? { count: { value: item.courseCount, singular: 'course', plural: 'courses' } }
  //           : {}),
  //       }))
  //     : undefined,
  // );
}
