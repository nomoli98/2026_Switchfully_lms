import { TestBed } from '@angular/core/testing';
import { ClassEnrollmentsService } from './class-enrollments.service';

describe('ClassEnrollmentsService', () => {
  let service: ClassEnrollmentsService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ClassEnrollmentsService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
