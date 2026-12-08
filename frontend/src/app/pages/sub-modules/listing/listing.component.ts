import { Component, inject, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { switchMap } from 'rxjs';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';

@Component({
  imports: [],
  selector: 'app-sub-module-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  private readonly _subModulesService = inject(SubModulesService);

  readonly learningModuleId = input.required<number>();

  readonly subModules = toSignal(
    toObservable(this.learningModuleId).pipe(
      switchMap((learningModuleId) =>
        this._subModulesService.getSubModulesByModule(learningModuleId),
      ),
    ),
  );
}
