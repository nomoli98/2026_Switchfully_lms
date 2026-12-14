import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import Keycloak from 'keycloak-js';
import { createAuthGuard } from 'keycloak-angular';
import { hasAnyRole, PROFILE_URL, Role } from '@core/auth/auth';

/**
 * Lets the user through if they have at least one of the given roles.
 * Not logged in → Keycloak login, then back to the requested page.
 * Logged in without the role → profile page.
 */
export const roleGuard = (...allowed: Role[]): CanActivateFn =>
  createAuthGuard<CanActivateFn>(async (_route, state, authData) => {
    const keycloak = inject(Keycloak);
    const router = inject(Router);

    if (!authData.authenticated) {
      await keycloak.login({ redirectUri: document.baseURI.replace(/\/$/, '') + state.url });
      return false;
    }

    return hasAnyRole(keycloak, allowed) ? true : router.parseUrl(PROFILE_URL);
  });
