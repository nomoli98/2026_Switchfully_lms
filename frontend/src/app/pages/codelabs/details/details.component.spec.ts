import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { vi } from 'vitest';
import Keycloak from 'keycloak-js';
import { signal } from '@angular/core';
import { Role } from '@core/auth/auth';
import { AuthService } from '@core/services/auth/auth.service';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { CodelabCommentsService } from '@core/services/codelabComments/codelab-comments.service';
import { StudentProfilesService } from '@core/services/studentProfiles/student-profiles.service';
import { CodelabProgressesService } from '@core/services/codelabProgresses/codelab-progresses.service';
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
  const statuses = [
    { id: 5, progressId: 50, name: 'Hello world', status: 'BUSY', lastActivityAt: null },
    { id: 7, progressId: 70, name: 'FizzBuzz', status: 'NOT_STARTED', lastActivityAt: null },
  ];
  const profileIn = (subModuleId: number, running = true) => ({
    id: 4,
    currentClass: { enrollmentId: 12, running, subModules: [{ id: subModuleId }] },
  });
  const profilesSvc = {
    getMyProfile: vi.fn((): Observable<unknown> => of({ id: 4, currentClass: null })),
    getMyCodelabs: vi.fn(() => of(statuses)),
  };
  const progressSvc = { updateCodelabProgressStatus: vi.fn(() => of({})) };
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
        { provide: StudentProfilesService, useValue: profilesSvc },
        { provide: CodelabProgressesService, useValue: progressSvc },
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

  describe('status of the student', () => {
    beforeEach(() => {
      loginAs('student');
      codelabsServiceMock.getCurrentCodelab.mockReturnValueOnce(
        of({ id: 7, name: 'FizzBuzz', position: 2, subModuleId: 2 }),
      );
    });

    it('lets the student change and save the status of this codelab only', async () => {
      profilesSvc.getMyProfile.mockReturnValueOnce(of(profileIn(2)));
      await create();

      const selects = el.querySelectorAll('select');
      expect(selects).toHaveLength(1);
      expect(selects[0].value).toBe('NOT_STARTED');
      expect(el.querySelector('[data-testid="comments-link"]')).toBeNull();

      selects[0].value = 'DONE';
      selects[0].dispatchEvent(new Event('change'));
      await render();
      expect(progressSvc.updateCodelabProgressStatus).not.toHaveBeenCalled();
      el.querySelector<HTMLButtonElement>('[data-testid="my-status"] .btn-primary')!.click();
      await render();

      expect(progressSvc.updateCodelabProgressStatus).toHaveBeenCalledExactlyOnceWith(70, {
        statusEnum: 'DONE',
      });
      expect(el.querySelector('[data-testid="my-status"]')?.textContent).toContain('Saved');
    });

    it('is read-only when the class is not running', async () => {
      profilesSvc.getMyProfile.mockReturnValueOnce(of(profileIn(2, false)));
      await create();

      expect(el.querySelector('select')).toBeNull();
      expect(el.querySelector('[data-testid="my-status"]')?.textContent).toContain('Not started');
    });

    it('is hidden when the codelab is not in the class of the student', async () => {
      profilesSvc.getMyProfile.mockReturnValueOnce(of(profileIn(99)));
      await create();

      expect(el.querySelector('[data-testid="my-status"]')).toBeNull();
      expect(profilesSvc.getMyCodelabs).not.toHaveBeenCalled();
    });

    it('is hidden for a coach', async () => {
      loginAs('coach');
      await create();

      expect(profilesSvc.getMyProfile).not.toHaveBeenCalled();
      expect(el.querySelector('[data-testid="my-status"]')).toBeNull();
    });
  });

  it('shows an error when the codelab could not be loaded', async () => {
    codelabsServiceMock.getCurrentCodelab.mockReturnValueOnce(throwError(() => new Error('404')));
    await create();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'This codelab could not be loaded.',
    );
  });
});
