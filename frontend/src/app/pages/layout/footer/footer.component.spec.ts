import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FooterComponent } from './footer.component';

describe('FooterComponent', () => {
  let component: FooterComponent;
  let fixture: ComponentFixture<FooterComponent>;
  let el: HTMLElement;
  const restores: Array<() => void> = [];

  // Replace a read-only DOM property with a writable value, and remember how to restore it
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

  function footer(): HTMLElement {
    return el.querySelector('footer') as HTMLElement;
  }

  function isHidden(): boolean {
    return footer().classList.contains('footer-hidden');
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
    fixture.detectChanges();
    el = fixture.nativeElement as HTMLElement;
  });

  afterEach(() => {
    while (restores.length) restores.pop()!();
  });

  describe('rendering', () => {
    it('should create', () => {
      expect(component).toBeTruthy();
    });

    it('should render a <footer> fixed to the bottom with navbar styling', () => {
      const f = footer();
      expect(f).not.toBeNull();
      expect(f.classList.contains('navbar')).toBe(true);
      expect(f.classList.contains('bg-body-tertiary')).toBe(true);
      expect(f.classList.contains('fixed-bottom')).toBe(true);
    });

    it('should display the "LMS" brand as plain text (not a link)', () => {
      const brand = el.querySelector('.navbar-brand');
      expect(brand?.textContent?.trim()).toBe('LMS');
      expect(brand?.tagName).toBe('SPAN');
    });

    it('should be visible initially', () => {
      expect(component.hidden()).toBe(false);
      expect(isHidden()).toBe(false);
    });
  });

  describe('scroll behaviour', () => {
    it('should hide when scrolling down', () => {
      scrollTo(300);
      expect(isHidden()).toBe(true);
    });

    it('should show again when scrolling up', () => {
      scrollTo(300);
      scrollTo(200);
      expect(isHidden()).toBe(false);
    });

    it('should stay visible near the top of the page (< 80px)', () => {
      scrollTo(50);
      expect(isHidden()).toBe(false);
    });

    it('should ignore small scroll movements within the threshold', () => {
      scrollTo(300);
      expect(isHidden()).toBe(true);

      scrollTo(295); // moved up by only 5px (threshold is 10px)
      expect(isHidden()).toBe(true);
    });

    it('should show when reaching the bottom of the page', () => {
      scrollTo(300);
      expect(isHidden()).toBe(true);

      scrollTo(2200); // 2200 + 800 = 3000 = scrollHeight → at bottom
      expect(isHidden()).toBe(false);
    });
  });
});
