import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { of, throwError } from 'rxjs';
import { Mock, vi } from 'vitest';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { LearningModuleSummaryResponse } from '@core/dtos/responses/learningModules/learning-module-summary.response';
import { AssignComponent } from './assign.component';

describe('AssignComponent', () => {
  let fixture: ComponentFixture<AssignComponent>;
  let el: HTMLElement;
  let assigned: Mock<(modules: LearningModuleSummaryResponse[]) => void>;
  let cancelled: Mock<() => void>;

  const allModules = [
    { id: 1, name: 'Basics' },
    { id: 2, name: 'OOP' },
    { id: 3, name: 'Streams' },
  ];
  const updatedList: LearningModuleSummaryResponse[] = [
    { id: 1, name: 'Basics', subModuleCount: 3, position: 1 },
    { id: 3, name: 'Streams', subModuleCount: 0, position: 2 },
  ];

  const learningModulesServiceMock = {
    getAllLearningModules: vi.fn(() => of(allModules)),
    assignModulesToCourse: vi.fn((_courseId: number, _moduleIds: number[]) => of(updatedList)),
  };

  const options = () =>
    Array.from(el.querySelectorAll<HTMLLIElement>('[data-testid="module-option"]'));
  const checkbox = (name: string) =>
    options()
      .find((option) => option.textContent?.includes(name))!
      .querySelector<HTMLInputElement>('input[type="checkbox"]')!;
  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === label)!;

  const tick = async (target: HTMLInputElement) => {
    target.click();
    await fixture.whenStable();
  };

  const create = async (assignedModuleIds: number[] = [1]) => {
    fixture = TestBed.createComponent(AssignComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('courseId', 7);
    fixture.componentRef.setInput('assignedModuleIds', assignedModuleIds);
    assigned = vi.fn<(modules: LearningModuleSummaryResponse[]) => void>();
    cancelled = vi.fn<() => void>();
    fixture.componentInstance.assigned.subscribe(assigned);
    fixture.componentInstance.cancelled.subscribe(cancelled);
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [AssignComponent],
      providers: [{ provide: LearningModulesService, useValue: learningModulesServiceMock }],
    }).compileComponents();
  });

  it('loads every module and shows one checkbox per module', async () => {
    await create();

    expect(learningModulesServiceMock.getAllLearningModules).toHaveBeenCalledOnce();
    expect(options().map((option) => option.textContent?.trim())).toEqual([
      expect.stringContaining('Basics'),
      expect.stringContaining('OOP'),
      expect.stringContaining('Streams'),
    ]);
  });

  describe('a module already in the course', () => {
    it('is checked and disabled', async () => {
      await create([1]);

      expect(checkbox('Basics').checked).toBe(true);
      expect(checkbox('Basics').disabled).toBe(true);
      expect(checkbox('OOP').disabled).toBe(false);
    });

    it('explains why on hover', async () => {
      await create([1]);

      expect(options()[0].getAttribute('title')).toBe('module already assigned to this course');
      expect(options()[1].hasAttribute('title')).toBe(false);
    });

    it('explains why to screen readers', async () => {
      await create([1]);

      expect(options()[0].querySelector('.visually-hidden')?.textContent).toContain(
        'module already assigned to this course',
      );
    });
  });

  it('keeps the Assign button disabled until a module is selected', async () => {
    await create();

    expect(button('Assign').disabled).toBe(true);

    await tick(checkbox('Streams'));

    expect(button('Assign').disabled).toBe(false);
  });

  it('unticking a module removes it from the selection', async () => {
    await create();

    await tick(checkbox('Streams'));
    await tick(checkbox('Streams'));

    expect(button('Assign').disabled).toBe(true);
  });

  it('sends the selected modules in the order they were ticked', async () => {
    await create([]);

    await tick(checkbox('Streams'));
    await tick(checkbox('Basics'));
    button('Assign').click();
    await fixture.whenStable();

    expect(learningModulesServiceMock.assignModulesToCourse).toHaveBeenCalledExactlyOnceWith(
      7,
      [3, 1],
    );
  });

  it('emits the updated list of the course once the modules are assigned', async () => {
    await create();

    await tick(checkbox('Streams'));
    button('Assign').click();
    await fixture.whenStable();

    expect(assigned).toHaveBeenCalledExactlyOnceWith(updatedList);
  });

  it('shows a clear message when a module is already in the course (409)', async () => {
    learningModulesServiceMock.assignModulesToCourse.mockReturnValueOnce(
      throwError(() => new HttpErrorResponse({ status: 409 })),
    );
    await create();

    await tick(checkbox('Streams'));
    button('Assign').click();
    await fixture.whenStable();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'One of these modules is already assigned to this course.',
    );
    expect(assigned).not.toHaveBeenCalled();
    expect(button('Assign').disabled).toBe(false);
  });

  it('shows a generic message for any other error', async () => {
    learningModulesServiceMock.assignModulesToCourse.mockReturnValueOnce(
      throwError(() => new HttpErrorResponse({ status: 500 })),
    );
    await create();

    await tick(checkbox('Streams'));
    button('Assign').click();
    await fixture.whenStable();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'Could not assign the modules. Please try again.',
    );
  });

  it('shows a message when the modules cannot be loaded', async () => {
    learningModulesServiceMock.getAllLearningModules.mockReturnValueOnce(
      throwError(() => new HttpErrorResponse({ status: 500 })),
    );
    await create();

    expect(options()).toHaveLength(0);
    expect(el.textContent).toContain('Could not load the modules.');
  });

  it('emits cancelled when clicking Cancel', async () => {
    await create();

    button('Cancel').click();

    expect(cancelled).toHaveBeenCalledOnce();
    expect(learningModulesServiceMock.assignModulesToCourse).not.toHaveBeenCalled();
  });
});
