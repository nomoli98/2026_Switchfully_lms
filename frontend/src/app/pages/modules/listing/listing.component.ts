import { Component, computed, inject } from '@angular/core';
import { CoursesService } from '@core/services/courses/courses.service';
import { rxResource } from '@angular/core/rxjs-interop';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';
import { LearningModulesService } from '@core/services/modules/learningModulesService';

@Component({
  imports: [ItemListingComponent],
  selector: 'app-module-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  private readonly _learningModulesService = inject(LearningModulesService);

  readonly learningModules = rxResource({
    stream: () => this._learningModulesService.getAllLearningModulesAsListing(),
  });

  protected readonly items = computed<ListItem[] | undefined>(() =>
    this.learningModules.hasValue()
      ? this.learningModules.value().map((item) => ({
          id: item.id,
          name: item.name,
          link: ['/modules', item.id, 'details'],
          ...(item.subModuleCount != null
            ? {
                count: {
                  value: item.subModuleCount,
                  singular: 'sub-module',
                  plural: 'sub-modules',
                },
              }
            : {}),
        }))
      : undefined,
  );
}
