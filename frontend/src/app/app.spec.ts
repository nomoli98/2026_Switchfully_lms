import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { App } from './app';
import { HomeComponent } from '@pages/static/home/home.component';

describe('AppComponent', () => {
  let fixture: ComponentFixture<App>;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([{ path: '', component: HomeComponent }])],
    }).compileComponents();

    fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    el = fixture.nativeElement as HTMLElement;
  });

  it('should create the app', () => {
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render header, router-outlet and footer', () => {
    expect(el.querySelector('app-header')).not.toBeNull();
    expect(el.querySelector('router-outlet')).not.toBeNull();
    expect(el.querySelector('app-footer')).not.toBeNull();
  });

  it('should place them in order: header, outlet, footer', () => {
    const tags = Array.from(el.children).map((c) => c.tagName.toLowerCase());
    const header = tags.indexOf('app-header');
    const outlet = tags.indexOf('router-outlet');
    const footer = tags.indexOf('app-footer');
    expect(header).toBeLessThan(outlet);
    expect(outlet).toBeLessThan(footer);
  });

  it('should actually render the header and footer content', () => {
    expect(el.querySelector('app-header nav.navbar-expand-lg')).not.toBeNull();
    expect(el.querySelector('app-footer nav.navbar')).not.toBeNull();
  });
});

describe('AppComponent routing', () => {
  it('should show the home page cards on "/"', async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: '', component: HomeComponent }])],
    });

    const harness = await RouterTestingHarness.create();
    const home = await harness.navigateByUrl('/', HomeComponent);

    expect(home).toBeTruthy();
    expect(harness.routeNativeElement?.querySelectorAll('.card').length).toBe(2);
  });
});
