import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { firstValueFrom, of, throwError } from 'rxjs';
import { vi } from 'vitest';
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
  const learningModulesServiceMock = {
    getLearningModulesByCourse: vi.fn((_courseId: number) =>
      of([{ id: 1, name: 'Basics', subModuleCount: 2, position: 1 }]),
    ),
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
    await TestBed.configureTestingModule({
      imports: [DetailsComponent],
      providers: [
        { provide: CoursesService, useValue: coursesServiceMock },
        { provide: LearningModulesService, useValue: learningModulesServiceMock },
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
