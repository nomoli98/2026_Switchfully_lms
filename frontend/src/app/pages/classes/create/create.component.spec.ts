import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { ClassesService } from '@core/services/classes/classes.service';
import { CreateComponent } from './create.component';

describe('Class CreateComponent', () => {
  let component: CreateComponent;
  let fixture: ComponentFixture<CreateComponent>;

  const classesServiceMock = {
    createClass: vi.fn((request: { name: string }) => of({ id: 12, ...request })),
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    vi.spyOn(Router.prototype, 'navigate').mockResolvedValue(true);
    await TestBed.configureTestingModule({
      imports: [CreateComponent],
      providers: [{ provide: ClassesService, useValue: classesServiceMock }],
    }).compileComponents();

    fixture = TestBed.createComponent(CreateComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  afterEach(() => vi.restoreAllMocks());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('opens the detail page of the new class after saving', () => {
    component['create']({ name: 'Java 2027', startDate: '2027-01-04', endDate: '2027-06-30' });

    expect(classesServiceMock.createClass).toHaveBeenCalledOnce();
    expect(Router.prototype.navigate).toHaveBeenCalledExactlyOnceWith(['/classes', 12, 'details']);
  });
});
