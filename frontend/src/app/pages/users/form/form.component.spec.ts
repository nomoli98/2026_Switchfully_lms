import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormComponent } from './form.component';

describe('FormComponent', () => {
  let fixture: ComponentFixture<FormComponent>;
  let el: HTMLElement;

  const controls = () =>
    Array.from(el.querySelectorAll<HTMLInputElement | HTMLSelectElement>('input, select'));

  const setEditable = (value: boolean) => {
    fixture.componentRef.setInput('editable', value);
    fixture.detectChanges();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FormComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(FormComponent);
    el = fixture.nativeElement;
    setEditable(false);
  });

  it('should create', () => {
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('renders all form fields with their labels', () => {
    const labels = Array.from(el.querySelectorAll('label')).map((l) => l.textContent?.trim());
    expect(labels).toEqual([
      'Email address',
      'Display name',
      'Class',
      'Password',
      'Repeat Password',
    ]);
    expect(controls().length).toBe(5);
  });

  it('shows the @example.com suffix next to the email field', () => {
    const addon = el.querySelector('.input-group-text');
    expect(addon?.textContent?.trim()).toBe('@example.com');
  });

  it('masks both password fields', () => {
    const passwords = el.querySelectorAll('input[type="password"]');
    expect(passwords.length).toBe(2);
  });

  it('has an empty "Class" placeholder option in the class select', () => {
    const select = el.querySelector<HTMLSelectElement>('select#class')!;
    expect(select.options[0].value).toBe('');
    expect(select.options[0].textContent?.trim()).toBe('Class');
  });

  describe('when editable is false', () => {
    it('disables every field', () => {
      controls().forEach((c) => expect(c.disabled).toBe(true));
    });
  });

  describe('when editable is true', () => {
    beforeEach(() => setEditable(true));

    it('enables every field', () => {
      controls().forEach((c) => expect(c.disabled).toBe(false));
    });

    it('disables the fields again when switched back to false', () => {
      setEditable(false);
      controls().forEach((c) => expect(c.disabled).toBe(true));
    });
  });

  it('keeps the buttons enabled regardless of editable', () => {
    const buttons = () => Array.from(el.querySelectorAll<HTMLButtonElement>('button'));

    buttons().forEach((b) => expect(b.disabled).toBe(false));
    setEditable(true);
    buttons().forEach((b) => expect(b.disabled).toBe(false));
  });
});
