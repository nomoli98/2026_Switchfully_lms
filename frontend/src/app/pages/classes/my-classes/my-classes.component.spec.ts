import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { ClassesService } from '@core/services/classes/classes.service';
import { ClassSummaryResponse } from '@core/dtos/responses/classes/class-summary.response';
import { StatusEnum } from '@core/enums/status.enum';
import { MyClassesComponent } from './my-classes.component';

const summary = (
  id: number,
  name: string,
  status: StatusEnum,
  startDate = '2026-01-05',
): ClassSummaryResponse => ({
  id,
  name,
  startDate,
  endDate: '2026-06-30',
  studentCount: 12,
  courseCount: 3,
  coachCount: 2,
  status,
});

describe('MyClassesComponent', () => {
  let fixture: ComponentFixture<MyClassesComponent>;
  let el: HTMLElement;

  async function setUp(classes: Observable<ClassSummaryResponse[]>, waitForData = true) {
    await TestBed.configureTestingModule({
      imports: [MyClassesComponent],
      providers: [
        provideRouter([]),
        { provide: ClassesService, useValue: { getMyEnrolledClasses: () => classes } },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(MyClassesComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
    if (waitForData) {
      await fixture.whenStable();
      fixture.detectChanges();
    }
  }

  const namesIn = (section: string) =>
    Array.from(el.querySelectorAll(`[data-testid="${section}"] [data-testid="class-card"] h3`)).map(
      (h) => h.textContent?.trim(),
    );

  it('shows a loading message while the classes are loading', async () => {
    await setUp(new Observable<ClassSummaryResponse[]>(), false);

    expect(el.querySelector('[aria-busy="true"]')).not.toBeNull();
  });

  it('splits the classes into active, upcoming and previous', async () => {
    await setUp(
      of([
        summary(1, 'Java 2025', StatusEnum.PAST),
        summary(2, 'Angular 2026', StatusEnum.ACTIVE),
        summary(3, 'Spring 2027', StatusEnum.FUTURE),
      ]),
    );

    expect(namesIn('active-classes')).toEqual(['Angular 2026']);
    expect(namesIn('upcoming-classes')).toEqual(['Spring 2027']);
    expect(namesIn('previous-classes')).toEqual(['Java 2025']);
  });

  it('shows the most recent previous class first', async () => {
    await setUp(
      of([
        summary(1, 'Java 2024', StatusEnum.PAST, '2024-01-01'),
        summary(2, 'Java 2025', StatusEnum.PAST, '2025-01-01'),
      ]),
    );

    expect(namesIn('previous-classes')).toEqual(['Java 2025', 'Java 2024']);
  });

  it('links every class to its class page', async () => {
    await setUp(of([summary(7, 'Angular 2026', StatusEnum.ACTIVE)]));

    expect(el.querySelector('[data-testid="active-classes"] a')?.getAttribute('href')).toBe(
      '/classes/7/details',
    );
  });

  it('says so when a group is empty', async () => {
    await setUp(of([summary(2, 'Angular 2026', StatusEnum.ACTIVE)]));

    expect(el.querySelector('[data-testid="upcoming-classes"]')?.textContent).toContain(
      'No upcoming class.',
    );
    expect(el.querySelector('[data-testid="previous-classes"]')?.textContent).toContain(
      'No previous class.',
    );
  });

  it('invites a student without classes to choose one', async () => {
    await setUp(of([]));

    expect(el.querySelector('[data-testid="no-classes"]')).not.toBeNull();
    expect(el.querySelector('a[href="/users/class"]')).not.toBeNull();
  });

  it('shows an error when loading fails', async () => {
    await setUp(throwError(() => new Error('boom')));

    expect(el.querySelector('.alert-danger')).not.toBeNull();
  });
});
