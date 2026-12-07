import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { CreateMenuComponent } from './create-menu.component';

describe('CreateMenuComponent', () => {
  let fixture: ComponentFixture<CreateMenuComponent>;
  let element: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CreateMenuComponent],
      providers: [provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(CreateMenuComponent);
    element = fixture.nativeElement;
    fixture.detectChanges();
  });

  const toggleButton = () => element.querySelector<HTMLButtonElement>('button')!;
  const menu = () => element.querySelector('[role="menu"]')!;
  const clickToggle = () => {
    toggleButton().click();
    fixture.detectChanges();
  };

  it('is closed by default', () => {
    expect(menu().classList).not.toContain('show');
    expect(toggleButton().getAttribute('aria-expanded')).toBe('false');
  });

  it('opens when the "+ Create" button is clicked', () => {
    clickToggle();

    expect(menu().classList).toContain('show');
    expect(toggleButton().getAttribute('aria-expanded')).toBe('true');
  });

  it('closes when the "+ Create" button is clicked again', () => {
    clickToggle();
    clickToggle();

    expect(menu().classList).not.toContain('show');
  });

  it('links each item to its create page', () => {
    const items = Array.from(element.querySelectorAll<HTMLAnchorElement>('[role="menuitem"]')).map(
      (item) => [item.textContent?.trim(), item.getAttribute('href')],
    );

    expect(items).toEqual([
      ['Class', '/classes/new'],
      ['Course', '/courses/new'],
      ['Module', '/modules/new'],
      ['Sub-module', '/sub-modules/new'],
      ['Codelab', '/codelabs/new'],
    ]);
  });

  it('closes when the user clicks outside the menu', () => {
    clickToggle();

    document.body.click();
    fixture.detectChanges();

    expect(menu().classList).not.toContain('show');
  });

  it('closes when the user presses Escape', () => {
    clickToggle();

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    fixture.detectChanges();

    expect(menu().classList).not.toContain('show');
  });
});
