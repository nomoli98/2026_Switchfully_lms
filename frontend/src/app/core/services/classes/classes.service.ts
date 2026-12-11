import { inject, Service } from '@angular/core';
import { CreateClassRequest } from '@core/dtos/requests/classes/create-class.request';
import { ClassResponse } from '@core/dtos/responses/classes/class.response';
import { HttpClient } from '@angular/common/http';
import { environment } from '@env/environment';
import { Observable } from 'rxjs';
import { ClassSummaryResponse } from '@core/dtos/responses/classes/class-summary.response';
import { UpdateClassNameRequest } from '@core/dtos/requests/classes/update-class-name.request';
import { ClassOverviewResponse } from '@core/dtos/responses/classes/class-overview.response';

@Service()
export class ClassesService {
  private readonly _http = inject(HttpClient);

  public createClass(request: CreateClassRequest): Observable<ClassResponse> {
    return this._http.post<ClassResponse>(`${environment.BACKEND_URL}/classes`, request);
  }

  public getClassesByCoaches(): Observable<ClassSummaryResponse[]> {
    return this._http.get<ClassSummaryResponse[]>(`${environment.BACKEND_URL}/classes/mine`);
  }

  public getMyEnrolledClasses(): Observable<ClassSummaryResponse[]> {
    return this._http.get<ClassSummaryResponse[]>(`${environment.BACKEND_URL}/classes/enrolled`);
  }

  public getAllFutureClasses(): Observable<ClassResponse[]> {
    return this._http.get<ClassResponse[]>(`${environment.BACKEND_URL}/classes/future`);
  }

  public getAllClasses(): Observable<ClassSummaryResponse[]> {
    return this._http.get<ClassSummaryResponse[]>(`${environment.BACKEND_URL}/classes/all`);
  }

  public getCurrentClass(id: number): Observable<ClassResponse> {
    return this._http.get<ClassResponse>(`${environment.BACKEND_URL}/classes/${id}`);
  }

  public updateClassName(id: number, request: UpdateClassNameRequest): Observable<ClassResponse> {
    return this._http.put<ClassResponse>(`${environment.BACKEND_URL}/classes/${id}`, request);
  }

  public getClassOverview(id: number): Observable<ClassOverviewResponse> {
    return this._http.get<ClassOverviewResponse>(
      `${environment.BACKEND_URL}/classes/${id}/overview`,
    );
  }
}
