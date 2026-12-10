import { Component, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Observable, of } from 'rxjs';
import { DetailHeaderComponent } from './detail-header.component';

@Component({
  imports: [DetailHeaderComponent],
  template: `
    <app-detail-header
      type="Class"
      [title]="title()"
      [loading]="loading()"
      [loadError]="loadError()"
      [editName]="editName"
      [canEdit]="canEdit()"
    >
      <a headerTop href="#back">‹ Back</a>
      <button type="button">+ Add new course</button>
    </app-detail-header>
  `,
})
class HostComponent {
  readonly title = signal<string | undefined>(undefined);
  readonly loading = signal(false);
  readonly loadError = signal(false);
  readonly canEdit = signal(true);
  readonly editName = (_name: string): Observable<unknown> => of({});
}

describe('DetailHeaderComponent', () => {
  let fixture: ComponentFixture<HostComponent>;
  let host: HostComponent;
  let el: HTMLElement;

  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [HostComponent] }).compileComponents();
    fixture = TestBed.createComponent(HostComponent);
    host = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    await render();
  });

  it('shows the type of item and the projected content', () => {
    expect(el.querySelector('.text-uppercase')?.textContent?.trim()).toBe('Class');
    expect(el.querySelector('a[href="#back"]')).not.toBeNull();
    expect(el.textContent).toContain('+ Add new course');
  });

  it('shows a placeholder while loading', async () => {
    host.loading.set(true);
    await render();

    expect(el.querySelector('[aria-busy="true"]')).not.toBeNull();
  });

  it('shows an error when the item could not be loaded', async () => {
    host.loadError.set(true);
    await render();

    expect(el.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
      'This class could not be loaded.',
    );
  });

  it('shows an editable title for coaches', async () => {
    host.title.set('Java 2026');
    await render();

    expect(el.querySelector('app-editable-title h1')?.textContent?.trim()).toBe('Java 2026');
    expect(el.querySelector('button[aria-label="Edit name"]')).not.toBeNull();
  });

  it('shows a read-only title when the user cannot edit', async () => {
    host.title.set('Java 2026');
    host.canEdit.set(false);
    await render();

    expect(el.querySelector('h1')?.textContent?.trim()).toBe('Java 2026');
    expect(el.querySelector('button[aria-label="Edit name"]')).toBeNull();
  });
});
