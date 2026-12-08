import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { CreateLearningModuleRequest } from '@core/dtos/requests/learningModules/create-learning-module.request';
import { Observable } from 'rxjs';
import { LearningModuleResponse } from '@core/dtos/responses/learningModules/learning-module.response';
import { environment } from '@env/environment';
import { LearningModuleSummaryResponse } from '@core/dtos/responses/learningModules/learning-module-summary.response';
import { CreateSubModuleRequest } from '@core/dtos/requests/subModules/create-sub-module.request';
import { SubModuleResponse } from '@core/dtos/responses/subModules/sub-module.response';
import { SubModuleSummaryResponse } from '@core/dtos/responses/subModules/sub-module-summary.response';

@Service()
export class SubModulesService {
  private readonly _http = inject(HttpClient);

  public createSubModule(request: CreateSubModuleRequest): Observable<SubModuleResponse> {
    return this._http.post<SubModuleResponse>(`${environment.BACKEND_URL}/submodules`, request);
  }

  public getSubModulesByModule(id: number): Observable<SubModuleSummaryResponse[]> {
    return this._http.get<SubModuleSummaryResponse[]>(`${environment.BACKEND_URL}/modules/${id}`);
  }

  public getCurrentSubModule(id: number): Observable<SubModuleResponse> {
    return this._http.get<SubModuleResponse>(`${environment.BACKEND_URL}/submodules/${id}`);
  }
}
