import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import Keycloak from 'keycloak-js';
import { DASHBOARD_URL, hasAnyRole, PROFILE_URL, Role } from '@core/auth/auth';

/** Runs right after the Keycloak login and sends each role to its home page. */
export const roleRedirectGuard: CanActivateFn = () => {
  const keycloak = inject(Keycloak);
  const router = inject(Router);

  if (!keycloak.authenticated) {
    return router.parseUrl('/');
  }
  if (hasAnyRole(keycloak, [Role.Coach])) {
    return router.parseUrl(DASHBOARD_URL);
  }
  return router.parseUrl(PROFILE_URL);
};
