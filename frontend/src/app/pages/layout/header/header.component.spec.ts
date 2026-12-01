import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HeaderComponent } from './header.component';
import {ActivatedRoute, provideRouter} from '@angular/router';

describe('HeaderComponent', () => {
  let component: HeaderComponent;
  let fixture: ComponentFixture<HeaderComponent>;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HeaderComponent],
      providers: [provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(HeaderComponent);
    component = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should render a responsive navbar', () => {
    const nav = el.querySelector('nav.navbar');
    expect(nav).not.toBeNull();
    expect(nav!.classList).toContain('navbar-expand-lg');
  });

  describe('brand', () => {
    it('should display "LMS"', () => {
      expect(el.querySelector('.navbar-brand')?.textContent?.trim()).toBe('LMS');
    });
  });

  it('should link to the root route', () => {
    // routerLink="" renders href="/" once RouterLink is active
    expect(el.querySelector('.navbar-brand')?.getAttribute('href')).toBe('/');
  });
  describe('auth buttons', () => {
    let buttons: HTMLButtonElement[];

    beforeEach(() => {
      buttons = Array.from(el.querySelectorAll('form[role="search"] button'));
    });

    it('should render Login and Register in that order', () => {
      expect(buttons.map((b) => b.textContent?.trim())).toEqual(['Login', 'Register']);
    });

    it('should style Login as primary', () => {
      expect(buttons[0].classList).toContain('btn-primary');
    });

    it('should style Register as outline', () => {
      expect(buttons[1].classList).toContain('btn-outline-primary');
    });

    it('should not throw when the buttons are clicked', () => {
      const form = el.querySelector('form')!;
      form.addEventListener('submit', (e) => e.preventDefault()); // stop a real page reload
      expect(() => buttons.forEach((b) => b.click())).not.toThrow();
    });
  });
});
