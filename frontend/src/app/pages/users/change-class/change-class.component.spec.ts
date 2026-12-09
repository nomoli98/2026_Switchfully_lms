import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { ClassEnrollmentsService } from '@core/services/classEnrollments/class-enrollments.service';
import { ClassesService } from '@core/services/classes/classes.service';
import { ChangeClassComponent } from './change-class.component';

describe('ChangeClassComponent', () => {
  let fixture: ComponentFixture<ChangeClassComponent>;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ChangeClassComponent],
      providers: [
        provideRouter([{ path: '**', children: [] }]),
        { provide: ClassEnrollmentsService, useValue: { getMyEnrollment: () => of(null) } },
        { provide: ClassesService, useValue: { getAllFutureClasses: () => of([]) } },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(ChangeClassComponent);
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  it('shows the class picker', () => {
    expect(el.querySelector('h1')!.textContent).toContain('Change class');
    expect(el.querySelector('#classId')).not.toBeNull();
  });

  it('links back to the profile', () => {
    expect(el.querySelector('a[href="/profile"]')).not.toBeNull();
  });
});
