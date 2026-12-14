import { ComponentFixture, TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';
import Keycloak from 'keycloak-js';
import { KEYCLOAK_EVENT_SIGNAL, KeycloakEventType } from 'keycloak-angular';
import { environment } from '@env/environment';
import { HomeComponent } from './home.component';

describe('HomeComponent', () => {
  let fixture: ComponentFixture<HomeComponent>;
  let el: HTMLElement;

  function keycloakMock(roles: string[]) {
    return {
      authenticated: roles.length > 0,
      login: vi.fn(),
      register: vi.fn(),
      tokenParsed: { resource_access: { [environment.KEYCLOAK_CLIENT_ID]: { roles } } },
    };
  }

  let keycloak: ReturnType<typeof keycloakMock>;

  async function setUp(roles: string[] = []) {
    keycloak = keycloakMock(roles);

    await TestBed.configureTestingModule({
      imports: [HomeComponent],
      providers: [
        provideRouter([{ path: '**', children: [] }]),
        { provide: Keycloak, useValue: keycloak },
        {
          provide: KEYCLOAK_EVENT_SIGNAL,
          useValue: signal({ type: KeycloakEventType.Ready, args: roles.length > 0 }),
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(HomeComponent);
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
    fixture.detectChanges();
  }

  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === label);

  describe('as a visitor', () => {
    beforeEach(() => setUp());

    it('should create', () => {
      expect(fixture.componentInstance).toBeTruthy();
    });

    it('explains what the LMS is about', () => {
      expect(el.querySelector('[data-test="headline"]')?.textContent).toContain('Get unstuck.');
      expect(el.textContent).toContain('For students');
      expect(el.textContent).toContain('For coaches');
    });

    it('shows the learning path from class to codelab', () => {
      const steps = Array.from(el.querySelectorAll('[data-test="path-step"]')).map((s) =>
        s.textContent?.trim(),
      );
      expect(steps).toEqual(['Class', 'Course', 'Module', 'Sub-module', 'Codelab']);
    });

    it('lists all seven codelab statuses', () => {
      expect(el.querySelectorAll('[data-test="status"]').length).toBe(7);
    });

    it('opens the Keycloak registration page from the hero', () => {
      button('Create your account')!.click();

      expect(keycloak.register).toHaveBeenCalledWith({
        redirectUri: window.location.origin + '/auth-redirect',
      });
    });

    it('opens the Keycloak login page from the hero', () => {
      button('I already have one')!.click();

      expect(keycloak.login).toHaveBeenCalledWith({
        redirectUri: window.location.origin + '/auth-redirect',
      });
    });

    it('shows the closing call to action', () => {
      expect(button('Get started')).toBeDefined();
    });
  });

  describe('as a student', () => {
    beforeEach(() => setUp(['student']));

    it('links to my classes instead of showing register and login', () => {
      const link = el.querySelector<HTMLAnchorElement>('a[href="/classes/mine"]');
      expect(link?.textContent?.trim()).toBe('Continue learning');
      expect(button('Create your account')).toBeUndefined();
      expect(button('Get started')).toBeUndefined();
    });
  });

  describe('as a coach', () => {
    beforeEach(() => setUp(['coach']));

    it('links to the dashboard', () => {
      const link = el.querySelector<HTMLAnchorElement>('a[href="/dashboard"]');
      expect(link?.textContent?.trim()).toBe('Open your dashboard');
    });
  });
});
