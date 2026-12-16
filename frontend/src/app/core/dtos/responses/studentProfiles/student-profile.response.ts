import { CodelabProgressStatusEnum } from '@core/enums/codelab-progress-status.enum';
import {
  CourseProgressResponse,
  ModuleProgressResponse,
  SubModuleProgressResponse,
} from '@core/dtos/responses/codelabProgresses/student-progress-overview.response';

export type ProgressState = 'NOT_STARTED' | 'IN_PROGRESS' | 'DONE';

export interface ProfileCourseResponse extends CourseProgressResponse {
  moduleCount: number;
  state: ProgressState;
  lastActivityAt: string | null;
}

/** Filter `modules` by courseId and `subModules` by moduleId. */
export interface CurrentClassProgressResponse {
  /** Identifies the comment thread of the student on every codelab of this class. */
  enrollmentId: number;
  classId: number;
  className: string;
  startDate: string;
  endDate: string;
  /** false before the start date: the student cannot change their statuses yet. */
  running: boolean;
  done: number;
  total: number;
  percentage: number;
  courses: ProfileCourseResponse[];
  modules: ModuleProgressResponse[];
  subModules: SubModuleProgressResponse[];
}

export interface PastClassResponse {
  classId: number;
  className: string;
  startDate: string;
  endDate: string;
  finalAverage: number;
}

export interface StudentProfileResponse {
  id: number;
  email: string;
  displayName: string;
  /** A coach has no progress to show. */
  coach: boolean;
  /** null when the student is not in a class, or when their class has ended. */
  currentClass: CurrentClassProgressResponse | null;
  pastClasses: PastClassResponse[];
}

export interface StudentCodelabResponse {
  id: number;
  /** Needed to update the status. null when the student has no progress for this codelab yet. */
  progressId: number | null;
  name: string;
  status: CodelabProgressStatusEnum;
  lastActivityAt: string | null;
}
