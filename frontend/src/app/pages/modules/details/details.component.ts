import { Component, inject, input, numberAttribute, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { tap } from 'rxjs';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { EditableTitleComponent } from '@shared/editable-title/editable-title.component';
import { ListingComponent } from '@pages/sub-modules/listing/listing.component';
import { RouterLink } from '@angular/router';

@Component({
  imports: [EditableTitleComponent, ListingComponent, RouterLink],
  selector: 'app-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _learningModulesService = inject(LearningModulesService);

  readonly learningModuleId = input.required({ transform: numberAttribute });

  readonly learningModule = rxResource({
    params: () => this.learningModuleId(),
    stream: ({ params: id }) => this._learningModulesService.getCurrentLearningModule(id),
  });

  readonly editName = (updatedName: string) =>
    this._learningModulesService
      .updateLearningModuleName(this.learningModuleId(), { name: updatedName })
      .pipe(tap((response) => this.learningModule.value.set(response)));
}
