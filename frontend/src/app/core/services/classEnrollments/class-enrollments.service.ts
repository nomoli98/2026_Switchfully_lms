import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '@env/environment';
import { ClassEnrollmentResponse } from '@core/dtos/responses/classEnrollments/class-enrollment.response';
import { CreateClassEnrollmentRequest } from '@core/dtos/requests/classEnrollments/create-class-enrollment.request';

@Service()
export class ClassEnrollmentsService {
  private readonly _http = inject(HttpClient);

  /** The class the student is in now, or null (HTTP 204) when they have not joined one yet. */
  public getMyEnrollment(): Observable<ClassEnrollmentResponse | null> {
    return this._http.get<ClassEnrollmentResponse | null>(
      `${environment.BACKEND_URL}/class-enrollments/me`,
    );
  }

  public createClassEnrollment(classId: number): Observable<ClassEnrollmentResponse> {
    const request: CreateClassEnrollmentRequest = { classId };
    return this._http.post<ClassEnrollmentResponse>(
      `${environment.BACKEND_URL}/class-enrollments`,
      request,
    );
  }
}
