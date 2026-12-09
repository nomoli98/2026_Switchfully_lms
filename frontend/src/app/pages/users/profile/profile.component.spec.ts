import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { UserService } from '@core/services/user/user.service';
import { AuthService } from '@core/services/auth/auth.service';
import { ProfileComponent } from './profile.component';

describe('ProfileComponent', () => {
  const authMock = { isStudent: () => false, isCoach: () => false, isAdmin: () => false };
  let fixture: ComponentFixture<ProfileComponent>;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ProfileComponent],
      providers: [
        provideRouter([{ path: '**', children: [] }]),
        { provide: AuthService, useValue: authMock },
        {
          provide: UserService,
          useValue: {
            getCurrentUser: () => of({ id: 1, email: 'anna@example.com', displayName: 'Anna' }),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ProfileComponent);
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  it('shows the current user in a read-only form', () => {
    const displayName = el.querySelector<HTMLInputElement>('#displayName')!;

    expect(el.querySelector<HTMLInputElement>('#email')!.value).toBe('anna@example.com');
    expect(displayName.value).toBe('Anna');
    expect(displayName.readOnly).toBe(true);
  });

  it('offers a link to the edit page', () => {
    expect(el.querySelector('a[href="/users/edit"]')).not.toBeNull();
  });

  it('shows the initials and the role of the user', () => {
    expect(el.querySelector('.lms-avatar')!.textContent?.trim()).toBe('A');
    expect(el.querySelector('h1')!.textContent).toContain('Anna');
  });

  it('does not show the class card to someone who is not a student', () => {
    expect(el.querySelector('app-user-class')).toBeNull();
  });
});
