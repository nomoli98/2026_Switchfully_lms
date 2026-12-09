import { Component, input } from '@angular/core';
import { LearningModuleSummaryResponse } from '@core/dtos/responses/learningModules/learning-module-summary.response';

@Component({
  imports: [],
  selector: 'app-module-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  readonly learningModules = input.required<LearningModuleSummaryResponse[] | undefined>();
}
