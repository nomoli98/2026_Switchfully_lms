import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { ClassesService } from '@core/services/classes/classes.service';
import { ClassEnrollmentsService } from '@core/services/classEnrollments/class-enrollments.service';
import { StudentProfilesService } from '@core/services/studentProfiles/student-profiles.service';
import { UserService } from '@core/services/user/user.service';
import { AuthService } from '@core/services/auth/auth.service';
import { ProfileComponent } from './profile.component';

describe('ProfileComponent', () => {
  let role: 'student' | 'coach' | 'admin' | null;
  const authMock = {
    isStudent: () => role === 'student',
    isCoach: () => role === 'coach',
    isAdmin: () => role === 'admin',
  };
  const myProfile = {
    id: 1,
    email: 'anna@example.com',
    displayName: 'Anna',
    coach: false,
    currentClass: null,
    pastClasses: [
      {
        classId: 9,
        className: 'Git course',
        startDate: '2025-01-06',
        endDate: '2025-06-27',
        finalAverage: 92,
      },
    ],
  };
  let fixture: ComponentFixture<ProfileComponent>;
  let el: HTMLElement;

  beforeEach(() => (role = null));

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [ProfileComponent],
      providers: [
        provideRouter([{ path: '**', children: [] }]),
        { provide: AuthService, useValue: authMock },
        { provide: StudentProfilesService, useValue: { getMyProfile: () => of(myProfile) } },
        { provide: ClassEnrollmentsService, useValue: { getMyEnrollment: () => of(null) } },
        { provide: ClassesService, useValue: { getAllFutureClasses: () => of([]) } },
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
  };

  it('shows the current user in a read-only form', async () => {
    await create();
    const displayName = el.querySelector<HTMLInputElement>('#displayName')!;

    expect(el.querySelector<HTMLInputElement>('#email')!.value).toBe('anna@example.com');
    expect(displayName.value).toBe('Anna');
    expect(displayName.readOnly).toBe(true);
  });

  it('offers a link to the edit page', async () => {
    await create();
    expect(el.querySelector('a[href="/users/edit"]')).not.toBeNull();
  });

  it('shows the initials and the role of the user', async () => {
    await create();
    expect(el.querySelector('.lms-avatar')!.textContent?.trim()).toBe('A');
    expect(el.querySelector('h1')!.textContent).toContain('Anna');
  });

  it('does not show the class card to someone who is not a student', async () => {
    await create();
    expect(el.querySelector('app-user-class')).toBeNull();
  });

  it('shows a student their class card and their own progress', async () => {
    role = 'student';
    await create();

    expect(el.querySelector('.lms-pill')?.textContent?.trim()).toBe('Student');
    expect(el.querySelector('app-user-class')).not.toBeNull();
    expect(el.querySelector('app-my-progress [data-testid="past-class"]')?.textContent).toContain(
      'Final average 92%',
    );
    // written for the coach, not for the student
    expect(el.textContent).not.toContain('This student is not in a class right now.');
  });

  it('shows no progress to a coach', async () => {
    role = 'coach';
    await create();

    expect(el.querySelector('.lms-pill')?.textContent?.trim()).toBe('Coach');
    expect(el.querySelector('app-my-progress')).toBeNull();
  });
});
