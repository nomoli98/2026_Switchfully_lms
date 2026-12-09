import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { FormComponent } from './form.component';

describe('FormComponent', () => {
  let fixture: ComponentFixture<FormComponent>;
  let el: HTMLElement;

  async function setUp(editable: boolean) {
    await TestBed.configureTestingModule({
      imports: [FormComponent],
      providers: [provideRouter([{ path: '**', children: [] }])],
    }).compileComponents();

    fixture = TestBed.createComponent(FormComponent);
    fixture.componentRef.setInput('user', {
      id: 1,
      email: 'anna@example.com',
      displayName: 'Anna',
    });
    fixture.componentRef.setInput('editable', editable);
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  }

  const displayNameInput = () => el.querySelector<HTMLInputElement>('#displayName')!;

  async function typeDisplayName(value: string) {
    displayNameInput().value = value;
    displayNameInput().dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  async function clickSave() {
    el.querySelector<HTMLButtonElement>('button[type="submit"]')!.click();
    await fixture.whenStable();
  }

  it('shows the email and the display name', async () => {
    await setUp(false);

    expect(el.querySelector<HTMLInputElement>('#email')!.value).toBe('anna@example.com');
    expect(displayNameInput().value).toBe('Anna');
  });

  it('is read-only with an Edit link in display mode', async () => {
    await setUp(false);

    expect(displayNameInput().readOnly).toBe(true);
    expect(el.querySelector('a[href="/users/edit"]')).not.toBeNull();
  });

  it('is editable in edit mode', async () => {
    await setUp(true);

    expect(displayNameInput().readOnly).toBe(false);
  });

  it('emits the trimmed display name on Save', async () => {
    await setUp(true);
    const saved: string[] = [];
    fixture.componentInstance.saved.subscribe((value) => saved.push(value));

    await typeDisplayName('  Anna B  ');
    await clickSave();

    expect(saved).toEqual(['Anna B']);
  });

  it('does not emit and shows an error when the display name is blank', async () => {
    await setUp(true);
    const saved: string[] = [];
    fixture.componentInstance.saved.subscribe((value) => saved.push(value));

    await typeDisplayName('   ');
    await clickSave();

    expect(saved).toEqual([]);
    expect(el.textContent).toContain('Display name is required.');
  });

  it('does not emit when the display name is longer than 100 characters', async () => {
    await setUp(true);
    const saved: string[] = [];
    fixture.componentInstance.saved.subscribe((value) => saved.push(value));

    await typeDisplayName('a'.repeat(101));
    await clickSave();

    expect(saved).toEqual([]);
  });

  it('emits cancelled on Cancel', async () => {
    await setUp(true);
    let cancelled = false;
    fixture.componentInstance.cancelled.subscribe(() => (cancelled = true));

    Array.from(el.querySelectorAll('button'))
      .find((b) => b.textContent?.trim() === 'Cancel')!
      .click();

    expect(cancelled).toBe(true);
  });
});
