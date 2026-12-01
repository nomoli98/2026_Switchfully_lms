import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { DisplayComponent } from './display.component';
import { FormComponent } from '../form/form.component';

describe('DisplayComponent', () => {
  let fixture: ComponentFixture<DisplayComponent>;
  let component: DisplayComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DisplayComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(DisplayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  const formDebug = () => fixture.debugElement.query(By.directive(FormComponent));

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('renders the app-form component', () => {
    expect(formDebug()).not.toBeNull();
  });

  it('passes editableForm down to the form', () => {
    const form = formDebug().componentInstance as FormComponent;
    expect(form.editable()).toBe(component.editableForm());
  });

  it('shows the form read-only', () => {
    expect(component.editableForm()).toBe(false);

    const controls = formDebug().nativeElement.querySelectorAll('input, select');
    expect(controls.length).toBeGreaterThan(0);
    controls.forEach((c: HTMLInputElement) => expect(c.disabled).toBe(true));
  });
});
