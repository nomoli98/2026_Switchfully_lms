import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { ClassesService } from '@core/services/classes/classes.service';
import { CoursesService } from '@core/services/courses/courses.service';
import { PrefilledCreateComponent } from './prefilled-create.component';

describe('PrefilledCreateComponent', () => {
  let component: PrefilledCreateComponent;
  let fixture: ComponentFixture<PrefilledCreateComponent>;

  const classesServiceMock = {
    getClassesByCoaches: vi.fn(() => of([{ id: 3, name: 'Java 2026' }])),
  };

  const coursesServiceMock = {
    createCourse: vi.fn((request: { name: string }) => of({ id: 8, ...request })),
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    vi.spyOn(Router.prototype, 'navigate').mockResolvedValue(true);
    await TestBed.configureTestingModule({
      imports: [PrefilledCreateComponent],
      providers: [
        { provide: ClassesService, useValue: classesServiceMock },
        { provide: CoursesService, useValue: coursesServiceMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(PrefilledCreateComponent);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('classId', '3');
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('finds the class of the route id among the classes of the coach', () => {
    expect(classesServiceMock.getClassesByCoaches).toHaveBeenCalled();
    expect(component.schoolClass.value()).toEqual({ id: 3, name: 'Java 2026' });
  });

  it('opens the detail page of the new course after saving', () => {
    component['create']({ name: 'Docker', classId: 3 });

    expect(coursesServiceMock.createCourse).toHaveBeenCalledExactlyOnceWith({
      name: 'Docker',
      classId: 3,
    });
    expect(Router.prototype.navigate).toHaveBeenCalledExactlyOnceWith(['/courses', 8, 'details']);
  });
});
