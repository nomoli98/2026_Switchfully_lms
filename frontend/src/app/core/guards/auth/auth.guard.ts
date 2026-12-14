import { inject } from '@angular/core';
import {
  ActivatedRouteSnapshot,
  CanActivateFn,
  RouterStateSnapshot,
  UrlTree,
} from '@angular/router';
import Keycloak from 'keycloak-js';
import { AuthGuardData, createAuthGuard } from 'keycloak-angular';

export const isAuthenticated = async (
  _route: ActivatedRouteSnapshot,
  state: RouterStateSnapshot,
  authData: AuthGuardData,
): Promise<boolean | UrlTree> => {
  const keycloak = inject(Keycloak);
  if (authData.authenticated) {
    return true;
  }
  await keycloak.login({ redirectUri: document.baseURI.replace(/\/$/, '') + state.url });
  return false;
};

export const authGuard = createAuthGuard<CanActivateFn>(isAuthenticated);
