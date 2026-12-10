import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { OverviewComponent } from './overview.component';

describe('sub-modules OverviewComponent', () => {
  let fixture: ComponentFixture<OverviewComponent>;
  let el: HTMLElement;

  const serviceMock = { getSubModules: vi.fn(() => of([{ id: 5, name: 'Streams', position: 1 }])) };

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [OverviewComponent],
      providers: [{ provide: SubModulesService, useValue: serviceMock }, provideRouter([])],
    }).compileComponents();
    fixture = TestBed.createComponent(OverviewComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
    await fixture.whenStable();
  };

  beforeEach(() => vi.clearAllMocks());

  it('lists every item in the shared listing style, linking to its detail page', async () => {
    await create();

    expect(serviceMock.getSubModules).toHaveBeenCalledOnce();
    expect(el.querySelector('h2')?.textContent?.trim()).toBe('All sub-modules');
    const rows = el.querySelectorAll('[data-testid="item-row"]');
    expect(rows).toHaveLength(1);
    expect(rows[0].querySelector('a')?.getAttribute('href')).toBe('/sub-modules/5/details');
  });

  it('has an add-new link and no remove buttons', async () => {
    await create();

    const add = Array.from(el.querySelectorAll('a')).find(
      (a) => a.textContent?.trim() === '+ Add new sub-module',
    );
    expect(add?.getAttribute('href')).toBe('/sub-modules/new');
    expect(el.querySelector('button.btn-outline-danger')).toBeNull();
  });

  it('shows an error when the list could not be loaded', async () => {
    serviceMock.getSubModules.mockReturnValueOnce(throwError(() => new Error('500')));
    await create();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('could not be loaded');
  });
});
