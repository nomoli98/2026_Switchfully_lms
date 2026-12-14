import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import Keycloak from 'keycloak-js';
import { environment } from '@env/environment';
import { UserService } from '@core/services/user/user.service';
import { FormComponent } from '@pages/users/form/form.component';

import { PROFILE_URL } from '@core/auth/auth';

@Component({
  imports: [FormComponent, RouterLink],
  selector: 'app-user-edit',
  styleUrl: './edit.component.css',
  templateUrl: './edit.component.html',
})
export class EditComponent {
  readonly PROFILE_URL = PROFILE_URL;
  private readonly userService = inject(UserService);
  private readonly router = inject(Router);
  private readonly keycloak = inject(Keycloak);

  readonly user = toSignal(this.userService.getCurrentUser());
  readonly emailUpdateEnabled = environment.KEYCLOAK_UPDATE_EMAIL_ENABLED;

  save(displayName: string): void {
    this.userService
      .updateDisplayName({ displayName })
      .subscribe(() => this.router.navigateByUrl(PROFILE_URL));
  }

  cancel(): void {
    this.router.navigateByUrl(PROFILE_URL);
  }

  changePassword(): void {
    this.keycloak.login({
      action: 'UPDATE_PASSWORD',
      redirectUri: document.baseURI.replace(/\/$/, '') + PROFILE_URL,
    });
  }

  changeEmail(): void {
    this.keycloak.login({
      action: 'UPDATE_EMAIL',
      redirectUri: document.baseURI.replace(/\/$/, '') + PROFILE_URL,
    });
  }
}
