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

  // CHANGED: new tests
  describe('createLearningModuleInCourse', () => {
    it('creates the module, links it to the course and returns the module', () => {
      let result: unknown;
      service
        .createLearningModuleInCourse({ name: 'Basics' }, 7)
        .subscribe((module) => (result = module));

      const create = http.expectOne(`${environment.BACKEND_URL}/modules`);
      expect(create.request.body).toEqual({ name: 'Basics' });
      create.flush(basics);

      const assign = http.expectOne(`${environment.BACKEND_URL}/course/7/modules`);
      expect(assign.request.body).toEqual({ moduleIds: [basics.id] });
      assign.flush([]);

      expect(result).toEqual(basics);
    });

    it('only creates the module when the course id is 0', () => {
      let result: unknown;
      service
        .createLearningModuleInCourse({ name: 'Basics' }, 0)
        .subscribe((module) => (result = module));

      http.expectOne(`${environment.BACKEND_URL}/modules`).flush(basics);
      http.expectNone((req) => req.url.includes('/course/'));

      expect(result).toEqual(basics);
    });
  });

  describe('getLearningModulesByCourse', () => {
    const summaries = [
      { id: 1, name: 'Basics', subModuleCount: 3, position: 1 },
      { id: 2, name: 'OOP', subModuleCount: 0, position: 2 },
    ];

    it('GETs the modules of the course from /modules/courses/{courseId}', () => {
      let result: unknown;
      service.getLearningModulesByCourse(7).subscribe((modules) => (result = modules));

      const req = http.expectOne(`${environment.BACKEND_URL}/modules/courses/7`);
      expect(req.request.method).toBe('GET');
      req.flush(summaries);

      expect(result).toEqual(summaries);
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service.getLearningModulesByCourse(7).subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/modules/courses/7`)
        .flush(null, { status: 401, statusText: 'Unauthorized' });

      expect(status).toBe(401);
    });
  });

  describe('getAllLearningModules', () => {
    const modules = [
      { id: 1, name: 'Basics' },
      { id: 2, name: 'OOP' },
    ];

    it('GETs every module from /modules', () => {
      let result: unknown;
      service.getAllLearningModules().subscribe((all) => (result = all));

      const req = http.expectOne(`${environment.BACKEND_URL}/modules`);
      expect(req.request.method).toBe('GET');
      req.flush(modules);

      expect(result).toEqual(modules);
    });
  });

  describe('assignModulesToCourse', () => {
    const updatedList = [
      { id: 1, name: 'Basics', subModuleCount: 3, position: 1 },
      { id: 4, name: 'Streams', subModuleCount: 0, position: 2 },
    ];

    it('POSTs the module ids to /course/{courseId}/modules and returns the updated list', () => {
      let result: unknown;
      service.assignModulesToCourse(7, [4]).subscribe((modules) => (result = modules));

      const req = http.expectOne(`${environment.BACKEND_URL}/course/7/modules`);
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual({ moduleIds: [4] });
      req.flush(updatedList);

      expect(result).toEqual(updatedList);
    });

    it('passes a 409 on to the subscriber', () => {
      let status: number | undefined;
      service.assignModulesToCourse(7, [1]).subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/course/7/modules`)
        .flush(null, { status: 409, statusText: 'Conflict' });

      expect(status).toBe(409);
    });
  });

  describe('removeModuleFromCourse', () => {
    it('DELETEs /courses/{courseId}/modules/{moduleId}', () => {
      let completed = false;
      service.removeModuleFromCourse(7, 4).subscribe({ complete: () => (completed = true) });

      const req = http.expectOne(`${environment.BACKEND_URL}/course/7/modules/4`);
      expect(req.request.method).toBe('DELETE');
      req.flush(null, { status: 204, statusText: 'No Content' });

      expect(completed).toBe(true);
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
