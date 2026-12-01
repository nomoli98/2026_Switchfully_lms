import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { EditComponent } from './edit.component';
import { FormComponent } from '../form/form.component';

describe('EditComponent', () => {
  let fixture: ComponentFixture<EditComponent>;
  let component: EditComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EditComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(EditComponent);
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

  it('shows the form as editable', () => {
    expect(component.editableForm()).toBe(true);

    const controls = formDebug().nativeElement.querySelectorAll('input, select');
    expect(controls.length).toBeGreaterThan(0);
    controls.forEach((c: HTMLInputElement) => expect(c.disabled).toBe(false));
  });
});
