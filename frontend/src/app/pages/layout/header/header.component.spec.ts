import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { HeaderComponent } from './header.component';

@Component({ template: '' })
class DummyComponent {}

describe('HeaderComponent', () => {
  let component: HeaderComponent;
  let fixture: ComponentFixture<HeaderComponent>;
  let el: HTMLElement;
  let router: Router;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HeaderComponent],
      providers: [
        provideRouter([
          { path: '', component: DummyComponent },
          { path: 'auth/login', component: DummyComponent },
          { path: 'auth/register', component: DummyComponent },
        ]),
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(HeaderComponent);
    component = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    router = TestBed.inject(Router);
    await fixture.whenStable();
  });

  // ...your other tests unchanged...

  describe('auth buttons', () => {
    let buttons: HTMLButtonElement[];

    beforeEach(() => {
      buttons = Array.from(el.querySelectorAll('form[role="search"] button'));
    });

    // ...render/style tests unchanged...

    it('should navigate to /auth/login when Login is clicked', async () => {
      buttons[0].click();
      await fixture.whenStable();
      expect(router.url).toBe('/auth/login');
    });

    it('should navigate to /auth/register when Register is clicked', async () => {
      buttons[1].click();
      await fixture.whenStable();
      expect(router.url).toBe('/auth/register');
    });
  });
});
