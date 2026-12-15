import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '@env/environment';
import { CodelabProgressStatusEnum } from '@core/enums/codelab-progress-status.enum';
import { CodelabProgressResponse } from '@core/dtos/responses/codelabProgresses/codelab-progress.response';
import { ProgressAveragesByClassResponse } from '@core/dtos/responses/codelabProgresses/progress-averages-by-class.responses';
import { StudentProgressOverviewResponse } from '@core/dtos/responses/codelabProgresses/student-progress-overview.response';
import { CodelabProgressesService } from './codelab-progresses.service';

describe('CodelabProgressesService', () => {
  let service: CodelabProgressesService;
  let http: HttpTestingController;

  const progress: CodelabProgressResponse = {
    progressId: 5,
    studentId: 1,
    classId: 10,
    codelabId: 100,
    status: CodelabProgressStatusEnum.BUSY,
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CodelabProgressesService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('GET requests', () => {
    const cases: [
      string,
      () => ReturnType<CodelabProgressesService['getCodelabProgressesByClass']>,
      string,
    ][] = [
      [
        'getCurrentStudentCodelabProgresses',
        () => service.getCurrentStudentCodelabProgresses(),
        '/progress/student/mine',
      ],
      [
        'getCodelabProgressesByStudent',
        () => service.getCodelabProgressesByStudent(1),
        '/progress/student/1',
      ],
      [
        'getCurrentCoachCodelabProgresses',
        () => service.getCurrentCoachCodelabProgresses(),
        '/progress/coach/mine',
      ],
      [
        'getCodelabProgressesByCoach',
        () => service.getCodelabProgressesByCoach(7),
        '/progress/coach/7',
      ],
      [
        'getCodelabProgressesByCodelab',
        () => service.getCodelabProgressesByCodelab(100),
        '/progress/codelab/100',
      ],
      [
        'getCodelabProgressesByClass',
        () => service.getCodelabProgressesByClass(10),
        '/progress/class/10',
      ],
    ];

    it.each(cases)('%s GETs %s and returns the progresses', (_name, call, path) => {
      let result: CodelabProgressResponse[] | undefined;
      call().subscribe((progresses) => (result = progresses));

      const req = http.expectOne(`${environment.BACKEND_URL}${path}`);
      expect(req.request.method).toBe('GET');
      req.flush([progress]);

      expect(result).toEqual([progress]);
    });
  });

  describe('updateCodelabProgressStatus', () => {
    it('PUTs the new status to /progress/{id}/edit and returns the updated progress', () => {
      let result: CodelabProgressResponse | undefined;
      service
        .updateCodelabProgressStatus(5, { statusEnum: CodelabProgressStatusEnum.DONE })
        .subscribe((updated) => (result = updated));

      const req = http.expectOne(`${environment.BACKEND_URL}/progress/5/edit`);
      expect(req.request.method).toBe('PUT');
      expect(req.request.body).toEqual({ statusEnum: 'DONE' });
      const updated = { ...progress, status: CodelabProgressStatusEnum.DONE };
      req.flush(updated);

      expect(result).toEqual(updated);
    });
  });

  describe('averages', () => {
    const classProgress: ProgressAveragesByClassResponse = {
      classId: 10,
      className: 'Java',
      averagePercentage: 50,
      students: [{ studentId: 1, displayName: 'Anna', percentage: 50 }],
    };

    const overview: StudentProgressOverviewResponse = {
      studentId: 1,
      classId: 10,
      done: 1,
      total: 2,
      percentage: 50,
      courses: [{ id: 30, name: 'Backend', done: 1, total: 2, percentage: 50 }],
      modules: [{ id: 20, name: 'Basics', courseId: 30, done: 1, total: 2, percentage: 50 }],
      subModules: [{ id: 1, name: 'Variables', moduleId: 20, done: 1, total: 2, percentage: 50 }],
    };

    it('getProgressAveragesOfMyClasses GETs /progress/average/coach', () => {
      let result: ProgressAveragesByClassResponse[] | undefined;
      service.getProgressAveragesOfMyClasses().subscribe((classes) => (result = classes));

      const req = http.expectOne(`${environment.BACKEND_URL}/progress/average/coach`);
      expect(req.request.method).toBe('GET');
      req.flush([classProgress]);

      expect(result).toEqual([classProgress]);
    });

    it('getProgressAveragesOfClass GETs /progress/average/classes/{classId}', () => {
      let result: ProgressAveragesByClassResponse | undefined;
      service.getProgressAveragesOfClass(10).subscribe((progress) => (result = progress));

      const req = http.expectOne(`${environment.BACKEND_URL}/progress/average/classes/10`);
      expect(req.request.method).toBe('GET');
      req.flush(classProgress);

      expect(result).toEqual(classProgress);
    });

    it('getProgressOverviewOfStudent GETs /progress/average/classes/{classId}/students/{studentId}', () => {
      let result: StudentProgressOverviewResponse | undefined;
      service.getProgressOverviewOfStudent(10, 1).subscribe((progress) => (result = progress));

      const req = http.expectOne(
        `${environment.BACKEND_URL}/progress/average/classes/10/students/1`,
      );
      expect(req.request.method).toBe('GET');
      req.flush(overview);

      expect(result).toEqual(overview);
    });

    it('getMyProgressOverview GETs /progress/average/me', () => {
      let result: StudentProgressOverviewResponse | undefined;
      service.getMyProgressOverview().subscribe((progress) => (result = progress));

      const req = http.expectOne(`${environment.BACKEND_URL}/progress/average/me`);
      expect(req.request.method).toBe('GET');
      req.flush(overview);

      expect(result).toEqual(overview);
    });
  });
});
