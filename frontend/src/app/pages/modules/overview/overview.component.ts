import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';

/** Standalone page listing every module, in the shared listing style. */
@Component({
  imports: [ItemListingComponent, RouterLink],
  selector: 'app-modules-overview',
  templateUrl: './overview.component.html',
})
export class OverviewComponent {
  private readonly _learningModulesService = inject(LearningModulesService);

  readonly modules = rxResource({
    stream: () => this._learningModulesService.getAllLearningModules(),
  });

  protected readonly moduleItems = computed<ListItem[] | undefined>(() =>
    this.modules.hasValue()
      ? this.modules.value().map((module) => ({
          id: module.id,
          name: module.name,
          link: ['/modules', module.id, 'details'],
        }))
      : undefined,
  );
}
