import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ClassSummaryResponse } from '@core/dtos/responses/classes/class-summary.response';
import { ClassProgressResponse } from '@core/dtos/responses/classes/class-progress.response';
import { StatusEnum } from '@core/enums/status.enum';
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
  status: StatusEnum.ACTIVE,
};
const pastClass: ClassSummaryResponse = {
  ...activeClass,
  id: 2,
  name: 'Java 2026-03',
  startDate: '2026-03-01',
  endDate: '2026-06-30',
  status: StatusEnum.PAST,
};
const futureClass: ClassSummaryResponse = {
  ...activeClass,
  id: 3,
  name: 'Java 2027-02',
  startDate: '2027-02-01',
  endDate: '2027-06-30',
  status: StatusEnum.FUTURE,
};
const progress: ClassProgressResponse[] = [
  { classId: 1, className: 'Java 2026-09', students: [] },
  { classId: 2, className: 'Java 2026-03', students: [] },
  { classId: 3, className: 'Java 2027-02', students: [] },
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
          useValue: { getClassesByCoaches: () => of([activeClass, pastClass, futureClass]) },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(DashboardComponent);
    element = fixture.nativeElement;
    fixture.componentInstance.progress.set(progress);
    fixture.detectChanges();
  });

  const text = () => element.textContent ?? '';
  const classHeading = () => element.querySelector('app-class-overview h2')?.textContent?.trim();
  const classOptions = () =>
    Array.from(element.querySelectorAll('app-student-progress-overview option')).map((o) =>
      o.textContent?.trim(),
    );
  const choose = (view: 'past' | 'active' | 'future') => {
    element.querySelector<HTMLInputElement>(`#dashboard-view-${view}`)!.click();
    fixture.detectChanges();
  };

  it('shows only the active classes and their students by default', () => {
    expect(classHeading()).toBe('My active classes');
    expect(text()).toContain('Current classes.');
    expect(text()).toContain('Java 2026-09');
    expect(text()).not.toContain('Java 2026-03');
    expect(text()).not.toContain('Java 2027-02');
    expect(classOptions()).toEqual(['Java 2026-09']);
  });

  it('shows only the past classes and their students after choosing "Past"', () => {
    choose('past');

    expect(classHeading()).toBe('My previous classes');
    expect(text()).toContain('Class archive.');
    expect(text()).toContain('Java 2026-03');
    expect(classOptions()).toEqual(['Java 2026-03']);
  });

  it('shows only the future classes and their students after choosing "Future"', () => {
    choose('future');

    expect(classHeading()).toBe('My upcoming classes');
    expect(text()).toContain('Incoming classes.');
    expect(text()).toContain('Java 2027-02');
    expect(classOptions()).toEqual(['Java 2027-02']);
  });

  it('goes back to the active classes after choosing "Active" again', () => {
    choose('future');
    choose('active');

    expect(classHeading()).toBe('My active classes');
    expect(text()).toContain('Current classes.');
    expect(classOptions()).toEqual(['Java 2026-09']);
  });

  it('shows the general "+ Create" menu', () => {
    expect(element.querySelector('app-create-menu')).not.toBeNull();
  });

  it('no longer shows a courses tile', () => {
    expect(element.querySelector('app-course-overview')).toBeNull();
  });

  it('shows the class list in compact (scrollable) mode', () => {
    expect(element.querySelectorAll('app-class-overview ul.overview-list-compact').length).toBe(1);
  });
});
