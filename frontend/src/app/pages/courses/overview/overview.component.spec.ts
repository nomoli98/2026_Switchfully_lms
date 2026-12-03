import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { CourseSummaryResponse } from '@core/dtos/responses/courses/course-summary.response';
import { CourseOverviewComponent } from './overview.component';

const JAVA_FUNDAMENTALS: CourseSummaryResponse = {
  id: 1,
  name: 'Java Fundamentals',
  classNames: ['Java 2026-09', 'Java 2026-11'],
  moduleCount: 5,
  codelabCount: 28,
  active: true,
};
const SPRING_BOOT: CourseSummaryResponse = { ...JAVA_FUNDAMENTALS, id: 2, name: 'Spring Boot' };

describe('CourseOverviewComponent', () => {
  let fixture: ComponentFixture<CourseOverviewComponent>;
  let element: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CourseOverviewComponent],
      providers: [provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(CourseOverviewComponent);
    element = fixture.nativeElement;
  });

  function render(inputs: Record<string, unknown>): void {
    for (const [name, value] of Object.entries(inputs)) {
      fixture.componentRef.setInput(name, value);
    }
    fixture.detectChanges();
  }

  it('shows one card per course with its name, classes and counts', () => {
    render({ courses: [JAVA_FUNDAMENTALS, SPRING_BOOT] });

    const cards = element.querySelectorAll('[data-testid="course-card"]');
    expect(cards.length).toBe(2);
    expect(cards[0].textContent).toContain('Java Fundamentals');
    expect(cards[0].textContent).toContain('Java 2026-09, Java 2026-11');
    expect(cards[0].textContent).toContain('Modules: 5 · Codelabs: 28');
  });

  it('shows the Read-only badge only on courses that are no longer active', () => {
    render({ courses: [JAVA_FUNDAMENTALS, { ...SPRING_BOOT, active: false }] });

    const cards = element.querySelectorAll('[data-testid="course-card"]');
    expect(cards[0].textContent).not.toContain('Read-only');
    expect(cards[1].textContent).toContain('Read-only');
  });

  it('links the "+ Create course" button to the create course page', () => {
    render({ courses: [] });

    const button = element.querySelector<HTMLAnchorElement>('[data-testid="create-course"]');
    expect(button?.getAttribute('href')).toBe('/course/new');
  });

  it('shows the empty message when there is no course', () => {
    render({ courses: [], emptyMessage: 'No past course.' });

    expect(element.querySelector('[data-testid="course-card"]')).toBeNull();
    expect(element.textContent).toContain('No past course.');
  });

  it('makes the list scrollable only in compact mode', () => {
    render({ courses: [JAVA_FUNDAMENTALS] });
    const list = () => element.querySelector('ul');
    expect(list()?.classList).not.toContain('overview-list-compact');

    render({ compact: true });
    expect(list()?.classList).toContain('overview-list-compact');
  });
});
