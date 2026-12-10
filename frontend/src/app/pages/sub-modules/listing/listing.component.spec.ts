import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { ListingComponent } from './listing.component';

describe('Sub-modules ListingComponent', () => {
  let fixture: ComponentFixture<ListingComponent>;
  let el: HTMLElement;

  const first = { id: 5, name: 'Streams', codelabCount: 1, position: 1 };
  const second = { id: 6, name: 'Lambdas', codelabCount: 3, position: 2 };

  const rows = () => Array.from(el.querySelectorAll('[data-testid="item-row"]'));
  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ListingComponent],
      providers: [provideRouter([])],
    }).compileComponents();
    fixture = TestBed.createComponent(ListingComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('subModules', undefined);
    await render();
  });

  it('shows a loading skeleton while the data is undefined', () => {
    expect(el.querySelector('[aria-busy="true"]')).not.toBeNull();
  });

  it('shows the heading, one row per item and a link to its detail page', async () => {
    fixture.componentRef.setInput('subModules', [first, second]);
    await render();

    expect(el.querySelector('h2')?.textContent?.trim()).toBe('Sub-modules');
    expect(rows()).toHaveLength(2);
    expect(rows()[0].querySelector('a')?.getAttribute('href')).toBe('/sub-modules/5/details');
    expect(rows()[0].textContent).toContain('1 codelab');
    expect(rows()[1].textContent).toContain('3 codelabs');
  });

  it('shows the empty text when there is nothing', async () => {
    fixture.componentRef.setInput('subModules', []);
    fixture.componentRef.setInput('emptyText', 'Nothing here.');
    await render();

    expect(el.textContent).toContain('Nothing here.');
  });

  it('only shows remove buttons when a remove function is given', async () => {
    fixture.componentRef.setInput('subModules', [first]);
    await render();
    expect(el.querySelector('button.btn-outline-danger')).toBeNull();

    const remove = vi.fn((_id: number) => of(undefined));
    const removed = vi.fn<(id: number) => void>();
    fixture.componentInstance.removed.subscribe(removed);
    fixture.componentRef.setInput('remove', remove);
    await render();

    el.querySelector<HTMLButtonElement>('button.btn-outline-danger')!.click();
    await render();
    el.querySelector<HTMLButtonElement>('[role="alertdialog"] .btn-danger')!.click();
    await render();

    expect(remove).toHaveBeenCalledExactlyOnceWith(first.id);
    expect(removed).toHaveBeenCalledExactlyOnceWith(first.id);
  });
});
