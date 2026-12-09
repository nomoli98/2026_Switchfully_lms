import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject } from 'rxjs';
import { vi } from 'vitest';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { LearningModuleResponse } from '@core/dtos/responses/learningModules/learning-module.response';
import { CreateSubModuleRequest } from '@core/dtos/requests/subModules/create-sub-module.request';
import { FormComponent } from './form.component';

describe('FormComponent (sub-module)', () => {
  let fixture: ComponentFixture<FormComponent>;
  let component: FormComponent;
  let el: HTMLElement;
  let emitted: CreateSubModuleRequest[];

  const basics: LearningModuleResponse = { id: 1, name: 'Basics' };
  const oop: LearningModuleResponse = { id: 2, name: 'OOP' };

  const learningModulesServiceMock = {
    getLearningModules: vi.fn(() => of([basics, oop])),
  };

  const nameInput = () => el.querySelector<HTMLInputElement>('input[type="text"]')!;
  const moduleSelect = () => el.querySelector<HTMLSelectElement>('select');
  const submitButton = () => el.querySelector<HTMLButtonElement>('button[type="submit"]')!;
  const optionTexts = () =>
    Array.from(moduleSelect()?.options ?? []).map((option) => option.textContent?.trim());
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

  const selectModule = async (id: number) => {
    const select = moduleSelect()!;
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
      providers: [{ provide: LearningModulesService, useValue: learningModulesServiceMock }],
    }).compileComponents();
  });

  describe('without a selected module', () => {
    it('loads all modules once', async () => {
      await create();

      expect(learningModulesServiceMock.getLearningModules).toHaveBeenCalledOnce();
    });

    it('shows the title passed as method', async () => {
      await create({ method: 'Create new sub-module' });

      expect(el.querySelector('h3')?.textContent?.trim()).toBe('Create new sub-module');
    });

    it('lists every module after a placeholder option', async () => {
      await create();

      expect(optionTexts()).toEqual(['Select your module', 'Select later', 'Basics', 'OOP']);
    });

    it('disables submit while the form is empty', async () => {
      await create();

      expect(submitButton().disabled).toBe(true);
    });

    it('keeps submit disabled with a name but no module', async () => {
      await create();

      await typeName('Variables');

      expect(submitButton().disabled).toBe(true);
    });

    it('enables submit with a name and a module', async () => {
      await create();

      await typeName('Variables');
      await selectModule(2);

      expect(submitButton().disabled).toBe(false);
    });

    it('emits the name and the selected module id as a number', async () => {
      await create();

      await typeName('Variables');
      await selectModule(2);
      await submit();

      expect(emitted).toEqual([{ name: 'Variables', learningModuleId: 2 }]);
    });

    it('emits module id 0 when "Select later" is chosen', async () => {
      await create();

      await typeName('Variables');
      await selectModule(0);
      await submit();

      expect(emitted).toEqual([{ name: 'Variables', learningModuleId: 0 }]);
    });

    it('shows the new required message after the module select was touched and left empty', async () => {
      await create();

      moduleSelect()!.dispatchEvent(new Event('blur'));
      await fixture.whenStable();

      expect(errorTexts()).toContain('You need to select an option');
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
      expect(nameInput().classList).toContain('is-invalid');
    });

    it('shows a message when the name is longer than 100 characters', async () => {
      await create();

      await typeName('a'.repeat(101));

      expect(errorTexts()).toContain('Sub-module name is too long');
      expect(submitButton().disabled).toBe(true);
    });

    it('accepts a name of exactly 100 characters', async () => {
      await create();

      await typeName('a'.repeat(100));
      await selectModule(1);

      expect(submitButton().disabled).toBe(false);
    });

    it('disables submit while loading', async () => {
      await create({ loading: true });

      await typeName('Variables');
      await selectModule(1);

      expect(submitButton().disabled).toBe(true);
    });

    it('shows a message instead of the select while the modules are not loaded', async () => {
      learningModulesServiceMock.getLearningModules.mockReturnValueOnce(
        new Subject<LearningModuleResponse[]>(),
      );

      await create();

      expect(moduleSelect()).toBeNull();
      expect(el.textContent).toContain('No modules found. Try again later.');
    });

    it('reset empties the form again', async () => {
      await create();
      await typeName('Variables');
      await selectModule(2);

      component.reset();
      await fixture.whenStable();

      expect(nameInput().value).toBe('');
      expect(submitButton().disabled).toBe(true);
      expect(errorTexts()).toEqual([]);
    });
  });

  describe('with a selected module', () => {
    const withSelected = { selectedModule: oop, editableModule: false };

    it('only offers the selected module', async () => {
      await create(withSelected);

      expect(optionTexts()).toEqual(['OOP']);
    });

    it('enables submit as soon as a name is typed', async () => {
      await create(withSelected);

      await typeName('Classes');

      expect(submitButton().disabled).toBe(false);
    });

    it('emits the id of the selected module', async () => {
      await create(withSelected);

      await typeName('Classes');
      await submit();

      expect(emitted).toEqual([{ name: 'Classes', learningModuleId: 2 }]);
    });

    it('picks up the selected module when it arrives after creation', async () => {
      await create({ editableModule: false });

      fixture.componentRef.setInput('selectedModule', basics);
      await fixture.whenStable();
      await typeName('Syntax');
      await submit();

      expect(emitted).toEqual([{ name: 'Syntax', learningModuleId: 1 }]);
    });

    it('reset keeps the selected module', async () => {
      await create(withSelected);
      await typeName('Classes');

      component.reset();
      await fixture.whenStable();
      await typeName('Objects');
      await submit();

      expect(emitted).toEqual([{ name: 'Objects', learningModuleId: 2 }]);
    });
  });
});
