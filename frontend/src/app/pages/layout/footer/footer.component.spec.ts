import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FooterComponent } from './footer.component';

describe('FooterComponent', () => {
  let component: FooterComponent;
  let fixture: ComponentFixture<FooterComponent>;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FooterComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(FooterComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
    el = fixture.nativeElement as HTMLElement;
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
});
