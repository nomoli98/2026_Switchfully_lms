import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { routes } from '../sub-modules.routes';
import { PrefilledCreateComponent } from './prefilled-create.component';

describe('PrefilledCreateComponent (sub-module)', () => {
  let fixture: ComponentFixture<PrefilledCreateComponent>;
  let el: HTMLElement;

  const learningModulesServiceMock = {
    getLearningModules: vi.fn(() =>
      of([
        { id: 1, name: 'Basics' },
        { id: 2, name: 'OOP' },
      ]),
    ),
    getCurrentLearningModule: vi.fn((id: number) => of({ id, name: id === 2 ? 'OOP' : 'Basics' })),
  };
  const subModulesServiceMock = {
    createSubModule: vi.fn((request: { name: string; learningModuleId: number }) =>
      of({ id: 10, name: request.name, position: 1 }),
    ),
  };

  const nameInput = () => el.querySelector<HTMLInputElement>('input[type="text"]')!;
  const optionTexts = () =>
    Array.from(el.querySelector<HTMLSelectElement>('select')?.options ?? []).map((o) =>
      o.textContent?.trim(),
    );

  const create = async (moduleId: string | number = '2') => {
    fixture = TestBed.createComponent(PrefilledCreateComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('moduleId', moduleId);
    await fixture.whenStable();
  };

  const typeAndSubmit = async (name: string) => {
    nameInput().value = name;
    nameInput().dispatchEvent(new Event('input'));
    await fixture.whenStable();
    el.querySelector('form')!.dispatchEvent(new Event('submit', { cancelable: true }));
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    vi.spyOn(window, 'alert').mockImplementation(() => {});
    await TestBed.configureTestingModule({
      imports: [PrefilledCreateComponent],
      providers: [
        provideRouter([]),
        { provide: LearningModulesService, useValue: learningModulesServiceMock },
        { provide: SubModulesService, useValue: subModulesServiceMock },
      ],
    }).compileComponents();
  });

  afterEach(() => vi.restoreAllMocks());

  it('loads the module of the route id, converted to a number', async () => {
    await create('2');

    expect(learningModulesServiceMock.getCurrentLearningModule).toHaveBeenCalledExactlyOnceWith(2);
  });

  it('only offers the module from the route', async () => {
    await create('2');

    expect(optionTexts()).toEqual(['OOP']);
  });

  it('creates the sub-module in the module from the route', async () => {
    await create('2');

    await typeAndSubmit('Classes');

    expect(subModulesServiceMock.createSubModule).toHaveBeenCalledExactlyOnceWith({
      name: 'Classes',
      learningModuleId: 2,
    });
  });

  it('confirms the creation and empties the name, keeping the module', async () => {
    await create('2');

    await typeAndSubmit('Classes');
    expect(window.alert).toHaveBeenCalledWith('New sub-module created');
    expect(nameInput().value).toBe('');

    await typeAndSubmit('Objects');
    expect(subModulesServiceMock.createSubModule).toHaveBeenLastCalledWith({
      name: 'Objects',
      learningModuleId: 2,
    });
  });

  it('logs the error and keeps the name when the creation fails', async () => {
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
    subModulesServiceMock.createSubModule.mockReturnValueOnce(throwError(() => new Error('404')));
    await create('2');

    await typeAndSubmit('Classes');

    expect(window.alert).not.toHaveBeenCalled();
    expect(consoleError).toHaveBeenCalledWith('Create sub-module failed', expect.any(Error));
    expect(nameInput().value).toBe('Classes');
  });

  it('loads the new module when the id changes', async () => {
    await create('2');

    fixture.componentRef.setInput('moduleId', '1');
    await fixture.whenStable();

    expect(learningModulesServiceMock.getCurrentLearningModule).toHaveBeenLastCalledWith(1);
    expect(optionTexts()).toEqual(['Basics']);
  });

  describe('routing', () => {
    beforeEach(() => {
      TestBed.configureTestingModule({
        providers: [provideRouter(routes, withComponentInputBinding())],
      });
    });

    it('module/:moduleId/new opens the prefilled page with the id from the URL', async () => {
      const harness = await RouterTestingHarness.create();

      const page = await harness.navigateByUrl('/module/2/new', PrefilledCreateComponent);

      expect(page.moduleId()).toBe(2);
      expect(learningModulesServiceMock.getCurrentLearningModule).toHaveBeenCalledWith(2);
    });
  });
});
