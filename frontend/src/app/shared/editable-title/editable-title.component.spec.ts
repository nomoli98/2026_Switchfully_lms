import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Observable, of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';
import { EditableTitleComponent } from './editable-title.component';

describe('EditableTitleComponent', () => {
  let fixture: ComponentFixture<EditableTitleComponent>;
  let el: HTMLElement;
  let editName: ReturnType<typeof vi.fn<(name: string) => Observable<unknown>>>;

  beforeEach(async () => {
    editName = vi.fn((_name: string): Observable<unknown> => of({}));

    await TestBed.configureTestingModule({
      imports: [EditableTitleComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(EditableTitleComponent);
    fixture.componentRef.setInput('title', 'Java');
    fixture.componentRef.setInput('editName', editName);
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  // ---------- helpers ----------

  const heading = () => el.querySelector('h1');
  const input = () => el.querySelector<HTMLInputElement>('input[aria-label="Name"]');
  const editButton = () => el.querySelector<HTMLButtonElement>('button[aria-label="Edit name"]');
  const confirmButton = () =>
    el.querySelector<HTMLButtonElement>('button[aria-label="Confirm name"]');
  const errorText = () => el.querySelector('.text-danger')?.textContent?.trim();

  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
  };

  const startEditing = async () => {
    editButton()!.click();
    await render();
  };

  const type = async (value: string) => {
    input()!.value = value;
    input()!.dispatchEvent(new Event('input'));
    await render();
  };

  const press = async (key: 'Enter' | 'Escape') => {
    input()!.dispatchEvent(new KeyboardEvent('keydown', { key }));
    await render();
  };

  // ---------- display ----------

  it('shows the title with an edit button and no input', () => {
    expect(heading()!.textContent!.trim()).toBe('Java');
    expect(editButton()).not.toBeNull();
    expect(input()).toBeNull();
  });

  it('follows changes to the title input', async () => {
    fixture.componentRef.setInput('title', 'Angular');
    await render();

    expect(heading()!.textContent!.trim()).toBe('Angular');
  });

  // ---------- entering edit mode ----------

  it('opens an input prefilled with the current title', async () => {
    await startEditing();

    expect(heading()).toBeNull();
    expect(input()!.value).toBe('Java');
  });

  it('focuses the input when editing starts', async () => {
    await startEditing();

    expect(document.activeElement).toBe(input());
  });

  it('limits the input to 100 characters by default', async () => {
    await startEditing();

    expect(input()!.getAttribute('maxlength')).toBe('100');
  });

  it('uses a custom maxLength when given', async () => {
    fixture.componentRef.setInput('maxLength', 20);
    await startEditing();

    expect(input()!.getAttribute('maxlength')).toBe('20');
  });

  // ---------- saving ----------

  it('saves the trimmed name when the tick is clicked', async () => {
    await startEditing();
    await type('  Java Advanced  ');

    confirmButton()!.click();
    await render();

    expect(editName).toHaveBeenCalledExactlyOnceWith('Java Advanced');
    expect(input()).toBeNull();
    expect(heading()!.textContent!.trim()).toBe('Java Advanced');
  });

  it('saves when Enter is pressed', async () => {
    await startEditing();
    await type('Java Advanced');

    await press('Enter');

    expect(editName).toHaveBeenCalledExactlyOnceWith('Java Advanced');
    expect(heading()!.textContent!.trim()).toBe('Java Advanced');
  });

  it('does not call the backend when the name did not change', async () => {
    await startEditing();
    await type('  Java ');

    await press('Enter');

    expect(editName).not.toHaveBeenCalled();
    expect(heading()!.textContent!.trim()).toBe('Java');
  });

  it('refuses an empty name and stays in edit mode', async () => {
    await startEditing();
    await type('   ');

    await press('Enter');

    expect(editName).not.toHaveBeenCalled();
    expect(input()).not.toBeNull();
    expect(input()!.classList).toContain('is-invalid');
    expect(errorText()).toBe('Name is required.');
  });

  it('disables the input and the tick while saving', async () => {
    const pending = new Subject<unknown>();
    editName.mockReturnValue(pending);
    await startEditing();
    await type('Java Advanced');

    await press('Enter');

    expect(input()!.disabled).toBe(true);
    expect(confirmButton()!.disabled).toBe(true);
    expect(el.querySelector('.spinner-border')).not.toBeNull();

    pending.next({});
    pending.complete();
    await render();

    expect(heading()!.textContent!.trim()).toBe('Java Advanced');
  });

  it('cannot be cancelled while saving', async () => {
    const pending = new Subject<unknown>();
    editName.mockReturnValue(pending);
    await startEditing();
    await type('Java Advanced');
    await press('Enter');

    await press('Escape');

    expect(input()).not.toBeNull();
  });

  it('shows an error and keeps the draft when saving fails', async () => {
    editName.mockReturnValue(throwError(() => new Error('500')));
    await startEditing();
    await type('Java Advanced');

    await press('Enter');

    expect(input()).not.toBeNull();
    expect(input()!.value).toBe('Java Advanced');
    expect(input()!.disabled).toBe(false);
    expect(errorText()).toBe('Could not save the name. Please try again.');
  });

  it('can retry after a failed save', async () => {
    editName.mockReturnValueOnce(throwError(() => new Error('500')));
    await startEditing();
    await type('Java Advanced');
    await press('Enter');

    await press('Enter');

    expect(editName).toHaveBeenCalledTimes(2);
    expect(heading()!.textContent!.trim()).toBe('Java Advanced');
  });

  // ---------- cancelling ----------

  it('restores the original title on Escape without saving', async () => {
    await startEditing();
    await type('Something else');

    await press('Escape');

    expect(editName).not.toHaveBeenCalled();
    expect(heading()!.textContent!.trim()).toBe('Java');
  });

  it('clears a previous error when editing starts again', async () => {
    await startEditing();
    await type('');
    await press('Enter');
    await press('Escape');

    await startEditing();

    expect(errorText()).toBeUndefined();
    expect(input()!.value).toBe('Java');
  });
});
