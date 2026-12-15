import { ComponentFixture, TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import Keycloak from 'keycloak-js';
import { KEYCLOAK_EVENT_SIGNAL, KeycloakEventType } from 'keycloak-angular';
import { environment } from '@env/environment';
import { UserService } from '@core/services/user/user.service';
import { CommentNotificationsService } from '@core/services/commentNotifications/comment-notifications.service';
import { HeaderComponent } from './header.component';

describe('HeaderComponent (login)', () => {
  let fixture: ComponentFixture<HeaderComponent>;
  let el: HTMLElement;

  const keycloakMock = {
    login: vi.fn(),
    register: vi.fn(),
    logout: vi.fn(),
    tokenParsed: { resource_access: { [environment.KEYCLOAK_CLIENT_ID]: { roles: ['student'] } } },
  };
  const notificationsServiceMock = {
    notifications: signal([]),
    unreadCount: signal(0),
    refresh: vi.fn(),
  };
  const userServiceMock = {
    getCurrentUser: vi.fn(() => of({ id: 1, email: 'anna@example.com', displayName: 'Anna' })),
  };

  async function setUp(authenticated: boolean) {
    await TestBed.configureTestingModule({
      imports: [HeaderComponent],
      providers: [
        provideRouter([{ path: '**', children: [] }]),
        { provide: Keycloak, useValue: keycloakMock },
        { provide: UserService, useValue: userServiceMock },
        { provide: CommentNotificationsService, useValue: notificationsServiceMock },
        {
          provide: KEYCLOAK_EVENT_SIGNAL,
          useValue: signal({ type: KeycloakEventType.Ready, args: authenticated }),
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(HeaderComponent);
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
    fixture.detectChanges();
  }

  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === label);

  beforeEach(() => vi.clearAllMocks());

  describe('when not logged in', () => {
    it('shows a Register button', async () => {
      await setUp(false);

      expect(button('Register')).toBeDefined();
    });

    it('opens the Keycloak registration page when clicking Register', async () => {
      await setUp(false);

      button('Register')!.click();

      expect(keycloakMock.register).toHaveBeenCalledWith({
        redirectUri: window.location.origin + '/auth-redirect',
      });
    });

    it('shows a Login button and no Logout button', async () => {
      await setUp(false);

      expect(button('Login')).toBeDefined();
      expect(button('Logout')).toBeUndefined();
    });

    it('redirects to Keycloak when clicking Login', async () => {
      await setUp(false);

      button('Login')!.click();

      expect(keycloakMock.login).toHaveBeenCalledWith({
        redirectUri: window.location.origin + '/auth-redirect',
      });
    });

    it('does not show the My classes button', async () => {
      await setUp(false);

      expect(el.querySelector('a[href="/classes/mine"]')).toBeNull();
    });

    it('does not call the backend', async () => {
      await setUp(false);

      expect(userServiceMock.getCurrentUser).not.toHaveBeenCalled();
      expect(notificationsServiceMock.refresh).not.toHaveBeenCalled();
    });

    it('does not show the notification bell', async () => {
      await setUp(false);

      expect(el.querySelector('app-notification-bell')).toBeNull();
    });
  });

  describe('when logged in', () => {
    it('shows Logout instead of Login and Register', async () => {
      await setUp(true);

      expect(button('Logout')).toBeDefined();
      expect(button('Login')).toBeUndefined();
      expect(button('Register')).toBeUndefined();
    });

    it('logs out through Keycloak when clicking Logout', async () => {
      await setUp(true);

      button('Logout')!.click();

      expect(keycloakMock.logout).toHaveBeenCalled();
    });

    it('shows a link to the profile page', async () => {
      await setUp(true);

      expect(el.querySelector('a[href="/profile"]')).not.toBeNull();
    });

    it('shows a My classes button that leads to the student classes page', async () => {
      await setUp(true);

      const link = el.querySelector<HTMLAnchorElement>('a[href="/classes/mine"]');
      expect(link?.textContent?.trim()).toBe('My classes');
    });

    it('shows the notification bell', async () => {
      await setUp(true);

      expect(el.querySelector('app-notification-bell')).not.toBeNull();
    });

    it('greets the student by name', async () => {
      await setUp(true);

      expect(el.textContent?.replace(/\s+/g, ' ')).toContain('Hello Anna!');
    });
  });
});
