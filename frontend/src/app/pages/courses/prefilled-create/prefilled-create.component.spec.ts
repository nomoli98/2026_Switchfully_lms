import { ComponentFixture, TestBed } from '@angular/core/testing';
import { PrefilledCreateComponent } from './prefilled-create.component';

describe('PrefilledCreateComponent', () => {
  let component: PrefilledCreateComponent;
  let fixture: ComponentFixture<PrefilledCreateComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PrefilledCreateComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(PrefilledCreateComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
