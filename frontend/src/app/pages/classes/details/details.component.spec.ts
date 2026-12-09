import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import Keycloak from 'keycloak-js';
import { ClassesService } from '@core/services/classes/classes.service';
import { CoursesService } from '@core/services/courses/courses.service';
import { DetailsComponent } from './details.component';

// jsdom has no scrollIntoView; the magic-select uses it to keep the active option in view.
Element.prototype.scrollIntoView ??= function () {};

describe('Class DetailsComponent', () => {
  let fixture: ComponentFixture<DetailsComponent>;
  let el: HTMLElement;

  const first = { id: 5, name: 'Java', moduleCount: 2 };
  const second = { id: 6, name: 'Angular', moduleCount: 0 };
  let children: { id: number; name: string }[] = [];

  const parentSvc = {
    getCurrentClass: vi.fn((id: number) => of({ id, name: 'Java 2026' })),
    updateClassName: vi.fn((id: number, request: { name: string }) => of({ id, ...request })),
  };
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
    Array.from(el.querySelectorAll('a')).find((a) => a.textContent?.trim() === '+ Add new course');

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [DetailsComponent],
      providers: [
        { provide: ClassesService, useValue: parentSvc },
        { provide: CoursesService, useValue: childSvc },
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

  describe('as a coach', () => {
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

  describe('as a student', () => {
    beforeEach(() => loginAs('student'));

    it('only shows the title and the listing, read-only', async () => {
      await create();

      expect(el.querySelector('app-assign-select')).toBeNull();
      expect(addLink()).toBeUndefined();
      expect(el.querySelector('button[aria-label="Edit name"]')).toBeNull();
      expect(el.querySelector('button.btn-outline-danger')).toBeNull();
      expect(childSvc.getAvailableCoursesForClass).not.toHaveBeenCalled();
      expect(rowNames()).toEqual([first.name]);
    });
  });
});
