import { Router } from '@angular/router';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { SubModuleResponse } from '@core/dtos/responses/subModules/sub-module.response';
import { CreateComponent } from './create.component';

describe('CreateComponent (sub-module)', () => {
  let fixture: ComponentFixture<CreateComponent>;
  let el: HTMLElement;

  const learningModulesServiceMock = {
    getLearningModules: vi.fn(() =>
      of([
        { id: 1, name: 'Basics' },
        { id: 2, name: 'OOP' },
      ]),
    ),
  };
  const subModulesServiceMock = {
    createSubModule: vi.fn((request: { name: string; learningModuleId: number }) =>
      of({ id: 10, name: request.name, position: 1 }),
    ),
  };

  const nameInput = () => el.querySelector<HTMLInputElement>('input[type="text"]')!;
  const moduleSelect = () => el.querySelector<HTMLSelectElement>('select')!;
  const submitButton = () => el.querySelector<HTMLButtonElement>('button[type="submit"]')!;

  const fillAndSubmit = async (name: string, learningModuleId: number) => {
    nameInput().value = name;
    nameInput().dispatchEvent(new Event('input'));
    moduleSelect().value = String(learningModuleId);
    moduleSelect().dispatchEvent(new Event('input'));
    moduleSelect().dispatchEvent(new Event('change'));
    await fixture.whenStable();
    el.querySelector('form')!.dispatchEvent(new Event('submit', { cancelable: true }));
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    vi.spyOn(Router.prototype, 'navigate').mockResolvedValue(true);
    await TestBed.configureTestingModule({
      imports: [CreateComponent],
      providers: [
        { provide: LearningModulesService, useValue: learningModulesServiceMock },
        { provide: SubModulesService, useValue: subModulesServiceMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(CreateComponent);
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  afterEach(() => vi.restoreAllMocks());

  it('shows the sub-module form with every module to choose from', () => {
    expect(el.querySelector('h3')?.textContent?.trim()).toBe('Create new sub-module');
    expect(Array.from(moduleSelect().options).map((o) => o.textContent?.trim())).toEqual([
      'Select your module',
      'Select later',
      'Basics',
      'OOP',
    ]);
  });

  it('sends the filled-in sub-module to the backend', async () => {
    await fillAndSubmit('Variables', 2);

    expect(subModulesServiceMock.createSubModule).toHaveBeenCalledExactlyOnceWith({
      name: 'Variables',
      learningModuleId: 2,
    });
  });

  it('opens the detail page of the new sub-module', async () => {
    await fillAndSubmit('Variables', 2);

    expect(Router.prototype.navigate).toHaveBeenCalledExactlyOnceWith([
      '/sub-modules',
      10,
      'details',
    ]);
  });

  it('disables submit while the request is running and enables it again afterwards', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {});
    const response = new Subject<SubModuleResponse>();
    subModulesServiceMock.createSubModule.mockReturnValueOnce(response);

    await fillAndSubmit('Variables', 2);
    expect(submitButton().disabled).toBe(true);

    response.error(new Error('500'));
    await fixture.whenStable();

    expect(submitButton().disabled).toBe(false);
  });

  it('keeps the input and logs the error when the creation fails', async () => {
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
    subModulesServiceMock.createSubModule.mockReturnValueOnce(throwError(() => new Error('400')));

    await fillAndSubmit('Variables', 2);

    expect(Router.prototype.navigate).not.toHaveBeenCalled();
    expect(consoleError).toHaveBeenCalledWith('Create sub-module failed', expect.any(Error));
    expect(nameInput().value).toBe('Variables');
    expect(submitButton().disabled).toBe(false);
  });
});
