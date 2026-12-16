import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { CoursesService } from '@core/services/courses/courses.service';
import { FormComponent, LearningModuleFormValue } from './form.component';

describe('FormComponent (learning module)', () => {
  let fixture: ComponentFixture<FormComponent>;
  let component: FormComponent;
  let el: HTMLElement;
  let saved: ReturnType<typeof vi.fn<(value: LearningModuleFormValue) => void>>;

  // CHANGED: new mock and helpers for the course select
  const coursesServiceMock = {
    getAllCourses: vi.fn(() =>
      of([
        { id: 3, name: 'Java', moduleCount: 2 },
        { id: 4, name: 'Angular', moduleCount: 0 },
      ]),
    ),
  };

  const courseSelect = () => el.querySelector<HTMLSelectElement>('select')!;
  const optionTexts = () =>
    Array.from(courseSelect().options).map((option) => option.textContent?.trim());
  const nameInput = () => el.querySelector<HTMLInputElement>('input[type="text"]')!;
  const submitButton = () => el.querySelector<HTMLButtonElement>('button[type="submit"]')!;
  const errors = () =>
    Array.from(el.querySelectorAll('.invalid-feedback')).map((e) => e.textContent?.trim());

  const typeName = async (value: string) => {
    nameInput().value = value;
    nameInput().dispatchEvent(new Event('input'));
    nameInput().dispatchEvent(new Event('blur'));
    await fixture.whenStable();
  };

  // CHANGED: new helper, also called in the existing tests that submit
  const selectCourse = async (id: number) => {
    const select = courseSelect();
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
    await TestBed.configureTestingModule({
      imports: [FormComponent],
      providers: [{ provide: CoursesService, useValue: coursesServiceMock }],
    }).compileComponents();

    fixture = TestBed.createComponent(FormComponent);
    component = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    saved = vi.fn();
    component.save.subscribe(saved);
    await fixture.whenStable();
  });

  it('shows the default heading', () => {
    expect(el.querySelector('h3')?.textContent?.trim()).toBe('Create new module');
  });

  it('shows the heading passed in as method', async () => {
    fixture.componentRef.setInput('method', 'Create new learning module');
    await fixture.whenStable();

    expect(el.querySelector('h3')?.textContent?.trim()).toBe('Create new learning module');
  });

  it('starts with an empty name and a disabled submit button', () => {
    expect(nameInput().value).toBe('');
    expect(submitButton().disabled).toBe(true);
  });

  it('pre-fills the name from the initial value', async () => {
    fixture.componentRef.setInput('initialValue', { name: 'Basics', courseId: 3 });
    await fixture.whenStable();

    expect(nameInput().value).toBe('Basics');
  });

  // CHANGED: now also checks the course id
  it('emits the entered name and the selected course id as a number on submit', async () => {
    await typeName('Basics');
    await selectCourse(4);

    expect(submitButton().disabled).toBe(false);
    await submit();

    expect(saved).toHaveBeenCalledExactlyOnceWith({ name: 'Basics', courseId: 4 });
  });

  it('prevents the browser from reloading the page on submit', async () => {
    await typeName('Basics');
    const event = new Event('submit', { cancelable: true });

    el.querySelector('form')!.dispatchEvent(event);

    expect(event.defaultPrevented).toBe(true);
  });

  it('does not emit and shows an error when the name is empty', async () => {
    await typeName('');
    await submit();

    expect(saved).not.toHaveBeenCalled();
    expect(errors()).toContain('Name is required');
    expect(nameInput().classList).toContain('is-invalid');
  });

  it('accepts a name of exactly 100 characters', async () => {
    await typeName('a'.repeat(100));
    await selectCourse(3);
    await submit();

    expect(saved).toHaveBeenCalledExactlyOnceWith({ name: 'a'.repeat(100), courseId: 3 });
  });

  it('does not emit and shows an error when the name is longer than 100 characters', async () => {
    await typeName('a'.repeat(101));
    await selectCourse(3);
    await submit();

    expect(saved).not.toHaveBeenCalled();
    expect(errors()).toContain('Learning module name is too long');
    expect(submitButton().disabled).toBe(true);
  });

  it('does not show errors before the field was touched', () => {
    expect(errors()).toEqual([]);
    expect(nameInput().classList).not.toContain('is-invalid');
  });

  it('disables the submit button while loading', async () => {
    await typeName('Basics');
    await selectCourse(3);
    fixture.componentRef.setInput('loading', true);
    await fixture.whenStable();

    expect(submitButton().disabled).toBe(true);
  });

  it('does not emit when the form is not editable', async () => {
    await typeName('Basics');
    await selectCourse(3);
    fixture.componentRef.setInput('editable', false);
    await fixture.whenStable();

    await submit();

    expect(saved).not.toHaveBeenCalled();
  });

  it('reset clears the entered name', async () => {
    await typeName('Basics');

    component.reset();
    await fixture.whenStable();

    expect(nameInput().value).toBe('');
    expect(errors()).toEqual([]);
  });

  it('reset goes back to the initial value', async () => {
    fixture.componentRef.setInput('initialValue', { name: 'Basics', courseId: 3 });
    await fixture.whenStable();
    await typeName('Changed');

    component.reset();
    await fixture.whenStable();

    expect(nameInput().value).toBe('Basics');
  });

  // CHANGED: new tests from here to the end of the file
  it('lists every course after the placeholder and "Select later"', () => {
    expect(optionTexts()).toEqual(['Select your course', 'Select later', 'Java', 'Angular']);
  });

  it('keeps submit disabled with a name but no course choice', async () => {
    await typeName('Basics');

    expect(submitButton().disabled).toBe(true);
  });

  it('shows a message after the course select was touched and left empty', async () => {
    courseSelect().dispatchEvent(new Event('blur'));
    await fixture.whenStable();

    expect(errors()).toContain('You need to select an option');
  });

  it('emits course id 0 when "Select later" is chosen', async () => {
    await typeName('Basics');
    await selectCourse(0);
    await submit();

    expect(saved).toHaveBeenCalledExactlyOnceWith({ name: 'Basics', courseId: 0 });
  });

  describe('with a selected course', () => {
    beforeEach(async () => {
      fixture.componentRef.setInput('editableCourse', false);
      fixture.componentRef.setInput('selectedCourse', { id: 4, name: 'Angular' });
      await fixture.whenStable();
    });

    it('only offers that course', () => {
      expect(optionTexts()).toEqual(['Angular']);
    });

    it('emits its id once a name is typed', async () => {
      await typeName('Signals');
      await submit();

      expect(saved).toHaveBeenCalledExactlyOnceWith({ name: 'Signals', courseId: 4 });
    });

    it('reset keeps it', async () => {
      await typeName('Signals');
      component.reset();
      await fixture.whenStable();

      await typeName('Routing');
      await submit();

      expect(saved).toHaveBeenCalledExactlyOnceWith({ name: 'Routing', courseId: 4 });
    });
  });
});
