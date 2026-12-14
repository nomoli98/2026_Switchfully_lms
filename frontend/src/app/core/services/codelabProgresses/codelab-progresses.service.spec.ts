import { TestBed } from '@angular/core/testing';
import { CodelabProgressesService } from './codelab-progresses.service';

describe('CodelabProgressesService', () => {
  let service: CodelabProgressesService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(CodelabProgressesService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
