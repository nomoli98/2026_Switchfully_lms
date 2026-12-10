import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { KEYCLOAK_EVENT_SIGNAL, KeycloakEventType } from 'keycloak-angular';
import { environment } from '@env/environment';
import { AuthService } from './auth.service';
import { Role } from '@core/auth/auth';

describe('AuthService', () => {
  function setUp(authenticated: boolean, roles: string[]) {
    TestBed.configureTestingModule({
      providers: [
        {
          provide: Keycloak,
          useValue: {
            authenticated,
            tokenParsed: { resource_access: { [environment.KEYCLOAK_CLIENT_ID]: { roles } } },
          },
        },
        {
          provide: KEYCLOAK_EVENT_SIGNAL,
          useValue: signal({ type: KeycloakEventType.KeycloakAngularInit }),
        },
      ],
    });
    return TestBed.inject(AuthService);
  }

  it('knows the roles of a logged-in student', () => {
    const auth = setUp(true, ['student']);
    expect(auth.authenticated()).toBe(true);
    expect(auth.isStudent()).toBe(true);
    expect(auth.isCoach()).toBe(false);
  });

  it('has no roles when nobody is logged in', () => {
    const auth = setUp(false, ['student']);
    expect(auth.authenticated()).toBe(false);
    expect(auth.isStudent()).toBe(false);
  });

  it('treats a coach who also has the default student role as a coach only', () => {
    const auth = setUp(true, ['student', 'coach']);

    expect(auth.mainRole()).toBe(Role.Coach);
    expect(auth.isCoach()).toBe(true);
    expect(auth.isStudent()).toBe(false);
  });
});
