import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FooterComponent } from './footer.component';

describe('FooterComponent', () => {
  let component: FooterComponent;
  let fixture: ComponentFixture<FooterComponent>;
  let el: HTMLElement;
  const restores: Array<() => void> = [];

  function stub(target: object, prop: string, value: number): void {
    const original = Object.getOwnPropertyDescriptor(target, prop);
    Object.defineProperty(target, prop, { value, writable: true, configurable: true });
    restores.push(() =>
      original
        ? Object.defineProperty(target, prop, original)
        : delete (target as Record<string, unknown>)[prop],
    );
  }

  function scrollTo(y: number): void {
    (window as unknown as { scrollY: number }).scrollY = y;
    window.dispatchEvent(new Event('scroll'));
    fixture.detectChanges();
  }

  beforeEach(async () => {
    // Fake a 3000px-tall page in an 800px-tall window
    stub(window, 'scrollY', 0);
    stub(window, 'innerHeight', 800);
    stub(document.documentElement, 'scrollHeight', 3000);

    await TestBed.configureTestingModule({
      imports: [FooterComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(FooterComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
    el = fixture.nativeElement as HTMLElement;
  });

  afterEach(() => {
    while (restores.length) restores.pop()!();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should render a navbar with a tertiary background', () => {
    const nav = el.querySelector('nav.navbar');
    expect(nav).not.toBeNull();
    expect(nav!.classList).toContain('bg-body-tertiary');
  });

  it('should display the "LMS" brand', () => {
    expect(el.querySelector('.navbar-brand')?.textContent?.trim()).toBe('LMS');
  });

  it('should link the brand to "#"', () => {
    expect(el.querySelector('.navbar-brand')?.getAttribute('href')).toBe('#');
  });

  it('should hide when scrolling down and show when scrolling up', () => {
    const nav = el.querySelector('nav.navbar')!;

    scrollTo(300);
    expect(nav.classList).toContain('footer-hidden');

    scrollTo(200);
    expect(nav.classList).not.toContain('footer-hidden');
  });
});
