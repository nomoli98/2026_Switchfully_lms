import { ComponentFixture, TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { CreateLearningModuleRequest } from '@core/dtos/requests/learningModules/create-learning-module.request';
import { FormComponent } from './form.component';

describe('FormComponent (learning module)', () => {
  let fixture: ComponentFixture<FormComponent>;
  let component: FormComponent;
  let el: HTMLElement;
  let saved: ReturnType<typeof vi.fn<(request: CreateLearningModuleRequest) => void>>;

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

  const submit = async () => {
    el.querySelector('form')!.dispatchEvent(new Event('submit', { cancelable: true }));
    await fixture.whenStable();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FormComponent],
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
    fixture.componentRef.setInput('initialValue', { name: 'Basics' });
    await fixture.whenStable();

    expect(nameInput().value).toBe('Basics');
  });

  it('emits the entered name on submit', async () => {
    await typeName('Basics');

    expect(submitButton().disabled).toBe(false);
    await submit();

    expect(saved).toHaveBeenCalledExactlyOnceWith({ name: 'Basics' });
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
    await submit();

    expect(saved).toHaveBeenCalledExactlyOnceWith({ name: 'a'.repeat(100) });
  });

  it('does not emit and shows an error when the name is longer than 100 characters', async () => {
    await typeName('a'.repeat(101));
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
    fixture.componentRef.setInput('loading', true);
    await fixture.whenStable();

    expect(submitButton().disabled).toBe(true);
  });

  it('does not emit when the form is not editable', async () => {
    await typeName('Basics');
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
    fixture.componentRef.setInput('initialValue', { name: 'Basics' });
    await fixture.whenStable();
    await typeName('Changed');

    component.reset();
    await fixture.whenStable();

    expect(nameInput().value).toBe('Basics');
  });
});
