import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { map, Observable, of, switchMap } from 'rxjs';
import { environment } from '@env/environment';
import { CreateLearningModuleRequest } from '@core/dtos/requests/learningModules/create-learning-module.request';
import { LearningModuleResponse } from '@core/dtos/responses/learningModules/learning-module.response';
import { LearningModuleSummaryResponse } from '@core/dtos/responses/learningModules/learning-module-summary.response';
import { UpdateLearningModuleNameRequest } from '@core/dtos/requests/learningModules/update-learning-module-name.request';
import { AssignModulesRequest } from '@core/dtos/requests/learningModules/assign-modules.request';
import { LearningModuleListingResponse } from '@core/dtos/responses/learningModules/learning-module-listing.response';

@Service()
export class LearningModulesService {
  private readonly _http = inject(HttpClient);

  public createLearningModule(
    request: CreateLearningModuleRequest,
  ): Observable<LearningModuleResponse> {
    return this._http.post<LearningModuleResponse>(`${environment.BACKEND_URL}/modules`, request);
  }

  public createLearningModuleInCourse(
    request: CreateLearningModuleRequest,
    courseId: number,
  ): Observable<LearningModuleResponse> {
    return this.createLearningModule(request).pipe(
      switchMap((module) =>
        courseId > 0
          ? this.assignModulesToCourse(courseId, [module.id]).pipe(map(() => module))
          : of(module),
      ),
    );
  }

  public getLearningModulesByCourse(id: number): Observable<LearningModuleSummaryResponse[]> {
    return this._http.get<LearningModuleSummaryResponse[]>(
      `${environment.BACKEND_URL}/modules/courses/${id}`,
    );
  }

  public getAllLearningModules(): Observable<LearningModuleResponse[]> {
    return this._http.get<LearningModuleResponse[]>(`${environment.BACKEND_URL}/modules`);
  }

  public getAllLearningModulesAsListing(): Observable<LearningModuleListingResponse[]> {
    return this._http.get<LearningModuleListingResponse[]>(
      `${environment.BACKEND_URL}/modules/all`,
    );
  }

  public assignModulesToCourse(
    courseId: number,
    moduleIds: number[],
  ): Observable<LearningModuleSummaryResponse[]> {
    const request: AssignModulesRequest = { moduleIds };
    return this._http.post<LearningModuleSummaryResponse[]>(
      `${environment.BACKEND_URL}/course/${courseId}/modules`,
      request,
    );
  }

  public removeModuleFromCourse(courseId: number, moduleId: number): Observable<void> {
    return this._http.delete<void>(
      `${environment.BACKEND_URL}/course/${courseId}/modules/${moduleId}`,
    );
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
    return this._http.put<LearningModuleResponse>(
      `${environment.BACKEND_URL}/modules/${id}`,
      request,
    );
  }
}
