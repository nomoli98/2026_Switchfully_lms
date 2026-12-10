import { Router } from '@angular/router';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { LearningModuleResponse } from '@core/dtos/responses/learningModules/learning-module.response';
import { CreateComponent } from './create.component';

describe('CreateComponent (learning module)', () => {
  let fixture: ComponentFixture<CreateComponent>;
  let el: HTMLElement;

  const learningModulesServiceMock = {
    createLearningModule: vi.fn((request: { name: string }) => of({ id: 10, ...request })),
  };

  const nameInput = () => el.querySelector<HTMLInputElement>('input[type="text"]')!;
  const submitButton = () => el.querySelector<HTMLButtonElement>('button[type="submit"]')!;

  const fillInAndSubmit = async (name: string) => {
    nameInput().value = name;
    nameInput().dispatchEvent(new Event('input'));
    await fixture.whenStable();
    el.querySelector('form')!.dispatchEvent(new Event('submit', { cancelable: true }));
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    vi.spyOn(Router.prototype, 'navigate').mockResolvedValue(true);
    vi.spyOn(console, 'error').mockImplementation(() => undefined);

    await TestBed.configureTestingModule({
      imports: [CreateComponent],
      providers: [{ provide: LearningModulesService, useValue: learningModulesServiceMock }],
    }).compileComponents();

    fixture = TestBed.createComponent(CreateComponent);
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  afterEach(() => vi.restoreAllMocks());

  it('shows the learning module form with its heading', () => {
    expect(el.querySelector('app-module-form')).not.toBeNull();
    expect(el.querySelector('h3')?.textContent?.trim()).toBe('Create new learning module');
  });

  it('sends the entered name to the backend', async () => {
    await fillInAndSubmit('Basics');

    expect(learningModulesServiceMock.createLearningModule).toHaveBeenCalledExactlyOnceWith({
      name: 'Basics',
    });
  });

  it('opens the detail page of the new module', async () => {
    await fillInAndSubmit('Basics');

    expect(Router.prototype.navigate).toHaveBeenCalledExactlyOnceWith(['/modules', 10, 'details']);
  });

  it('disables the submit button while the request is running', async () => {
    const response = new Subject<LearningModuleResponse>();
    learningModulesServiceMock.createLearningModule.mockReturnValueOnce(response);

    await fillInAndSubmit('Basics');
    expect(submitButton().disabled).toBe(true);

    response.next({ id: 10, name: 'Basics' });
    response.complete();
    await fixture.whenStable();

    // Re-enabled by loading, but the form is now reset (empty), so fill it in again to check
    nameInput().value = 'Next';
    nameInput().dispatchEvent(new Event('input'));
    await fixture.whenStable();
    expect(submitButton().disabled).toBe(false);
  });

  it('logs the error, keeps the entered name and does not confirm when creation fails', async () => {
    learningModulesServiceMock.createLearningModule.mockReturnValueOnce(
      throwError(() => new Error('500')),
    );

    await fillInAndSubmit('Basics');

    expect(console.error).toHaveBeenCalledWith('Create learning module failed', expect.any(Error));
    expect(Router.prototype.navigate).not.toHaveBeenCalled();
    expect(nameInput().value).toBe('Basics');
    expect(submitButton().disabled).toBe(false);
  });

  it('does not call the backend when the name is empty', async () => {
    await fillInAndSubmit('');

    expect(learningModulesServiceMock.createLearningModule).not.toHaveBeenCalled();
  });
});
