import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, Subject } from 'rxjs';
import { vi } from 'vitest';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { CodelabSummaryResponse } from '@core/dtos/responses/codelabs/codelab-summary.response';
import { ListingComponent } from './listing.component';

describe('ListingComponent (codelabs)', () => {
  let fixture: ComponentFixture<ListingComponent>;
  let el: HTMLElement;

  const helloWorld: CodelabSummaryResponse = { id: 7, name: 'Hello world', position: 1 };
  const fizzBuzz: CodelabSummaryResponse = { id: 8, name: 'FizzBuzz', position: 2 };

  const codelabsServiceMock = {
    getCodelabsBySubModule: vi.fn((_subModuleId: number) => of([helloWorld, fizzBuzz])),
  };

  // Selects the cards through the list's aria-label, so the test does not depend on the data-testid.
  const cards = () => Array.from(el.querySelectorAll('[aria-label="Codelabs"] > li'));
  const cardTitles = () => cards().map((card) => card.querySelector('h3')?.textContent?.trim());

  const create = async (subModuleId = 3) => {
    fixture = TestBed.createComponent(ListingComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('subModuleId', subModuleId);
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [ListingComponent],
      providers: [provideRouter([]), { provide: CodelabsService, useValue: codelabsServiceMock }],
    }).compileComponents();
  });

  it('loads the codelabs of the given sub-module', async () => {
    await create(3);

    expect(codelabsServiceMock.getCodelabsBySubModule).toHaveBeenCalledExactlyOnceWith(3);
  });

  it('shows one card per codelab, in the order received', async () => {
    await create();

    expect(cardTitles()).toEqual(['Hello world', 'FizzBuzz']);
  });

  it('shows the full name as a tooltip, since long names are truncated', async () => {
    await create();

    expect(cards()[0].querySelector('h3')?.getAttribute('title')).toBe('Hello world');
  });

  it('shows the position of each codelab', async () => {
    await create();

    expect(cards()[0].querySelector('.badge')?.textContent?.trim()).toBe('1');
    expect(cards()[1].querySelector('.badge')?.textContent?.trim()).toBe('2');
  });

  it('shows how many codelabs there are next to the heading', async () => {
    await create();

    const header = el.querySelector('h2')?.parentElement;
    expect(header?.querySelector('.badge')?.textContent?.trim()).toBe('2');
  });

  it('links each card to the details page of its codelab', async () => {
    await create();

    expect(cards()[0].querySelector('a')?.getAttribute('href')).toBe('/codelabs/7/details');
    expect(cards()[1].querySelector('a')?.getAttribute('href')).toBe('/codelabs/8/details');
  });

  it('does not show the empty message when there are codelabs', async () => {
    await create();

    expect(el.textContent).not.toContain('No codelab found.');
  });

  it('shows a message and no count when the sub-module has no codelabs', async () => {
    codelabsServiceMock.getCodelabsBySubModule.mockReturnValueOnce(of([]));

    await create();

    expect(cards()).toHaveLength(0);
    expect(el.textContent).toContain('No codelab found.');
    expect(el.querySelector('h2')?.parentElement?.querySelector('.badge')).toBeNull();
  });

  it('shows loading placeholders, not the empty message, while the codelabs are loading', async () => {
    codelabsServiceMock.getCodelabsBySubModule.mockReturnValueOnce(
      new Subject<CodelabSummaryResponse[]>(),
    );

    await create();

    expect(cards()).toHaveLength(0);
    expect(el.querySelector('[aria-busy="true"]')).not.toBeNull();
    expect(el.textContent).not.toContain('No codelab found.');
  });

  it('replaces the placeholders with the codelabs once they arrive', async () => {
    const response = new Subject<CodelabSummaryResponse[]>();
    codelabsServiceMock.getCodelabsBySubModule.mockReturnValueOnce(response);
    await create();

    response.next([helloWorld]);
    await fixture.whenStable();

    expect(el.querySelector('[aria-busy="true"]')).toBeNull();
    expect(cardTitles()).toEqual(['Hello world']);
  });

  it('loads the codelabs of the new sub-module when the sub-module id changes', async () => {
    await create(3);
    codelabsServiceMock.getCodelabsBySubModule.mockReturnValueOnce(of([fizzBuzz]));

    fixture.componentRef.setInput('subModuleId', 4);
    await fixture.whenStable();

    expect(codelabsServiceMock.getCodelabsBySubModule).toHaveBeenLastCalledWith(4);
    expect(cardTitles()).toEqual(['FizzBuzz']);
  });
});
