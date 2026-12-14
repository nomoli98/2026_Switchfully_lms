import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { CodelabProgressResponse } from '@core/dtos/responses/codelabProgresses/codelab-progress.response';
import { environment } from '@env/environment';
import { UpdateCodelabProgressRequest } from '@core/dtos/requests/codelabProgress/update-codelab-progress.request';
import { ProgressAveragesByStudentResponses } from '@core/dtos/responses/codelabProgresses/progress-averages-by-class.responses';

@Service()
export class CodelabProgressesService {
  private readonly _http = inject(HttpClient);

  public getCurrentStudentCodelabProgresses() {
    return this._http.get<CodelabProgressResponse[]>(
      `${environment.BACKEND_URL}/progress/student/mine`,
    );
  }

  public getCodelabProgressesByStudent(studentId: number) {
    return this._http.get<CodelabProgressResponse[]>(
      `${environment.BACKEND_URL}/progress/student/${studentId.toString()}`,
    );
  }

  public getCurrentCoachCodelabProgresses() {
    return this._http.get<CodelabProgressResponse[]>(
      `${environment.BACKEND_URL}/progress/coach/mine`,
    );
  }

  public getCodelabProgressesByCoach(coachId: number) {
    return this._http.get<CodelabProgressResponse[]>(
      `${environment.BACKEND_URL}/progress/coach/${coachId.toString()}`,
    );
  }

  public getCodelabProgressesByCodelab(codelabId: number) {
    return this._http.get<CodelabProgressResponse[]>(
      `${environment.BACKEND_URL}/progress/codelab/${codelabId.toString()}`,
    );
  }

  public getCodelabProgressesByClass(classId: number) {
    return this._http.get<CodelabProgressResponse[]>(
      `${environment.BACKEND_URL}/progress/class/${classId.toString()}`,
    );
  }

  public updateCodelabProgressStatus(
    codelabProgressId: number,
    request: UpdateCodelabProgressRequest,
  ) {
    return this._http.put<CodelabProgressResponse>(
      `${environment.BACKEND_URL}/progress/${codelabProgressId.toString()}/edit`,
      request,
    );
  }

  public getProgressesAveragesForOneCoachClasses() {
    return this._http.get<ProgressAveragesByStudentResponses[]>(
      `${environment.BACKEND_URL}/progress/average/coach`,
    );
  }

  public getProgressesAveragesForOneClasse() {
    return this._http.get<ProgressAveragesByStudentResponses[]>(
      `${environment.BACKEND_URL}/progress/average/coach`,
    );
  }




}
