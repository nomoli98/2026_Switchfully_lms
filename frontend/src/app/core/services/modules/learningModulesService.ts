import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '@env/environment';
import { CreateCourseRequest } from '@core/dtos/requests/courses/create-course.request';
import { CourseResponse } from '@core/dtos/responses/courses/course.response';
import { CourseSummaryResponse } from '@core/dtos/responses/courses/course-summary.response';
import { UpdateCourseNameRequest } from '@core/dtos/requests/courses/update-course-name.request';
import { CreateLearningModuleRequest } from '@core/dtos/requests/learningModules/create-learning-module.request';
import { LearningModuleResponse } from '@core/dtos/responses/learningModules/learning-module.response';
import { LearningModuleSummaryResponse } from '@core/dtos/responses/learningModules/learning-module-summary.response';
import {
  UpdateLearningModuleNameRequest
} from '@core/dtos/requests/learningModules/update-learning-module-name.request';

@Service()
export class LearningModulesService {
  private readonly _http = inject(HttpClient);

  public createLearningModule(request: CreateLearningModuleRequest): Observable<LearningModuleResponse> {
    return this._http.post<LearningModuleResponse>(`${environment.BACKEND_URL}/modules`, request);
  }

  public getLearningModulesByCourse(id: number): Observable<LearningModuleSummaryResponse[]> {
    return this._http.get<LearningModuleSummaryResponse[]>(`${environment.BACKEND_URL}/courses/${id}`);
  }

  public getLearningModules(): Observable<LearningModuleResponse[]> {
    return this._http.get<LearningModuleResponse[]>(`${environment.BACKEND_URL}/modules`);
  }

  public getCurrentLearningModule(id: number): Observable<LearningModuleResponse> {
    return this._http.get<LearningModuleResponse>(`${environment.BACKEND_URL}/modules/${id}`);
  }

  public updateLearningModuleName(
    id: number,
    request: UpdateLearningModuleNameRequest,
  ): Observable<LearningModuleResponse> {
    return this._http.put<LearningModuleResponse>(`${environment.BACKEND_URL}/modules/${id}`, request);
  }
}
