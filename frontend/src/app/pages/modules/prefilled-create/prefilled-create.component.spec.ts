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

  const coursesServiceMock = { getCurrentCourse: vi.fn((id: number) => of({ id, name: 'Java' })) };
  const learningModulesServiceMock = {
    createLearningModule: vi.fn((request: { name: string }) => of({ id: 9, ...request })),
    assignModulesToCourse: vi.fn((_courseId: number, _ids: number[]) => of([])),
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

  it('creates the module, assigns it to the course, then opens its detail page', async () => {
    const input = el.querySelector<HTMLInputElement>('input')!;
    input.value = 'Streams';
    input.dispatchEvent(new Event('input'));
    await render();

    el.querySelector<HTMLFormElement>('form')!.dispatchEvent(new Event('submit'));
    await render();

    expect(learningModulesServiceMock.createLearningModule).toHaveBeenCalledExactlyOnceWith({
      name: 'Streams',
    });
    expect(learningModulesServiceMock.assignModulesToCourse).toHaveBeenCalledExactlyOnceWith(
      3,
      [9],
    );
    expect(Router.prototype.navigate).toHaveBeenCalledExactlyOnceWith(['/modules', 9, 'details']);
  });
});
