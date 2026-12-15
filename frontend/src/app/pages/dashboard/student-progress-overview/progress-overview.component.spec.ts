import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import {
  ClassProgressResponse,
  StudentProgressResponse,
} from '@core/dtos/responses/classes/class-progress.response';
import { ProgressOverviewComponent } from './progress-overview.component';

const student = (studentId: number, displayName: string, doneCount: number, totalCount = 6) =>
  ({ studentId, displayName, doneCount, totalCount }) as StudentProgressResponse;

const JAVA: ClassProgressResponse = {
  classId: 1,
  className: 'Java 2026-09',
  students: [
    student(1, 'Alice', 0),
    student(2, 'Bob', 3),
    student(3, 'Chloé', 6),
    student(4, 'David', 1),
    student(5, 'Emma', 2),
    student(6, 'Farid', 4),
  ],
};
const DOTNET: ClassProgressResponse = {
  classId: 2,
  className: '.NET 2026-10',
  students: [student(7, 'Gaëlle', 1, 18)],
};

describe('ProgressOverviewComponent', () => {
  let fixture: ComponentFixture<ProgressOverviewComponent>;
  let element: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ProgressOverviewComponent],
      providers: [provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(ProgressOverviewComponent);
    element = fixture.nativeElement;
  });

  function render(classes: ClassProgressResponse[]): void {
    fixture.componentRef.setInput('classes', classes);
    fixture.detectChanges();
  }

  const cards = () => element.querySelectorAll('[data-testid="student-card"]');
  const cardOf = (name: string) =>
    Array.from(cards()).find((card) => card.textContent?.includes(name));
  const barOf = (name: string) => cardOf(name)?.querySelector<HTMLElement>('.progress-bar');

  it('lists the classes in the drop-down and selects the first one', () => {
    render([JAVA, DOTNET]);

    const select = element.querySelector('select')!;
    const options = Array.from(select.options).map((option) => option.textContent?.trim());
    expect(options).toEqual(['Java 2026-09', '.NET 2026-10']);
    expect(select.value).toBe('1');
  });

  it('shows one card per student of the selected class', () => {
    render([JAVA, DOTNET]);

    expect(cards().length).toBe(6);
  });

  it('links every student to their profile', () => {
    render([JAVA]);

    expect(cardOf('Bob')?.querySelector('a')?.getAttribute('href')).toBe('/users/2/profile');
  });

  it('shows an empty bar for a student with no codelab done', () => {
    render([JAVA]);

    expect(barOf('Alice')?.style.width).toBe('0%');
    expect(cardOf('Alice')?.textContent).toContain('0/6');
  });

  it('shows a half-full bar for a student with 3 of 6 codelabs done', () => {
    render([JAVA]);

    expect(barOf('Bob')?.style.width).toBe('50%');
    expect(cardOf('Bob')?.textContent).toContain('3/6');
  });

  it('shows the students of the class chosen in the drop-down', () => {
    render([JAVA, DOTNET]);

    const select = element.querySelector('select')!;
    select.value = '2';
    select.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    expect(cards().length).toBe(1);
    expect(cards()[0].textContent).toContain('Gaëlle');
  });

  it('goes back to the first class when the chosen class is no longer in the list', () => {
    render([JAVA, DOTNET]);
    const select = element.querySelector('select')!;
    select.value = '2';
    select.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    render([JAVA]);

    expect(cards().length).toBe(6);
  });

  it('shows a message when there is no class', () => {
    render([]);

    expect(element.querySelector('select')).toBeNull();
    expect(element.textContent).toContain('No student to show yet.');
  });

  it('never divides by zero when a class has no codelab', () => {
    render([{ ...DOTNET, students: [student(8, 'Hugo', 0, 0)] }]);

    expect(barOf('Hugo')?.style.width).toBe('0%');
  });
});
