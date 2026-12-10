import { Component, inject, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { switchMap } from 'rxjs';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { RouterLink } from '@angular/router';

@Component({
  imports: [RouterLink],
  selector: 'app-codelab-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  private readonly _codelabsService = inject(CodelabsService);

  readonly subModuleId = input.required<number>();

  readonly codelabs = toSignal(
    toObservable(this.subModuleId).pipe(
      switchMap((subModuleId) => this._codelabsService.getCodelabsBySubModule(subModuleId)),
    ),
  );
}
