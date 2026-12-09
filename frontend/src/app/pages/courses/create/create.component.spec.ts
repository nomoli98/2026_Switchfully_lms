import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { ClassesService } from '@core/services/classes/classes.service';
import { CoursesService } from '@core/services/courses/courses.service';
import { CreateComponent } from './create.component';

describe('Course CreateComponent', () => {
  let component: CreateComponent;
  let fixture: ComponentFixture<CreateComponent>;

  const coursesServiceMock = {
    createCourse: vi.fn((request: { name: string }) => of({ id: 8, ...request })),
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    vi.spyOn(Router.prototype, 'navigate').mockResolvedValue(true);
    await TestBed.configureTestingModule({
      imports: [CreateComponent],
      providers: [
        { provide: ClassesService, useValue: { getClassesByCoaches: () => of([]) } },
        { provide: CoursesService, useValue: coursesServiceMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(CreateComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  afterEach(() => vi.restoreAllMocks());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('opens the detail page of the new course after saving', () => {
    component['create']({ name: 'Docker', classId: null });

    expect(coursesServiceMock.createCourse).toHaveBeenCalledExactlyOnceWith({
      name: 'Docker',
      classId: null,
    });
    expect(Router.prototype.navigate).toHaveBeenCalledExactlyOnceWith(['/courses', 8, 'details']);
  });
});
