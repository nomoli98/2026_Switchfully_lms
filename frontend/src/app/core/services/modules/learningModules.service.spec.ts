import { TestBed } from '@angular/core/testing';
import { LearningModulesService } from './learningModulesService';

describe('ModulesService', () => {
  let service: LearningModulesService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(LearningModulesService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
