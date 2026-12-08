import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, Subject } from 'rxjs';
import { vi } from 'vitest';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { SubModuleSummaryResponse } from '@core/dtos/responses/subModules/sub-module-summary.response';
import { ListingComponent } from './listing.component';

describe('ListingComponent (sub-modules)', () => {
  let fixture: ComponentFixture<ListingComponent>;
  let el: HTMLElement;

  const variables: SubModuleSummaryResponse = {
    id: 3,
    name: 'Variables',
    codelabCount: 2,
    position: 1,
  };
  const loops: SubModuleSummaryResponse = { id: 4, name: 'Loops', codelabCount: 0, position: 2 };

  const subModulesServiceMock = {
    getSubModulesByModule: vi.fn((_learningModuleId: number) => of([variables, loops])),
  };

  // Selects the cards through the list's aria-label, so the test does not depend on the data-testid.
  const cards = () => Array.from(el.querySelectorAll('[aria-label="Sub-modules"] > li'));
  const cardTitles = () => cards().map((card) => card.querySelector('h3')?.textContent?.trim());

  const create = async (learningModuleId = 1) => {
    fixture = TestBed.createComponent(ListingComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('learningModuleId', learningModuleId);
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [ListingComponent],
      providers: [
        provideRouter([]),
        { provide: SubModulesService, useValue: subModulesServiceMock },
      ],
    }).compileComponents();
  });

  it('loads the sub-modules of the given module', async () => {
    await create(1);

    expect(subModulesServiceMock.getSubModulesByModule).toHaveBeenCalledExactlyOnceWith(1);
  });

  it('shows one card per sub-module, in the order received', async () => {
    await create();

    expect(cardTitles()).toEqual(['Variables', 'Loops']);
  });

  it('shows the number of codelabs on each card', async () => {
    await create();

    expect(cards()[0].textContent).toContain('2 codelabs');
    expect(cards()[1].textContent).toContain('0 codelabs');
  });

  it('does not show the empty message when there are sub-modules', async () => {
    await create();

    expect(el.textContent).not.toContain('No sub-module found.');
  });

  it('shows a message when the module has no sub-modules', async () => {
    subModulesServiceMock.getSubModulesByModule.mockReturnValueOnce(of([]));

    await create();

    expect(cards()).toHaveLength(0);
    expect(el.textContent).toContain('No sub-module found.');
  });

  it('uses the singular for a sub-module with one codelab', async () => {
    subModulesServiceMock.getSubModulesByModule.mockReturnValueOnce(
      of([{ ...variables, codelabCount: 1 }]),
    );

    await create();

    expect(cards()[0].textContent).toContain('1 codelab');
    expect(cards()[0].textContent).not.toContain('1 codelabs');
  });

  it('shows the position of each sub-module', async () => {
    await create();

    expect(cards()[0].querySelector('.badge')?.textContent?.trim()).toBe('1');
    expect(cards()[1].querySelector('.badge')?.textContent?.trim()).toBe('2');
  });

  it('shows how many sub-modules there are next to the heading', async () => {
    await create();

    expect(el.querySelector('#sub-modules-heading')?.parentElement?.textContent).toContain('2');
  });

  it('links each card to the details page of its sub-module', async () => {
    await create();

    expect(cards()[0].querySelector('a')?.getAttribute('href')).toBe('/sub-modules/3/details');
    expect(cards()[1].querySelector('a')?.getAttribute('href')).toBe('/sub-modules/4/details');
  });

  it('offers to add the first sub-module to this module when it is empty', async () => {
    subModulesServiceMock.getSubModulesByModule.mockReturnValueOnce(of([]));

    await create(1);

    const link = el.querySelector<HTMLAnchorElement>('a[href="/sub-modules/module/1/new"]');
    expect(link?.textContent?.trim()).toBe('Add the first sub-module');
  });

  it('shows loading placeholders, not the empty message, while the sub-modules are loading', async () => {
    subModulesServiceMock.getSubModulesByModule.mockReturnValueOnce(
      new Subject<SubModuleSummaryResponse[]>(),
    );

    await create();

    expect(cards()).toHaveLength(0);
    expect(el.querySelector('[aria-busy="true"]')).not.toBeNull();
    expect(el.textContent).not.toContain('No sub-module found.');
  });

  // Regression test: the old service URL returned the module object instead of an array,
  // which made the page silently show the empty message.
  it('shows the empty message instead of crashing when the response is not a list', async () => {
    subModulesServiceMock.getSubModulesByModule.mockReturnValueOnce(
      of({ id: 1, name: 'Basics' } as unknown as SubModuleSummaryResponse[]),
    );

    await create();

    expect(cards()).toHaveLength(0);
    expect(el.textContent).toContain('No sub-module found.');
  });

  it('loads the sub-modules of the new module when the module id changes', async () => {
    await create(1);
    subModulesServiceMock.getSubModulesByModule.mockReturnValueOnce(of([loops]));

    fixture.componentRef.setInput('learningModuleId', 2);
    await fixture.whenStable();

    expect(subModulesServiceMock.getSubModulesByModule).toHaveBeenLastCalledWith(2);
    expect(cardTitles()).toEqual(['Loops']);
  });
});
