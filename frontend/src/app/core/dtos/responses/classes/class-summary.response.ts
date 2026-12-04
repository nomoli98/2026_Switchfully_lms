import { StatusEnum } from '@core/enums/status.enum';

export interface ClassSummaryResponse {
  id: number;
  name: string;
  startDate: string;
  endDate: string;
  studentCount: number;
  courseCount: number;
  coachCount: number;
  status: StatusEnum;
}
