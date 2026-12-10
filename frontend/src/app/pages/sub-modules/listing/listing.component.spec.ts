import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { ListingComponent } from './listing.component';

describe('Sub-modules ListingComponent', () => {
  let fixture: ComponentFixture<ListingComponent>;
  let el: HTMLElement;
  let data$: Observable<unknown[]>;

  const first = { id: 5, name: 'DI', codelabCount: 1 };
  const second = { id: 6, name: 'Routing', codelabCount: 3 };

  const rows = () => Array.from(el.querySelectorAll('[data-testid="item-row"]'));
  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
  };

  const setup = async (stream: Observable<unknown[]>, waitForData = true) => {
    data$ = stream;
    await TestBed.configureTestingModule({
      imports: [ListingComponent],
      providers: [
        provideRouter([]),
        { provide: SubModulesService, useValue: { getAllSubModulesAsListing: () => data$ } },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(ListingComponent);
    el = fixture.nativeElement as HTMLElement;
    if (waitForData) {
      await render();
    } else {
      fixture.detectChanges();
    }
  };

  it('shows a loading skeleton while the data is loading', async () => {
    await setup(new Observable<unknown[]>(), false);
    expect(el.querySelector('[aria-busy="true"]')).not.toBeNull();
  });

  it('shows the heading, one row per item and a link to its detail page', async () => {
    await setup(of([first, second]));

    expect(el.querySelector('h2')?.textContent?.trim()).toBe('Sub-modules');
    expect(rows()).toHaveLength(2);
    expect(rows()[0].querySelector('a')?.getAttribute('href')).toBe('/sub-modules/5/details');
    expect(rows()[0].textContent).toContain('1 codelab');
    expect(rows()[1].textContent).toContain('3 codelabs');
  });

  it('shows the empty text when there is nothing', async () => {
    await setup(of([]));

    expect(el.textContent).toContain('No sub-modules yet.');
  });

  it('shows an error when loading fails', async () => {
    await setup(throwError(() => new Error('boom')));

    expect(el.querySelector('.alert-danger')).not.toBeNull();
  });

  it('never shows remove buttons', async () => {
    await setup(of([first]));

    expect(el.querySelector('button.btn-outline-danger')).toBeNull();
  });
});
