import { Component, effect, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import Keycloak from 'keycloak-js';
import {
  KEYCLOAK_EVENT_SIGNAL,
  KeycloakEventType,
  ReadyArgs,
  typeEventArgs,
} from 'keycloak-angular';
import { UserService } from '@core/services/user/user.service';
import { UserResponse } from '@core/dtos/responses/users/user.response';
import { AUTH_REDIRECT_URL, MY_CLASSES_URL, PROFILE_URL } from '@core/auth/auth';
import { AuthService } from '@core/services/auth/auth.service';
import { NotificationBellComponent } from '@pages/layout/notification-bell/notification-bell.component';

@Component({
  imports: [RouterLink, RouterLinkActive, NotificationBellComponent],
  selector: 'app-header',
  styleUrl: './header.component.css',
  templateUrl: './header.component.html',
})
export class HeaderComponent {
  readonly PROFILE_URL = PROFILE_URL;
  readonly MY_CLASSES_URL = MY_CLASSES_URL;

  private readonly keycloak = inject(Keycloak);
  private readonly userService = inject(UserService);
  private readonly keycloakEvents = inject(KEYCLOAK_EVENT_SIGNAL);
  protected readonly auth = inject(AuthService);

  readonly currentUser = signal<UserResponse | null>(null);

  constructor() {
    effect(() => {
      const event = this.keycloakEvents();

      if (event.type === KeycloakEventType.Ready && typeEventArgs<ReadyArgs>(event.args)) {
        this.userService.getCurrentUser().subscribe((user) => this.currentUser.set(user));
      }

      if (event.type === KeycloakEventType.AuthLogout) {
        this.currentUser.set(null);
      }
    });
  }

  login(): void {
    this.keycloak.login({ redirectUri: document.baseURI.replace(/\/$/, '') + AUTH_REDIRECT_URL });
  }

  register(): void {
    this.keycloak.register({ redirectUri: document.baseURI.replace(/\/$/, '') + AUTH_REDIRECT_URL });
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: document.baseURI.replace(/\/$/, '') });
  }
}
