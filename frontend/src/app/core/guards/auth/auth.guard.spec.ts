import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RouterStateSnapshot } from '@angular/router';
import { vi } from 'vitest';
import Keycloak from 'keycloak-js';
import { AuthGuardData } from 'keycloak-angular';
import { isAuthenticated } from './auth.guard';

describe('isAuthenticated', () => {
  const keycloakMock = { login: vi.fn(() => Promise.resolve()) };
  const route = {} as ActivatedRouteSnapshot;
  const state = { url: '/user/display' } as RouterStateSnapshot;

  const authData = (authenticated: boolean) =>
    ({
      authenticated,
      grantedRoles: { realmRoles: [], resourceRoles: {} },
    }) as unknown as AuthGuardData;

  beforeEach(() => {
    vi.clearAllMocks();
    TestBed.configureTestingModule({
      providers: [{ provide: Keycloak, useValue: keycloakMock }],
    });
  });

  it('lets an authenticated user through', async () => {
    const result = await TestBed.runInInjectionContext(() =>
      isAuthenticated(route, state, authData(true)),
    );

    expect(result).toBe(true);
    expect(keycloakMock.login).not.toHaveBeenCalled();
  });

  it('sends an anonymous user to the Keycloak login, then back to the requested page', async () => {
    const result = await TestBed.runInInjectionContext(() =>
      isAuthenticated(route, state, authData(false)),
    );

    expect(result).toBe(false);
    expect(keycloakMock.login).toHaveBeenCalledWith({
      redirectUri: window.location.origin + '/user/display',
    });
  });
});
