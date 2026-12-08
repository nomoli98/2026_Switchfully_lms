import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { firstValueFrom, of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { routes } from '../sub-modules.routes';
import { DetailsComponent } from './details.component';

describe('DetailsComponent (sub-module)', () => {
  let fixture: ComponentFixture<DetailsComponent>;
  let component: DetailsComponent;
  let el: HTMLElement;

  const variables = { id: 3, name: 'Variables', position: 1 };
  const subModulesServiceMock = {
    getCurrentSubModule: vi.fn((id: number) => of({ ...variables, id })),
    updateSubModuleName: vi.fn((id: number, request: { name: string }) =>
      of({ ...variables, id, ...request }),
    ),
  };

  const heading = () => el.querySelector('h1')?.textContent?.trim();

  const create = async (subModuleId: string | number = '3') => {
    fixture = TestBed.createComponent(DetailsComponent);
    component = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('subModuleId', subModuleId);
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [DetailsComponent],
      providers: [{ provide: SubModulesService, useValue: subModulesServiceMock }],
    }).compileComponents();
  });

  it('loads the sub-module of the route id, converted to a number', async () => {
    await create('3');

    expect(subModulesServiceMock.getCurrentSubModule).toHaveBeenCalledExactlyOnceWith(3);
  });

  it('shows the sub-module name as an editable title', async () => {
    await create();

    expect(heading()).toBe('Variables');
    expect(el.querySelector('app-editable-title')).not.toBeNull();
  });

  it('does not crash and shows no title when the sub-module cannot be loaded', async () => {
    subModulesServiceMock.getCurrentSubModule.mockReturnValueOnce(
      throwError(() => new Error('404')),
    );

    await create();

    expect(el.querySelector('app-editable-title')).toBeNull();
  });

  it('loads the new sub-module when the id changes', async () => {
    await create('3');

    fixture.componentRef.setInput('subModuleId', '4');
    await fixture.whenStable();

    expect(subModulesServiceMock.getCurrentSubModule).toHaveBeenLastCalledWith(4);
  });

  it('editName sends the new name for the current sub-module', async () => {
    await create('3');

    await firstValueFrom(component.editName('Constants'));

    expect(subModulesServiceMock.updateSubModuleName).toHaveBeenCalledExactlyOnceWith(3, {
      name: 'Constants',
    });
  });

  it('editName stores the updated sub-module returned by the backend', async () => {
    await create('3');

    await firstValueFrom(component.editName('Constants'));

    expect(component.subModule.value()).toEqual({ id: 3, name: 'Constants', position: 1 });
  });

  it('renaming through the title updates the page', async () => {
    await create('3');

    el.querySelector<HTMLButtonElement>('button[aria-label="Edit name"]')!.click();
    await fixture.whenStable();
    const input = el.querySelector<HTMLInputElement>('input[aria-label="Name"]')!;
    input.value = 'Constants';
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));
    await fixture.whenStable();

    expect(subModulesServiceMock.updateSubModuleName).toHaveBeenCalledWith(3, {
      name: 'Constants',
    });
    expect(heading()).toBe('Constants');
  });

  describe('routing', () => {
    beforeEach(() => {
      TestBed.configureTestingModule({
        providers: [provideRouter(routes, withComponentInputBinding())],
      });
    });

    it(':subModuleId/details opens the details page with the id from the URL', async () => {
      const harness = await RouterTestingHarness.create();

      const page = await harness.navigateByUrl('/7/details', DetailsComponent);

      expect(page.subModuleId()).toBe(7);
      expect(subModulesServiceMock.getCurrentSubModule).toHaveBeenCalledWith(7);
    });
  });
});
