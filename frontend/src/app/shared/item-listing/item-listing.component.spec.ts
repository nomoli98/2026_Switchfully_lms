import { Component, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';
import { ItemListingComponent, ListItem } from './item-listing.component';

@Component({
  imports: [ItemListingComponent],
  template: `
    <app-item-listing
      heading="Courses"
      [items]="items()"
      [loadError]="loadError()"
      emptyText="No course yet."
      emptyHint="Courses group modules."
      [remove]="remove()"
      removeFrom="this class"
      removeHint="The course itself is not deleted."
      (removed)="removed($event)"
    >
      <a emptyAction href="#new">Add the first course</a>
    </app-item-listing>
  `,
})
class HostComponent {
  readonly items = signal<ListItem[] | undefined>(undefined);
  readonly loadError = signal(false);
  readonly remove = signal<((id: number) => Observable<unknown>) | null>(null);
  readonly removed = vi.fn();
}

describe('ItemListingComponent', () => {
  let fixture: ComponentFixture<HostComponent>;
  let host: HostComponent;
  let el: HTMLElement;

  const java: ListItem = {
    id: 5,
    name: 'Java',
    position: 1,
    link: ['/courses', 5, 'details'],
    count: { value: 1, singular: 'module', plural: 'modules' },
  };
  const angular: ListItem = {
    id: 6,
    name: 'Angular',
    link: ['/courses', 6, 'details'],
    count: { value: 3, singular: 'module', plural: 'modules' },
  };

  const rows = () => Array.from(el.querySelectorAll('[data-testid="item-row"]'));
  const dialog = () => el.querySelector('[role="alertdialog"]');
  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === label);
  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HostComponent],
      providers: [provideRouter([])],
    }).compileComponents();
    fixture = TestBed.createComponent(HostComponent);
    host = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    await render();
  });

  it('shows a loading skeleton while the items are undefined', () => {
    expect(el.querySelector('[aria-busy="true"]')).not.toBeNull();
    expect(rows()).toHaveLength(0);
  });

  it('shows an error instead of the list when loading failed', async () => {
    host.loadError.set(true);
    await render();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('could not be loaded');
  });

  it('shows the empty state with its projected action', async () => {
    host.items.set([]);
    await render();

    expect(el.textContent).toContain('No course yet.');
    expect(el.textContent).toContain('Courses group modules.');
    expect(el.querySelector('a[href="#new"]')).not.toBeNull();
  });

  it('shows one numbered row per item, with the count pill and a link to its page', async () => {
    host.items.set([java, angular]);
    await render();

    expect(rows()).toHaveLength(2);
    expect(el.querySelector('[data-testid="item-count"]')?.textContent?.trim()).toBe('2');
    expect(rows()[0].textContent).toContain('Java');
    expect(rows()[0].textContent).toContain('1 module');
    expect(rows()[1].textContent).toContain('3 modules');
    // No position: falls back to the row number
    expect(rows()[1].querySelector('.badge')?.textContent?.trim()).toBe('2');
    expect(rows()[0].querySelector('a')?.getAttribute('href')).toBe('/courses/5/details');
  });

  it('has no remove button without a remove function', async () => {
    host.items.set([java]);
    await render();

    expect(button('Remove')).toBeUndefined();
  });

  describe('removing', () => {
    let remove: ReturnType<typeof vi.fn<(id: number) => Observable<unknown>>>;

    beforeEach(async () => {
      remove = vi.fn((_id: number): Observable<unknown> => of(undefined));
      host.remove.set(remove);
      host.items.set([java, angular]);
      await render();
    });

    const askToRemoveJava = async () => {
      (el.querySelector('button[aria-label="Remove Java from this class"]') as HTMLElement).click();
      await render();
    };

    it('asks "are you sure?" first and removes nothing yet', async () => {
      await askToRemoveJava();

      expect(dialog()).not.toBeNull();
      expect(dialog()!.textContent).toContain('Remove “Java” from this class?');
      expect(dialog()!.textContent).toContain('The course itself is not deleted.');
      expect(remove).not.toHaveBeenCalled();
    });

    it('removes nothing when the coach cancels', async () => {
      await askToRemoveJava();

      button('Cancel')!.click();
      await render();

      expect(dialog()).toBeNull();
      expect(remove).not.toHaveBeenCalled();
      expect(host.removed).not.toHaveBeenCalled();
    });

    it('removes the item and emits removed when the coach confirms', async () => {
      await askToRemoveJava();

      dialog()!.querySelector<HTMLButtonElement>('.btn-danger')!.click();
      await render();

      expect(remove).toHaveBeenCalledExactlyOnceWith(5);
      expect(host.removed).toHaveBeenCalledExactlyOnceWith(5);
      expect(dialog()).toBeNull();
    });

    it('keeps the dialog busy while the removal is running', async () => {
      const pending = new Subject<void>();
      remove.mockReturnValue(pending);
      await askToRemoveJava();

      dialog()!.querySelector<HTMLButtonElement>('.btn-danger')!.click();
      await render();

      expect(dialog()!.querySelector<HTMLButtonElement>('.btn-danger')!.disabled).toBe(true);

      pending.next();
      pending.complete();
      await render();

      expect(dialog()).toBeNull();
    });

    it('keeps the dialog open with an error when the removal fails', async () => {
      remove.mockReturnValue(throwError(() => new Error('500')));
      await askToRemoveJava();

      dialog()!.querySelector<HTMLButtonElement>('.btn-danger')!.click();
      await render();

      expect(dialog()).not.toBeNull();
      expect(dialog()!.textContent).toContain('could not be removed');
      expect(host.removed).not.toHaveBeenCalled();
    });
  });
});
