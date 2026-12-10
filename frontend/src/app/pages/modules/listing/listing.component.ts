import { Component, input, output, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LearningModuleSummaryResponse } from '@core/dtos/responses/learningModules/learning-module-summary.response';

@Component({
  imports: [RouterLink],
  selector: 'app-module-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  readonly modules = input.required<LearningModuleSummaryResponse[] | undefined>();
  readonly canManage = input(false);

  readonly remove = output<number>();
  readonly assignRequested = output<void>();

  protected readonly confirmingId = signal<number | null>(null);

  protected askToRemove(moduleId: number): void {
    this.confirmingId.set(moduleId);
  }

  protected confirmRemove(moduleId: number): void {
    this.confirmingId.set(null);
    this.remove.emit(moduleId);
  }

  protected cancelRemove(): void {
    this.confirmingId.set(null);
  }
}
