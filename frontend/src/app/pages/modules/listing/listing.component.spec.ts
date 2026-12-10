import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { ListingComponent } from './listing.component';

describe('Modules ListingComponent', () => {
  let fixture: ComponentFixture<ListingComponent>;
  let el: HTMLElement;
  let data$: Observable<unknown[]>;

  const first = { id: 5, name: 'Beans', subModuleCount: 1 };
  const second = { id: 6, name: 'Signals', subModuleCount: 3 };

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
        {
          provide: LearningModulesService,
          useValue: { getAllLearningModulesAsListing: () => data$ },
        },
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

    expect(el.querySelector('h2')?.textContent?.trim()).toBe('Modules');
    expect(rows()).toHaveLength(2);
    expect(rows()[0].querySelector('a')?.getAttribute('href')).toBe('/modules/5/details');
    expect(rows()[0].textContent).toContain('1 sub-module');
    expect(rows()[1].textContent).toContain('3 sub-modules');
  });

  it('shows the empty text when there is nothing', async () => {
    await setup(of([]));

    expect(el.textContent).toContain('No modules yet.');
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
