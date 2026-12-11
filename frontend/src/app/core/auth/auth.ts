import Keycloak from 'keycloak-js';
import { environment } from '@env/environment';

export const Role = {
  Admin: 'admin',
  Coach: 'coach',
  Student: 'student',
} as const;
export type Role = (typeof Role)[keyof typeof Role];

const ROLES_BY_PRIORITY: readonly Role[] = [Role.Coach, Role.Student];

export const PROFILE_URL = '/profile';
export const EDIT_CREDENTIALS_URL = '/users/edit';
export const CHANGE_CLASS_URL = '/users/class';
export const DASHBOARD_URL = '/dashboard';
export const MY_CLASSES_URL = '/classes/mine';
export const AUTH_REDIRECT_URL = '/auth-redirect';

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

export function mainRoleOf(roles: readonly string[]): Role | null {
  return ROLES_BY_PRIORITY.find((role) => roles.includes(role)) ?? null;
}
