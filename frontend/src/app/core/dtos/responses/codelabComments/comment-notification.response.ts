export interface CommentNotificationResponse {
  codelabId: number;
  codelabName: string;
  enrollmentId: number;
  studentName: string;
  unreadCount: number;
  latestAuthorName: string;
  latestContent: string;
  latestCreatedAt: string;
}
