export interface CourseSummaryResponse {
  id: number;
  name: string;
  classNames: string[];
  moduleCount: number;
  codelabCount: number;
  active: boolean;
}
