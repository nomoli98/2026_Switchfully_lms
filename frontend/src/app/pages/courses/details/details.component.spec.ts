import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { firstValueFrom, of, Subject, throwError } from 'rxjs';import { vi } from 'vitest';
import Keycloak from 'keycloak-js';
import { CoursesService } from '@core/services/courses/courses.service';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { routes } from '../courses.routes';
import { DetailsComponent } from './details.component';


describe('DetailsComponent', () => {
  let fixture: ComponentFixture<DetailsComponent>;
  let component: DetailsComponent;
  let el: HTMLElement;

  const java = { id: 5, name: 'Java' };
  const coursesServiceMock = {
    getCurrentCourse: vi.fn((id: number) => of({ ...java, id })),
    updateCourseName: vi.fn((id: number, request: { name: string }) => of({ id, ...request })),
  };
  const basics = { id: 1, name: 'Basics', subModuleCount: 2, position: 1 };
  const streams = { id: 3, name: 'Streams', subModuleCount: 0, position: 2 };
  const learningModulesServiceMock = {
    getLearningModulesByCourse: vi.fn((_courseId: number) => of([basics])),
    getAllLearningModules: vi.fn(() =>
      of([
        { id: 1, name: 'Basics' },
        { id: 3, name: 'Streams' },
      ]),
    ),
    assignModulesToCourse: vi.fn((_courseId: number, _moduleIds: number[]) =>
      of([basics, streams]),
    ),
    removeModuleFromCourse: vi.fn((_courseId: number, _moduleId: number) => of(undefined)),
  };
  const keycloakMock: { tokenParsed: { realm_access: { roles: string[] } } } = {
    tokenParsed: { realm_access: { roles: ['coach'] } },
  };
  const loginAs = (role: string) =>
    (keycloakMock.tokenParsed = { realm_access: { roles: [role] } });

  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === label);
  const moduleTitles = () =>
    Array.from(el.querySelectorAll('app-module-listing h3')).map((h) => h.textContent?.trim());
  const click = async (target: HTMLElement | undefined) => {
    target!.click();
    await fixture.whenStable();
  };

  const heading = () => el.querySelector('h1')?.textContent?.trim();

  const create = async (courseId: string | number = '5') => {
    fixture = TestBed.createComponent(DetailsComponent);
    component = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('courseId', courseId);
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    loginAs('coach');
    await TestBed.configureTestingModule({
      imports: [DetailsComponent],
      providers: [
        { provide: CoursesService, useValue: coursesServiceMock },
        { provide: LearningModulesService, useValue: learningModulesServiceMock },
        { provide: Keycloak, useValue: keycloakMock },
        provideRouter([]),
      ],
    }).compileComponents();
  });

  it('loads the course of the route id, converted to a number', async () => {
    await create('5');

    expect(coursesServiceMock.getCurrentCourse).toHaveBeenCalledExactlyOnceWith(5);
  });

  it('shows the course name as an editable title', async () => {
    await create();

    expect(heading()).toBe('Java');
    expect(el.querySelector('app-editable-title')).not.toBeNull();
  });

  it('loads the new course when the id changes', async () => {
    await create('5');

    fixture.componentRef.setInput('courseId', '6');
    await fixture.whenStable();

    expect(coursesServiceMock.getCurrentCourse).toHaveBeenLastCalledWith(6);
  });

  it('does not crash and shows no title when the course cannot be loaded', async () => {
    coursesServiceMock.getCurrentCourse.mockReturnValueOnce(throwError(() => new Error('404')));

    await create();

    expect(el.querySelector('app-editable-title')).toBeNull();
    expect(el.querySelector('app-editable-title')).toBeNull();
    expect(el.textContent).toContain('This course could not be loaded.');
  });

  it('shows a loading placeholder while the modules are loading', async () => {
    learningModulesServiceMock.getLearningModulesByCourse.mockReturnValueOnce(
      new Subject<(typeof basics)[]>(),
    );

    fixture = TestBed.createComponent(DetailsComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('courseId', '5');
    fixture.detectChanges();

    expect(el.querySelector('app-module-listing [aria-busy="true"]')).not.toBeNull();
  });

  it('shows an error instead of an empty list when the modules cannot be loaded', async () => {
    learningModulesServiceMock.getLearningModulesByCourse.mockReturnValueOnce(
      throwError(() => new Error('500')),
    );

    await create();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'The modules of this course could not be loaded.',
    );
    expect(el.textContent).not.toContain('No module assigned yet.');
  });

  it('shows the modules of the course', async () => {
    await create('5');

    expect(el.querySelector('app-module-listing')).not.toBeNull();
    expect(learningModulesServiceMock.getLearningModulesByCourse).toHaveBeenCalledExactlyOnceWith(
      5,
    );
    expect(el.querySelector('app-module-listing h3')?.textContent?.trim()).toBe('Basics');
  });

  it('loads the modules of the new course when the id changes', async () => {
    await create('5');

    fixture.componentRef.setInput('courseId', '6');
    await fixture.whenStable();

    expect(learningModulesServiceMock.getLearningModulesByCourse).toHaveBeenLastCalledWith(6);
  });

  it('editName sends the new name for the current course', async () => {
    await create('5');

    await firstValueFrom(component.editName('Java Advanced'));

    expect(coursesServiceMock.updateCourseName).toHaveBeenCalledExactlyOnceWith(5, {
      name: 'Java Advanced',
    });
  });

  it('editName stores the updated course returned by the backend', async () => {
    await create('5');

    await firstValueFrom(component.editName('Java Advanced'));

    expect(component.course.value()).toEqual({ id: 5, name: 'Java Advanced' });
  });

  it('renaming through the title updates the page', async () => {
    await create('5');

    el.querySelector<HTMLButtonElement>('button[aria-label="Edit name"]')!.click();
    await fixture.whenStable();
    const input = el.querySelector<HTMLInputElement>('input[aria-label="Name"]')!;
    input.value = 'Java Advanced';
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));
    await fixture.whenStable();

    expect(coursesServiceMock.updateCourseName).toHaveBeenCalledWith(5, { name: 'Java Advanced' });
    expect(heading()).toBe('Java Advanced');
  });

  describe('assigning modules', () => {
    it('shows the Assign modules button to a coach', async () => {
      await create();

      expect(button('+ Assign modules')).toBeDefined();
      expect(el.querySelector('app-assign-modules')).toBeNull();
    });

    it('hides the Assign modules and Remove buttons from a student', async () => {
      loginAs('student');

      await create();

      expect(button('+ Assign modules')).toBeUndefined();
      expect(button('Remove')).toBeUndefined();
    });

    it('opens the panel and greys out the modules the course already has', async () => {
      await create();

      await click(button('+ Assign modules'));

      expect(el.querySelector('app-assign-modules')).not.toBeNull();
      expect(button('+ Assign modules')).toBeUndefined();
      expect(el.querySelector<HTMLInputElement>('#assign-module-1')!.disabled).toBe(true);
      expect(el.querySelector<HTMLInputElement>('#assign-module-3')!.disabled).toBe(false);
    });

    it('shows the list returned by the backend and closes the panel, without reloading', async () => {
      await create('5');
      await click(button('+ Assign modules'));

      await click(el.querySelector<HTMLInputElement>('#assign-module-3')!);
      await click(button('Assign'));

      expect(learningModulesServiceMock.assignModulesToCourse).toHaveBeenCalledExactlyOnceWith(
        5,
        [3],
      );
      expect(moduleTitles()).toEqual(['Basics', 'Streams']);
      expect(el.querySelector('app-assign-modules')).toBeNull();
      expect(learningModulesServiceMock.getLearningModulesByCourse).toHaveBeenCalledOnce();
    });

    it('opens the panel from the empty state', async () => {
      learningModulesServiceMock.getLearningModulesByCourse.mockReturnValueOnce(of([]));
      await create();

      await click(button('Assign the first module'));

      expect(el.querySelector('app-assign-modules')).not.toBeNull();
    });

    it('closes the panel on Cancel', async () => {
      await create();
      await click(button('+ Assign modules'));

      await click(button('Cancel'));

      expect(el.querySelector('app-assign-modules')).toBeNull();
      expect(button('+ Assign modules')).toBeDefined();
    });
  });

  describe('removing a module', () => {
    it('removes the module after confirmation and reloads the list', async () => {
      await create('5');
      learningModulesServiceMock.getLearningModulesByCourse.mockReturnValueOnce(of([]));

      await click(button('Remove'));
      await click(button('Yes'));

      expect(learningModulesServiceMock.removeModuleFromCourse).toHaveBeenCalledExactlyOnceWith(
        5,
        1,
      );
      expect(learningModulesServiceMock.getLearningModulesByCourse).toHaveBeenCalledTimes(2);
      expect(el.textContent).toContain('No module assigned yet.');
    });

    it('shows an error and keeps the list when the removal fails', async () => {
      learningModulesServiceMock.removeModuleFromCourse.mockReturnValueOnce(
        throwError(() => new Error('500')),
      );
      await create();

      await click(button('Remove'));
      await click(button('Yes'));

      expect(el.querySelector('[role="alert"]')?.textContent).toContain(
        'Could not remove the module. Please try again.',
      );
      expect(moduleTitles()).toEqual(['Basics']);
    });
  });

  describe('routing', () => {
    beforeEach(() => {
      TestBed.configureTestingModule({
        providers: [provideRouter(routes, withComponentInputBinding())],
      });
    });

    it(':courseId/details opens the details page with the id from the URL', async () => {
      const harness = await RouterTestingHarness.create();

      const page = await harness.navigateByUrl('/7/details', DetailsComponent);

      expect(page.courseId()).toBe(7);
      expect(coursesServiceMock.getCurrentCourse).toHaveBeenCalledWith(7);
    });
  });
});
