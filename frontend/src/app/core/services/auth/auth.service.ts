import { computed, effect, inject, Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import {
  KEYCLOAK_EVENT_SIGNAL,
  KeycloakEventType,
  ReadyArgs,
  typeEventArgs,
} from 'keycloak-angular';
import { mainRoleOf, Role, rolesOf } from '@core/auth/auth';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = inject(Keycloak);
  private readonly keycloakEvents = inject(KEYCLOAK_EVENT_SIGNAL);

  readonly authenticated = signal(false);
  private readonly roles = signal<string[]>([]);
  readonly mainRole = computed(() => mainRoleOf(this.roles()));

  readonly isCoach = computed(() => this.mainRole() === Role.Coach);
  readonly isStudent = computed(() => this.mainRole() === Role.Student);
  readonly isAdmin = computed(() => this.roles().includes(Role.Admin));

  constructor() {
    if (this.keycloak.authenticated) {
      this.authenticated.set(true);
      this.roles.set(rolesOf(this.keycloak));
    }

    effect(() => {
      const event = this.keycloakEvents();

      if (event.type === KeycloakEventType.Ready && typeEventArgs<ReadyArgs>(event.args)) {
        this.authenticated.set(true);
        this.roles.set(rolesOf(this.keycloak));
      }

      if (event.type === KeycloakEventType.AuthLogout) {
        this.authenticated.set(false);
        this.roles.set([]);
      }
    });
  }
}

