import { ComponentFixture, TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { ConfirmDialogComponent } from './confirm-dialog.component';

describe('ConfirmDialogComponent', () => {
  let fixture: ComponentFixture<ConfirmDialogComponent>;
  let el: HTMLElement;
  let confirmed: ReturnType<typeof vi.fn<() => void>>;
  let cancelled: ReturnType<typeof vi.fn<() => void>>;

  const dialog = () => el.querySelector('[role="alertdialog"]');
  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === label);
  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [ConfirmDialogComponent] }).compileComponents();
    fixture = TestBed.createComponent(ConfirmDialogComponent);
    el = fixture.nativeElement as HTMLElement;
    confirmed = vi.fn<() => void>();
    cancelled = vi.fn<() => void>();
    fixture.componentInstance.confirmed.subscribe(confirmed);
    fixture.componentInstance.cancelled.subscribe(cancelled);
    fixture.componentRef.setInput('message', 'Remove “Java” from this class?');
    fixture.componentRef.setInput('hint', 'The course itself is not deleted.');
    await render();
  });

  const open = async () => {
    fixture.componentRef.setInput('open', true);
    await render();
  };

  it('renders nothing while closed', () => {
    expect(dialog()).toBeNull();
  });

  it('shows the title, the message and the hint when open', async () => {
    await open();

    expect(dialog()).not.toBeNull();
    expect(el.textContent).toContain('Are you sure?');
    expect(el.textContent).toContain('Remove “Java” from this class?');
    expect(el.textContent).toContain('The course itself is not deleted.');
  });

  it('puts the focus on Cancel, the safe choice', async () => {
    await open();

    expect(document.activeElement).toBe(button('Cancel'));
  });

  it('emits confirmed when the confirm button is clicked', async () => {
    await open();

    button('Remove')!.click();

    expect(confirmed).toHaveBeenCalledOnce();
    expect(cancelled).not.toHaveBeenCalled();
  });

  it('emits cancelled on Cancel, on Escape and on a click on the backdrop', async () => {
    await open();

    button('Cancel')!.click();
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    (dialog() as HTMLElement).click();

    expect(cancelled).toHaveBeenCalledTimes(3);
    expect(confirmed).not.toHaveBeenCalled();
  });

  it('does not emit cancelled on Escape while closed', () => {
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));

    expect(cancelled).not.toHaveBeenCalled();
  });

  it('cannot be confirmed or closed while busy', async () => {
    await open();
    fixture.componentRef.setInput('busy', true);
    await render();

    expect(button('Remove')!.disabled).toBe(true);
    expect(button('Cancel')!.disabled).toBe(true);
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    expect(cancelled).not.toHaveBeenCalled();
  });

  it('shows an error inside the dialog', async () => {
    await open();
    fixture.componentRef.setInput('error', 'It could not be removed.');
    await render();

    expect(el.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
      'It could not be removed.',
    );
  });
});
