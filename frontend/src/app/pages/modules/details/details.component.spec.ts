import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { firstValueFrom, of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { routes } from '../modules.routes';
import { DetailsComponent } from './details.component';

describe('DetailsComponent (learning module)', () => {
  let fixture: ComponentFixture<DetailsComponent>;
  let component: DetailsComponent;
  let el: HTMLElement;

  const basics = { id: 5, name: 'Basics' };
  const learningModulesServiceMock = {
    getCurrentLearningModule: vi.fn((id: number) => of({ ...basics, id })),
    updateLearningModuleName: vi.fn((id: number, request: { name: string }) =>
      of({ id, ...request }),
    ),
  };

  const subModulesServiceMock = {
    getSubModulesByModule: vi.fn((_learningModuleId: number) =>
      of([
        { id: 3, name: 'Variables', codelabCount: 2, position: 1 },
        { id: 4, name: 'Loops', codelabCount: 0, position: 2 },
      ]),
    ),
  };

  const subModuleTitles = () =>
    Array.from(el.querySelectorAll('app-sub-module-listing h3')).map((h) => h.textContent?.trim());

  const heading = () => el.querySelector('h1')?.textContent?.trim();

  const create = async (learningModuleId: string | number = '5') => {
    fixture = TestBed.createComponent(DetailsComponent);
    component = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('learningModuleId', learningModuleId);
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [DetailsComponent],
      providers: [
        provideRouter([]),
        { provide: LearningModulesService, useValue: learningModulesServiceMock },
        { provide: SubModulesService, useValue: subModulesServiceMock },
      ],
    }).compileComponents();
  });

  it('loads the module of the route id, converted to a number', async () => {
    await create('5');

    expect(learningModulesServiceMock.getCurrentLearningModule).toHaveBeenCalledExactlyOnceWith(5);
  });

  it('shows the module name as an editable title', async () => {
    await create();

    expect(heading()).toBe('Basics');
    expect(el.querySelector('app-editable-title')).not.toBeNull();
  });

  it('shows the sub-modules of the module', async () => {
    await create('5');

    expect(el.querySelector('app-sub-module-listing')).not.toBeNull();
    expect(subModulesServiceMock.getSubModulesByModule).toHaveBeenCalledExactlyOnceWith(5);
    expect(subModuleTitles()).toEqual(['Variables', 'Loops']);
  });

  it('shows the empty message when the module has no sub-modules', async () => {
    subModulesServiceMock.getSubModulesByModule.mockReturnValueOnce(of([]));

    await create('5');

    expect(el.querySelector('app-sub-module-listing')?.textContent).toContain(
      'No sub-module found.',
    );
  });

  it('reloads the sub-modules when the id changes', async () => {
    await create('5');

    fixture.componentRef.setInput('learningModuleId', '6');
    await fixture.whenStable();

    expect(subModulesServiceMock.getSubModulesByModule).toHaveBeenLastCalledWith(6);
  });

  it('has a button to add a sub-module to this module', async () => {
    await create('5');

    const link = el.querySelector<HTMLAnchorElement>(
      'a.btn-primary[href="/sub-modules/module/5/new"]',
    );
    expect(link?.textContent?.trim()).toBe('+ Add sub-module');
  });

  it('shows an error message when the module cannot be loaded', async () => {
    learningModulesServiceMock.getCurrentLearningModule.mockReturnValueOnce(
      throwError(() => new Error('404')),
    );

    await create();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'This module could not be loaded.',
    );
  });

  it('loads the new module when the id changes', async () => {
    await create('5');

    fixture.componentRef.setInput('learningModuleId', '6');
    await fixture.whenStable();

    expect(learningModulesServiceMock.getCurrentLearningModule).toHaveBeenLastCalledWith(6);
  });

  it('does not crash and shows no title when the module cannot be loaded', async () => {
    learningModulesServiceMock.getCurrentLearningModule.mockReturnValueOnce(
      throwError(() => new Error('404')),
    );

    await create();

    expect(el.querySelector('app-editable-title')).toBeNull();
  });

  it('editName sends the new name for the current module', async () => {
    await create('5');

    await firstValueFrom(component.editName('Advanced'));

    expect(learningModulesServiceMock.updateLearningModuleName).toHaveBeenCalledExactlyOnceWith(5, {
      name: 'Advanced',
    });
  });

  it('editName stores the updated module returned by the backend', async () => {
    await create('5');

    await firstValueFrom(component.editName('Advanced'));

    expect(component.learningModule.value()).toEqual({ id: 5, name: 'Advanced' });
  });

  it('renaming through the title updates the page', async () => {
    await create('5');

    el.querySelector<HTMLButtonElement>('button[aria-label="Edit name"]')!.click();
    await fixture.whenStable();
    const input = el.querySelector<HTMLInputElement>('input[aria-label="Name"]')!;
    input.value = 'Advanced';
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));
    await fixture.whenStable();

    expect(learningModulesServiceMock.updateLearningModuleName).toHaveBeenCalledWith(5, {
      name: 'Advanced',
    });
    expect(heading()).toBe('Advanced');
  });

  describe('routing', () => {
    beforeEach(() => {
      TestBed.configureTestingModule({
        providers: [provideRouter(routes, withComponentInputBinding())],
      });
    });

    it(':learningModuleId/details opens the details page with the id from the URL', async () => {
      const harness = await RouterTestingHarness.create();

      const page = await harness.navigateByUrl('/7/details', DetailsComponent);

      expect(page.learningModuleId()).toBe(7);
      expect(learningModulesServiceMock.getCurrentLearningModule).toHaveBeenCalledWith(7);
    });
  });
});
