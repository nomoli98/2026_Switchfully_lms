import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ClassSummaryResponse } from '@core/dtos/responses/classes/class-summary.response';
import { CourseSummaryResponse } from '@core/dtos/responses/courses/course-summary.response';
import { ClassProgressResponse } from '@core/dtos/responses/classes/class-progress.response';
import { DashboardComponent } from './dashboard.component';
import { ClassesService } from '@core/services/classes/classes.service';
import { of } from 'rxjs';

const activeClass: ClassSummaryResponse = {
  id: 1,
  name: 'Java 2026-09',
  startDate: '2026-09-01',
  endDate: '2026-12-18',
  studentCount: 1,
  courseCount: 1,
  coachCount: 1,
  active: true,
};
const pastClass: ClassSummaryResponse = {
  ...activeClass,
  id: 2,
  name: 'Java 2026-03',
  active: false,
};
const activeCourse: CourseSummaryResponse = {
  id: 1,
  name: 'Spring Boot',
  classNames: ['Java 2026-09'],
  moduleCount: 4,
  codelabCount: 22,
  active: true,
};
const pastCourse: CourseSummaryResponse = {
  ...activeCourse,
  id: 2,
  name: 'Java Basics',
  active: false,
};
const progress: ClassProgressResponse[] = [
  { classId: 1, className: 'Java 2026-09', students: [] },
  { classId: 2, className: 'Java 2026-03', students: [] },
];

describe('DashboardComponent', () => {
  let fixture: ComponentFixture<DashboardComponent>;
  let element: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [
        provideRouter([]),
        {
          provide: ClassesService,
          useValue: { getClassesByCoaches: () => of([activeClass, pastClass]) },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(DashboardComponent);
    element = fixture.nativeElement;
    const dashboard = fixture.componentInstance;
    dashboard.courses.set([activeCourse, pastCourse]);
    dashboard.progress.set(progress);
    fixture.detectChanges();
  });

  const text = () => element.textContent ?? '';
  const classOptions = () =>
    Array.from(element.querySelectorAll('app-progress-overview option')).map((o) =>
      o.textContent?.trim(),
    );

  it('shows only the active classes, courses and their students by default', () => {
    expect(element.querySelector('app-class-overview h2')?.textContent).toBe('My active classes');
    expect(text()).toContain('Java 2026-09');
    expect(text()).toContain('Spring Boot');
    expect(text()).not.toContain('Java Basics');
    expect(classOptions()).toEqual(['Java 2026-09']);
  });

  it('shows only the past classes, courses and their students after choosing "Past"', () => {
    element.querySelector<HTMLInputElement>('#dashboard-view-past')!.click();
    fixture.detectChanges();

    expect(element.querySelector('app-class-overview h2')?.textContent).toBe('My past classes');
    expect(text()).toContain('Java Basics');
    expect(text()).not.toContain('Spring Boot');
    expect(classOptions()).toEqual(['Java 2026-03']);
  });

  it('shows the class and course lists in compact (scrollable) mode', () => {
    expect(element.querySelectorAll('ul.overview-list-compact').length).toBe(2);
  });
});
