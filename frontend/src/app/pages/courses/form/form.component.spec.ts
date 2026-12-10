import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject } from 'rxjs';
import { vi } from 'vitest';
import { ClassesService } from '@core/services/classes/classes.service';
import { ClassSummaryResponse } from '@core/dtos/responses/classes/class-summary.response';
import { CreateCourseRequest } from '@core/dtos/requests/courses/create-course.request';
import { FormComponent } from './form.component';

describe('FormComponent (course)', () => {
  let fixture: ComponentFixture<FormComponent>;
  let component: FormComponent;
  let el: HTMLElement;
  let emitted: CreateCourseRequest[];

  const javaFall = { id: 1, name: 'Java Fall 2026' } as ClassSummaryResponse;
  const dotnetSpring = { id: 2, name: '.NET Spring 2027' } as ClassSummaryResponse;

  const classesServiceMock = {
    getClassesByCoaches: vi.fn(() => of([javaFall, dotnetSpring])),
  };

  const nameInput = () => el.querySelector<HTMLInputElement>('input[type="text"]')!;
  const classSelect = () => el.querySelector<HTMLSelectElement>('select');
  const submitButton = () => el.querySelector<HTMLButtonElement>('button[type="submit"]');
  const optionTexts = () =>
    Array.from(classSelect()?.options ?? []).map((option) => option.textContent?.trim());
  const errorTexts = () =>
    Array.from(el.querySelectorAll('.invalid-feedback')).map((e) => e.textContent?.trim());

  const create = async (inputs: Record<string, unknown> = {}) => {
    fixture = TestBed.createComponent(FormComponent);
    component = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    for (const [name, value] of Object.entries(inputs)) {
      fixture.componentRef.setInput(name, value);
    }
    emitted = [];
    component.save.subscribe((request) => emitted.push(request));
    await fixture.whenStable();
  };

  const typeName = async (value: string) => {
    nameInput().value = value;
    nameInput().dispatchEvent(new Event('input'));
    nameInput().dispatchEvent(new Event('blur'));
    await fixture.whenStable();
  };

  const selectClass = async (id: number | '') => {
    const select = classSelect()!;
    select.value = String(id);
    select.dispatchEvent(new Event('input'));
    select.dispatchEvent(new Event('change'));
    select.dispatchEvent(new Event('blur'));
    await fixture.whenStable();
  };

  const submit = async () => {
    el.querySelector('form')!.dispatchEvent(new Event('submit', { cancelable: true }));
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [FormComponent],
      providers: [{ provide: ClassesService, useValue: classesServiceMock }],
    }).compileComponents();
  });

  describe('without a selected class', () => {
    it('loads the classes once', async () => {
      await create();

      expect(classesServiceMock.getClassesByCoaches).toHaveBeenCalledOnce();
    });

    it('lists every class after a "No class" option', async () => {
      await create();

      expect(optionTexts()).toEqual(['No class', 'Java Fall 2026', '.NET Spring 2027']);
    });

    it('disables submit while the name is empty', async () => {
      await create();

      expect(submitButton()!.disabled).toBe(true);
    });

    it('enables submit with only a name, because the class is optional', async () => {
      await create();

      await typeName('Spring Boot');

      expect(submitButton()!.disabled).toBe(false);
    });

    it('emits classId null when no class is picked', async () => {
      await create();

      await typeName('Spring Boot');
      await submit();

      expect(emitted).toEqual([{ name: 'Spring Boot', classId: null }]);
    });

    it('emits the picked class id as a number', async () => {
      await create();

      await typeName('Spring Boot');
      await selectClass(2);
      await submit();

      expect(emitted).toEqual([{ name: 'Spring Boot', classId: 2 }]);
    });

    it('emits classId null again after switching back to "No class"', async () => {
      await create();

      await typeName('Spring Boot');
      await selectClass(2);
      await selectClass('');
      await submit();

      expect(emitted).toEqual([{ name: 'Spring Boot', classId: null }]);
    });

    it('does not emit when the form is invalid', async () => {
      await create();

      await submit();

      expect(emitted).toEqual([]);
    });

    it('shows a required message after the name was touched and left empty', async () => {
      await create();

      await typeName('');

      expect(errorTexts()).toContain('Name is required');
    });

    it('shows a message when the name is longer than 100 characters', async () => {
      await create();

      await typeName('a'.repeat(101));

      expect(errorTexts()).toContain('Course name is too long');
      expect(submitButton()!.disabled).toBe(true);
    });

    it('disables submit while loading', async () => {
      await create({ loading: true });

      await typeName('Spring Boot');

      expect(submitButton()!.disabled).toBe(true);
    });

    it('still allows creating a course while the classes are not loaded', async () => {
      classesServiceMock.getClassesByCoaches.mockReturnValueOnce(
        new Subject<ClassSummaryResponse[]>(),
      );
      await create();

      await typeName('Spring Boot');
      await submit();

      expect(classSelect()).toBeNull();
      expect(emitted).toEqual([{ name: 'Spring Boot', classId: null }]);
    });

    it('reset empties the form again', async () => {
      await create();
      await typeName('Spring Boot');
      await selectClass(1);

      component.reset();
      await fixture.whenStable();

      expect(nameInput().value).toBe('');
      expect(classSelect()!.value).toBe('');
      expect(submitButton()!.disabled).toBe(true);
    });
  });

  describe('with a selected class', () => {
    const withSelected = { selectedClass: dotnetSpring, editableClass: false };

    it('only offers the selected class', async () => {
      await create(withSelected);

      expect(optionTexts()).toEqual(['.NET Spring 2027']);
    });

    it('emits the id of the selected class', async () => {
      await create(withSelected);

      await typeName('Spring Boot');
      await submit();

      expect(emitted).toEqual([{ name: 'Spring Boot', classId: 2 }]);
    });

    it('picks up the selected class when it arrives after creation', async () => {
      await create({ editableClass: false });

      fixture.componentRef.setInput('selectedClass', javaFall);
      await fixture.whenStable();
      await typeName('Spring Boot');
      await submit();

      expect(emitted).toEqual([{ name: 'Spring Boot', classId: 1 }]);
    });

    it('reset keeps the selected class', async () => {
      await create(withSelected);
      await typeName('Spring Boot');

      component.reset();
      await fixture.whenStable();
      await typeName('Docker');
      await submit();

      expect(emitted).toEqual([{ name: 'Docker', classId: 2 }]);
    });
  });

  describe('when not editable', () => {
    it('hides the class field and the submit button', async () => {
      await create({ editable: false, initialValue: { name: 'Spring Boot' } });

      expect(classSelect()).toBeNull();
      expect(submitButton()).toBeNull();
    });
  });
});
