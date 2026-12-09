import { Component, input } from '@angular/core';
import { ClassSummaryResponse } from '@core/dtos/responses/classes/class-summary.response';

@Component({
  imports: [],
  selector: 'app-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  readonly schoolClasses = input.required<ClassSummaryResponse[] | undefined>();
}
