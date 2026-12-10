import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { CreateCodelabRequest } from '@core/dtos/requests/codelabs/create-codelab.request';
import { routes } from '../codelab.routes';
import { PrefilledCreateComponent } from './prefilled-create.component';

describe('PrefilledCreateComponent (codelab)', () => {
  let fixture: ComponentFixture<PrefilledCreateComponent>;
  let el: HTMLElement;

  const subModulesServiceMock = {
    getSubModules: vi.fn(() =>
      of([
        { id: 3, name: 'Variables', position: 1 },
        { id: 4, name: 'Loops', position: 2 },
      ]),
    ),
    getCurrentSubModule: vi.fn((id: number) =>
      of({ id, name: id === 4 ? 'Loops' : 'Variables', position: 1 }),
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
  const optionTexts = () =>
    Array.from(el.querySelector<HTMLSelectElement>('select')?.options ?? []).map((o) =>
      o.textContent?.trim(),
    );

  const create = async (subModuleId: string | number = '4') => {
    fixture = TestBed.createComponent(PrefilledCreateComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('subModuleId', subModuleId);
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
        { provide: SubModulesService, useValue: subModulesServiceMock },
        { provide: CodelabsService, useValue: codelabsServiceMock },
      ],
    }).compileComponents();
  });

  afterEach(() => vi.restoreAllMocks());

  it('loads the sub-module of the route id, converted to a number', async () => {
    await create('4');

    expect(subModulesServiceMock.getCurrentSubModule).toHaveBeenCalledExactlyOnceWith(4);
  });

  it('only offers the sub-module from the route', async () => {
    await create('4');

    expect(optionTexts()).toEqual(['Loops']);
  });

  it('creates the codelab in the sub-module from the route', async () => {
    await create('4');

    await typeAndSubmit('While loop');

    expect(codelabsServiceMock.createCodelab).toHaveBeenCalledExactlyOnceWith({
      name: 'While loop',
      subModuleId: 4,
    });
  });

  it('confirms the creation and empties the name, keeping the sub-module', async () => {
    await create('4');

    await typeAndSubmit('While loop');
    expect(window.alert).toHaveBeenCalledWith('New codelab created');
    expect(nameInput().value).toBe('');

    await typeAndSubmit('For loop');
    expect(codelabsServiceMock.createCodelab).toHaveBeenLastCalledWith({
      name: 'For loop',
      subModuleId: 4,
    });
  });

  it('logs the error and keeps the name when the creation fails', async () => {
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
    codelabsServiceMock.createCodelab.mockReturnValueOnce(throwError(() => new Error('404')));
    await create('4');

    await typeAndSubmit('While loop');

    expect(window.alert).not.toHaveBeenCalled();
    expect(consoleError).toHaveBeenCalledWith('Create codelab failed', expect.any(Error));
    expect(nameInput().value).toBe('While loop');
  });

  it('loads the new sub-module when the id changes', async () => {
    await create('4');

    fixture.componentRef.setInput('subModuleId', '3');
    await fixture.whenStable();

    expect(subModulesServiceMock.getCurrentSubModule).toHaveBeenLastCalledWith(3);
    expect(optionTexts()).toEqual(['Variables']);
  });

  describe('routing', () => {
    beforeEach(() => {
      TestBed.configureTestingModule({
        providers: [provideRouter(routes, withComponentInputBinding())],
      });
    });

    it('sub-module/:subModuleId/new opens the prefilled page with the id from the URL', async () => {
      const harness = await RouterTestingHarness.create();

      const page = await harness.navigateByUrl('/sub-module/4/new', PrefilledCreateComponent);

      expect(page.subModuleId()).toBe(4);
      expect(subModulesServiceMock.getCurrentSubModule).toHaveBeenCalledWith(4);
    });
  });
});
