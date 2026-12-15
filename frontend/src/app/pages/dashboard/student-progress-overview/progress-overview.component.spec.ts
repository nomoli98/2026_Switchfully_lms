import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ProgressAveragesByClassResponse } from '@core/dtos/responses/codelabProgresses/progress-averages-by-class.responses';
import { ProgressAveragesByStudentResponse } from '@core/dtos/responses/codelabProgresses/progress-averages-by-student.responses';
import { ProgressOverviewComponent } from './progress-overview.component';

const student = (
  studentId: number,
  displayName: string,
  percentage: number,
): ProgressAveragesByStudentResponse => ({ studentId, displayName, percentage });

const JAVA: ProgressAveragesByClassResponse = {
  classId: 1,
  className: 'Java 2026-09',
  averagePercentage: 45,
  students: [
    student(1, 'Alice', 0),
    student(2, 'Bob', 50),
    student(3, 'Chloé', 100),
    student(4, 'David', 17),
    student(5, 'Emma', 33),
    student(6, 'Farid', 67),
  ],
};
const DOTNET: ProgressAveragesByClassResponse = {
  classId: 2,
  className: '.NET 2026-10',
  averagePercentage: 6,
  students: [student(7, 'Gaëlle', 6)],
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

  function render(classes: ProgressAveragesByClassResponse[]): void {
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
    expect(cardOf('Alice')?.textContent).toContain('0%');
  });

  it('shows a half-full bar for a student at 50%', () => {
    render([JAVA]);

    expect(barOf('Bob')?.style.width).toBe('50%');
    expect(cardOf('Bob')?.textContent).toContain('50%');
    expect(
      cardOf('Bob')?.querySelector('[role="progressbar"]')?.getAttribute('aria-valuenow'),
    ).toBe('50');
  });

  it('turns the bar green only when every codelab is done', () => {
    render([JAVA]);

    expect(barOf('Chloé')?.classList).toContain('bg-success');
    expect(barOf('Farid')?.classList).not.toContain('bg-success');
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

  it('shows a message when the class has no student', () => {
    render([{ ...DOTNET, students: [] }]);

    expect(cards().length).toBe(0);
    expect(element.textContent).toContain('No student in this class yet.');
  });

  it('keeps the bar between 0% and 100%', () => {
    render([{ ...DOTNET, students: [student(8, 'Hugo', -5), student(9, 'Ines', 120)] }]);

    expect(barOf('Hugo')?.style.width).toBe('0%');
    expect(barOf('Ines')?.style.width).toBe('100%');
  });
});
