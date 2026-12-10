import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Location } from '@angular/common';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { UserService } from '@core/services/user/user.service';
import { StudentProfileComponent } from './student-profile.component';

describe('StudentProfileComponent', () => {
  let fixture: ComponentFixture<StudentProfileComponent>;
  let el: HTMLElement;

  const userSvc = {
    getUserById: vi.fn((id: number) =>
      of({ id, email: 'anna.bauer@lms.be', displayName: 'Anna Bauer' }),
    ),
  };
  const locationMock = { back: vi.fn() };

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [StudentProfileComponent],
      providers: [
        { provide: UserService, useValue: userSvc },
        { provide: Location, useValue: locationMock },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(StudentProfileComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('userId', '4');
    fixture.detectChanges();
    await fixture.whenStable();
  };

  beforeEach(() => vi.clearAllMocks());

  it('loads the user of the route id, converted to a number', async () => {
    await create();

    expect(userSvc.getUserById).toHaveBeenCalledExactlyOnceWith(4);
  });

  it('shows the name, email and initials of the student', async () => {
    await create();

    expect(el.querySelector('h1')?.textContent?.trim()).toBe('Anna Bauer');
    expect(el.textContent).toContain('anna.bauer@lms.be');
    expect(el.querySelector('.lms-avatar')?.textContent?.trim()).toBe('AB');
  });

  it('shows an error when the profile could not be loaded', async () => {
    userSvc.getUserById.mockReturnValueOnce(throwError(() => new Error('404')));
    await create();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('could not be loaded');
    expect(el.querySelector('h1')).toBeNull();
  });

  it('goes back to the previous page', async () => {
    await create();

    (el.querySelector('button') as HTMLButtonElement).click();

    expect(locationMock.back).toHaveBeenCalledOnce();
  });
});
