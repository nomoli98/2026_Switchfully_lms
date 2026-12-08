import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '@env/environment';
import { LearningModulesService } from './learningModulesService';

describe('LearningModulesService', () => {
  let service: LearningModulesService;
  let http: HttpTestingController;

  const basics = { id: 5, name: 'Basics' };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(LearningModulesService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('createLearningModule', () => {
    it('POSTs the request to /modules and returns the created module', () => {
      let result: unknown;
      service.createLearningModule({ name: 'Basics' }).subscribe((module) => (result = module));

      const req = http.expectOne(`${environment.BACKEND_URL}/modules`);
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual({ name: 'Basics' });
      req.flush(basics);

      expect(result).toEqual(basics);
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service
        .createLearningModule({ name: 'Basics' })
        .subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/modules`)
        .flush(null, { status: 403, statusText: 'Forbidden' });

      expect(status).toBe(403);
    });
  });

  describe('getLearningModulesByCourse', () => {
    const summaries = [
      { id: 1, name: 'Basics', subModuleCount: 3, position: 1 },
      { id: 2, name: 'OOP', subModuleCount: 0, position: 2 },
    ];

    // NOTE: this pins the URL the service uses today. The backend serves this list at
    // /modules/modules/{courseId}; /courses/{id} returns a single course. Update this
    // expectation together with the service once the two are aligned.
    it('GETs the modules of the course', () => {
      let result: unknown;
      service.getLearningModulesByCourse(7).subscribe((modules) => (result = modules));

      const req = http.expectOne(`${environment.BACKEND_URL}/courses/7`);
      expect(req.request.method).toBe('GET');
      req.flush(summaries);

      expect(result).toEqual(summaries);
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service.getLearningModulesByCourse(7).subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/courses/7`)
        .flush(null, { status: 401, statusText: 'Unauthorized' });

      expect(status).toBe(401);
    });
  });

  describe('getCurrentLearningModule', () => {
    it('GETs the module by its id', () => {
      let result: unknown;
      service.getCurrentLearningModule(5).subscribe((module) => (result = module));

      const req = http.expectOne(`${environment.BACKEND_URL}/modules/5`);
      expect(req.request.method).toBe('GET');
      req.flush(basics);

      expect(result).toEqual(basics);
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service.getCurrentLearningModule(404).subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/modules/404`)
        .flush(null, { status: 404, statusText: 'Not Found' });

      expect(status).toBe(404);
    });
  });

  describe('getLearningModules', () => {
    it('GETs all modules from /modules', () => {
      const modules = [basics, { id: 6, name: 'OOP' }];
      let result: unknown;
      service.getLearningModules().subscribe((response) => (result = response));

      const req = http.expectOne(`${environment.BACKEND_URL}/modules`);
      expect(req.request.method).toBe('GET');
      req.flush(modules);

      expect(result).toEqual(modules);
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service.getLearningModules().subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/modules`)
        .flush(null, { status: 403, statusText: 'Forbidden' });

      expect(status).toBe(403);
    });
  });

  describe('updateLearningModuleName', () => {
    it('PUTs the new name to the module and returns the updated module', () => {
      let result: unknown;
      service
        .updateLearningModuleName(5, { name: 'Advanced' })
        .subscribe((module) => (result = module));

      const req = http.expectOne(`${environment.BACKEND_URL}/modules/5`);
      expect(req.request.method).toBe('PUT');
      expect(req.request.body).toEqual({ name: 'Advanced' });
      req.flush({ id: 5, name: 'Advanced' });

      expect(result).toEqual({ id: 5, name: 'Advanced' });
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service
        .updateLearningModuleName(5, { name: '' })
        .subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/modules/5`)
        .flush(null, { status: 400, statusText: 'Bad Request' });

      expect(status).toBe(400);
    });
  });
});
