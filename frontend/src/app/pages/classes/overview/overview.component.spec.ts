import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ClassSummaryResponse } from '@core/dtos/responses/classes/class-summary.response';
import { ClassOverviewComponent } from './overview.component';
import {StatusEnum} from '@core/enums/status.enum';

const JAVA: ClassSummaryResponse = {
  id: 1,
  name: 'Java 2026-09',
  startDate: '2026-09-01',
  endDate: '2026-12-18',
  studentCount: 14,
  courseCount: 2,
  coachCount: 2,
  status: StatusEnum.ACTIVE
};
const DOTNET: ClassSummaryResponse = { ...JAVA, id: 2, name: '.NET 2026-10' };

describe('ClassOverviewComponent', () => {
  let fixture: ComponentFixture<ClassOverviewComponent>;
  let element: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ClassOverviewComponent],
      providers: [provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(ClassOverviewComponent);
    element = fixture.nativeElement;
  });

  function render(inputs: Record<string, unknown>): void {
    for (const [name, value] of Object.entries(inputs)) {
      fixture.componentRef.setInput(name, value);
    }
    fixture.detectChanges();
  }

  it('shows one card per class with its name, dates and counts', () => {
    render({ classes: [JAVA, DOTNET] });

    const cards = element.querySelectorAll('[data-testid="class-card"]');
    expect(cards.length).toBe(2);
    expect(cards[0].textContent).toContain('Java 2026-09');
    expect(cards[0].textContent).toContain('01/09/2026 → 18/12/2026');
    expect(cards[0].textContent).toContain('Students: 14 · Courses: 2 · Coaches: 2');
  });

  it('links "Open class overview" to the details page of that class', () => {
    render({ classes: [JAVA] });

    const link = element.querySelector<HTMLAnchorElement>('[data-testid="class-card"] a');
    expect(link?.textContent?.trim()).toBe('Open class overview');
    expect(link?.getAttribute('href')).toBe('/class/details/1');
  });

  it('links the "+ Create class" button to the create class page', () => {
    render({ classes: [] });

    const button = element.querySelector<HTMLAnchorElement>('[data-testid="create-class"]');
    expect(button?.getAttribute('href')).toBe('/class/new');
  });

  it('shows the heading it receives', () => {
    render({ classes: [], heading: 'My past classes' });

    expect(element.querySelector('h2')?.textContent).toBe('My past classes');
  });

  it('shows the empty message when there is no class', () => {
    render({ classes: [], emptyMessage: 'No past class.' });

    expect(element.querySelector('[data-testid="class-card"]')).toBeNull();
    expect(element.textContent).toContain('No past class.');
  });

  it('makes the list scrollable only in compact mode', () => {
    render({ classes: [JAVA] });
    const list = () => element.querySelector('ul');
    expect(list()?.classList).not.toContain('overview-list-compact');

    render({ compact: true });
    expect(list()?.classList).toContain('overview-list-compact');
  });
});
