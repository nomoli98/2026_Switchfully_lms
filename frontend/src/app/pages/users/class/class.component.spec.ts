import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { ClassEnrollmentsService } from '@core/services/classEnrollments/class-enrollments.service';
import { ClassesService } from '@core/services/classes/classes.service';
import { ClassEnrollmentResponse } from '@core/dtos/responses/classEnrollments/class-enrollment.response';
import { ClassResponse } from '@core/dtos/responses/classes/class.response';
import { ClassComponent } from './class.component';

const java: ClassResponse = {
  id: 10,
  name: 'Java Spring 2027',
  startDate: '2027-01-12',
  endDate: '2027-06-30',
  coaches: [],
  courses: [],
};
const dotnet: ClassResponse = {
  ...java,
  id: 11,
  name: '.NET Spring 2027',
  startDate: '2027-02-02',
};

const enrollmentIn = (schoolClass: ClassResponse): ClassEnrollmentResponse => ({
  id: 1,
  studentId: 1,
  schoolClass,
  joinedAt: '2026-12-09',
  leftAt: null,
});

describe('ClassComponent', () => {
  let fixture: ComponentFixture<ClassComponent>;
  let el: HTMLElement;
  let enrollmentsMock: {
    getMyEnrollment: ReturnType<typeof vi.fn>;
    createClassEnrollment: ReturnType<typeof vi.fn>;
  };

  async function setUp(
    editable: boolean,
    current: Observable<ClassEnrollmentResponse | null>,
    future: ClassResponse[] = [java, dotnet],
  ) {
    enrollmentsMock = {
      getMyEnrollment: vi.fn(() => current),
      createClassEnrollment: vi.fn((classId: number) =>
        of(enrollmentIn([java, dotnet].find((c) => c.id === classId)!)),
      ),
    };
    await TestBed.configureTestingModule({
      imports: [ClassComponent],
      providers: [
        provideRouter([{ path: '**', children: [] }]),
        { provide: ClassEnrollmentsService, useValue: enrollmentsMock },
        { provide: ClassesService, useValue: { getAllFutureClasses: () => of(future) } },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(ClassComponent);
    fixture.componentRef.setInput('editable', editable);
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  }

  const select = () => el.querySelector<HTMLSelectElement>('#classId');
  const options = () => Array.from(select()!.options).filter((o) => !o.disabled);

  async function choose(classId: number) {
    select()!.value = String(classId);
    select()!.dispatchEvent(new Event('input'));
    select()!.dispatchEvent(new Event('change'));
    await fixture.whenStable();
  }

  async function clickJoin() {
    el.querySelector<HTMLButtonElement>('button[type="submit"]')!.click();
    await fixture.whenStable();
  }

  describe('on the profile page', () => {
    it('links to the change class page', async () => {
      await setUp(false, of(enrollmentIn(java)));
      expect(el.querySelector('a[href="/users/class"]')!.textContent).toContain('Change class');
    });

    it('shows the coaches of the class', async () => {
      await setUp(
        false,
        of(
          enrollmentIn({
            ...java,
            coaches: [{ id: 5, email: 'tom@example.com', displayName: 'Tom' }],
          }),
        ),
      );
      expect(el.textContent).toContain('Coach: Tom');
    });

    it('shows the class of the student', async () => {
      await setUp(false, of(enrollmentIn(java)));
      expect(el.querySelector('[data-testid="current-class"]')!.textContent).toContain(
        'Java Spring 2027',
      );
      expect(select()).toBeNull();
    });

    it('invites a student without class to choose one', async () => {
      await setUp(false, of(null));
      expect(el.querySelector('[data-testid="no-class"]')).not.toBeNull();
      expect(el.querySelector('a[href="/users/class"]')).not.toBeNull();
    });
  });

  describe('on the edit page', () => {
    it('lists the upcoming classes', async () => {
      await setUp(true, of(null));
      expect(options().map((o) => o.textContent)).toEqual([
        expect.stringContaining('Java Spring 2027'),
        expect.stringContaining('.NET Spring 2027'),
      ]);
    });

    it('does not offer the class the student is already in', async () => {
      await setUp(true, of(enrollmentIn(java)));
      expect(options().map((o) => o.value)).toEqual(['11']);
    });

    it('joins the chosen class and shows it as the current class', async () => {
      await setUp(true, of(null));
      await choose(11);
      await clickJoin();
      expect(enrollmentsMock.createClassEnrollment).toHaveBeenCalledWith(11);
      expect(el.querySelector('[data-testid="current-class"]')!.textContent).toContain(
        '.NET Spring 2027',
      );
    });

    it('does not join and shows an error when no class is selected', async () => {
      await setUp(true, of(null));
      await clickJoin();
      expect(enrollmentsMock.createClassEnrollment).not.toHaveBeenCalled();
      expect(el.textContent).toContain('Select a class first.');
    });

    it('shows an error when joining fails', async () => {
      await setUp(true, of(null));
      enrollmentsMock.createClassEnrollment.mockReturnValue(throwError(() => new Error('409')));
      await choose(10);
      await clickJoin();
      expect(el.querySelector('[role="alert"]')!.textContent).toContain(
        'Could not join this class',
      );
    });

    it('says so when there are no upcoming classes', async () => {
      await setUp(true, of(null), []);
      expect(el.textContent).toContain('There are no upcoming classes to join right now.');
    });
  });
});
