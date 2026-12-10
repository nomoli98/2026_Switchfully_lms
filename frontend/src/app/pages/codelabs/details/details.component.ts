import { Component, inject, input, numberAttribute } from '@angular/core';
import { EditableTitleComponent } from '@shared/editable-title/editable-title.component';
import { RouterLink } from '@angular/router';
import { rxResource } from '@angular/core/rxjs-interop';
import { tap } from 'rxjs';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';

@Component({
  imports: [EditableTitleComponent, RouterLink],
  selector: 'app-codelab-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _codelabsService = inject(CodelabsService);

  readonly codelabId = input.required({ transform: numberAttribute });

  readonly codelab = rxResource({
    params: () => this.codelabId(),
    stream: ({ params: id }) => this._codelabsService.getCurrentCodelab(id),
  });

  readonly editName = (updatedName: string) =>
    this._codelabsService
      .updateCodelab(this.codelabId(), { name: updatedName })
      .pipe(tap((response) => this.codelab.value.set(response)));
}
