import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Observable, of } from 'rxjs';
import { CourseSummaryResponse } from '@core/dtos/responses/courses/course-summary.response';
import { CoursesService } from '@core/services/courses/courses.service';
import { ListingComponent } from './listing.component';

const springBoot: CourseSummaryResponse = {
  id: 1,
  name: 'Spring Boot',
  moduleCount: 4,
};
const javaBasics: CourseSummaryResponse = {
  ...springBoot,
  id: 2,
  name: 'Java Basics',
  moduleCount: 6,
};

describe('ListingComponent', () => {
  let fixture: ComponentFixture<ListingComponent>;
  let element: HTMLElement;
  let requestedClassIds: number[];
  let coursesByClass: Record<number, CourseSummaryResponse[]>;

  beforeEach(async () => {
    requestedClassIds = [];
    coursesByClass = { 7: [springBoot, javaBasics], 8: [javaBasics], 9: [] };

    await TestBed.configureTestingModule({
      imports: [ListingComponent],
      providers: [
        {
          provide: CoursesService,
          useValue: {
            getCoursesByClass: (classId: number): Observable<CourseSummaryResponse[]> => {
              requestedClassIds.push(classId);
              return of(coursesByClass[classId] ?? []);
            },
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ListingComponent);
    element = fixture.nativeElement;
  });

  const render = async (classId: number) => {
    fixture.componentRef.setInput('classId', classId);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  };
  const cards = () => Array.from(element.querySelectorAll('[data-testid="course-card"]'));
  const cardTitles = () => cards().map((c) => c.querySelector('h3')?.textContent?.trim());

  it('loads the courses of the given class', async () => {
    await render(7);

    expect(requestedClassIds).toEqual([7]);
  });

  it('shows one card per course with its name and module count', async () => {
    await render(7);

    expect(cardTitles()).toEqual(['Spring Boot', 'Java Basics']);
    expect(cards()[0].textContent).toContain('Modules: 4');
    expect(cards()[1].textContent).toContain('Modules: 6');
    expect(element.textContent).not.toContain('No courses found.');
  });

  it('shows "No courses found." when the class has no course', async () => {
    await render(9);

    expect(cards().length).toBe(0);
    expect(element.textContent).toContain('No courses found.');
  });

  it('reloads the courses when the class changes', async () => {
    await render(7);
    await render(8);

    expect(requestedClassIds).toEqual([7, 8]);
    expect(cardTitles()).toEqual(['Java Basics']);
  });
});
