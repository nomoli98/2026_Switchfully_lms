import { CodelabProgressStatusEnum } from '@core/enums/codelab-progress-status.enum';

export interface CodelabProgressResponse {
  progressId: number;
  studentId: number;
  classId: number;
  codelabId: number;
  status: CodelabProgressStatusEnum;
}
