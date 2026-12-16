import { Router } from '@angular/router';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';
import { CoursesService } from '@core/services/courses/courses.service';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { LearningModuleResponse } from '@core/dtos/responses/learningModules/learning-module.response';
import { CreateComponent } from './create.component';

describe('CreateComponent (learning module)', () => {
  let fixture: ComponentFixture<CreateComponent>;
  let el: HTMLElement;

  const learningModulesServiceMock = {
    // CHANGED: mock was createLearningModule
    createLearningModuleInCourse: vi.fn((request: { name: string }, _courseId: number) =>
      of({ id: 10, ...request }),
    ),
  };
  // CHANGED: new mock
  const coursesServiceMock = {
    getAllCourses: vi.fn(() =>
      of([
        { id: 3, name: 'Java', moduleCount: 2 },
        { id: 4, name: 'Angular', moduleCount: 0 },
      ]),
    ),
  };

  const nameInput = () => el.querySelector<HTMLInputElement>('input[type="text"]')!;
  const courseSelect = () => el.querySelector<HTMLSelectElement>('select')!;
  const submitButton = () => el.querySelector<HTMLButtonElement>('button[type="submit"]')!;

  // CHANGED: new helper, fillInAndSubmit now also picks a course
  const selectCourse = (id: number) => {
    courseSelect().value = String(id);
    courseSelect().dispatchEvent(new Event('input'));
    courseSelect().dispatchEvent(new Event('change'));
  };

  const fillInAndSubmit = async (name: string, courseId = 3) => {
    nameInput().value = name;
    nameInput().dispatchEvent(new Event('input'));
    selectCourse(courseId);
    await fixture.whenStable();
    el.querySelector('form')!.dispatchEvent(new Event('submit', { cancelable: true }));
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    vi.spyOn(Router.prototype, 'navigate').mockResolvedValue(true);
    vi.spyOn(console, 'error').mockImplementation(() => undefined);

    await TestBed.configureTestingModule({
      imports: [CreateComponent],
      providers: [
        { provide: LearningModulesService, useValue: learningModulesServiceMock },
        { provide: CoursesService, useValue: coursesServiceMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(CreateComponent);
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  afterEach(() => vi.restoreAllMocks());

  it('shows the learning module form with its heading', () => {
    expect(el.querySelector('app-module-form')).not.toBeNull();
    expect(el.querySelector('h3')?.textContent?.trim()).toBe('Create new learning module');
  });

  // CHANGED: now also checks the course id
  it('creates the module in the selected course', async () => {
    await fillInAndSubmit('Basics', 4);

    expect(learningModulesServiceMock.createLearningModuleInCourse).toHaveBeenCalledExactlyOnceWith(
      { name: 'Basics' },
      4,
    );
  });

  // CHANGED: new test
  it('passes course id 0 when "Select later" is chosen', async () => {
    await fillInAndSubmit('Basics', 0);

    expect(learningModulesServiceMock.createLearningModuleInCourse).toHaveBeenCalledExactlyOnceWith(
      { name: 'Basics' },
      0,
    );
  });

  it('opens the detail page of the new module', async () => {
    await fillInAndSubmit('Basics');

    expect(Router.prototype.navigate).toHaveBeenCalledExactlyOnceWith(['/modules', 10, 'details']);
  });

  it('disables the submit button while the request is running', async () => {
    const response = new Subject<LearningModuleResponse>();
    learningModulesServiceMock.createLearningModuleInCourse.mockReturnValueOnce(response);

    await fillInAndSubmit('Basics');
    expect(submitButton().disabled).toBe(true);

    response.next({ id: 10, name: 'Basics' });
    response.complete();
    await fixture.whenStable();

    // Re-enabled by loading, but the form is now reset (empty), so fill it in again to check
    nameInput().value = 'Next';
    nameInput().dispatchEvent(new Event('input'));
    await fixture.whenStable();
    expect(submitButton().disabled).toBe(false);
  });

  it('logs the error, keeps the entered name and does not confirm when creation fails', async () => {
    learningModulesServiceMock.createLearningModuleInCourse.mockReturnValueOnce(
      throwError(() => new Error('500')),
    );

    await fillInAndSubmit('Basics');

    expect(console.error).toHaveBeenCalledWith('Create learning module failed', expect.any(Error));
    expect(Router.prototype.navigate).not.toHaveBeenCalled();
    expect(nameInput().value).toBe('Basics');
    expect(submitButton().disabled).toBe(false);
  });

  it('does not call the backend when the name is empty', async () => {
    await fillInAndSubmit('');

    expect(learningModulesServiceMock.createLearningModuleInCourse).not.toHaveBeenCalled();
  });
});
