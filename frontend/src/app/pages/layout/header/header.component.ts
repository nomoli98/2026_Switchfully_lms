import { Component, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import Keycloak from 'keycloak-js';
import {
  KEYCLOAK_EVENT_SIGNAL,
  KeycloakEventType,
  ReadyArgs,
  typeEventArgs,
} from 'keycloak-angular';
import { environment } from '@env/environment';
import { UserService } from '@core/services/user/user.service';
import { UserResponse } from '@core/dtos/responses/users/user.response';
import { AUTH_REDIRECT_URL, PROFILE_URL } from '@core/auth/auth';

const KNOWN_ROLES = ['admin', 'coach', 'student'];

@Component({
  imports: [RouterLink],
  selector: 'app-header',
  styleUrl: './header.component.css',
  templateUrl: './header.component.html',
})
export class HeaderComponent {
  readonly PROFILE_URL = PROFILE_URL;

  private readonly keycloak = inject(Keycloak);
  private readonly userService = inject(UserService);
  private readonly keycloakEvents = inject(KEYCLOAK_EVENT_SIGNAL);

  readonly authenticated = signal(false);
  readonly role = signal('');
  readonly currentUser = signal<UserResponse | null>(null);

  constructor() {
    effect(() => {
      const event = this.keycloakEvents();

      if (event.type === KeycloakEventType.Ready && typeEventArgs<ReadyArgs>(event.args)) {
        this.authenticated.set(true);
        this.role.set(this.roleFromToken());
        this.userService.getCurrentUser().subscribe((user) => this.currentUser.set(user));
      }

      if (event.type === KeycloakEventType.AuthLogout) {
        this.authenticated.set(false);
        this.currentUser.set(null);
      }
    });
  }

  login(): void {
    this.keycloak.login({ redirectUri: window.location.origin + AUTH_REDIRECT_URL });
  }

  register(): void {
    this.keycloak.register({ redirectUri: window.location.origin + AUTH_REDIRECT_URL });
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }

  private roleFromToken(): string {
    const token = this.keycloak.tokenParsed;
    const roles = [
      ...(token?.realm_access?.roles ?? []),
      ...(token?.resource_access?.[environment.KEYCLOAK_CLIENT_ID]?.roles ?? []),
    ];
    return KNOWN_ROLES.find((role) => roles.includes(role)) ?? '';
  }
}
