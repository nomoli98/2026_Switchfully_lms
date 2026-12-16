import { Router } from '@angular/router';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { CoursesService } from '@core/services/courses/courses.service';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { PrefilledCreateComponent } from './prefilled-create.component';

describe('Module PrefilledCreateComponent', () => {
  let fixture: ComponentFixture<PrefilledCreateComponent>;
  let el: HTMLElement;

  const coursesServiceMock = {
    getCurrentCourse: vi.fn((id: number) => of({ id, name: 'Java' })),
    // CHANGED: new in this mock
    getAllCourses: vi.fn(() =>
      of([
        { id: 3, name: 'Java', moduleCount: 2 },
        { id: 4, name: 'Angular', moduleCount: 0 },
      ]),
    ),
  };
  const learningModulesServiceMock = {
    // CHANGED: replaces the createLearningModule and assignModulesToCourse mocks
    createLearningModuleInCourse: vi.fn((request: { name: string }, _courseId: number) =>
      of({ id: 9, ...request }),
    ),
  };

  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    vi.spyOn(Router.prototype, 'navigate').mockResolvedValue(true);
    await TestBed.configureTestingModule({
      imports: [PrefilledCreateComponent],
      providers: [
        { provide: CoursesService, useValue: coursesServiceMock },
        { provide: LearningModulesService, useValue: learningModulesServiceMock },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(PrefilledCreateComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('courseId', '3');
    await render();
  });

  it('names the course the module will be added to', () => {
    expect(coursesServiceMock.getCurrentCourse).toHaveBeenCalledExactlyOnceWith(3);
    expect(el.textContent).toContain('Create new module in Java');
  });

  // CHANGED: new test
  it('only offers the course from the route', () => {
    const options = Array.from(el.querySelector('select')!.options);

    expect(options.map((option) => option.textContent?.trim())).toEqual(['Java']);
  });

  // CHANGED: now checks createLearningModuleInCourse
  it('creates the module in the course from the route, then opens its detail page', async () => {
    const input = el.querySelector<HTMLInputElement>('input')!;
    input.value = 'Streams';
    input.dispatchEvent(new Event('input'));
    await render();

    el.querySelector<HTMLFormElement>('form')!.dispatchEvent(new Event('submit'));
    await render();

    expect(learningModulesServiceMock.createLearningModuleInCourse).toHaveBeenCalledExactlyOnceWith(
      { name: 'Streams' },
      3,
    );
    expect(Router.prototype.navigate).toHaveBeenCalledExactlyOnceWith(['/modules', 9, 'details']);
  });
});
