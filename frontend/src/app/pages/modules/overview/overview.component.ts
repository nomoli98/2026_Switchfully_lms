import { Component, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { ListingComponent } from '@pages/modules/listing/listing.component';

/** Standalone page listing every module, in the shared listing style. */
@Component({
  imports: [ListingComponent, RouterLink],
  selector: 'app-modules-overview',
  templateUrl: './overview.component.html',
})
export class OverviewComponent {
  private readonly _learningModulesService = inject(LearningModulesService);

  readonly modules = rxResource({
    stream: () => this._learningModulesService.getAllLearningModules(),
  });
}
