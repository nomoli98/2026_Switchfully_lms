import { ComponentFixture, TestBed } from '@angular/core/testing';
import { OverviewComponent } from './overview.component';

describe('OverviewComponent', () => {
  let fixture: ComponentFixture<OverviewComponent>;
  let component: OverviewComponent;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [OverviewComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(OverviewComponent);
    component = fixture.componentInstance;
    el = fixture.nativeElement;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('renders one select per codelab', () => {
    const selects = el.querySelectorAll('select');
    expect(selects.length).toBe(component.codelabs().length);
  });

  it('labels each codelab with a 1-based number linked to its select', () => {
    const labels = el.querySelectorAll<HTMLLabelElement>('label');
    expect(labels.length).toBe(component.codelabs().length);

    labels.forEach((label, i) => {
      expect(label.textContent?.trim()).toBe(`Codelab ${i + 1}`);
      expect(label.htmlFor).toBe(`codelab-${i}`);
      expect(el.querySelector(`select#codelab-${i}`)).not.toBeNull();
    });
  });

  it('shows "Choose..." as the default selected option in every select', () => {
    el.querySelectorAll<HTMLSelectElement>('select').forEach((select) => {
      const first = select.options[0];
      expect(first.textContent?.trim()).toBe('Choose...');
      expect(first.selected).toBe(true);
    });
  });

  it('lists every status as an option in every select', () => {
    const statuses = component.statuses();

    el.querySelectorAll<HTMLSelectElement>('select').forEach((select) => {
      // +1 for the "Choose..." placeholder
      expect(select.options.length).toBe(statuses.length + 1);

      statuses.forEach((status, i) => {
        const option = select.options[i + 1];
        expect(option.value).toBe(String(status));
        expect(option.textContent?.trim()).toBe(String(status));
      });
    });
  });

  it('has a single Save submit button', () => {
    const buttons = el.querySelectorAll<HTMLButtonElement>('button');
    expect(buttons.length).toBe(1);
    expect(buttons[0].type).toBe('submit');
    expect(buttons[0].textContent?.trim()).toBe('Save');
  });
});
