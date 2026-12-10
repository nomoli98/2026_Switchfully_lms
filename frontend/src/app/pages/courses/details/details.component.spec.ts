import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import Keycloak from 'keycloak-js';
import { CoursesService } from '@core/services/courses/courses.service';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { DetailsComponent } from './details.component';

// jsdom has no scrollIntoView; the magic-select uses it to keep the active option in view.
Element.prototype.scrollIntoView ??= function () {};

describe('Course DetailsComponent', () => {
  let fixture: ComponentFixture<DetailsComponent>;
  let el: HTMLElement;

  const first = { id: 5, name: 'Basics', subModuleCount: 2, position: 1 };
  const second = { id: 6, name: 'OOP', subModuleCount: 0, position: 2 };
  let children: { id: number; name: string }[] = [];

  const parentSvc = {
    getCurrentCourse: vi.fn((id: number) => of({ id, name: 'Java' })),
    updateCourseName: vi.fn((id: number, request: { name: string }) => of({ id, ...request })),
  };
  const childSvc = {
    getLearningModulesByCourse: vi.fn((_parentId: number) => of([...children])),
    getAllLearningModules: vi.fn((..._args: unknown[]) =>
      of([
        { id: 5, name: 'Basics' },
        { id: 6, name: 'OOP' },
      ]),
    ),
    assignModulesToCourse: vi.fn((_parentId: number, _ids: number[]) => {
      children.push(second);
      return of([...children]);
    }),
    removeModuleFromCourse: vi.fn((_parentId: number, childId: number) => {
      children = children.filter((c) => c.id !== childId);
      return of(undefined);
    }),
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
  const addLink = () =>
    Array.from(el.querySelectorAll('a')).find((a) => a.textContent?.trim() === '+ Add new module');

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [DetailsComponent],
      providers: [
        { provide: CoursesService, useValue: parentSvc },
        { provide: LearningModulesService, useValue: childSvc },
        { provide: Keycloak, useValue: keycloakMock },
        provideRouter([]),
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(DetailsComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('courseId', '3');
    await render();
  };

  beforeEach(() => {
    vi.clearAllMocks();
    children = [first];
    loginAs('coach');
  });

  it('loads the course of the route id, converted to a number, and shows its type and title', async () => {
    await create();

    expect(parentSvc.getCurrentCourse).toHaveBeenCalledExactlyOnceWith(3);
    expect(el.querySelector('app-detail-header .text-uppercase')?.textContent?.trim()).toBe(
      'Course',
    );
    expect(el.querySelector('h1')?.textContent?.trim()).toBe('Java');
  });

  it('shows an error when the course could not be loaded', async () => {
    parentSvc.getCurrentCourse.mockReturnValueOnce(throwError(() => new Error('404')));
    await create();

    expect(el.querySelector('app-detail-header [role="alert"]')?.textContent).toContain(
      'could not be loaded',
    );
  });

  it('lists the associated items', async () => {
    await create();

    expect(childSvc.getLearningModulesByCourse).toHaveBeenCalledWith(3);
    expect(rowNames()).toEqual([first.name]);
  });

  describe('as a coach', () => {
    it('shows the assign select, the add-new link and the edit button', async () => {
      await create();

      expect(childSvc.getAllLearningModules).toHaveBeenCalled();
      expect(el.textContent).toContain('Assign existing modules');
      expect(addLink()?.getAttribute('href')).toBe('/modules/course/3/new');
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

      expect(childSvc.assignModulesToCourse).toHaveBeenCalledExactlyOnceWith(3, [6]);
      expect(rowNames()).toEqual([first.name, second.name]);
    });

    it('asks for confirmation before unassigning, then unassigns and refreshes the listing', async () => {
      await create();

      el.querySelector<HTMLButtonElement>(
        `button[aria-label="Remove ${first.name} from this course"]`,
      )!.click();
      await render();

      expect(el.querySelector('[role="alertdialog"]')?.textContent).toContain(
        `Remove “${first.name}” from this course?`,
      );
      expect(childSvc.removeModuleFromCourse).not.toHaveBeenCalled();

      el.querySelector<HTMLButtonElement>('[role="alertdialog"] .btn-danger')!.click();
      await render();

      expect(childSvc.removeModuleFromCourse).toHaveBeenCalledExactlyOnceWith(3, first.id);
      expect(el.querySelector('[role="alertdialog"]')).toBeNull();
      expect(rowNames()).toEqual([]);
    });

    it('unassigns nothing when the coach cancels', async () => {
      await create();

      el.querySelector<HTMLButtonElement>(
        `button[aria-label="Remove ${first.name} from this course"]`,
      )!.click();
      await render();
      button('Cancel')!.click();
      await render();

      expect(childSvc.removeModuleFromCourse).not.toHaveBeenCalled();
      expect(rowNames()).toEqual([first.name]);
    });
  });

  describe('as a student', () => {
    beforeEach(() => loginAs('student'));

    it('only shows the title and the listing, read-only', async () => {
      await create();

      expect(el.querySelector('app-assign-select')).toBeNull();
      expect(addLink()).toBeUndefined();
      expect(el.querySelector('button[aria-label="Edit name"]')).toBeNull();
      expect(el.querySelector('button.btn-outline-danger')).toBeNull();
      expect(childSvc.getAllLearningModules).not.toHaveBeenCalled();
      expect(rowNames()).toEqual([first.name]);
    });
  });
});
