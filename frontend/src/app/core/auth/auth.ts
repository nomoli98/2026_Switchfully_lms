import Keycloak from 'keycloak-js';
import { environment } from '@env/environment';

export const Role = {
  Admin: 'admin',
  Coach: 'coach',
  Student: 'student',
} as const;
export type Role = (typeof Role)[keyof typeof Role];

export const PROFILE_URL = '/profile';
export const EDIT_CREDENTIALS_URL = '/users/edit';
export const CHANGE_CLASS_URL = '/users/class';
export const DASHBOARD_URL = '/dashboard';
export const AUTH_REDIRECT_URL = '/auth-redirect';

/** Realm roles + roles of our client, same logic as the backend's KeycloakRoleConverter. */
export function rolesOf(keycloak: Keycloak): string[] {
  const token = keycloak.tokenParsed;
  return [
    ...(token?.realm_access?.roles ?? []),
    ...(token?.resource_access?.[environment.KEYCLOAK_CLIENT_ID]?.roles ?? []),
  ];
}

export function hasAnyRole(keycloak: Keycloak, allowed: readonly Role[]): boolean {
  const roles = rolesOf(keycloak);
  return allowed.some((role) => roles.includes(role));
}
