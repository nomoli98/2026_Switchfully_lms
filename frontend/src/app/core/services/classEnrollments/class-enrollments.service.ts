import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '@env/environment';
import { ClassEnrollmentResponse } from '@core/dtos/responses/classEnrollments/class-enrollment.response';

@Service()
export class ClassEnrollmentsService {
  private readonly _http = inject(HttpClient);

  public createClassEnrollment(classId: number): Observable<ClassEnrollmentResponse> {
    return this._http.post<ClassEnrollmentResponse>(
      `${environment.BACKEND_URL}/class-enrollments`,
      classId,
    );
  }
}
