import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject } from 'rxjs';
import { vi } from 'vitest';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { SubModuleResponse } from '@core/dtos/responses/subModules/sub-module.response';
import { CreateCodelabRequest } from '@core/dtos/requests/codelabs/create-codelab.request';
import { FormComponent } from './form.component';

describe('FormComponent (codelab)', () => {
  let fixture: ComponentFixture<FormComponent>;
  let component: FormComponent;
  let el: HTMLElement;
  let emitted: CreateCodelabRequest[];

  const variables: SubModuleResponse = { id: 3, name: 'Variables', position: 1 };
  const loops: SubModuleResponse = { id: 4, name: 'Loops', position: 2 };

  const subModulesServiceMock = {
    getSubModules: vi.fn(() => of([variables, loops])),
  };

  const nameInput = () => el.querySelector<HTMLInputElement>('input[type="text"]')!;
  const subModuleSelect = () => el.querySelector<HTMLSelectElement>('select');
  const submitButton = () => el.querySelector<HTMLButtonElement>('button[type="submit"]')!;
  const optionTexts = () =>
    Array.from(subModuleSelect()?.options ?? []).map((option) => option.textContent?.trim());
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

  const selectSubModule = async (id: number) => {
    const select = subModuleSelect()!;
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
      providers: [{ provide: SubModulesService, useValue: subModulesServiceMock }],
    }).compileComponents();
  });

  describe('without a selected sub-module', () => {
    it('loads all sub-modules once', async () => {
      await create();

      expect(subModulesServiceMock.getSubModules).toHaveBeenCalledOnce();
    });

    it('shows the title passed as method', async () => {
      await create({ method: 'Create new codelab' });

      expect(el.querySelector('h3')?.textContent?.trim()).toBe('Create new codelab');
    });

    it('lists a placeholder, "Select later" and every sub-module', async () => {
      await create();

      expect(optionTexts()).toEqual([
        'Select your sub-module',
        'Select later',
        'Variables',
        'Loops',
      ]);
    });

    it('does not let the user pick the placeholder', async () => {
      await create();

      const placeholder = subModuleSelect()!.options[0];
      expect(placeholder.value).toBe('');
      expect(placeholder.disabled).toBe(true);
    });

    it('disables submit while the form is empty', async () => {
      await create();

      expect(submitButton().disabled).toBe(true);
    });

    it('keeps submit disabled with a name but no sub-module', async () => {
      await create();

      await typeName('Hello world');

      expect(submitButton().disabled).toBe(true);
    });

    it('keeps submit disabled with a sub-module but no name', async () => {
      await create();

      await selectSubModule(3);

      expect(submitButton().disabled).toBe(true);
    });

    it('enables submit with a name and a sub-module', async () => {
      await create();

      await typeName('Hello world');
      await selectSubModule(4);

      expect(submitButton().disabled).toBe(false);
    });

    it('emits the name and the selected sub-module id as a number', async () => {
      await create();

      await typeName('Hello world');
      await selectSubModule(4);
      await submit();

      expect(emitted).toEqual([{ name: 'Hello world', subModuleId: 4 }]);
    });

    it('emits sub-module id 0 when "Select later" is chosen', async () => {
      await create();

      await typeName('Hello world');
      await selectSubModule(0);
      await submit();

      expect(emitted).toEqual([{ name: 'Hello world', subModuleId: 0 }]);
    });

    it('does not emit when the form is invalid', async () => {
      await create();

      await submit();

      expect(emitted).toEqual([]);
    });

    it('does not emit when the form is not editable', async () => {
      await create({ editable: false });

      await submit();

      expect(emitted).toEqual([]);
    });

    it('prevents the browser from submitting the form', async () => {
      await create();
      const event = new Event('submit', { cancelable: true });

      el.querySelector('form')!.dispatchEvent(event);

      expect(event.defaultPrevented).toBe(true);
    });

    it('shows a required message after the name was touched and left empty', async () => {
      await create();

      await typeName('');

      expect(errorTexts()).toContain('Name is required');
      expect(nameInput().classList).toContain('is-invalid');
    });

    it('shows no error before the name was touched', async () => {
      await create();

      expect(errorTexts()).toEqual([]);
      expect(nameInput().classList).not.toContain('is-invalid');
    });

    it('shows a message when the name is longer than 100 characters', async () => {
      await create();

      await typeName('a'.repeat(101));

      expect(errorTexts()).toContain('Codelab name is too long');
      expect(submitButton().disabled).toBe(true);
    });

    it('accepts a name of exactly 100 characters', async () => {
      await create();

      await typeName('a'.repeat(100));
      await selectSubModule(3);

      expect(submitButton().disabled).toBe(false);
    });

    it('disables submit while loading', async () => {
      await create({ loading: true });

      await typeName('Hello world');
      await selectSubModule(3);

      expect(submitButton().disabled).toBe(true);
    });

    it('shows a message instead of the select while the sub-modules are not loaded', async () => {
      subModulesServiceMock.getSubModules.mockReturnValueOnce(new Subject<SubModuleResponse[]>());

      await create();

      expect(subModuleSelect()).toBeNull();
      expect(el.textContent).toContain('No sub-modules found. Try again later.');
    });

    it('prefills the form from initialValue', async () => {
      await create({ initialValue: { name: 'FizzBuzz', subModuleId: 4 } });

      expect(nameInput().value).toBe('FizzBuzz');
      expect(subModuleSelect()!.value).toBe('4');
      expect(submitButton().disabled).toBe(false);
    });

    it('reset empties the form again', async () => {
      await create();
      await typeName('Hello world');
      await selectSubModule(4);

      component.reset();
      await fixture.whenStable();

      expect(nameInput().value).toBe('');
      expect(submitButton().disabled).toBe(true);
      expect(errorTexts()).toEqual([]);
    });
  });

  describe('with a selected sub-module', () => {
    const withSelected = { selectedSubModule: loops, editableSubModule: false };

    it('only offers the selected sub-module', async () => {
      await create(withSelected);

      expect(optionTexts()).toEqual(['Loops']);
    });

    it('enables submit as soon as a name is typed', async () => {
      await create(withSelected);

      await typeName('While loop');

      expect(submitButton().disabled).toBe(false);
    });

    it('emits the id of the selected sub-module', async () => {
      await create(withSelected);

      await typeName('While loop');
      await submit();

      expect(emitted).toEqual([{ name: 'While loop', subModuleId: 4 }]);
    });

    it('picks up the selected sub-module when it arrives after creation', async () => {
      await create({ editableSubModule: false });

      fixture.componentRef.setInput('selectedSubModule', variables);
      await fixture.whenStable();
      await typeName('Hello world');
      await submit();

      expect(emitted).toEqual([{ name: 'Hello world', subModuleId: 3 }]);
    });

    it('reset keeps the selected sub-module', async () => {
      await create(withSelected);
      await typeName('While loop');

      component.reset();
      await fixture.whenStable();
      await typeName('For loop');
      await submit();

      expect(emitted).toEqual([{ name: 'For loop', subModuleId: 4 }]);
    });
  });
});
