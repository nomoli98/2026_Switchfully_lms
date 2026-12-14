import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '@env/environment';
import { CodelabCommentsService } from './codelab-comments.service';

describe('CodelabCommentsService', () => {
  let service: CodelabCommentsService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CodelabCommentsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it("gets the student's own thread", () => {
    service.getMyComments(7).subscribe();

    const req = http.expectOne(`${environment.BACKEND_URL}/codelabs/7/comments/me`);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('posts a student comment as a JSON body', () => {
    service.addMyComment(7, 'I am stuck').subscribe();

    const req = http.expectOne(`${environment.BACKEND_URL}/codelabs/7/comments/me`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ content: 'I am stuck' });
    req.flush({});
  });

  it('gets all threads for a coach', () => {
    service.getCommentsForCoach(7).subscribe();

    const req = http.expectOne(`${environment.BACKEND_URL}/codelabs/7/comments`);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it("posts a coach reply in the student's thread", () => {
    service.replyToStudent(7, 3, 'Try a loop').subscribe();

    const req = http.expectOne(`${environment.BACKEND_URL}/codelabs/7/comments/enrollments/3`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ content: 'Try a loop' });
    req.flush({});
  });
});
