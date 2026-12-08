import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject } from 'rxjs';
import { vi } from 'vitest';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { LearningModuleSummaryResponse } from '@core/dtos/responses/learningModules/learning-module-summary.response';
import { ListingComponent } from './listing.component';

describe('ListingComponent', () => {
  let fixture: ComponentFixture<ListingComponent>;
  let el: HTMLElement;

  const basics: LearningModuleSummaryResponse = {
    id: 1,
    name: 'Basics',
    subModuleCount: 3,
    position: 1,
  };
  const oop: LearningModuleSummaryResponse = { id: 2, name: 'OOP', subModuleCount: 0, position: 2 };

  const learningModulesServiceMock = {
    getLearningModulesByCourse: vi.fn((_courseId: number) => of([basics, oop])),
  };

  const cards = () => Array.from(el.querySelectorAll('[data-testid="course-card"]'));
  const cardTitles = () => cards().map((card) => card.querySelector('h3')?.textContent?.trim());

  const create = async (courseId = 5) => {
    fixture = TestBed.createComponent(ListingComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('courseId', courseId);
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [ListingComponent],
      providers: [{ provide: LearningModulesService, useValue: learningModulesServiceMock }],
    }).compileComponents();
  });

  it('loads the modules of the given course', async () => {
    await create(5);

    expect(learningModulesServiceMock.getLearningModulesByCourse).toHaveBeenCalledExactlyOnceWith(
      5,
    );
  });

  it('shows one card per module, in the order received', async () => {
    await create();

    expect(cardTitles()).toEqual(['Basics', 'OOP']);
  });

  it('shows the number of sub-modules on each card', async () => {
    await create();

    expect(cards()[0].textContent).toContain('Sub-modules: 3');
    expect(cards()[1].textContent).toContain('Sub-modules: 0');
  });

  it('shows a message when the course has no modules', async () => {
    learningModulesServiceMock.getLearningModulesByCourse.mockReturnValueOnce(of([]));

    await create();

    expect(cards()).toHaveLength(0);
    expect(el.textContent).toContain('No learning module found.');
  });

  it('shows the empty message while the modules are still loading', async () => {
    learningModulesServiceMock.getLearningModulesByCourse.mockReturnValueOnce(
      new Subject<LearningModuleSummaryResponse[]>(),
    );

    await create();

    expect(cards()).toHaveLength(0);
    expect(el.textContent).toContain('No learning module found.');
  });

  it('loads the modules of the new course when the course id changes', async () => {
    await create(5);
    learningModulesServiceMock.getLearningModulesByCourse.mockReturnValueOnce(of([oop]));

    fixture.componentRef.setInput('courseId', 6);
    await fixture.whenStable();

    expect(learningModulesServiceMock.getLearningModulesByCourse).toHaveBeenLastCalledWith(6);
    expect(cardTitles()).toEqual(['OOP']);
  });
});
