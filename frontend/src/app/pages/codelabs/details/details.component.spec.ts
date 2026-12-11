import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import Keycloak from 'keycloak-js';
import { signal } from '@angular/core';
import { Role } from '@core/auth/auth';
import { AuthService } from '@core/services/auth/auth.service';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { CodelabCommentsService } from '@core/services/codelabComments/codelab-comments.service';
import { DetailsComponent } from './details.component';

describe('Codelab DetailsComponent', () => {
  let fixture: ComponentFixture<DetailsComponent>;
  let el: HTMLElement;

  const codelabsServiceMock = {
    getCurrentCodelab: vi.fn((id: number) =>
      of<{ id: number; name: string; position: number; subModuleId?: number }>({
        id,
        name: 'Hello world',
        position: 1,
      }),
    ),
    updateCodelab: vi.fn((id: number, request: { name: string }) =>
      of({ id, position: 1, ...request }),
    ),
  };
  const commentsServiceMock = {
    getMyComments: vi.fn(() => of([])),
    getCommentsForCoach: vi.fn(() => of([])),
  };
  const keycloakMock = { tokenParsed: { realm_access: { roles: ['coach'] } } };
  const loginAs = (role: string) =>
    (keycloakMock.tokenParsed = { realm_access: { roles: [role] } });

  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
  };

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [DetailsComponent],
      providers: [
        { provide: CodelabsService, useValue: codelabsServiceMock },
        { provide: CodelabCommentsService, useValue: commentsServiceMock },
        { provide: Keycloak, useValue: keycloakMock },
        { provide: AuthService, useValue: { mainRole: signal(Role.Coach) } },
        provideRouter([]),
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(DetailsComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('codelabId', '7');
    await render();
  };

  beforeEach(() => {
    vi.clearAllMocks();
    loginAs('coach');
  });

  it('loads the codelab of the route id and shows the header only', async () => {
    await create();

    expect(codelabsServiceMock.getCurrentCodelab).toHaveBeenCalledExactlyOnceWith(7);
    expect(el.querySelector('.text-uppercase')?.textContent?.trim()).toBe('Codelab');
    expect(el.querySelector('h1')?.textContent?.trim()).toBe('Hello world');
    expect(el.querySelector('app-assign-select')).toBeNull();
    expect(el.querySelector('app-item-listing')).toBeNull();
  });

  it('shows the comments of the codelab below the header', async () => {
    await create();

    expect(el.querySelector('app-codelab-comments')).not.toBeNull();
    expect(commentsServiceMock.getCommentsForCoach).toHaveBeenCalledExactlyOnceWith(7);
  });

  it('shows no comments when the codelab could not be loaded', async () => {
    codelabsServiceMock.getCurrentCodelab.mockReturnValueOnce(throwError(() => new Error('404')));
    await create();

    expect(el.querySelector('app-codelab-comments')).toBeNull();
  });

  it('lets a coach rename the codelab', async () => {
    await create();

    expect(el.querySelector('button[aria-label="Edit name"]')).not.toBeNull();
  });

  it('shows a read-only title to a student', async () => {
    loginAs('student');
    await create();

    expect(el.querySelector('button[aria-label="Edit name"]')).toBeNull();
    expect(el.querySelector('h1')?.textContent?.trim()).toBe('Hello world');
  });

  it('links back to the sub-module when the codelab has one', async () => {
    codelabsServiceMock.getCurrentCodelab.mockReturnValueOnce(
      of({ id: 7, name: 'Hello world', position: 1, subModuleId: 2 }),
    );
    await create();

    const back = Array.from(el.querySelectorAll('a')).find((a) =>
      a.textContent?.includes('Back to sub-module'),
    );
    expect(back?.getAttribute('href')).toBe('/sub-modules/2/details');
  });

  it('shows no back link for an unassigned codelab', async () => {
    await create();

    expect(el.textContent).not.toContain('Back to sub-module');
  });

  it('shows an error when the codelab could not be loaded', async () => {
    codelabsServiceMock.getCurrentCodelab.mockReturnValueOnce(throwError(() => new Error('404')));
    await create();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'This codelab could not be loaded.',
    );
  });
});
