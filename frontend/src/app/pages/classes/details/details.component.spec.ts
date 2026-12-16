import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import Keycloak from 'keycloak-js';
import { ClassesService } from '@core/services/classes/classes.service';
import { CoursesService } from '@core/services/courses/courses.service';
import { UserService } from '@core/services/user/user.service';
import { CodelabProgressesService } from '@core/services/codelabProgresses/codelab-progresses.service';
import { DetailsComponent } from './details.component';

// jsdom has no scrollIntoView; the magic-select uses it to keep the active option in view.
Element.prototype.scrollIntoView ??= function () {};

describe('Class DetailsComponent', () => {
  let fixture: ComponentFixture<DetailsComponent>;
  let el: HTMLElement;

  const first = { id: 5, name: 'Java', moduleCount: 2 };
  const second = { id: 6, name: 'Angular', moduleCount: 0 };
  let children: { id: number; name: string }[] = [];

  // CLA-4: coaches of the class, and the logged-in user (GET /users/me).
  const carl = { id: 1, email: 'coach@lms.be', displayName: 'Coach Carl' };
  const dana = { id: 4, email: 'dana@lms.be', displayName: 'Dana' };
  let coachesOfClass: { id: number; email: string; displayName: string }[] = [];
  let me: { id: number; email: string; displayName: string } = carl;

  const parentSvc = {
    getCurrentClass: vi.fn((id: number) => of({ id, name: 'Java 2026' })),
    getClassOverview: vi.fn((id: number) =>
      of({
        id,
        name: 'Java 2026',
        startDate: '2026-01-01',
        endDate: '2026-06-30',
        coaches: [...coachesOfClass],
        students: [
          { id: 3, email: 'zoe@lms.be', displayName: 'Zoe' },
          { id: 2, email: 'anna@lms.be', displayName: 'Anna' },
        ],
      }),
    ),
    updateClassName: vi.fn((id: number, request: { name: string }) => of({ id, ...request })),
    getAssignableCoaches: vi.fn((_classId: number) =>
      of([
        {
          keycloakId: 'kc-carl',
          displayName: carl.displayName,
          email: carl.email,
          assigned: coachesOfClass.some((c) => c.id === carl.id),
        },
        {
          keycloakId: 'kc-dana',
          displayName: dana.displayName,
          email: dana.email,
          assigned: coachesOfClass.some((c) => c.id === dana.id),
        },
      ]),
    ),
    assignCoaches: vi.fn((_classId: number, request: { keycloakIds: string[] }) => {
      if (request.keycloakIds.includes('kc-dana')) coachesOfClass.push(dana);
      return of(undefined);
    }),
    removeCoach: vi.fn((_classId: number, coachId: number) => {
      coachesOfClass = coachesOfClass.filter((c) => c.id !== coachId);
      return of(undefined);
    }),
  };
  const userSvc = { getCurrentUser: vi.fn(() => of(me)) };
  const childSvc = {
    getCoursesByClass: vi.fn((_parentId: number) => of([...children])),
    getAvailableCoursesForClass: vi.fn((..._args: unknown[]) =>
      of(children.some((c) => c.id === second.id) ? [] : [second]),
    ),
    assignCoursesToClass: vi.fn((_parentId: number, _request: unknown) => {
      children.push(second);
      return of(undefined);
    }),
    removeCourseFromClass: vi.fn((_parentId: number, childId: number) => {
      children = children.filter((c) => c.id !== childId);
      return of(undefined);
    }),
  };
  const progressSvc = {
    getProgressAveragesOfClass: vi.fn((classId: number) =>
      of({
        classId,
        className: 'Java 2026',
        averagePercentage: 75,
        students: [
          { studentId: 2, displayName: 'Anna', percentage: 50 },
          { studentId: 3, displayName: 'Zoe', percentage: 100 },
        ],
      }),
    ),
  };
  const keycloakMock = { tokenParsed: { realm_access: { roles: ['coach'] } } };
  const loginAs = (role: string) =>
    (keycloakMock.tokenParsed = { realm_access: { roles: [role] } });

  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
  };
  const rowNames = () =>
    Array.from(el.querySelectorAll('[data-testid="item-row"] h3')).map((h) =>
      h.textContent?.trim(),
    );
  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find((b) =>
      b.textContent?.replace(/\s+/g, ' ').trim().startsWith(label),
    );
  const names = (testId: string) =>
    Array.from(el.querySelectorAll(`[data-testid="${testId}"] .fw-semibold.text-truncate`)).map(
      (n) => n.textContent?.trim(),
    );
  const coachCard = () => el.querySelector<HTMLElement>('[aria-labelledby="coaches-heading"]')!;
  const removeCoachButton = (name: string) =>
    coachCard().querySelector<HTMLButtonElement>(
      `button[aria-label="Remove ${name} from this class"]`,
    );
  const dialog = () => el.querySelector<HTMLElement>('[role="alertdialog"]');
  const addLink = () =>
    Array.from(el.querySelectorAll('a')).find((a) => a.textContent?.trim() === '+ Add new course');

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [DetailsComponent],
      providers: [
        { provide: ClassesService, useValue: parentSvc },
        { provide: CoursesService, useValue: childSvc },
        { provide: UserService, useValue: userSvc },
        { provide: CodelabProgressesService, useValue: progressSvc },
        { provide: Keycloak, useValue: keycloakMock },
        provideRouter([]),
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(DetailsComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('classId', '3');
    await render();
  };

  beforeEach(() => {
    vi.clearAllMocks();
    children = [first];
    coachesOfClass = [carl];
    me = carl;
    loginAs('coach');
  });

  it('loads the class of the route id, converted to a number, and shows its type and title', async () => {
    await create();

    expect(parentSvc.getCurrentClass).toHaveBeenCalledExactlyOnceWith(3);
    expect(el.querySelector('app-detail-header .text-uppercase')?.textContent?.trim()).toBe(
      'Class',
    );
    expect(el.querySelector('h1')?.textContent?.trim()).toBe('Java 2026');
  });

  it('shows an error when the class could not be loaded', async () => {
    parentSvc.getCurrentClass.mockReturnValueOnce(throwError(() => new Error('404')));
    await create();

    expect(el.querySelector('app-detail-header [role="alert"]')?.textContent).toContain(
      'could not be loaded',
    );
  });

  it('lists the associated items', async () => {
    await create();

    expect(childSvc.getCoursesByClass).toHaveBeenCalledWith(3);
    expect(rowNames()).toEqual([first.name]);
  });

  it('loads the overview of the class of the route id', async () => {
    await create();

    expect(parentSvc.getClassOverview).toHaveBeenCalledExactlyOnceWith(3);
  });

  it('shows the coaches of the class', async () => {
    await create();

    expect(names('coach-row')).toEqual(['Coach Carl']);
  });

  it('shows the students of the class, sorted by name', async () => {
    await create();

    expect(names('student-row')).toEqual(['Anna', 'Zoe']);
    expect(el.querySelector('[data-testid="student-row"]')?.textContent).toContain('anna@lms.be');
  });

  it('shows an empty message when the class has no students', async () => {
    parentSvc.getClassOverview.mockReturnValueOnce(
      of({ id: 3, name: 'Java 2026', startDate: '', endDate: '', coaches: [], students: [] }),
    );
    await create();

    expect(names('student-row')).toEqual([]);
    expect(el.textContent).toContain('No student in this class yet.');
  });

  it('shows an error when the coaches and students could not be loaded', async () => {
    parentSvc.getClassOverview.mockReturnValueOnce(throwError(() => new Error('500')));
    await create();

    expect(el.textContent).toContain('The coaches could not be loaded.');
    expect(el.textContent).toContain('The students could not be loaded.');
  });

  it('keeps the courses listing below the coaches and students', async () => {
    await create();

    const students = el.querySelector('[data-testid="student-row"]')!;
    const courses = el.querySelector('app-item-listing')!;
    expect(
      students.compareDocumentPosition(courses) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
  });

  describe('as a coach', () => {
    it('can click through to the profile of each student', async () => {
      await create();

      const links = Array.from(el.querySelectorAll('[data-testid="student-row"] a'));
      expect(links.map((a) => a.getAttribute('href'))).toEqual([
        '/users/2/profile',
        '/users/3/profile',
      ]);
    });

    const progressBars = () =>
      Array.from(el.querySelectorAll('[data-testid="student-row"] [role="progressbar"]'));

    it('shows the progress of each student, green when everything is done', async () => {
      await create();

      expect(progressSvc.getProgressAveragesOfClass).toHaveBeenCalledExactlyOnceWith(3);
      expect(
        progressBars().map((bar) => [
          bar.getAttribute('aria-label'),
          bar.getAttribute('aria-valuenow'),
          bar.querySelector('.progress-bar')!.classList.contains('bg-success'),
        ]),
      ).toEqual([
        ['Progress of Anna', '50', false],
        ['Progress of Zoe', '100', true],
      ]);
    });

    it('shows no bar for a student without progress', async () => {
      progressSvc.getProgressAveragesOfClass.mockReturnValueOnce(
        of({
          classId: 3,
          className: 'Java 2026',
          averagePercentage: 50,
          students: [{ studentId: 2, displayName: 'Anna', percentage: 50 }],
        }),
      );
      await create();

      expect(names('student-row')).toEqual(['Anna', 'Zoe']);
      expect(progressBars().length).toBe(1);
    });

    it('still lists the students when the progress could not be loaded', async () => {
      progressSvc.getProgressAveragesOfClass.mockReturnValueOnce(
        throwError(() => new Error('500')),
      );
      await create();

      expect(el.textContent).toContain('Progress could not be loaded.');
      expect(names('student-row')).toEqual(['Anna', 'Zoe']);
      expect(progressBars().length).toBe(0);
    });

    it('shows the assign select, the add-new link and the edit button', async () => {
      await create();

      expect(childSvc.getAvailableCoursesForClass).toHaveBeenCalledWith(3);
      expect(el.textContent).toContain('Assign existing courses');
      expect(addLink()?.getAttribute('href')).toBe('/courses/class/3/new');
      expect(el.querySelector('button[aria-label="Edit name"]')).not.toBeNull();
    });

    it('assigns the selected items and shows them in the listing', async () => {
      await create();

      el.querySelector<HTMLElement>('app-assign-select [role="combobox"]')!.click();
      await render();
      Array.from(el.querySelectorAll<HTMLElement>('[role="option"]'))
        .find((o) => o.textContent?.trim() === second.name)!
        .click();
      await render();
      button('Assign')!.click();
      await render();

      expect(childSvc.assignCoursesToClass).toHaveBeenCalledExactlyOnceWith(3, { courseIds: [6] });
      expect(rowNames()).toEqual([first.name, second.name]);
    });

    it('asks for confirmation before unassigning, then unassigns and refreshes the listing', async () => {
      await create();

      el.querySelector<HTMLButtonElement>(
        `button[aria-label="Remove ${first.name} from this class"]`,
      )!.click();
      await render();

      expect(el.querySelector('[role="alertdialog"]')?.textContent).toContain(
        `Remove “${first.name}” from this class?`,
      );
      expect(childSvc.removeCourseFromClass).not.toHaveBeenCalled();

      el.querySelector<HTMLButtonElement>('[role="alertdialog"] .btn-danger')!.click();
      await render();

      expect(childSvc.removeCourseFromClass).toHaveBeenCalledExactlyOnceWith(3, first.id);
      expect(el.querySelector('[role="alertdialog"]')).toBeNull();
      expect(rowNames()).toEqual([]);
    });

    it('unassigns nothing when the coach cancels', async () => {
      await create();

      el.querySelector<HTMLButtonElement>(
        `button[aria-label="Remove ${first.name} from this class"]`,
      )!.click();
      await render();
      button('Cancel')!.click();
      await render();

      expect(childSvc.removeCourseFromClass).not.toHaveBeenCalled();
      expect(rowNames()).toEqual([first.name]);
    });
  });

  describe('the coaches card, as a coach of this class', () => {
    const openCoachSelect = async () => {
      coachCard().querySelector<HTMLElement>('app-assign-select [role="combobox"]')!.click();
      await render();
    };
    const coachOptions = () =>
      Array.from(coachCard().querySelectorAll<HTMLElement>('[role="option"]'));
    const confirm = async () => {
      dialog()!.querySelector<HTMLButtonElement>('.btn-danger')!.click();
      await render();
    };

    it('shows an "Add coaches" select with every coach, the ones already in the class greyed out', async () => {
      await create();

      expect(userSvc.getCurrentUser).toHaveBeenCalledOnce();
      expect(parentSvc.getAssignableCoaches).toHaveBeenCalledExactlyOnceWith(3);
      await openCoachSelect();
      expect(coachOptions().map((o) => o.textContent?.trim())).toEqual([
        'Coach Carl (coach@lms.be)',
        'Dana (dana@lms.be)',
      ]);
      expect(coachOptions().map((o) => o.getAttribute('aria-disabled'))).toEqual(['true', null]);
    });

    it('adds the picked coaches, then reloads the coaches and the select', async () => {
      await create();

      await openCoachSelect();
      coachOptions()
        .find((o) => o.textContent?.includes('Dana'))!
        .click();
      await render();
      Array.from(coachCard().querySelectorAll('button'))
        .find((b) => b.textContent?.trim().startsWith('Assign'))!
        .click();
      await render();

      expect(parentSvc.assignCoaches).toHaveBeenCalledExactlyOnceWith(3, {
        keycloakIds: ['kc-dana'],
      });
      expect(names('coach-row')).toEqual(['Coach Carl', 'Dana']);
      expect(parentSvc.getAssignableCoaches).toHaveBeenCalledTimes(2);
    });

    it('asks for confirmation before removing a coach, then removes him and reloads the coaches', async () => {
      coachesOfClass = [carl, dana];
      await create();

      removeCoachButton('Dana')!.click();
      await render();
      expect(dialog()?.textContent).toContain('Remove “Dana” from this class?');
      expect(parentSvc.removeCoach).not.toHaveBeenCalled();

      await confirm();

      expect(parentSvc.removeCoach).toHaveBeenCalledExactlyOnceWith(3, dana.id);
      expect(dialog()).toBeNull();
      expect(names('coach-row')).toEqual(['Coach Carl']);
    });

    it('removes nobody when the coach cancels', async () => {
      coachesOfClass = [carl, dana];
      await create();

      removeCoachButton('Dana')!.click();
      await render();
      button('Cancel')!.click();
      await render();

      expect(parentSvc.removeCoach).not.toHaveBeenCalled();
      expect(names('coach-row')).toEqual(['Coach Carl', 'Dana']);
    });

    it('cannot remove the last coach of the class', async () => {
      await create();

      const remove = removeCoachButton('Coach Carl')!;
      expect(remove.disabled).toBe(true);
      expect(remove.closest('[title]')?.getAttribute('title')).toBe(
        'A class needs at least one coach.',
      );
    });

    it('explains a refusal of the backend, e.g. when another coach removed someone meanwhile', async () => {
      coachesOfClass = [carl, dana];
      parentSvc.removeCoach.mockReturnValueOnce(
        throwError(() => new HttpErrorResponse({ status: 409 })),
      );
      await create();

      removeCoachButton('Dana')!.click();
      await render();
      await confirm();

      expect(dialog()?.querySelector('[role="alert"]')?.textContent).toContain(
        'A class needs at least one coach.',
      );
    });

    it('warns a coach who removes himself, then keeps him on the page without the coach controls', async () => {
      coachesOfClass = [carl, dana];
      await create();

      removeCoachButton('Coach Carl')!.click();
      await render();
      expect(dialog()?.textContent).toContain(
        'You will no longer be able to manage the coaches of this class.',
      );
      await confirm();

      expect(parentSvc.removeCoach).toHaveBeenCalledExactlyOnceWith(3, carl.id);
      expect(names('coach-row')).toEqual(['Dana']);
      expect(coachCard().querySelector('app-assign-select')).toBeNull();
      expect(coachCard().querySelector('button')).toBeNull();
    });
  });

  describe('the coaches card, as a coach of another class', () => {
    beforeEach(() => (me = { id: 99, email: 'other@lms.be', displayName: 'Other Coach' }));

    it('shows the coaches read-only', async () => {
      await create();

      expect(names('coach-row')).toEqual(['Coach Carl']);
      expect(coachCard().querySelector('app-assign-select')).toBeNull();
      expect(coachCard().querySelector('button')).toBeNull();
      expect(parentSvc.getAssignableCoaches).not.toHaveBeenCalled();
    });
  });

  describe('as a student', () => {
    beforeEach(() => {
      loginAs('student');
      me = { id: 2, email: 'anna@lms.be', displayName: 'Anna' };
    });

    it('sees the coaches read-only', async () => {
      await create();

      expect(names('coach-row')).toEqual(['Coach Carl']);
      expect(coachCard().querySelector('app-assign-select')).toBeNull();
      expect(coachCard().querySelector('button')).toBeNull();
      expect(userSvc.getCurrentUser).not.toHaveBeenCalled();
      expect(parentSvc.getAssignableCoaches).not.toHaveBeenCalled();
    });

    it('only shows the title and the listing, read-only', async () => {
      await create();

      expect(el.querySelector('app-assign-select')).toBeNull();
      expect(addLink()).toBeUndefined();
      expect(el.querySelector('button[aria-label="Edit name"]')).toBeNull();
      expect(el.querySelector('button.btn-outline-danger')).toBeNull();
      expect(childSvc.getAvailableCoursesForClass).not.toHaveBeenCalled();
      expect(rowNames()).toEqual([first.name]);
    });

    it('sees the students but cannot click through to their profile', async () => {
      await create();

      expect(names('student-row')).toEqual(['Anna', 'Zoe']);
      expect(el.querySelector('[data-testid="student-row"] a')).toBeNull();
    });

    it('does not load or see the progress of the other students', async () => {
      await create();

      expect(progressSvc.getProgressAveragesOfClass).not.toHaveBeenCalled();
      expect(el.querySelector('[data-testid="student-row"] [role="progressbar"]')).toBeNull();
    });
  });
});
