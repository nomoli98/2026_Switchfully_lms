import { Component, inject, input, numberAttribute, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { tap } from 'rxjs';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { EditableTitleComponent } from '@shared/editable-title/editable-title.component';
import { ListingComponent } from '@pages/codelabs/listing/listing.component';

@Component({
  imports: [EditableTitleComponent, ListingComponent],
  selector: 'app-sub-module-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _subModulesService = inject(SubModulesService);

  codelabs = signal([]);

  readonly subModuleId = input.required({ transform: numberAttribute });

  readonly subModule = rxResource({
    params: () => this.subModuleId(),
    stream: ({ params: id }) => this._subModulesService.getCurrentSubModule(id),
  });

  readonly editName = (updatedName: string) =>
    this._subModulesService
      .updateSubModuleName(this.subModuleId(), { name: updatedName })
      .pipe(tap((response) => this.subModule.value.set(response)));
}
