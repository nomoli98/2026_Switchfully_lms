import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { OverviewComponent } from './overview.component';

describe('modules OverviewComponent', () => {
  let fixture: ComponentFixture<OverviewComponent>;
  let el: HTMLElement;

  const serviceMock = { getAllLearningModules: vi.fn(() => of([{ id: 5, name: 'Basics' }])) };

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [OverviewComponent],
      providers: [{ provide: LearningModulesService, useValue: serviceMock }, provideRouter([])],
    }).compileComponents();
    fixture = TestBed.createComponent(OverviewComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
    await fixture.whenStable();
  };

  beforeEach(() => vi.clearAllMocks());

  it('lists every item in the shared listing style, linking to its detail page', async () => {
    await create();

    expect(serviceMock.getAllLearningModules).toHaveBeenCalledOnce();
    expect(el.querySelector('h2')?.textContent?.trim()).toBe('All modules');
    const rows = el.querySelectorAll('[data-testid="item-row"]');
    expect(rows).toHaveLength(1);
    expect(rows[0].querySelector('a')?.getAttribute('href')).toBe('/modules/5/details');
  });

  it('has an add-new link and no remove buttons', async () => {
    await create();

    const add = Array.from(el.querySelectorAll('a')).find(
      (a) => a.textContent?.trim() === '+ Add new module',
    );
    expect(add?.getAttribute('href')).toBe('/modules/new');
    expect(el.querySelector('button.btn-outline-danger')).toBeNull();
  });

  it('shows an error when the list could not be loaded', async () => {
    serviceMock.getAllLearningModules.mockReturnValueOnce(throwError(() => new Error('500')));
    await create();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('could not be loaded');
  });
});
