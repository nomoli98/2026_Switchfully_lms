import { Component, inject, input, numberAttribute } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { tap } from 'rxjs';
import Keycloak from 'keycloak-js';
import { hasAnyRole, Role } from '@core/auth/auth';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { DetailHeaderComponent } from '@shared/detail-header/detail-header.component';
import { CodelabCommentsComponent } from '@pages/codelab-comments/codelab-comments.component';

@Component({
  imports: [DetailHeaderComponent, RouterLink, CodelabCommentsComponent],
  selector: 'app-codelab-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _codelabsService = inject(CodelabsService);
  private readonly _keycloak = inject(Keycloak);

  readonly codelabId = input.required({ transform: numberAttribute });

  protected readonly isCoach = hasAnyRole(this._keycloak, [Role.Coach]);

  readonly codelab = rxResource({
    params: () => this.codelabId(),
    stream: ({ params: id }) => this._codelabsService.getCurrentCodelab(id),
  });

  readonly editName = (updatedName: string) =>
    this._codelabsService
      .updateCodelab(this.codelabId(), { name: updatedName })
      .pipe(tap((response) => this.codelab.value.set(response)));
}
