import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { CodelabResponse } from '@core/dtos/responses/codelabs/codelab.response';
import { CreateCodelabRequest } from '@core/dtos/requests/codelabs/create-codelab.request';
import { routes } from '../codelab.routes';
import { CreateComponent } from './create.component';

describe('CreateComponent (codelab)', () => {
  let fixture: ComponentFixture<CreateComponent>;
  let el: HTMLElement;

  const subModulesServiceMock = {
    getSubModules: vi.fn(() =>
      of([
        { id: 3, name: 'Variables', position: 1 },
        { id: 4, name: 'Loops', position: 2 },
      ]),
    ),
  };
  const codelabsServiceMock = {
    createCodelab: vi.fn(
      (request: CreateCodelabRequest): ReturnType<CodelabsService['createCodelab']> =>
        of({
          id: 10,
          name: request.name,
          position: 1,
          subModuleId: request.subModuleId,
          learningModuleId: 5,
        }),
    ),
  };

  const nameInput = () => el.querySelector<HTMLInputElement>('input[type="text"]')!;
  const subModuleSelect = () => el.querySelector<HTMLSelectElement>('select')!;
  const submitButton = () => el.querySelector<HTMLButtonElement>('button[type="submit"]')!;

  const create = async () => {
    fixture = TestBed.createComponent(CreateComponent);
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  };

  const fillIn = async (name: string, subModuleId: number) => {
    nameInput().value = name;
    nameInput().dispatchEvent(new Event('input'));
    subModuleSelect().value = String(subModuleId);
    subModuleSelect().dispatchEvent(new Event('input'));
    subModuleSelect().dispatchEvent(new Event('change'));
    await fixture.whenStable();
  };

  const submit = async () => {
    el.querySelector('form')!.dispatchEvent(new Event('submit', { cancelable: true }));
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    vi.spyOn(window, 'alert').mockImplementation(() => {});
    await TestBed.configureTestingModule({
      imports: [CreateComponent],
      providers: [
        provideRouter([]),
        { provide: SubModulesService, useValue: subModulesServiceMock },
        { provide: CodelabsService, useValue: codelabsServiceMock },
      ],
    }).compileComponents();
  });

  afterEach(() => vi.restoreAllMocks());

  it('shows the codelab form with every sub-module to choose from', async () => {
    await create();

    expect(el.querySelector('h3')?.textContent?.trim()).toBe('Create new codelab');
    expect(Array.from(subModuleSelect().options).map((o) => o.textContent?.trim())).toEqual([
      'Select your sub-module',
      'Select later',
      'Variables',
      'Loops',
    ]);
  });

  it('creates the codelab with the name and sub-module from the form', async () => {
    await create();

    await fillIn('Hello world', 4);
    await submit();

    expect(codelabsServiceMock.createCodelab).toHaveBeenCalledExactlyOnceWith({
      name: 'Hello world',
      subModuleId: 4,
    });
  });

  it('can create a codelab without a sub-module', async () => {
    await create();

    await fillIn('Hello world', 0);
    await submit();

    expect(codelabsServiceMock.createCodelab).toHaveBeenCalledExactlyOnceWith({
      name: 'Hello world',
      subModuleId: 0,
    });
  });

  it('confirms the creation and empties the form', async () => {
    await create();

    await fillIn('Hello world', 4);
    await submit();

    expect(window.alert).toHaveBeenCalledWith('New codelab created');
    expect(nameInput().value).toBe('');
    expect(submitButton().disabled).toBe(true);
  });

  it('disables submit while the codelab is being created, and enables it again after', async () => {
    const response = new Subject<CodelabResponse>();
    codelabsServiceMock.createCodelab.mockReturnValueOnce(response);
    await create();
    await fillIn('Hello world', 4);

    await submit();
    expect(submitButton().disabled).toBe(true);

    response.error(new Error('500'));
    vi.spyOn(console, 'error').mockImplementation(() => {});
    await fixture.whenStable();
    expect(submitButton().disabled).toBe(false);
  });

  it('logs the error and keeps the form filled in when the creation fails', async () => {
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
    codelabsServiceMock.createCodelab.mockReturnValueOnce(throwError(() => new Error('404')));
    await create();

    await fillIn('Hello world', 4);
    await submit();

    expect(window.alert).not.toHaveBeenCalled();
    expect(consoleError).toHaveBeenCalledWith('Create codelab failed', expect.any(Error));
    expect(nameInput().value).toBe('Hello world');
    expect(submitButton().disabled).toBe(false);
  });

  describe('routing', () => {
    beforeEach(() => {
      TestBed.configureTestingModule({
        providers: [provideRouter(routes, withComponentInputBinding())],
      });
    });

    it('new opens the create page', async () => {
      const harness = await RouterTestingHarness.create();

      const page = await harness.navigateByUrl('/new', CreateComponent);

      expect(page).toBeInstanceOf(CreateComponent);
    });
  });
});
