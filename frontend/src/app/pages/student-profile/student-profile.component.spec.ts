import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Location } from '@angular/common';
import { provideRouter } from '@angular/router';
import { signal } from '@angular/core';
import { CommentNotificationResponse } from '@core/dtos/responses/codelabComments/comment-notification.response';
import { CommentNotificationsService } from '@core/services/commentNotifications/comment-notifications.service';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { CodelabProgressStatusEnum } from '@core/enums/codelab-progress-status.enum';
import { StudentProfileResponse } from '@core/dtos/responses/studentProfiles/student-profile.response';
import { StudentProfilesService } from '@core/services/studentProfiles/student-profiles.service';
import { StudentProfileComponent } from './student-profile.component';

// CHANGED: new, for the tests on the new comments
const notification = (
  overrides: Partial<CommentNotificationResponse> = {},
): CommentNotificationResponse => ({
  codelabId: 1,
  codelabName: 'FizzBuzz',
  enrollmentId: 12,
  studentName: 'Anna',
  unreadCount: 1,
  latestAuthorName: 'Anna',
  latestContent: 'Help',
  latestCreatedAt: '2026-12-15T10:00:00',
  classId: 1,
  studentId: 4,
  subModuleId: 7,
  ...overrides,
});

describe('StudentProfileComponent', () => {
  let fixture: ComponentFixture<StudentProfileComponent>;
  let el: HTMLElement;

  // "Basics" is in both courses
  const PROFILE: StudentProfileResponse = {
    id: 4,
    email: 'anna.bauer@lms.be',
    displayName: 'Anna Bauer',
    coach: false,
    currentClass: {
      enrollmentId: 12,
      classId: 10,
      className: 'Java',
      startDate: '2026-09-01',
      endDate: '2027-02-26',
      running: true,
      done: 2,
      total: 4,
      percentage: 50,
      courses: [
        {
          id: 1,
          name: 'Backend',
          moduleCount: 1,
          done: 1,
          total: 3,
          percentage: 33,
          state: 'IN_PROGRESS',
          lastActivityAt: '2026-12-11T16:30:00',
        },
        {
          id: 2,
          name: 'Frontend',
          moduleCount: 2,
          done: 0,
          total: 4,
          percentage: 0,
          state: 'NOT_STARTED',
          lastActivityAt: null,
        },
      ],
      modules: [
        { id: 5, name: 'Basics', courseId: 1, done: 1, total: 3, percentage: 33 },
        { id: 5, name: 'Basics', courseId: 2, done: 1, total: 3, percentage: 33 },
        { id: 6, name: 'Angular', courseId: 2, done: 0, total: 1, percentage: 0 },
      ],
      subModules: [{ id: 7, name: 'Variables', moduleId: 5, done: 1, total: 2, percentage: 50 }],
    },
    pastClasses: [
      {
        classId: 9,
        className: 'Git course',
        startDate: '2025-01-06',
        endDate: '2025-06-27',
        finalAverage: 92,
      },
    ],
  };

  const profilesSvc = {
    getProfile: vi.fn(() => of(PROFILE)),
    getCodelabs: vi.fn(() =>
      of([
        {
          id: 1,
          progressId: 50,
          name: 'FizzBuzz',
          status: CodelabProgressStatusEnum.STUCK,
          lastActivityAt: null,
        },
      ]),
    ),
  };
  const notifications = signal<CommentNotificationResponse[]>([]);
  const locationMock = { back: vi.fn() };

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [StudentProfileComponent],
      providers: [
        provideRouter([]),
        { provide: StudentProfilesService, useValue: profilesSvc },
        { provide: CommentNotificationsService, useValue: { notifications } },
        { provide: Location, useValue: locationMock },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(StudentProfileComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('userId', '4');
    fixture.detectChanges();
    await fixture.whenStable();
  };

  beforeEach(() => {
    vi.clearAllMocks();
    notifications.set([]);
  });

  it('loads the profile of the route id, converted to a number', async () => {
    await create();

    expect(profilesSvc.getProfile).toHaveBeenCalledExactlyOnceWith(4);
  });

  it('shows the name, email and initials of the student', async () => {
    await create();

    expect(el.querySelector('h1')?.textContent?.trim()).toBe('Anna Bauer');
    expect(el.textContent).toContain('anna.bauer@lms.be');
    expect(el.querySelector('.lms-avatar')?.textContent?.trim()).toBe('AB');
  });

  it('shows an error when the profile could not be loaded', async () => {
    profilesSvc.getProfile.mockReturnValueOnce(throwError(() => new Error('404')));
    await create();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('could not be loaded');
    expect(el.querySelector('h1')).toBeNull();
  });

  it('goes back to the previous page', async () => {
    await create();

    (el.querySelector('button') as HTMLButtonElement).click();

    expect(locationMock.back).toHaveBeenCalledOnce();
  });

  const rows = (type: string) =>
    Array.from(el.querySelectorAll<HTMLElement>(`[data-testid="${type}-row"]`));
  const open = async (row: HTMLElement) => {
    row.querySelector('button')!.click();
    await fixture.whenStable();
    fixture.detectChanges();
  };

  it('shows the average of the class and one row per course', async () => {
    await create();

    const average = el.querySelector('[data-testid="class-average"]');
    expect(average?.textContent).toContain('Progress in Java');
    expect(average?.textContent).toContain('2 of 4 codelabs done');
    expect(average?.querySelector('[role="progressbar"]')?.getAttribute('aria-valuenow')).toBe(
      '50',
    );

    const [backend, frontend] = rows('course');
    expect(backend.textContent).toContain('In progress');
    expect(backend.textContent).toContain('1 module');
    expect(backend.textContent).toContain('33%');
    expect(backend.textContent).toContain('Last activity 11 Dec 2026');
    expect(frontend.textContent).toContain('Not started');
    expect(frontend.textContent).toContain('2 modules');
    expect(frontend.textContent).not.toContain('Last activity');
    expect(rows('module').length).toBe(0);
  });

  it('unfolds a course down to its codelabs, which are only loaded when opened', async () => {
    await create();

    await open(rows('course')[0]);
    await open(rows('module')[0]);
    expect(profilesSvc.getCodelabs).not.toHaveBeenCalled();

    await open(rows('sub-module')[0]);
    expect(profilesSvc.getCodelabs).toHaveBeenCalledExactlyOnceWith(4, 7);
    expect(rows('codelab')[0].textContent).toContain('FizzBuzz');
    expect(rows('codelab')[0].textContent).toContain('Stuck');
    expect(el.querySelector('select')).toBeNull();
    expect(
      rows('codelab')[0].querySelector('[data-testid="comments-link"]')?.getAttribute('href'),
    ).toBe('/codelabs/1/details#thread-12');

    await open(rows('course')[0]);
    expect(rows('module').length).toBe(0);
  });

  // CHANGED: new test
  it('links every course, module and sub module to its details page', async () => {
    await create();
    const href = (type: string) =>
      el.querySelector(`[data-testid="${type}-link"]`)?.getAttribute('href');

    expect(href('course')).toBe('/courses/1/details');
    await open(rows('course')[0]);
    expect(href('module')).toBe('/modules/5/details');
    await open(rows('module')[0]);
    expect(href('sub-module')).toBe('/sub-modules/7/details');
  });

  // CHANGED: new test
  it('shows the new comments on every level that leads to the codelab', async () => {
    notifications.set([notification({ unreadCount: 2 }), notification({ enrollmentId: 99 })]);
    await create();
    const pill = (row: HTMLElement) =>
      row.querySelector<HTMLElement>('[data-testid="new-comments"]');

    expect(pill(rows('course')[0])?.textContent).toContain('2 new');
    await open(rows('course')[1]);
    const [basics, angular] = rows('module');
    expect(pill(basics)?.textContent).toContain('2 new');
    expect(pill(angular)).toBeNull();

    await open(basics);
    expect(pill(rows('sub-module')[0])?.textContent).toContain('2 new');
    expect(pill(rows('sub-module')[0])?.tagName).toBe('SPAN');

    await open(rows('sub-module')[0]);
    expect(pill(rows('codelab')[0])?.getAttribute('href')).toBe('/codelabs/1/details#thread-12');
  });

  it('opens a module shared by two courses only in the course that was clicked', async () => {
    await create();

    await open(rows('course')[0]);
    await open(rows('course')[1]);
    expect(rows('module').length).toBe(3);

    await open(rows('module')[0]);
    expect(rows('sub-module').length).toBe(1);
  });

  it('shows an error when the codelabs could not be loaded', async () => {
    profilesSvc.getCodelabs.mockReturnValueOnce(throwError(() => new Error('500')));
    await create();

    await open(rows('course')[0]);
    await open(rows('module')[0]);
    await open(rows('sub-module')[0]);

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'codelabs could not be loaded',
    );
  });

  it('says so when a class has no courses', async () => {
    profilesSvc.getProfile.mockReturnValueOnce(
      of({
        ...PROFILE,
        currentClass: { ...PROFILE.currentClass!, courses: [], modules: [], subModules: [] },
      }),
    );
    await create();

    expect(el.textContent).toContain('This class has no courses yet.');
  });

  it('says so when a course, a module or a sub module is empty', async () => {
    profilesSvc.getProfile.mockReturnValueOnce(
      of({ ...PROFILE, currentClass: { ...PROFILE.currentClass!, modules: [], subModules: [] } }),
    );
    await create();
    await open(rows('course')[0]);
    expect(el.textContent).toContain('No modules in this course.');
    TestBed.resetTestingModule();

    profilesSvc.getCodelabs.mockReturnValueOnce(of([]));
    await create();
    await open(rows('course')[1]);
    await open(rows('module')[1]);
    expect(el.textContent).toContain('No sub modules in this module.');

    await open(rows('module')[0]);
    await open(rows('sub-module')[0]);
    expect(el.textContent).toContain('No codelabs in this sub module.');
  });

  it('shows the previous classes with their final average', async () => {
    await create();

    const past = el.querySelector('[data-testid="past-class"]');
    expect(past?.textContent).toContain('Git course');
    expect(past?.textContent).toContain('Final average 92%');
  });

  it('says so when the student is not in a class', async () => {
    profilesSvc.getProfile.mockReturnValueOnce(
      of({ ...PROFILE, currentClass: null, pastClasses: [] }),
    );
    await create();

    expect(el.textContent).toContain('not in a class right now');
    expect(el.textContent).not.toContain('Previous classes');
  });

  it('shows a coach as "Coach", without any message about a class', async () => {
    profilesSvc.getProfile.mockReturnValueOnce(
      of({ ...PROFILE, coach: true, currentClass: null, pastClasses: [] }),
    );
    await create();

    expect(el.querySelector('.lms-pill')?.textContent?.trim()).toBe('Coach');
    expect(el.textContent).not.toContain('not in a class');
    expect(el.querySelectorAll('.lms-card').length).toBe(1);
  });
});
