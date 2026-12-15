export interface CommentNotificationResponse {
  codelabId: number;
  codelabName: string;
  enrollmentId: number;
  studentName: string;
  unreadCount: number;
  latestAuthorName: string;
  latestContent: string;
  latestCreatedAt: string;
  // CHANGED: new fields, used to show the "new comments" pills
  classId: number;
  studentId: number;
  /** Null when the codelab is not in a sub module. */
  subModuleId: number | null;
}
