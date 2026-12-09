import { Component, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { ListingComponent } from '@pages/sub-modules/listing/listing.component';

/** Standalone page listing every sub-module, in the shared listing style. */
@Component({
  imports: [ListingComponent, RouterLink],
  selector: 'app-sub-modules-overview',
  templateUrl: './overview.component.html',
})
export class OverviewComponent {
  private readonly _subModulesService = inject(SubModulesService);

  readonly subModules = rxResource({
    stream: () => this._subModulesService.getSubModules(),
  });
}
